package com.example.navy.ui.screens.rail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.navy.data.model.Locomotive
import com.example.navy.data.model.LocomotiveArrival
import com.example.navy.data.model.LocomotiveArrivalStatus
import com.example.navy.data.model.MIN_HOURS_BETWEEN_LOCOMOTIVE_ARRIVALS
import com.example.navy.data.model.SortingYard
import com.example.navy.data.model.TrainComposition
import com.example.navy.data.model.findArrivalConflict
import com.example.navy.ui.components.ConfirmDeleteDialog
import kotlin.math.abs

/** Largura (dp) reservada para cada dia na linha do tempo. */
private const val TIMELINE_DAY_WIDTH_DP = 72

/** Quantidade mínima de dias exibidos na linha do tempo. */
private const val TIMELINE_MIN_DAYS = 7

/** Margem lateral (dp) da linha do tempo. */
private const val TIMELINE_PADDING_DP = 12

/** Ponto desenhado na linha do tempo (usado para desenho e para detectar toques). */
private data class TimelineDot(val arrival: LocomotiveArrival, val x: Float, val y: Float)

/**
 * RF016 — Programação de chegada de locomotivas.
 * KPIs por status, busca/filtros, linha do tempo em Canvas, lista agrupada por dia e formulário com RN014/RN016.
 */
@Composable
fun RailArrivalsScreen(
    arrivals: List<LocomotiveArrival>,
    locomotives: List<Locomotive>,
    compositions: List<TrainComposition>,
    yards: List<SortingYard>,
    onSaveArrival: (LocomotiveArrival) -> Result<String>,
    onUpdateStatus: (String, LocomotiveArrivalStatus) -> Unit,
    onDeleteArrival: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<LocomotiveArrivalStatus?>(null) }
    var editing by remember { mutableStateOf<LocomotiveArrival?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<LocomotiveArrival?>(null) }

    val locoById = remember(locomotives.toList()) { locomotives.associateBy { it.id } }
    val compById = remember(compositions.toList()) { compositions.associateBy { it.id } }
    val yardById = remember(yards.toList()) { yards.associateBy { it.id } }
    val countByStatus = remember(arrivals.toList()) { arrivals.groupingBy { it.status }.eachCount() }

    // Busca por frota, prefixo da composição ou pátio + filtro de status, ordenado cronologicamente
    val filtered = remember(arrivals.toList(), search, statusFilter, locoById, compById, yardById) {
        val q = search.trim().lowercase()
        arrivals
            .filter { arr ->
                (statusFilter == null || arr.status == statusFilter) &&
                    (q.isEmpty() ||
                        (locoById[arr.locomotiveId]?.fleetNumber?.lowercase()?.contains(q) == true) ||
                        (arr.compositionId?.let { compById[it] }?.prefix?.lowercase()?.contains(q) == true) ||
                        (yardById[arr.originYardId]?.name?.lowercase()?.contains(q) == true))
            }
            .sortedBy { it.absoluteHour }
    }
    val groupedByDay = remember(filtered) { filtered.groupBy { it.day }.toSortedMap() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Cabeçalho
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Chegadas de Locomotivas",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${arrivals.size} chegadas programadas (intervalo mínimo de " +
                            "$MIN_HOURS_BETWEEN_LOCOMOTIVE_ARRIVALS h por locomotiva — RN016)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(onClick = {
                    editing = null
                    showForm = true
                }) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Nova Chegada")
                }
            }
        }

        // KPIs por status
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                LocomotiveArrivalStatus.entries.forEach { st ->
                    ArrivalKpiBox(st.label, (countByStatus[st] ?: 0).toString(), st.color, Modifier.weight(1f))
                }
            }
        }

        // Busca
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Buscar frota, prefixo ou pátio...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Limpar")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Filtros por status
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = statusFilter == null,
                    onClick = { statusFilter = null },
                    label = { Text("Todas (${arrivals.size})") }
                )
                LocomotiveArrivalStatus.entries.forEach { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = if (statusFilter == st) null else st },
                        label = { Text("${st.label} (${countByStatus[st] ?: 0})") }
                    )
                }
            }
        }

        // Linha do tempo em Canvas
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(
                        text = "Linha do tempo (toque em um ponto para editar)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    ArrivalsTimeline(
                        arrivals = filtered,
                        fleetOf = { locoById[it.locomotiveId]?.fleetNumber ?: "?" },
                        onDotClick = {
                            editing = it
                            showForm = true
                        }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Text(
                    text = "Nenhuma chegada encontrada.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            }
        }

        // Lista agrupada por dia
        groupedByDay.forEach { (day, dayArrivals) ->
            item(key = "day-$day") {
                Text(
                    text = "Dia %02d".format(day),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            items(dayArrivals, key = { it.id }) { arr ->
                val loco = locoById[arr.locomotiveId]
                val composition = arr.compositionId?.let { compById[it] }
                val yard = yardById[arr.originYardId]
                // Próximo status no fluxo Prevista → Em Trânsito → Chegou (Atrasada retorna a Em Trânsito)
                val nextStatus = when (arr.status) {
                    LocomotiveArrivalStatus.PREVISTA -> LocomotiveArrivalStatus.EM_TRANSITO
                    LocomotiveArrivalStatus.EM_TRANSITO -> LocomotiveArrivalStatus.CHEGOU
                    LocomotiveArrivalStatus.ATRASADA -> LocomotiveArrivalStatus.EM_TRANSITO
                    LocomotiveArrivalStatus.CHEGOU -> null
                }
                val canDelay = arr.status == LocomotiveArrivalStatus.PREVISTA ||
                    arr.status == LocomotiveArrivalStatus.EM_TRANSITO

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "%02d:00".format(arr.hour),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = arr.status.color
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (loco != null) "${loco.fleetNumber} • ${loco.model}" else "Locomotiva removida",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Origem: ${yard?.name ?: "Pátio não encontrado"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            ArrivalColorChip(arr.status.label, arr.status.color)
                        }
                        if (composition != null) {
                            Text(
                                text = "Composição: ${composition.prefix} • ${composition.cargoDescription}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (arr.notes.isNotBlank()) {
                            Text(
                                text = arr.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Ações: avançar status, marcar atraso, editar e excluir
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (nextStatus != null) {
                                    AssistChip(
                                        onClick = { onUpdateStatus(arr.id, nextStatus) },
                                        label = { Text("Avançar: ${nextStatus.label}") }
                                    )
                                }
                                if (canDelay) {
                                    AssistChip(
                                        onClick = { onUpdateStatus(arr.id, LocomotiveArrivalStatus.ATRASADA) },
                                        label = { Text("Atrasada") }
                                    )
                                }
                            }
                            IconButton(onClick = {
                                editing = arr
                                showForm = true
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = "Editar", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { deleting = arr }) {
                                Icon(Icons.Default.Delete, contentDescription = "Excluir", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    // Formulário de programação
    if (showForm) {
        ArrivalFormDialog(
            existing = editing,
            arrivals = arrivals,
            locomotives = locomotives,
            compositions = compositions,
            yards = yards,
            onSave = { arrival ->
                val result = onSaveArrival(arrival)
                if (result.isSuccess) showForm = false
                result
            },
            onDismiss = { showForm = false }
        )
    }

    // Confirmação de exclusão
    deleting?.let { target ->
        val fleet = locoById[target.locomotiveId]?.fleetNumber ?: "?"
        ConfirmDeleteDialog(
            title = "Excluir Chegada",
            message = "Remover a chegada da locomotiva $fleet em ${target.formattedEta}?",
            onConfirm = {
                onDeleteArrival(target.id)
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
}

/**
 * Linha do tempo horizontal em Canvas: marcas de dia/hora e um ponto por chegada (posição = absoluteHour),
 * colorido pelo status e com o nº de frota acima. Cobre os dias 1..max(7, último dia com chegada).
 */
@Composable
private fun ArrivalsTimeline(
    arrivals: List<LocomotiveArrival>,
    fleetOf: (LocomotiveArrival) -> String,
    onDotClick: (LocomotiveArrival) -> Unit
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val axisColor = MaterialTheme.colorScheme.outline
    val dayLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val fleetLabelColor = MaterialTheme.colorScheme.onSurface
    val surfaceColor = MaterialTheme.colorScheme.surface

    val totalDays = maxOf(TIMELINE_MIN_DAYS, arrivals.maxOfOrNull { it.day } ?: 0)
    val totalWidthDp = TIMELINE_PADDING_DP * 2 + totalDays * TIMELINE_DAY_WIDTH_DP

    // Posições em px dos pontos, com raias verticais para evitar sobreposição dos rótulos
    val dots = remember(arrivals.toList(), density) {
        with(density) {
            val padPx = TIMELINE_PADDING_DP.dp.toPx()
            val hourPx = TIMELINE_DAY_WIDTH_DP.dp.toPx() / 24f
            val laneGapPx = 26.dp.toPx()
            val baseY = 96.dp.toPx()
            val minLabelGapPx = 38.dp.toPx()
            val laneLastX = FloatArray(3) { Float.NEGATIVE_INFINITY }
            arrivals.sortedBy { it.absoluteHour }.map { arr ->
                val x = padPx + arr.absoluteHour * hourPx
                // Primeira raia livre; se todas ocupadas, usa a de menor x mais antigo
                val lane = laneLastX.indexOfFirst { x - it >= minLabelGapPx }
                    .let { if (it >= 0) it else laneLastX.indices.minByOrNull { i -> laneLastX[i] } ?: 0 }
                laneLastX[lane] = x
                TimelineDot(arr, x, baseY - lane * laneGapPx)
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        Canvas(
            modifier = Modifier
                .width(totalWidthDp.dp)
                .height(120.dp)
                .pointerInput(dots) {
                    // Toque: abre a edição do ponto mais próximo (raio de 24 dp)
                    detectTapGestures { tap ->
                        val radius = 24.dp.toPx()
                        dots.minByOrNull { d -> abs(d.x - tap.x) + abs(d.y - tap.y) }
                            ?.takeIf { d -> abs(d.x - tap.x) + abs(d.y - tap.y) <= radius * 1.5f }
                            ?.let { d -> onDotClick(d.arrival) }
                    }
                }
        ) {
            val padPx = TIMELINE_PADDING_DP.dp.toPx()
            val dayPx = TIMELINE_DAY_WIDTH_DP.dp.toPx()
            val hourPx = dayPx / 24f
            val axisY = 112.dp.toPx()
            val labelStyle = TextStyle(fontSize = 10.sp, color = dayLabelColor)

            // Eixo principal
            drawLine(axisColor, Offset(padPx, axisY), Offset(padPx + totalDays * dayPx, axisY), strokeWidth = 1.dp.toPx())

            // Marcas de dia (traço longo + rótulo) e de hora (a cada 6 h)
            for (d in 0..totalDays) {
                val x = padPx + d * dayPx
                drawLine(axisColor, Offset(x, 18.dp.toPx()), Offset(x, axisY), strokeWidth = 1.dp.toPx())
                if (d < totalDays) {
                    drawText(textMeasurer, "Dia %02d".format(d + 1), Offset(x + 4.dp.toPx(), 2.dp.toPx()), labelStyle)
                    for (h in 6..18 step 6) {
                        val hx = x + h * hourPx
                        drawLine(axisColor, Offset(hx, axisY - 5.dp.toPx()), Offset(hx, axisY), strokeWidth = 1.dp.toPx())
                    }
                }
            }

            // Pontos das chegadas
            val fleetStyle = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = fleetLabelColor)
            dots.forEach { dot ->
                val color = dot.arrival.status.color
                // Haste do ponto até o eixo
                drawLine(color.copy(alpha = 0.4f), Offset(dot.x, dot.y), Offset(dot.x, axisY), strokeWidth = 1.dp.toPx())
                drawCircle(color, radius = 6.dp.toPx(), center = Offset(dot.x, dot.y))
                drawCircle(surfaceColor, radius = 6.dp.toPx(), center = Offset(dot.x, dot.y), style = Stroke(width = 1.5.dp.toPx()))
                // Nº de frota centralizado acima do ponto
                val text = fleetOf(dot.arrival)
                val measured = textMeasurer.measure(text, fleetStyle).size
                drawText(textMeasurer, text, Offset(dot.x - measured.width / 2f, dot.y - 10.dp.toPx() - measured.height), fleetStyle)
            }
        }
    }
}

/** Caixa de KPI compacta (rótulo + valor colorido). */
@Composable
private fun ArrivalKpiBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

/** Chip colorido (fundo translúcido + texto na cor do status). */
@Composable
private fun ArrivalColorChip(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.6f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/** Stepper numérico (− valor +) com limites inclusivos. */
@Composable
private fun NumberStepper(
    label: String,
    value: Int,
    range: IntRange,
    format: (Int) -> String,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (value > range.first) onChange(value - 1) }, enabled = value > range.first) {
                Icon(Icons.Default.Remove, contentDescription = "Diminuir $label")
            }
            Text(
                text = format(value),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.widthIn(min = 40.dp)
            )
            IconButton(onClick = { if (value < range.last) onChange(value + 1) }, enabled = value < range.last) {
                Icon(Icons.Default.Add, contentDescription = "Aumentar $label")
            }
        }
    }
}

/**
 * Formulário de chegada. Mostra ao vivo o conflito da RN016 e retorna erros do ViewModel inline
 * (o diálogo só fecha quando o salvamento é bem-sucedido).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArrivalFormDialog(
    existing: LocomotiveArrival?,
    arrivals: List<LocomotiveArrival>,
    locomotives: List<Locomotive>,
    compositions: List<TrainComposition>,
    yards: List<SortingYard>,
    onSave: (LocomotiveArrival) -> Result<String>,
    onDismiss: () -> Unit
) {
    var locomotiveId by remember {
        mutableStateOf(existing?.locomotiveId ?: locomotives.firstOrNull { it.status.isSchedulable }?.id ?: "")
    }
    var compositionId by remember { mutableStateOf(existing?.compositionId) }
    var yardId by remember { mutableStateOf(existing?.originYardId ?: yards.firstOrNull()?.id ?: "") }
    var day by remember { mutableStateOf(existing?.day ?: 1) }
    var hour by remember { mutableStateOf(existing?.hour ?: 8) }
    var status by remember { mutableStateOf(existing?.status ?: LocomotiveArrivalStatus.PREVISTA) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // Candidato atual, usado para a checagem ao vivo da RN016 e para salvar
    val candidate = LocomotiveArrival(
        id = existing?.id ?: "",
        locomotiveId = locomotiveId,
        compositionId = compositionId,
        originYardId = yardId,
        day = day,
        hour = hour,
        status = status,
        notes = notes.trim()
    )
    val conflict = if (locomotiveId.isBlank()) null else arrivals.findArrivalConflict(candidate)
    val hasBlockedLocomotive = locomotives.any { !it.status.isSchedulable }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (existing == null) "Nova Chegada" else "Editar Chegada", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Locomotiva (RN014: não escaláveis ficam desabilitadas)
                Text("Locomotiva", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    locomotives.forEach { loco ->
                        // Mantém habilitada a locomotiva já vinculada à chegada em edição
                        val enabled = loco.status.isSchedulable || loco.id == existing?.locomotiveId
                        FilterChip(
                            selected = locomotiveId == loco.id,
                            onClick = { locomotiveId = loco.id; errorMsg = null },
                            enabled = enabled,
                            label = { Text("${loco.fleetNumber} • ${loco.model}") }
                        )
                    }
                }
                if (hasBlockedLocomotive) {
                    Text(
                        text = "RN014: locomotivas em manutenção ou inspeção não podem ser programadas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Composição opcional
                Text("Composição (opcional)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = compositionId == null,
                        onClick = { compositionId = null },
                        label = { Text("Sem composição") }
                    )
                    compositions.forEach { comp ->
                        FilterChip(
                            selected = compositionId == comp.id,
                            onClick = { compositionId = comp.id },
                            label = { Text(comp.prefix) }
                        )
                    }
                }

                // Pátio de origem
                Text("Pátio de origem", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    yards.forEach { yard ->
                        FilterChip(
                            selected = yardId == yard.id,
                            onClick = { yardId = yard.id; errorMsg = null },
                            label = { Text(yard.name) }
                        )
                    }
                }

                // Dia e hora
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    NumberStepper(
                        label = "Dia (1..30)",
                        value = day,
                        range = 1..30,
                        format = { "%02d".format(it) },
                        onChange = { day = it; errorMsg = null }
                    )
                    NumberStepper(
                        label = "Hora (0..23)",
                        value = hour,
                        range = 0..23,
                        format = { "%02d:00".format(it) },
                        onChange = { hour = it; errorMsg = null }
                    )
                }

                // Status
                Text("Status", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LocomotiveArrivalStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observações") },
                    modifier = Modifier.fillMaxWidth()
                )

                // Dica da RN016
                Text(
                    text = "RN016: intervalo mínimo de $MIN_HOURS_BETWEEN_LOCOMOTIVE_ARRIVALS h entre chegadas da mesma locomotiva.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Aviso ao vivo de conflito (antes de salvar)
                if (conflict != null) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Conflito (RN016): a locomotiva já tem chegada em ${conflict.formattedEta}.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                // Erro retornado pelo ViewModel
                errorMsg?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val res = onSave(candidate)
                    if (res.isFailure) errorMsg = res.exceptionOrNull()?.message
                }
            ) { Text("Salvar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
