@file:OptIn(ExperimentalLayoutApi::class)

package com.example.navy.ui.screens.rail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.navy.data.model.AxisStatus
import com.example.navy.data.model.LocomotiveArrival
import com.example.navy.data.model.LocomotiveArrivalStatus
import com.example.navy.data.model.RailAxis
import com.example.navy.data.model.SortingYard
import java.util.Locale

private val PtBrAxes = Locale("pt", "BR")

private val VermelhoAlerta = Color(0xFFE74C3C)
private val AmbarAlerta = Color(0xFFF59E0B)
private val VerdeOk = Color(0xFF2ECC71)

/** RF012 — Eixos ferroviários da Serra e pátios de triagem. */
@Composable
fun RailAxesScreen(
    axes: List<RailAxis>,
    yards: List<SortingYard>,
    arrivals: List<LocomotiveArrival>,
    onCycleAxisStatus: (String) -> Unit,
    onAdjustYardWagons: (String, Int) -> Result<String>,
    onShowFeedback: (String) -> Unit
) {
    var selectedAxisId by remember { mutableStateOf<String?>(null) }
    var showAllYards by remember { mutableStateOf(false) }

    // Eixo selecionado (padrão: o primeiro; tolera id que deixou de existir)
    val selectedAxis = axes.firstOrNull { it.id == selectedAxisId } ?: axes.firstOrNull()

    // Indicadores
    val trensHoje = axes.sumOf { it.trainsScheduledToday }
    val capacidadeDia = axes.sumOf { it.dailyTrainCapacity }
    val comRestricao = axes.count { it.status == AxisStatus.RESTRICAO }
    val interditados = axes.count { it.status == AxisStatus.INTERDITADO }
    val ocupacaoMedia = if (yards.isEmpty()) 0.0 else yards.map { it.occupancy.toDouble() }.average() * 100.0
    val vagoesPatio = yards.sumOf { it.currentWagons }
    val vagoesCapacidade = yards.sumOf { it.capacityWagons }

    val yardsShown = if (showAllYards || selectedAxis == null) yards else yards.filter { it.axisId == selectedAxis.id }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. KPIs
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column {
                    Text(
                        text = "Eixos da Serra e Pátios de Triagem",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${axes.size} eixos • ${yards.size} pátios de triagem",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AxisKpi("Trens hoje / capacidade", "$trensHoje/$capacidadeDia", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    AxisKpi(
                        "Restrição / interditados",
                        "$comRestricao / $interditados",
                        if (interditados > 0) VermelhoAlerta else if (comRestricao > 0) AmbarAlerta else VerdeOk,
                        Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AxisKpi("Ocupação média dos pátios", String.format(PtBrAxes, "%.1f%%", ocupacaoMedia), occupancyColor((ocupacaoMedia / 100.0).toFloat()), Modifier.weight(1f))
                    AxisKpi("Vagões em pátio", "$vagoesPatio de $vagoesCapacidade", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                }
            }
        }

        // 2. Seletor de eixo
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                axes.forEach { axis ->
                    FilterChip(
                        selected = selectedAxis?.id == axis.id,
                        onClick = { selectedAxisId = axis.id },
                        label = { Text(axis.name) }
                    )
                }
            }
        }

        // 3. Perfil altimétrico do eixo selecionado
        if (selectedAxis != null) {
            item {
                AltitudeProfileCard(
                    axis = selectedAxis,
                    yards = yards.filter { it.axisId == selectedAxis.id }
                )
            }
        }

        // 4. Cards de eixos
        item {
            Text("Eixos ferroviários", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        items(axes, key = { it.id }) { axis ->
            // Chegadas previstas: origem em pátio do eixo e ainda não concluídas
            val yardIds = yards.filter { it.axisId == axis.id }.map { it.id }.toSet()
            val chegadasPrevistas = arrivals.count { it.originYardId in yardIds && it.status != LocomotiveArrivalStatus.CHEGOU }
            AxisCard(
                axis = axis,
                chegadasPrevistas = chegadasPrevistas,
                selected = axis.id == selectedAxis?.id,
                onCycleStatus = { onCycleAxisStatus(axis.id) }
            )
        }

        // 5. Pátios de triagem
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Pátios de triagem", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FilterChip(
                    selected = showAllYards,
                    onClick = { showAllYards = !showAllYards },
                    label = { Text("Todos os pátios") }
                )
                if (!showAllYards && selectedAxis != null) {
                    Text(
                        text = "Exibindo pátios de: ${selectedAxis.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        items(yardsShown, key = { it.id }) { yard ->
            YardCard(
                yard = yard,
                onAdjust = { delta ->
                    onAdjustYardWagons(yard.id, delta)
                        .onFailure { onShowFeedback(it.message ?: "Não foi possível ajustar ${yard.name}.") }
                }
            )
        }
    }
}

/** Verde < 70%, âmbar < 90%, vermelho >= 90%. */
private fun occupancyColor(fraction: Float): Color = when {
    fraction >= 0.9f -> VermelhoAlerta
    fraction >= 0.7f -> AmbarAlerta
    else -> VerdeOk
}

@Composable
private fun AxisKpi(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ---------------------------------------------------------------------------
// Perfil altimétrico (Canvas)
// ---------------------------------------------------------------------------

/** Parâmetros geométricos do perfil: limites (km) entre platô, serra e baixada. */
private data class ProfileShape(val platoEndKm: Double, val serraEndKm: Double, val altitudes: DoubleArray)

/**
 * Gera a curva de altitude do eixo: platô a [RailAxis.topAltitudeMeters], descida cuja extensão é
 * proporcional à rampa máxima (1% = 10 m/km), e baixada plana ao nível do mar. A curva é suavizada
 * para arredondar as quinas.
 */
private fun buildProfile(axis: RailAxis, samples: Int = 240): ProfileShape {
    val len = axis.lengthKm.coerceAtLeast(1).toDouble()
    val top = axis.topAltitudeMeters.coerceAtLeast(1).toDouble()
    val grade = axis.maxGradePercent.coerceAtLeast(0.5)
    // Extensão da descida = desnível / (rampa em m/km), limitada para manter as três zonas visíveis
    val serraLen = (top / (grade * 10.0)).coerceIn(len * 0.08, len * 0.65)
    val baixadaLen = len * 0.2
    val platoEnd = len - serraLen - baixadaLen // sempre >= 0,15 * len
    val serraEnd = platoEnd + serraLen

    // Perfil bruto (poligonal) amostrado
    var arr = DoubleArray(samples) { i ->
        val x = len * i / (samples - 1)
        when {
            x <= platoEnd -> top
            x <= serraEnd -> top * (1.0 - (x - platoEnd) / serraLen)
            else -> 0.0
        }
    }
    // Suavização por média móvel (3 passadas), mantendo as extremidades
    val r = (samples * 0.02).toInt().coerceAtLeast(1)
    repeat(3) {
        val src = arr
        arr = DoubleArray(samples) { i ->
            val a = (i - r).coerceAtLeast(0)
            val b = (i + r).coerceAtMost(samples - 1)
            var sum = 0.0
            for (k in a..b) sum += src[k]
            sum / (b - a + 1)
        }
    }
    return ProfileShape(platoEnd, serraEnd, arr)
}

/** Altitude interpolada (m) no quilômetro [km] do eixo. */
private fun ProfileShape.altitudeAt(km: Double, lengthKm: Double): Double {
    val pos = (km / lengthKm).coerceIn(0.0, 1.0) * (altitudes.size - 1)
    val i = pos.toInt().coerceAtMost(altitudes.size - 2)
    val f = pos - i
    return altitudes[i] * (1 - f) + altitudes[i + 1] * f
}

/** Texto no Canvas (measure + drawText, como no Lineup); o texto é mantido dentro de [minX, maxX]. */
private fun DrawScope.drawLabel(
    measurer: TextMeasurer,
    text: String,
    x: Float,
    y: Float,
    style: TextStyle,
    center: Boolean = true,
    minX: Float = 0f,
    maxX: Float = size.width
) {
    val layout = measurer.measure(text = text, style = style)
    val w = layout.size.width.toFloat()
    val left = (if (center) x - w / 2f else x).coerceIn(minX, (maxX - w).coerceAtLeast(minX))
    drawText(textLayoutResult = layout, topLeft = Offset(left, y))
}

@Composable
private fun AltitudeProfileCard(axis: RailAxis, yards: List<SortingYard>) {
    val shape = remember(axis.id, axis.lengthKm, axis.maxGradePercent, axis.topAltitudeMeters) { buildProfile(axis) }
    val textMeasurer = rememberTextMeasurer()
    val lineColor = axis.status.color
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val surface = MaterialTheme.colorScheme.surface

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("Perfil altimétrico — ${axis.name}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                text = "${axis.lengthKm} km • rampa máx. ${String.format(PtBrAxes, "%.1f", axis.maxGradePercent)}% • topo ${axis.topAltitudeMeters} m",
                style = MaterialTheme.typography.labelSmall,
                color = onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            ) {
                val len = axis.lengthKm.coerceAtLeast(1).toDouble()
                val top = axis.topAltitudeMeters.coerceAtLeast(1).toDouble()
                val left = 38.dp.toPx()
                val right = size.width - 12.dp.toPx()
                val chartTop = 26.dp.toPx()
                val chartBottom = size.height - 22.dp.toPx()
                val w = right - left
                val h = chartBottom - chartTop
                fun xOf(km: Double) = left + (km / len).toFloat() * w
                fun yOf(alt: Double) = chartBottom - (alt / top).toFloat() * h

                // Grade horizontal (topo e nível do mar) e rótulos de altitude
                val tinyStyle = TextStyle(fontSize = 8.sp, color = onSurfaceVariant)
                drawLine(gridColor, Offset(left, chartTop), Offset(right, chartTop), 1f)
                drawLine(gridColor, Offset(left, chartBottom), Offset(right, chartBottom), 1.5f)
                drawLabel(textMeasurer, "${axis.topAltitudeMeters} m", 2.dp.toPx(), chartTop - 5.dp.toPx(), tinyStyle, center = false)
                drawLabel(textMeasurer, "0 m", 2.dp.toPx(), chartBottom - 5.dp.toPx(), tinyStyle, center = false)

                // Separadores e rótulos das três zonas
                val zonaStyle = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Bold, color = onSurfaceVariant)
                val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                listOf(shape.platoEndKm, shape.serraEndKm).forEach { km ->
                    drawLine(gridColor, Offset(xOf(km), chartTop - 4.dp.toPx()), Offset(xOf(km), chartBottom), 1f, pathEffect = dash)
                }
                drawLabel(textMeasurer, "Planalto", (xOf(0.0) + xOf(shape.platoEndKm)) / 2f, 4.dp.toPx(), zonaStyle)
                drawLabel(textMeasurer, "Serra do Mar", (xOf(shape.platoEndKm) + xOf(shape.serraEndKm)) / 2f, 4.dp.toPx(), zonaStyle)
                drawLabel(textMeasurer, "Baixada/Porto", (xOf(shape.serraEndKm) + xOf(len)) / 2f, 4.dp.toPx(), zonaStyle)

                // Eixo X em km (a cada 10 ou 20 km) + rótulo final com a extensão total
                val step = if (len <= 60) 10 else 20
                var km = 0
                while (km < len - step * 0.4) {
                    drawLine(gridColor, Offset(xOf(km.toDouble()), chartBottom), Offset(xOf(km.toDouble()), chartBottom + 3.dp.toPx()), 1f)
                    drawLabel(textMeasurer, "$km", xOf(km.toDouble()), chartBottom + 4.dp.toPx(), tinyStyle, minX = left - 6.dp.toPx())
                    km += step
                }
                drawLabel(textMeasurer, "${axis.lengthKm} km", xOf(len), chartBottom + 4.dp.toPx(), tinyStyle, minX = 0f, maxX = size.width)

                // Curva: preenchimento + traço na cor do status
                val curve = Path()
                val fill = Path()
                val n = shape.altitudes.size
                for (i in 0 until n) {
                    val kmI = len * i / (n - 1)
                    val px = xOf(kmI)
                    val py = yOf(shape.altitudes[i])
                    if (i == 0) {
                        curve.moveTo(px, py)
                        fill.moveTo(px, chartBottom)
                        fill.lineTo(px, py)
                    } else {
                        curve.lineTo(px, py)
                        fill.lineTo(px, py)
                    }
                }
                fill.lineTo(xOf(len), chartBottom)
                fill.close()
                drawPath(fill, lineColor.copy(alpha = 0.16f), style = Fill)
                drawPath(curve, lineColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

                // Pátios do eixo: x = extensão - km a partir do porto
                yards.sortedBy { it.kmFromPort }.reversed().forEachIndexed { idx, yard ->
                    val kmPos = (len - yard.kmFromPort).coerceIn(0.0, len)
                    val alt = shape.altitudeAt(kmPos, len)
                    val c = Offset(xOf(kmPos), yOf(alt))
                    drawCircle(surface, radius = 6.dp.toPx(), center = c)
                    drawCircle(onSurface, radius = 4.dp.toPx(), center = c)
                    // Alterna o rótulo acima/abaixo do ponto para reduzir sobreposição
                    val acima = idx % 2 == 0
                    val ly = if (acima) c.y - 20.dp.toPx() else c.y + 8.dp.toPx()
                    drawLabel(
                        textMeasurer, yard.name, c.x, ly.coerceIn(chartTop - 2.dp.toPx(), chartBottom - 12.dp.toPx()),
                        TextStyle(fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = onSurface),
                        minX = left, maxX = size.width - 4.dp.toPx()
                    )
                }
            }
            Text(
                text = "Extensão em km a partir da origem no planalto; pátios posicionados pela distância ao porto.",
                style = MaterialTheme.typography.labelSmall,
                color = onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Cards
// ---------------------------------------------------------------------------

@Composable
private fun AxisCard(axis: RailAxis, chegadasPrevistas: Int, selected: Boolean, onCycleStatus: () -> Unit) {
    val util = axis.utilization
    val utilColor = if (util >= 0.9f) VermelhoAlerta else MaterialTheme.colorScheme.primary

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(axis.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(axis.operator, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                // Chip de status clicável: alterna Normal → Restrição → Interditado
                Surface(
                    onClick = onCycleStatus,
                    shape = RoundedCornerShape(8.dp),
                    color = axis.status.color.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, axis.status.color.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = axis.status.label,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = axis.status.color
                    )
                }
            }
            Text(
                text = "Toque no status para alterar",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(axis.route, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = "Bitola ${axis.gauge.label} • ${axis.lengthKm} km • rampa máx. ${String.format(PtBrAxes, "%.1f", axis.maxGradePercent)}% • " +
                    "trânsito médio ${String.format(PtBrAxes, "%.1f", axis.avgTransitHours)} h",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "Trens hoje: ${axis.trainsScheduledToday}/${axis.dailyTrainCapacity} (${String.format(PtBrAxes, "%.0f%%", util * 100)})",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = utilColor
            )
            LinearProgressIndicator(
                progress = { util.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
                color = utilColor
            )
            Text(
                text = "Chegadas de locomotivas previstas (origem em pátios do eixo): $chegadasPrevistas",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun YardCard(yard: SortingYard, onAdjust: (Int) -> Unit) {
    val occ = yard.occupancy
    val occColor = occupancyColor(occ)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(yard.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                text = "${yard.margin} • km ${yard.kmFromPort} do porto • ${yard.tracksCount} linhas",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Ocupação: ${yard.currentWagons}/${yard.capacityWagons} vagões (${String.format(PtBrAxes, "%.0f%%", occ * 100)})",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = occColor
            )
            LinearProgressIndicator(
                progress = { occ },
                modifier = Modifier.fillMaxWidth(),
                color = occColor
            )
            Text(
                text = "Permanência média: ${String.format(PtBrAxes, "%.1f", yard.avgDwellHours)} h",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onAdjust(-10) }) { Text("−10 vagões") }
                OutlinedButton(onClick = { onAdjust(10) }) { Text("+10 vagões") }
            }
        }
    }
}
