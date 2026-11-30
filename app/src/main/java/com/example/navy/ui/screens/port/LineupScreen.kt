package com.example.navy.ui.screens.port

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Water
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.navy.data.model.Berth
import com.example.navy.data.model.CargoCategory
import com.example.navy.data.model.RegisteredVessel
import com.example.navy.data.model.ShipSchedule
import com.example.navy.data.model.ShipStatus
import com.example.navy.data.model.TideTable
import com.example.navy.ui.MainViewModel
import com.example.navy.ui.components.ShipMooringDialog
import com.example.navy.ui.theme.TideCurveColor
import com.example.navy.ui.theme.TideHighColor
import com.example.navy.ui.theme.TideLowColor
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

private enum class DragMode {
    NONE,
    MOVE_BODY,
    RESIZE_START,
    RESIZE_END
}

@Composable
fun LineupScreen(
    allBerths: List<Berth>,
    filteredBerths: List<Berth>,
    vessels: List<RegisteredVessel>,
    tideTables: List<TideTable>,
    activeTideTable: TideTable?,
    searchQuery: String,
    selectedCategory: CargoCategory?,
    currentPage: Int,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (CargoCategory?) -> Unit,
    onSelectTideTable: (String) -> Unit,
    onPageChange: (Int) -> Unit,
    onAddOrUpdateShip: (String, ShipSchedule) -> Result<String>,
    onMoveOrResizeShip: (String, String, Int, Int) -> Result<String>,
    onDeleteShip: (String, String) -> Unit,
    onNavigateToBerths: () -> Unit,
    onShowFeedback: (String) -> Unit
) {
    val pageSize = MainViewModel.PAGE_SIZE
    val totalPages = ((filteredBerths.size - 1).coerceAtLeast(0) / pageSize) + 1
    val safePage = currentPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
    val pageStart = safePage * pageSize
    val pageEnd = (pageStart + pageSize).coerceAtMost(filteredBerths.size)
    val pageBerths = if (filteredBerths.isEmpty()) emptyList() else filteredBerths.subList(pageStart, pageEnd)

    val totalShipsInFilter = filteredBerths.sumOf { it.schedules.size }
    val totalTonnageInFilter = filteredBerths.sumOf { b -> b.schedules.sumOf { it.tonnage } }
    val numberFormat = remember { NumberFormat.getIntegerInstance(Locale("pt", "BR")) }

    var dialogBerthId by remember { mutableStateOf<String?>(null) }
    var dialogStartDay by remember { mutableIntStateOf(1) }
    var editingSchedule by remember { mutableStateOf<ShipSchedule?>(null) }
    var showMooringDialog by remember { mutableStateOf(false) }

    var tideMenuExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Cabeçalho panorâmico + Seletor de Marés
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Lineup Portuário de Santos (APS)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${allBerths.size} Berços • Dados Mocados em Tempo Real",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Seletor de Tábua de Marés
                        Box {
                            OutlinedButton(
                                onClick = { tideMenuExpanded = true },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    Icons.Default.Water,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = TideCurveColor
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = activeTideTable?.displayName ?: "Marés",
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                            DropdownMenu(
                                expanded = tideMenuExpanded,
                                onDismissRequest = { tideMenuExpanded = false }
                            ) {
                                tideTables.forEach { table ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (table.isActive) "${table.displayName} (Ativa)" else table.displayName,
                                                fontWeight = if (table.isActive) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            onSelectTideTable(table.id)
                                            tideMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Barra de KPIs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KpiMiniCard(
                            label = "Berços no Filtro",
                            value = "${filteredBerths.size} / ${allBerths.size}",
                            modifier = Modifier.weight(1f)
                        )
                        KpiMiniCard(
                            label = "Navios no Filtro",
                            value = "$totalShipsInFilter navios",
                            modifier = Modifier.weight(1f)
                        )
                        KpiMiniCard(
                            label = "Volume Total",
                            value = "${numberFormat.format(totalTonnageInFilter)} t",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Legenda de Maré e Status RN005
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LegendDot(color = TideHighColor, label = "Maré Alta")
                        LegendDot(color = TideLowColor, label = "Maré Baixa (Bloq.)")
                        LegendDot(color = ShipStatus.OPERANDO.color, label = "Operando")
                        LegendDot(color = ShipStatus.PROGRAMADO.color, label = "Prog.")
                        LegendDot(color = ShipStatus.CONFIRMADO.color, label = "Conf.")
                    }
                }
            }
        }

        // Busca e Ações Rápidas
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Buscar berço, terminal, setor ou navio...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Limpar busca")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            dialogBerthId = pageBerths.firstOrNull()?.id ?: allBerths.firstOrNull()?.id
                            dialogStartDay = 1
                            editingSchedule = null
                            showMooringDialog = true
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Atracar Navio", fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        onClick = onNavigateToBerths,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Anchor, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Gerenciar Berços")
                    }
                }
            }
        }

        // Filtros horizontais por Categoria de Carga (RN003)
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { onCategorySelect(null) },
                        label = { Text("Todos os Perfis (${allBerths.size})") }
                    )
                }
                items(CargoCategory.entries) { category ->
                    val count = allBerths.count { it.category == category }
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = {
                            onCategorySelect(if (selectedCategory == category) null else category)
                        },
                        label = { Text("${category.displayName} ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = category.color.copy(alpha = 0.22f),
                            selectedLabelColor = category.color
                        )
                    )
                }
            }
        }

        // Dica de manipulação direta no Canvas
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
            ) {
                Text(
                    text = "Dica: Toque em um navio para editar • Segure e arraste o casco ou as alças laterais (|< >|) para mover/redimensionar • Toque em um dia livre para atracar.",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Lista de Berços da Página (5 por página)
        if (pageBerths.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Nenhum berço encontrado para o filtro atual.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(pageBerths, key = { it.id }) { berth ->
                BerthLineupCard(
                    berth = berth,
                    activeTideTable = activeTideTable,
                    onShipTap = { schedule ->
                        dialogBerthId = berth.id
                        editingSchedule = schedule
                        showMooringDialog = true
                    },
                    onEmptyDayTap = { day ->
                        val blocked = berth.getBlockedDays(activeTideTable)
                        if (day in blocked) {
                            onShowFeedback("RN002: Dia $day está bloqueado por Maré Baixa na tábua ativa.")
                        } else {
                            dialogBerthId = berth.id
                            dialogStartDay = day.coerceIn(1, 29)
                            editingSchedule = null
                            showMooringDialog = true
                        }
                    },
                    onMoveOrResizeShip = { scheduleId, newStart, newEnd ->
                        onMoveOrResizeShip(berth.id, scheduleId, newStart, newEnd)
                    }
                )
            }
        }

        // Barra de Paginação (5 berços por página)
        item {
            PaginationBar(
                currentPage = safePage,
                totalPages = totalPages,
                startIndex = if (filteredBerths.isEmpty()) 0 else pageStart + 1,
                endIndex = pageEnd,
                totalItems = filteredBerths.size,
                onPageChange = onPageChange
            )
        }
    }

    if (showMooringDialog && allBerths.isNotEmpty()) {
        ShipMooringDialog(
            berths = allBerths,
            vessels = vessels,
            activeTideTable = activeTideTable,
            initialBerthId = dialogBerthId ?: allBerths.first().id,
            initialStartDay = dialogStartDay,
            existingSchedule = editingSchedule,
            onSave = onAddOrUpdateShip,
            onDelete = onDeleteShip,
            onDismiss = { showMooringDialog = false }
        )
    }
}

@Composable
private fun KpiMiniCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BerthLineupCard(
    berth: Berth,
    activeTideTable: TideTable?,
    onShipTap: (ShipSchedule) -> Unit,
    onEmptyDayTap: (Int) -> Unit,
    onMoveOrResizeShip: (scheduleId: String, newStart: Int, newEnd: Int) -> Result<String>
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = berth.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${berth.sectorName} • Calado ${berth.maxDraft}m",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = berth.category.color.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, berth.category.color.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = berth.category.displayName,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = berth.category.color,
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            BerthTimelineCanvas(
                berth = berth,
                activeTideTable = activeTideTable,
                onShipTap = onShipTap,
                onEmptyDayTap = onEmptyDayTap,
                onMoveOrResizeShip = onMoveOrResizeShip
            )
        }
    }
}

@Composable
private fun BerthTimelineCanvas(
    berth: Berth,
    activeTideTable: TideTable?,
    onShipTap: (ShipSchedule) -> Unit,
    onEmptyDayTap: (Int) -> Unit,
    onMoveOrResizeShip: (scheduleId: String, newStart: Int, newEnd: Int) -> Result<String>
) {
    val density = LocalDensity.current
    val dayWidthDp = 46.dp
    val totalDays = 30
    val canvasWidthDp = dayWidthDp * totalDays
    val canvasHeightDp = 152.dp

    val dayWidthPx = with(density) { dayWidthDp.toPx() }
    val blockedDays = remember(berth.id, activeTideTable) { berth.getBlockedDays(activeTideTable) }
    val textMeasurer = rememberTextMeasurer()

    val gridLineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val dayLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val canvasBgColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface

    // Estado de arraste em tempo real (RF004)
    var draggingShip by remember(berth.id) { mutableStateOf<ShipSchedule?>(null) }
    var dragMode by remember(berth.id) { mutableStateOf(DragMode.NONE) }
    var dragAccumulatedX by remember(berth.id) { mutableStateOf(0f) }
    var previewStartDay by remember(berth.id) { mutableIntStateOf(1) }
    var previewEndDay by remember(berth.id) { mutableIntStateOf(2) }

    val previewHasConflict = remember(draggingShip, previewStartDay, previewEndDay, berth.schedules, blockedDays) {
        val ship = draggingShip ?: return@remember false
        berth.hasOverlap(previewStartDay, previewEndDay, ignoreScheduleId = ship.id) ||
            berth.getLowTideConflictDays(previewStartDay, previewEndDay, activeTideTable).isNotEmpty()
    }

    Column {
        if (draggingShip != null) {
            val statusColor = if (previewHasConflict) TideLowColor else TideHighColor
            val statusLabel = if (previewHasConflict) {
                "Conflito detectado (RN001/RN002): Dia $previewStartDay–$previewEndDay"
            } else {
                "Nova janela: Dia $previewStartDay–$previewEndDay (${previewEndDay - previewStartDay} dias)"
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = statusColor.copy(alpha = 0.18f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp)
            ) {
                Text(
                    text = statusLabel,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = statusColor
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(canvasBgColor)
                .horizontalScroll(rememberScrollState())
        ) {
            Canvas(
                modifier = Modifier
                    .width(canvasWidthDp)
                    .height(canvasHeightDp)
                    .pointerInput(berth.id, berth.schedules, blockedDays) {
                        detectTapGestures { offset ->
                            val shipTopPx = 26.dp.toPx()
                            val shipBottomPx = 104.dp.toPx()
                            if (offset.y in shipTopPx..shipBottomPx) {
                                val hitShip = berth.schedules.firstOrNull { ship ->
                                    val left = (ship.startDay - 0.5f) * dayWidthPx
                                    val right = (ship.endDay - 0.5f) * dayWidthPx
                                    offset.x in left..right
                                }
                                if (hitShip != null) {
                                    onShipTap(hitShip)
                                    return@detectTapGestures
                                }
                            }
                            val tappedDay = ((offset.x / dayWidthPx).toInt() + 1).coerceIn(1, 30)
                            onEmptyDayTap(tappedDay)
                        }
                    }
                    .pointerInput(berth.id, berth.schedules, blockedDays) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { offset ->
                                val shipTopPx = 24.dp.toPx()
                                val shipBottomPx = 106.dp.toPx()
                                if (offset.y !in shipTopPx..shipBottomPx) return@detectDragGesturesAfterLongPress

                                val handleTolerance = 16.dp.toPx()
                                val hitShip = berth.schedules.firstOrNull { ship ->
                                    val left = (ship.startDay - 0.5f) * dayWidthPx
                                    val right = (ship.endDay - 0.5f) * dayWidthPx
                                    offset.x in (left - handleTolerance)..(right + handleTolerance)
                                } ?: return@detectDragGesturesAfterLongPress

                                val left = (hitShip.startDay - 0.5f) * dayWidthPx
                                val right = (hitShip.endDay - 0.5f) * dayWidthPx

                                dragMode = when {
                                    kotlin.math.abs(offset.x - left) <= handleTolerance -> DragMode.RESIZE_START
                                    kotlin.math.abs(offset.x - right) <= handleTolerance -> DragMode.RESIZE_END
                                    else -> DragMode.MOVE_BODY
                                }
                                draggingShip = hitShip
                                dragAccumulatedX = 0f
                                previewStartDay = hitShip.startDay
                                previewEndDay = hitShip.endDay
                            },
                            onDrag = { change, dragAmount ->
                                val ship = draggingShip ?: return@detectDragGesturesAfterLongPress
                                change.consume()
                                dragAccumulatedX += dragAmount.x
                                val deltaDays = (dragAccumulatedX / dayWidthPx).roundToInt()

                                when (dragMode) {
                                    DragMode.MOVE_BODY -> {
                                        val duration = ship.durationDays
                                        val clampedStart = (ship.startDay + deltaDays).coerceIn(1, 30 - duration)
                                        previewStartDay = clampedStart
                                        previewEndDay = clampedStart + duration
                                    }
                                    DragMode.RESIZE_START -> {
                                        previewStartDay = (ship.startDay + deltaDays).coerceIn(1, ship.endDay - 1)
                                        previewEndDay = ship.endDay
                                    }
                                    DragMode.RESIZE_END -> {
                                        previewStartDay = ship.startDay
                                        previewEndDay = (ship.endDay + deltaDays).coerceIn(ship.startDay + 1, 30)
                                    }
                                    DragMode.NONE -> Unit
                                }
                            },
                            onDragEnd = {
                                val ship = draggingShip
                                val targetStart = previewStartDay
                                val targetEnd = previewEndDay
                                draggingShip = null
                                dragMode = DragMode.NONE
                                dragAccumulatedX = 0f

                                if (ship != null && (targetStart != ship.startDay || targetEnd != ship.endDay)) {
                                    onMoveOrResizeShip(ship.id, targetStart, targetEnd)
                                }
                            },
                            onDragCancel = {
                                draggingShip = null
                                dragMode = DragMode.NONE
                                dragAccumulatedX = 0f
                            }
                        )
                    }
            ) {
                val width = size.width
                val height = size.height
                val axisY = height - 22.dp.toPx()

                // 1. Sombreamento de Maré Baixa (RN002) e grade de dias 1..30
                for (day in 1..totalDays) {
                    val colLeft = (day - 1) * dayWidthPx
                    if (day in blockedDays) {
                        drawRect(
                            color = TideLowColor.copy(alpha = 0.20f),
                            topLeft = Offset(colLeft, 0f),
                            size = Size(dayWidthPx, axisY)
                        )
                        val lowLabel = textMeasurer.measure(
                            text = "BAIXA",
                            style = TextStyle(fontSize = 8.sp, fontWeight = FontWeight.Bold, color = TideLowColor)
                        )
                        drawText(
                            textLayoutResult = lowLabel,
                            topLeft = Offset(colLeft + (dayWidthPx - lowLabel.size.width) / 2f, 4.dp.toPx())
                        )
                    }

                    // Linha vertical da grade
                    drawLine(
                        color = gridLineColor,
                        start = Offset(colLeft, 0f),
                        end = Offset(colLeft, axisY),
                        strokeWidth = 1f
                    )

                    // Número do dia no eixo inferior
                    val dayText = textMeasurer.measure(
                        text = "%02d".format(day),
                        style = TextStyle(
                            fontSize = 10.sp,
                            fontWeight = if (day in blockedDays) FontWeight.Bold else FontWeight.Medium,
                            color = if (day in blockedDays) TideLowColor else dayLabelColor
                        )
                    )
                    drawText(
                        textLayoutResult = dayText,
                        topLeft = Offset(colLeft + (dayWidthPx - dayText.size.width) / 2f, axisY + 4.dp.toPx())
                    )
                }

                // 2. Curva senoidal da tábua de marés ativa
                if (activeTideTable != null && activeTideTable.days.isNotEmpty()) {
                    val tideTop = height - 56.dp.toPx()
                    val tideBottom = axisY - 4.dp.toPx()
                    val tideBand = (tideBottom - tideTop).coerceAtLeast(10f)

                    val curvePath = Path()
                    val fillPath = Path()
                    var started = false
                    var lastX = 0f

                    activeTideTable.days.forEach { daySummary ->
                        val dayIndex = daySummary.dayNumber - 1
                        // Amostra 4 pontos por dia (slots 0, 12, 24, 36) para suavidade
                        val sampleSlots = listOf(0, 12, 24, 36)
                        sampleSlots.forEachIndexed { idx, slot ->
                            val measurement = daySummary.measurements.getOrNull(slot)
                            val hNorm = (((measurement?.height ?: 1.0) - 0.15) / 1.9).coerceIn(0.0, 1.0).toFloat()
                            val x = (dayIndex + idx / 4f) * dayWidthPx
                            val y = tideBottom - hNorm * tideBand
                            if (!started) {
                                curvePath.moveTo(x, y)
                                fillPath.moveTo(x, tideBottom)
                                fillPath.lineTo(x, y)
                                started = true
                            } else {
                                curvePath.lineTo(x, y)
                                fillPath.lineTo(x, y)
                            }
                            lastX = x
                        }
                    }
                    if (started) {
                        fillPath.lineTo(lastX, tideBottom)
                        fillPath.close()
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(TideCurveColor.copy(alpha = 0.25f), Color.Transparent),
                                startY = tideTop,
                                endY = tideBottom
                            )
                        )
                        drawPath(
                            path = curvePath,
                            color = TideCurveColor.copy(alpha = 0.85f),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }

                // Linha base do eixo X
                drawLine(
                    color = gridLineColor,
                    start = Offset(0f, axisY),
                    end = Offset(width, axisY),
                    strokeWidth = 1.5f
                )

                // 3. Desenho dos cascos dos navios (RN005)
                berth.schedules.forEach { ship ->
                    val isBeingDragged = draggingShip?.id == ship.id
                    val sDay = if (isBeingDragged) previewStartDay else ship.startDay
                    val eDay = if (isBeingDragged) previewEndDay else ship.endDay

                    val hullLeft = (sDay - 0.5f) * dayWidthPx
                    val hullRight = (eDay - 0.5f) * dayWidthPx
                    val hullWidth = (hullRight - hullLeft).coerceAtLeast(dayWidthPx * 0.8f)

                    val hullTop = 26.dp.toPx()
                    val hullHeight = 70.dp.toPx()

                    val hullColor = when {
                        isBeingDragged && previewHasConflict -> TideLowColor.copy(alpha = 0.85f)
                        isBeingDragged -> TideCurveColor.copy(alpha = 0.9f)
                        else -> ship.status.color
                    }

                    // Casco estilizado com proa chanfrada à direita
                    val bowTip = 12.dp.toPx().coerceAtMost(hullWidth * 0.25f)
                    val hullPath = Path().apply {
                        moveTo(hullLeft + 4.dp.toPx(), hullTop + 14.dp.toPx())
                        lineTo(hullLeft + hullWidth - bowTip, hullTop + 14.dp.toPx())
                        lineTo(hullLeft + hullWidth, hullTop + 14.dp.toPx() + (hullHeight - 14.dp.toPx()) * 0.48f)
                        lineTo(hullLeft + hullWidth - bowTip * 0.7f, hullTop + hullHeight)
                        lineTo(hullLeft + 4.dp.toPx(), hullTop + hullHeight)
                        close()
                    }

                    // Superestrutura (ponte / chaminé) acima do casco
                    val cabinWidth = (hullWidth * 0.24f).coerceIn(14.dp.toPx(), 40.dp.toPx())
                    drawRoundRect(
                        color = hullColor.copy(alpha = 0.78f),
                        topLeft = Offset(hullLeft + 10.dp.toPx(), hullTop + 2.dp.toPx()),
                        size = Size(cabinWidth, 14.dp.toPx()),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )

                    // Corpo do casco
                    drawPath(path = hullPath, color = hullColor.copy(alpha = 0.92f))
                    drawPath(
                        path = hullPath,
                        color = if (isBeingDragged) Color.White else Color.White.copy(alpha = 0.45f),
                        style = Stroke(
                            width = if (isBeingDragged) 2.2.dp.toPx() else 1.dp.toPx(),
                            pathEffect = if (isBeingDragged) PathEffect.dashPathEffect(floatArrayOf(10f, 6f)) else null
                        )
                    )

                    // Alças de redimensionamento nas extremidades (RF004)
                    val handleW = 5.dp.toPx()
                    val handleH = 22.dp.toPx()
                    val handleY = hullTop + 14.dp.toPx() + ((hullHeight - 14.dp.toPx()) - handleH) / 2f
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.85f),
                        topLeft = Offset(hullLeft + 2.dp.toPx(), handleY),
                        size = Size(handleW, handleH),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.85f),
                        topLeft = Offset(hullLeft + hullWidth - bowTip - 4.dp.toPx(), handleY),
                        size = Size(handleW, handleH),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )

                    // Texto do navio e janela dentro do casco
                    val maxTextWidth = (hullWidth - bowTip - 18.dp.toPx()).toInt().coerceAtLeast(24)
                    val titleLayout = textMeasurer.measure(
                        text = "${ship.shipName} (D$sDay–$eDay)",
                        style = TextStyle(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        constraints = androidx.compose.ui.unit.Constraints(maxWidth = maxTextWidth)
                    )
                    drawText(
                        textLayoutResult = titleLayout,
                        topLeft = Offset(hullLeft + 12.dp.toPx(), hullTop + 20.dp.toPx())
                    )

                    val cargoLayout = textMeasurer.measure(
                        text = "↓ ${ship.dischargeCargo} | ↑ ${ship.loadCargo}",
                        style = TextStyle(
                            fontSize = 9.sp,
                            color = Color.White.copy(alpha = 0.92f)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        constraints = androidx.compose.ui.unit.Constraints(maxWidth = maxTextWidth)
                    )
                    drawText(
                        textLayoutResult = cargoLayout,
                        topLeft = Offset(hullLeft + 12.dp.toPx(), hullTop + 37.dp.toPx())
                    )
                }

                // Borda de destaque sutil se berço sem navios
                if (berth.schedules.isEmpty()) {
                    val emptyText = textMeasurer.measure(
                        text = "Berço livre neste mês — toque em qualquer dia para programar atracação",
                        style = TextStyle(fontSize = 11.sp, color = onSurfaceColor.copy(alpha = 0.55f))
                    )
                    drawText(
                        textLayoutResult = emptyText,
                        topLeft = Offset(16.dp.toPx(), 48.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
private fun PaginationBar(
    currentPage: Int,
    totalPages: Int,
    startIndex: Int,
    endIndex: Int,
    totalItems: Int,
    onPageChange: (Int) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Berços $startIndex–$endIndex de $totalItems (Pág. ${currentPage + 1}/$totalPages)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { onPageChange(0) },
                    enabled = currentPage > 0,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("Pri", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { onPageChange(currentPage - 1) },
                    enabled = currentPage > 0,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("Ant", fontSize = 12.sp)
                }

                val windowStart = (currentPage - 1).coerceAtLeast(0)
                val windowEnd = (windowStart + 2).coerceAtMost(totalPages - 1)
                for (p in windowStart..windowEnd) {
                    val isCurrent = p == currentPage
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable { onPageChange(p) }
                    ) {
                        Text(
                            text = "${p + 1}",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            fontWeight = FontWeight.Bold,
                            color = if (isCurrent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                OutlinedButton(
                    onClick = { onPageChange(currentPage + 1) },
                    enabled = currentPage < totalPages - 1,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("Pró", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { onPageChange(totalPages - 1) },
                    enabled = currentPage < totalPages - 1,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("Últ", fontSize = 12.sp)
                }
            }
        }
    }
}
