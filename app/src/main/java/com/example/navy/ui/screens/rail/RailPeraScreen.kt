package com.example.navy.ui.screens.rail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.navy.data.model.HopperStatus
import com.example.navy.data.model.PERA_DAY_HOURS
import com.example.navy.data.model.PeraSlot
import com.example.navy.data.model.PeraSlotStatus
import com.example.navy.data.model.SwitchPoint
import com.example.navy.data.model.SwitchPosition
import com.example.navy.data.model.TrainComposition
import com.example.navy.data.model.UnloadingHopper
import com.example.navy.data.model.resolveAlignedRoute
import com.example.navy.ui.components.ConfirmDeleteDialog

/** Solicitação de abertura do diálogo: edição (existing != null) ou nova janela pré-preenchida. */
private data class PeraDialogRequest(
    val existing: PeraSlot?,
    val hopperId: String?,
    val startHour: Int?
)

// Dimensões da grade horária
private val GRID_COL_WIDTH = 36.dp
private val GRID_ROW_HEIGHT = 40.dp
private val GRID_HEADER_HEIGHT = 22.dp
private val GRID_LABEL_WIDTH = 58.dp

/**
 * RF010 — Topologia da Pera Ferroviária FIPS e Grade Horária de 24 h.
 * Mostra KPIs, topologia em Canvas (laço, AMVs, moegas, rota alinhada), grade horária por moega
 * e a lista de janelas com edição/exclusão. Regras (RN008 etc.) ficam no ViewModel via [onSaveSlot].
 */
@Composable
fun RailPeraScreen(
    slots: List<PeraSlot>,
    hoppers: List<UnloadingHopper>,
    switches: List<SwitchPoint>,
    compositions: List<TrainComposition>,
    onSaveSlot: (PeraSlot) -> Result<String>,
    onDeleteSlot: (String) -> Unit,
    onNavigateToBranches: () -> Unit
) {
    var dialogRequest by remember { mutableStateOf<PeraDialogRequest?>(null) }
    var deletingSlot by remember { mutableStateOf<PeraSlot?>(null) }

    // Janelas ordenadas por moega (ordem da lista de moegas) e hora de início
    val sortedSlots = remember(slots.toList(), hoppers.toList()) {
        val order = hoppers.withIndex().associate { it.value.id to it.index }
        slots.sortedWith(compareBy({ order[it.hopperId] ?: Int.MAX_VALUE }, { it.startHour }))
    }

    // KPIs
    val availableHopperIds = remember(hoppers.toList()) {
        hoppers.filter { it.status != HopperStatus.MANUTENCAO }.map { it.id }.toSet()
    }
    val totalHours = availableHopperIds.size * PERA_DAY_HOURS
    val occupiedHours = remember(slots.toList(), availableHopperIds) {
        slots.filter { it.hopperId in availableHopperIds }.sumOf { it.durationHours }
    }
    val unloadingNow = hoppers.count { it.status == HopperStatus.DESCARREGANDO }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Cabeçalho + botão "Nova Janela"
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pera Ferroviária FIPS",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Topologia de AMVs, moegas e grade horária de descarga (24 h)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    enabled = hoppers.isNotEmpty(),
                    onClick = { dialogRequest = PeraDialogRequest(null, null, null) }
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Nova Janela")
                }
            }
        }

        // KPIs
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RailKpiCard("Trens na grade", "${slots.size}", Modifier.weight(1f))
                RailKpiCard("Horas ocupadas", "${occupiedHours}h / ${totalHours}h", Modifier.weight(1f))
                RailKpiCard("Descarregando", "$unloadingNow", Modifier.weight(1f))
            }
        }

        // 2. Topologia em Canvas
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Topologia da Pera",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    PeraTopologyCanvas(hoppers = hoppers, switches = switches)
                    Spacer(Modifier.height(8.dp))
                    TopologyLegend()
                    TextButton(onClick = onNavigateToBranches) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Comutar AMVs / Moegas")
                    }
                }
            }
        }

        // 3. Grade horária 24 h em Canvas
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Grade Horária (00h–24h)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Toque numa barra para editar ou numa célula livre para criar uma janela.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    PeraGradeCanvas(
                        slots = slots,
                        hoppers = hoppers,
                        onSlotTap = { dialogRequest = PeraDialogRequest(it, null, null) },
                        onFreeCellTap = { hopperId, hour ->
                            dialogRequest = PeraDialogRequest(null, hopperId, hour)
                        }
                    )
                }
            }
        }

        // 4. Lista de janelas
        items(sortedSlots, key = { it.id }) { slot ->
            val hopper = hoppers.firstOrNull { it.id == slot.hopperId }
            val composition = slot.compositionId?.let { id -> compositions.firstOrNull { it.id == id } }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = slot.trainPrefix,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${hopper?.name ?: slot.hopperId} • " +
                                "%02d:00–%02d:00".format(slot.startHour, slot.endHour) +
                                " (${slot.durationHours} h)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${slot.wagonsCount} vagões" +
                                (composition?.let { " • Composição ${it.prefix}" } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        SlotStatusChip(slot.status)
                    }
                    Row {
                        IconButton(onClick = { dialogRequest = PeraDialogRequest(slot, null, null) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Editar", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { deletingSlot = slot }) {
                            Icon(Icons.Default.Delete, contentDescription = "Excluir", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    // Diálogo de criação/edição de janela
    dialogRequest?.let { req ->
        PeraSlotDialog(
            existing = req.existing,
            initialHopperId = req.hopperId,
            initialStartHour = req.startHour,
            hoppers = hoppers,
            compositions = compositions,
            onSave = onSaveSlot,
            onDismiss = { dialogRequest = null }
        )
    }

    // Confirmação antes de excluir
    deletingSlot?.let { target ->
        ConfirmDeleteDialog(
            title = "Excluir Janela",
            message = "Remover a janela do trem ${target.trainPrefix} (%02d:00–%02d:00)?".format(target.startHour, target.endHour),
            onConfirm = {
                onDeleteSlot(target.id)
                deletingSlot = null
            },
            onDismiss = { deletingSlot = null }
        )
    }
}

// ---------------------------------------------------------------------------
// Componentes auxiliares
// ---------------------------------------------------------------------------

/** Card pequeno de indicador (KPI). */
@Composable
private fun RailKpiCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Chip de status da janela (mesmo estilo da tela de atracações). */
@Composable
private fun SlotStatusChip(status: PeraSlotStatus) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = status.color.copy(alpha = 0.22f),
        border = BorderStroke(1.dp, status.color.copy(alpha = 0.55f))
    ) {
        Text(
            text = status.label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = status.color
        )
    }
}

/** Legenda das cores de [HopperStatus] e da rota alinhada. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TopologyLegend() {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        HopperStatus.entries.forEach { st ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(st.color)
                )
                Spacer(Modifier.width(4.dp))
                Text(st.label, style = MaterialTheme.typography.labelSmall)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(16.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
            Spacer(Modifier.width(4.dp))
            Text("Rota alinhada (AMV-01)", style = MaterialTheme.typography.labelSmall)
        }
    }
}

/**
 * Desenha um texto no Canvas. Com [centerX]/[centerY], [topLeft] vira o ponto central
 * naquele eixo. Texto limitado a uma linha com reticências em [maxWidthPx].
 */
private fun DrawScope.drawLabel(
    measurer: TextMeasurer,
    text: String,
    topLeft: Offset,
    style: TextStyle,
    maxWidthPx: Int = Int.MAX_VALUE,
    centerX: Boolean = false,
    centerY: Boolean = false
) {
    val layout = measurer.measure(
        text = text,
        style = style,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        constraints = Constraints(maxWidth = maxWidthPx.coerceAtLeast(1))
    )
    val x = if (centerX) topLeft.x - layout.size.width / 2f else topLeft.x
    val y = if (centerY) topLeft.y - layout.size.height / 2f else topLeft.y
    drawText(textLayoutResult = layout, topLeft = Offset(x, y))
}

// ---------------------------------------------------------------------------
// Topologia em Canvas
// ---------------------------------------------------------------------------

/**
 * Pera em balão: linha de entrada (Serra/Pátio) que se fecha num laço oval, AMVs em losango,
 * moegas em retângulos na coluna da direita e destaque da rota alinhada a partir do AMV-01.
 */
@Composable
private fun PeraTopologyCanvas(
    hoppers: List<UnloadingHopper>,
    switches: List<SwitchPoint>
) {
    val textMeasurer = rememberTextMeasurer()
    // Rota alinhada: sequência de ids (AMVs e, ao final, a moega de destino)
    val route = remember(switches.toList()) { resolveAlignedRoute("AMV-01", switches) }

    val primary = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.outline
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val surface = MaterialTheme.colorScheme.surface
    val errorColor = MaterialTheme.colorScheme.error
    val onSurface = MaterialTheme.colorScheme.onSurface

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
    ) {
        val w = size.width
        val h = size.height

        // Posições (fração do Canvas) dos AMVs — árvore a partir de AMV-01 (6 moegas em linhas iguais)
        val amvPos = mapOf(
            "AMV-01" to Offset(0.20f * w, 0.500f * h),
            "AMV-02" to Offset(0.50f * w, 0.167f * h),
            "AMV-03" to Offset(0.40f * w, 0.667f * h),
            "AMV-04" to Offset(0.62f * w, 0.500f * h),
            "AMV-05" to Offset(0.62f * w, 0.833f * h)
        )

        // Moegas: coluna à direita, uma por linha; o ponto de ligação é a borda esquerda
        val hopperLeft = 0.76f * w
        val hopperWidth = 0.23f * w
        val rowStep = h / hoppers.size.coerceAtLeast(1)
        val hopperHeight = rowStep - 6.dp.toPx()
        val hopperPos = hoppers.withIndex().associate { (i, hp) ->
            hp.id to Offset(hopperLeft, rowStep * (i + 0.5f))
        }
        fun posOf(id: String): Offset? = amvPos[id] ?: hopperPos[id]

        val entry = Offset(0f, amvPos.getValue("AMV-01").y)

        // Laço oval da pera
        drawOval(
            color = outline.copy(alpha = 0.8f),
            topLeft = Offset(0.06f * w, 0.04f * h),
            size = Size(0.64f * w, 0.92f * h),
            style = Stroke(width = 2.dp.toPx())
        )

        // Linha de entrada e ramais: alvo atual contínuo, alvo alternativo tracejado
        drawLine(muted, entry, amvPos.getValue("AMV-01"), strokeWidth = 2.dp.toPx())
        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
        switches.forEach { sw ->
            val from = posOf(sw.id) ?: return@forEach
            listOf(
                sw.normalTarget to (sw.position == SwitchPosition.NORMAL),
                sw.reverseTarget to (sw.position == SwitchPosition.REVERSA)
            ).forEach { (target, isCurrent) ->
                val to = posOf(target) ?: return@forEach
                drawLine(
                    color = if (isCurrent) muted else outline,
                    start = from,
                    end = to,
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = if (isCurrent) null else dash
                )
            }
        }

        // Rota alinhada: caminho em destaque (primária, mais grosso)
        drawLine(primary, entry, amvPos.getValue("AMV-01"), strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
        route.zipWithNext().forEach { (a, b) ->
            val pa = posOf(a)
            val pb = posOf(b)
            if (pa != null && pb != null) {
                drawLine(primary, pa, pb, strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
            }
        }

        // Rótulo da entrada
        drawLabel(
            textMeasurer, "Serra / Pátio", Offset(3.dp.toPx(), entry.y - 18.dp.toPx()),
            TextStyle(fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = onSurface)
        )

        // AMVs como losangos rotulados
        val r = 7.dp.toPx()
        switches.forEach { sw ->
            val p = amvPos[sw.id] ?: return@forEach
            val diamond = Path().apply {
                moveTo(p.x, p.y - r)
                lineTo(p.x + r, p.y)
                lineTo(p.x, p.y + r)
                lineTo(p.x - r, p.y)
                close()
            }
            val onRoute = sw.id in route
            drawPath(diamond, if (sw.isLocked) errorColor.copy(alpha = 0.45f) else surface)
            drawPath(diamond, if (onRoute) primary else muted, style = Stroke(width = 2.dp.toPx()))
            drawLabel(
                textMeasurer, sw.id, Offset(p.x, p.y + r + 6.dp.toPx()),
                TextStyle(fontSize = 8.sp, fontWeight = FontWeight.Bold, color = onSurface),
                centerX = true, centerY = true
            )
        }

        // Moegas coloridas por status, com prefixo do trem quando ocupadas
        hoppers.forEach { hp ->
            val p = hopperPos[hp.id] ?: return@forEach
            val top = p.y - hopperHeight / 2f
            drawRoundRect(
                color = hp.status.color.copy(alpha = 0.9f),
                topLeft = Offset(hopperLeft, top),
                size = Size(hopperWidth, hopperHeight),
                cornerRadius = CornerRadius(4.dp.toPx())
            )
            if (hp.id in route) {
                drawRoundRect(
                    color = primary,
                    topLeft = Offset(hopperLeft, top),
                    size = Size(hopperWidth, hopperHeight),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
            val maxText = (hopperWidth - 8.dp.toPx()).toInt()
            val titleStyle = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
            val prefix = hp.occupiedByPrefix
            if (prefix != null) {
                drawLabel(textMeasurer, hp.id, Offset(hopperLeft + 4.dp.toPx(), top + 2.dp.toPx()), titleStyle, maxText)
                drawLabel(
                    textMeasurer, prefix, Offset(hopperLeft + 4.dp.toPx(), top + 14.dp.toPx()),
                    TextStyle(fontSize = 8.sp, color = Color.White.copy(alpha = 0.92f)), maxText
                )
            } else {
                drawLabel(
                    textMeasurer, hp.id, Offset(hopperLeft + 4.dp.toPx(), p.y),
                    titleStyle, maxText, centerY = true
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Grade horária em Canvas
// ---------------------------------------------------------------------------

/**
 * Grade 24 h: uma linha por moega, 24 colunas de hora com rolagem horizontal e rótulos de moega
 * fixos à esquerda. Barras = janelas; moegas em manutenção ficam hachuradas.
 */
@Composable
private fun PeraGradeCanvas(
    slots: List<PeraSlot>,
    hoppers: List<UnloadingHopper>,
    onSlotTap: (PeraSlot) -> Unit,
    onFreeCellTap: (hopperId: String, hour: Int) -> Unit
) {
    if (hoppers.isEmpty()) {
        Text(
            text = "Nenhuma moega cadastrada.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }

    val textMeasurer = rememberTextMeasurer()
    val gridLine = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val headerBg = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val errorColor = MaterialTheme.colorScheme.error
    val canvasHeight = GRID_HEADER_HEIGHT + GRID_ROW_HEIGHT * hoppers.size

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
    ) {
        // Coluna fixa com os rótulos das moegas
        Column(modifier = Modifier.width(GRID_LABEL_WIDTH)) {
            Spacer(Modifier.height(GRID_HEADER_HEIGHT))
            hoppers.forEach { hp ->
                Box(
                    modifier = Modifier
                        .height(GRID_ROW_HEIGHT)
                        .fillMaxWidth()
                        .padding(start = 6.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Column {
                        Text(
                            text = hp.id,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (hp.status == HopperStatus.MANUTENCAO) errorColor
                            else MaterialTheme.colorScheme.onSurface
                        )
                        Text(text = hp.status.label, fontSize = 8.sp, color = hp.status.color)
                    }
                }
            }
        }

        // Área rolável com as 24 colunas de hora
        Box(modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState())) {
            Canvas(
                modifier = Modifier
                    .width(GRID_COL_WIDTH * PERA_DAY_HOURS)
                    .height(canvasHeight)
                    .pointerInput(slots.toList(), hoppers.toList()) {
                        detectTapGestures { offset ->
                            val headerPx = GRID_HEADER_HEIGHT.toPx()
                            val rowPx = GRID_ROW_HEIGHT.toPx()
                            val colPx = GRID_COL_WIDTH.toPx()
                            if (offset.y < headerPx) return@detectTapGestures
                            // Moega e hora tocadas
                            val hopper = hoppers.getOrNull(((offset.y - headerPx) / rowPx).toInt())
                                ?: return@detectTapGestures
                            val hour = (offset.x / colPx).toInt().coerceIn(0, PERA_DAY_HOURS - 1)
                            val hit = slots.firstOrNull {
                                it.hopperId == hopper.id && hour >= it.startHour && hour < it.endHour
                            }
                            if (hit != null) onSlotTap(hit) else onFreeCellTap(hopper.id, hour)
                        }
                    }
            ) {
                val colPx = GRID_COL_WIDTH.toPx()
                val rowPx = GRID_ROW_HEIGHT.toPx()
                val headerPx = GRID_HEADER_HEIGHT.toPx()

                // Cabeçalho de horas
                drawRect(headerBg, Offset.Zero, Size(size.width, headerPx))
                for (hour in 0 until PERA_DAY_HOURS) {
                    drawLabel(
                        textMeasurer, "%02d".format(hour),
                        Offset(hour * colPx + colPx / 2f, headerPx / 2f),
                        TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Medium, color = labelColor),
                        centerX = true, centerY = true
                    )
                }

                // Fundo hachurado das moegas em manutenção
                hoppers.forEachIndexed { row, hp ->
                    if (hp.status != HopperStatus.MANUTENCAO) return@forEachIndexed
                    val top = headerPx + row * rowPx
                    drawRect(errorColor.copy(alpha = 0.12f), Offset(0f, top), Size(size.width, rowPx))
                    clipRect(0f, top, size.width, top + rowPx) {
                        var x = -rowPx
                        while (x < size.width) {
                            drawLine(
                                color = errorColor.copy(alpha = 0.35f),
                                start = Offset(x, top + rowPx),
                                end = Offset(x + rowPx, top),
                                strokeWidth = 1.dp.toPx()
                            )
                            x += 10.dp.toPx()
                        }
                    }
                }

                // Linhas verticais (horas) e horizontais (moegas)
                for (hour in 0..PERA_DAY_HOURS) {
                    drawLine(gridLine, Offset(hour * colPx, 0f), Offset(hour * colPx, size.height), 1f)
                }
                for (row in 0..hoppers.size) {
                    val y = headerPx + row * rowPx
                    drawLine(gridLine, Offset(0f, y), Offset(size.width, y), 1f)
                }

                // Barras das janelas
                val rowIndex = hoppers.withIndex().associate { it.value.id to it.index }
                slots.forEach { slot ->
                    val row = rowIndex[slot.hopperId] ?: return@forEach
                    val left = slot.startHour * colPx + 2.dp.toPx()
                    val right = slot.endHour * colPx - 2.dp.toPx()
                    val top = headerPx + row * rowPx + 4.dp.toPx()
                    val barH = rowPx - 8.dp.toPx()
                    drawRoundRect(
                        color = slot.status.color.copy(alpha = 0.92f),
                        topLeft = Offset(left, top),
                        size = Size((right - left).coerceAtLeast(1f), barH),
                        cornerRadius = CornerRadius(4.dp.toPx())
                    )
                    drawLabel(
                        textMeasurer, slot.trainPrefix,
                        Offset(left + 4.dp.toPx(), top + barH / 2f),
                        TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White),
                        maxWidthPx = (right - left - 8.dp.toPx()).toInt(),
                        centerY = true
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Diálogo de janela
// ---------------------------------------------------------------------------

/** Linha com rótulo e stepper (−/+) de hora no formato HH:00. */
@Composable
private fun HourStepper(label: String, value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        IconButton(onClick = { onChange(value - 1) }, enabled = value > min) {
            Icon(Icons.Default.Remove, contentDescription = "Diminuir")
        }
        Text("%02d:00".format(value), fontWeight = FontWeight.Bold)
        IconButton(onClick = { onChange(value + 1) }, enabled = value < max) {
            Icon(Icons.Default.Add, contentDescription = "Aumentar")
        }
    }
}

/** Diálogo de criação/edição de [PeraSlot]. Erros do [onSave] aparecem inline e não fecham o diálogo. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PeraSlotDialog(
    existing: PeraSlot?,
    initialHopperId: String?,
    initialStartHour: Int?,
    hoppers: List<UnloadingHopper>,
    compositions: List<TrainComposition>,
    onSave: (PeraSlot) -> Result<String>,
    onDismiss: () -> Unit
) {
    val firstStart = existing?.startHour ?: initialStartHour ?: 8
    var prefix by remember { mutableStateOf(existing?.trainPrefix ?: "") }
    var hopperId by remember {
        mutableStateOf(
            existing?.hopperId ?: initialHopperId
                ?: hoppers.firstOrNull { it.status != HopperStatus.MANUTENCAO }?.id
                ?: hoppers.firstOrNull()?.id
                ?: ""
        )
    }
    var compositionId by remember { mutableStateOf(existing?.compositionId) }
    var startHour by remember { mutableIntStateOf(firstStart) }
    var endHour by remember { mutableIntStateOf(existing?.endHour ?: (firstStart + 4).coerceAtMost(PERA_DAY_HOURS)) }
    var wagonsText by remember { mutableStateOf((existing?.wagonsCount ?: 0).toString()) }
    var status by remember { mutableStateOf(existing?.status ?: PeraSlotStatus.PROGRAMADO) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (existing == null) "Nova Janela da Pera" else "Editar Janela", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Prefixo do trem
                OutlinedTextField(
                    value = prefix,
                    onValueChange = { prefix = it; errorMsg = null },
                    label = { Text("Prefixo do trem (ex: R-401)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Moega
                Text("Moega", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    hoppers.forEach { hp ->
                        FilterChip(
                            selected = hopperId == hp.id,
                            onClick = { hopperId = hp.id; errorMsg = null },
                            label = { Text(hp.id, fontSize = 12.sp) }
                        )
                    }
                }

                // Composição vinculada (opcional)
                Text("Composição", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = compositionId == null,
                        onClick = { compositionId = null; errorMsg = null },
                        label = { Text("Sem composição", fontSize = 12.sp) }
                    )
                    compositions.forEach { c ->
                        FilterChip(
                            selected = compositionId == c.id,
                            onClick = {
                                // Ao escolher a composição, preenche prefixo e nº de vagões
                                compositionId = c.id
                                prefix = c.prefix
                                wagonsText = c.wagonCodes.size.toString()
                                errorMsg = null
                            },
                            label = { Text(c.prefix, fontSize = 12.sp) }
                        )
                    }
                }

                // Horários: início em 0..23; fim em (início+1)..24
                HourStepper("Hora início", startHour, 0, PERA_DAY_HOURS - 1) { v ->
                    startHour = v
                    if (endHour <= v) endHour = v + 1
                    errorMsg = null
                }
                HourStepper("Hora fim", endHour, startHour + 1, PERA_DAY_HOURS) { v ->
                    endHour = v
                    errorMsg = null
                }

                // Nº de vagões
                OutlinedTextField(
                    value = wagonsText,
                    onValueChange = { v -> wagonsText = v.filter { it.isDigit() }.take(4); errorMsg = null },
                    label = { Text("Nº de vagões") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                // Status
                Text("Status", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PeraSlotStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = st.color.copy(alpha = 0.3f)
                            )
                        )
                    }
                }

                // Erro devolvido pelo ViewModel (ex.: conflito RN008)
                if (errorMsg != null) {
                    Text(
                        text = errorMsg ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val slot = PeraSlot(
                        id = existing?.id ?: "",
                        trainPrefix = prefix.trim(),
                        compositionId = compositionId,
                        hopperId = hopperId,
                        startHour = startHour,
                        endHour = endHour,
                        wagonsCount = wagonsText.toIntOrNull() ?: 0,
                        status = status
                    )
                    val res = onSave(slot)
                    if (res.isSuccess) {
                        onDismiss()
                    } else {
                        errorMsg = res.exceptionOrNull()?.message ?: "Não foi possível salvar a janela."
                    }
                }
            ) { Text("Salvar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
