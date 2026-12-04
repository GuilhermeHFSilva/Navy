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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.navy.data.model.HopperStatus
import com.example.navy.data.model.PeraSlot
import com.example.navy.data.model.PeraSlotStatus
import com.example.navy.data.model.SwitchPoint
import com.example.navy.data.model.SwitchPosition
import com.example.navy.data.model.UnloadingHopper
import com.example.navy.data.model.canToggle
import com.example.navy.data.model.resolveAlignedRoute
import java.text.NumberFormat
import java.util.Locale

private val PtBr = Locale("pt", "BR")

/** RF011 — Moegas subterrâneas e comutação de chaves AMV da pera. */
@Composable
fun RailBranchesScreen(
    hoppers: List<UnloadingHopper>,
    switches: List<SwitchPoint>,
    slots: List<PeraSlot>,
    onToggleSwitch: (String) -> Result<String>,
    onSetSwitchLock: (String, Boolean) -> Unit,
    onSetHopperStatus: (String, HopperStatus) -> Result<String>,
    onShowFeedback: (String) -> Unit
) {
    val numFmt = remember { NumberFormat.getIntegerInstance(PtBr) }

    // Indicadores do cabeçalho
    val livres = hoppers.count { it.status == HopperStatus.LIVRE }
    val descarregando = hoppers.count { it.status == HopperStatus.DESCARREGANDO }
    val manutencao = hoppers.count { it.status == HopperStatus.MANUTENCAO }
    val capacidadeLivre = hoppers.filter { it.status == HopperStatus.LIVRE }.sumOf { it.capacityTonsPerHour }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Cabeçalho + KPIs
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column {
                    Text(
                        text = "Moegas Subterrâneas e Chaves AMV",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${hoppers.size} moegas • ${switches.size} AMVs na árvore de ramais da pera",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    BranchKpi("Livres", "$livres", HopperStatus.LIVRE.color, Modifier.weight(1f))
                    BranchKpi("Descarregando", "$descarregando", HopperStatus.DESCARREGANDO.color, Modifier.weight(1f))
                    BranchKpi("Manutenção", "$manutencao", HopperStatus.MANUTENCAO.color, Modifier.weight(1f))
                }
                BranchKpi(
                    label = "Capacidade disponível (moegas livres)",
                    value = "${numFmt.format(capacidadeLivre)} t/h",
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 2. Diagrama esquemático
        item { SwitchDiagramCard(hoppers = hoppers, switches = switches) }

        // 3. Cards de AMV
        item {
            Text(
                text = "Chaves AMV",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
        items(switches, key = { it.id }) { sw ->
            SwitchCard(
                sw = sw,
                hoppers = hoppers,
                onToggle = {
                    // Sucesso já gera snackbar no ViewModel; falha é repassada ao feedback
                    onToggleSwitch(sw.id).onFailure { onShowFeedback(it.message ?: "Não foi possível comutar ${sw.name}.") }
                },
                onSetLock = { onSetSwitchLock(sw.id, it) }
            )
        }

        // 4. Cards de moega
        item {
            Text(
                text = "Moegas",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
        items(hoppers, key = { it.id }) { hopper ->
            HopperCard(
                hopper = hopper,
                slots = slots,
                numFmt = numFmt,
                onSetStatus = { status ->
                    onSetHopperStatus(hopper.id, status)
                        .onFailure { onShowFeedback(it.message ?: "Não foi possível alterar ${hopper.name}.") }
                }
            )
        }
    }
}

/** Cartão de indicador (KPI) do cabeçalho. */
@Composable
private fun BranchKpi(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Diagrama esquemático (Canvas)
// ---------------------------------------------------------------------------

/**
 * Layout da árvore de AMVs calculado só pela estrutura (normalTarget/reverseTarget):
 * - profundidade = coluna (distância a partir da raiz);
 * - folhas (moegas ou ids desconhecidos) ganham linhas na ordem de visita;
 * - cada AMV fica na média vertical dos seus dois filhos.
 */
private data class TreeLayout(
    val depth: Map<String, Int>,
    val nodeY: Map<String, Float>,
    val leafY: Map<String, Float>,
    val maxDepth: Int,
    val leafCount: Int
)

/** Monta o [TreeLayout] a partir de AMV-01 (ou do primeiro AMV da lista, se AMV-01 não existir). */
private fun buildTreeLayout(switches: List<SwitchPoint>, hoppers: List<UnloadingHopper>): TreeLayout {
    val byId = switches.associateBy { it.id }
    val root = byId["AMV-01"] ?: switches.firstOrNull()
        ?: return TreeLayout(emptyMap(), emptyMap(), emptyMap(), 0, 0)

    val depth = mutableMapOf<String, Int>()
    val nodeY = mutableMapOf<String, Float>()
    val leafY = mutableMapOf<String, Float>()
    val emAndamento = mutableSetOf<String>() // proteção contra ciclos
    var nextLeaf = 0
    var maxDepth = 0

    // Percorre em profundidade e devolve a posição vertical (em "linhas") do nó
    fun place(id: String, d: Int): Float {
        val sw = byId[id]
        if (sw == null) {
            // Folha: moega ou id desconhecido
            return leafY.getOrPut(id) { (nextLeaf++).toFloat() }
        }
        nodeY[id]?.let { return it }
        if (id in emAndamento) return 0f
        emAndamento += id
        depth[id] = d
        if (d > maxDepth) maxDepth = d
        val a = place(sw.normalTarget, d + 1)
        val b = place(sw.reverseTarget, d + 1)
        val y = (a + b) / 2f
        nodeY[id] = y
        emAndamento -= id
        return y
    }
    place(root.id, 0)

    // Moegas não alcançadas pela árvore também aparecem (no fim da coluna)
    hoppers.forEach { h -> if (h.id !in byId && h.id !in leafY) leafY[h.id] = (nextLeaf++).toFloat() }

    return TreeLayout(depth, nodeY, leafY, maxDepth, nextLeaf)
}

/** Desenha um texto no Canvas (mesmo método do Lineup: measure + drawText), centralizado em [cx]. */
private fun DrawScope.drawCentered(
    measurer: TextMeasurer,
    text: String,
    cx: Float,
    top: Float,
    style: TextStyle,
    maxWidth: Float = Float.MAX_VALUE
) {
    val layout = measurer.measure(
        text = text,
        style = style,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        constraints = Constraints(maxWidth = if (maxWidth >= 100000f) Constraints.Infinity else maxWidth.toInt().coerceAtLeast(1))
    )
    drawText(textLayoutResult = layout, topLeft = Offset(cx - layout.size.width / 2f, top))
}

@Composable
private fun SwitchDiagramCard(hoppers: List<UnloadingHopper>, switches: List<SwitchPoint>) {
    val layout = remember(switches.map { it.id to (it.normalTarget to it.reverseTarget) }, hoppers.map { it.id }) {
        buildTreeLayout(switches, hoppers)
    }
    // Rota a partir de AMV-01 (ou do primeiro AMV, se AMV-01 não existir)
    val rootId = if (switches.any { it.id == "AMV-01" }) "AMV-01" else switches.firstOrNull()?.id
    val route = if (rootId == null) emptyList() else resolveAlignedRoute(rootId, switches)
    val routeSet = route.toSet()
    val textMeasurer = rememberTextMeasurer()

    val primary = MaterialTheme.colorScheme.primary
    val inactive = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val surface = MaterialTheme.colorScheme.surface
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val trav = Color(0xFFE74C3C)

    // Texto da rota alinhada: ids separados por seta + nome da moega de destino
    val byHopper = hoppers.associateBy { it.id }
    val routeText = buildString {
        append("Rota alinhada: ")
        append(route.joinToString(" → "))
        val last = route.lastOrNull()
        val h = last?.let { byHopper[it] }
        if (h != null) append(" (${h.name})")
        else if (last != null && switches.none { it.id == last }) append(" (destino não mapeado)")
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Diagrama de ramais",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Linha cheia = saída ativa • tracejada = saída inativa • N = normal, R = reversa",
                style = MaterialTheme.typography.labelSmall,
                color = onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        RoundedCornerShape(10.dp)
                    )
            ) {
                if (layout.leafCount == 0) return@Canvas
                val byId = switches.associateBy { it.id }
                val nodeR = 14.dp.toPx()
                val topPad = 24.dp.toPx()
                val bottomPad = 22.dp.toPx()
                val slotH = (size.height - topPad - bottomPad) / layout.leafCount
                val rectW = 78.dp.toPx()
                val rectH = minOf(slotH * 0.78f, 46.dp.toPx())
                val leafLeft = size.width - 10.dp.toPx() - rectW
                val xStart = 58.dp.toPx()
                val xEnd = leafLeft - 64.dp.toPx()
                val colStep = if (layout.maxDepth <= 0) 0f else (xEnd - xStart) / layout.maxDepth
                fun yOf(u: Float) = topPad + (u + 0.5f) * slotH

                // Posição do ponto de conexão de cada destino (AMV = centro; folha = borda esquerda do retângulo)
                fun anchor(id: String): Offset? {
                    return if (byId.containsKey(id)) {
                        val d = layout.depth[id] ?: return null
                        val y = layout.nodeY[id] ?: return null
                        Offset(xStart + d * colStep, yOf(y))
                    } else {
                        val y = layout.leafY[id] ?: return null
                        Offset(leafLeft, yOf(y))
                    }
                }

                // Arestas: inativa tracejada primeiro, ativa por cima
                for (pass in 0..1) {
                    layout.depth.keys.forEach { id ->
                        val sw = byId[id] ?: return@forEach
                        val from = anchor(id) ?: return@forEach
                        listOf(
                            Triple(sw.normalTarget, "N", sw.position == SwitchPosition.NORMAL),
                            Triple(sw.reverseTarget, "R", sw.position == SwitchPosition.REVERSA)
                        ).forEach { (target, tag, ativo) ->
                            if ((pass == 0) == ativo) return@forEach
                            val to = anchor(target) ?: return@forEach
                            // Saída ativa pertence à rota alinhada se o AMV está na rota e o próximo passo é o alvo
                            val idx = route.indexOf(id)
                            val naRota = ativo && idx >= 0 && route.getOrNull(idx + 1) == target
                            if (ativo) {
                                drawLine(
                                    color = if (naRota) primary else primary.copy(alpha = 0.5f),
                                    start = from, end = to,
                                    strokeWidth = if (naRota) 5.dp.toPx() else 3.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            } else {
                                drawLine(
                                    color = inactive,
                                    start = from, end = to,
                                    strokeWidth = 1.5.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f))
                                )
                            }
                            // Marca N/R a 38% da aresta
                            val mx = from.x + (to.x - from.x) * 0.38f
                            val my = from.y + (to.y - from.y) * 0.38f
                            drawCentered(
                                textMeasurer, tag, mx, my - 13.dp.toPx(),
                                TextStyle(fontSize = 8.sp, fontWeight = FontWeight.Bold, color = if (ativo) primary else onSurfaceVariant)
                            )
                        }
                    }
                }

                // Seta de entrada à esquerda do nó raiz
                layout.depth.entries.firstOrNull { it.value == 0 }?.key?.let { rootId ->
                    anchor(rootId)?.let { p ->
                        drawLine(primary, Offset(6.dp.toPx(), p.y), Offset(p.x - nodeR, p.y), 3.dp.toPx(), cap = StrokeCap.Round)
                        drawCentered(
                            textMeasurer, "ENTRADA", 26.dp.toPx(), p.y - 16.dp.toPx(),
                            TextStyle(fontSize = 8.sp, fontWeight = FontWeight.Bold, color = onSurfaceVariant)
                        )
                    }
                }

                // Nós AMV com rótulo e selo TRAV
                layout.depth.keys.forEach { id ->
                    val sw = byId[id] ?: return@forEach
                    val c = anchor(id) ?: return@forEach
                    val naRota = id in routeSet
                    drawCircle(color = surface, radius = nodeR, center = c)
                    if (naRota) drawCircle(color = primary.copy(alpha = 0.25f), radius = nodeR, center = c)
                    drawCircle(
                        color = if (naRota) primary else inactive,
                        radius = nodeR, center = c,
                        style = Stroke(width = if (naRota) 3.dp.toPx() else 1.5.dp.toPx())
                    )
                    drawCentered(
                        textMeasurer, id.removePrefix("AMV-"), c.x, c.y - 6.dp.toPx(),
                        TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = onSurface)
                    )
                    drawCentered(
                        textMeasurer, id, c.x, c.y + nodeR + 2.dp.toPx(),
                        TextStyle(fontSize = 8.sp, color = onSurfaceVariant)
                    )
                    if (sw.isLocked) {
                        val bw = 30.dp.toPx()
                        val bh = 12.dp.toPx()
                        val left = c.x - bw / 2f
                        val top = c.y - nodeR - bh - 2.dp.toPx()
                        drawRoundRect(trav, Offset(left, top), Size(bw, bh), CornerRadius(3.dp.toPx()))
                        drawCentered(
                            textMeasurer, "TRAV", c.x, top + 1.dp.toPx(),
                            TextStyle(fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        )
                    }
                }

                // Folhas: moegas na cor do status; ids desconhecidos em cinza tracejado
                layout.leafY.forEach { (id, u) ->
                    val h = byHopper[id]
                    val top = yOf(u) - rectH / 2f
                    val naRota = id in routeSet
                    val cor = h?.status?.color ?: inactive
                    drawRoundRect(
                        color = cor.copy(alpha = if (naRota) 0.45f else 0.22f),
                        topLeft = Offset(leafLeft, top), size = Size(rectW, rectH), cornerRadius = CornerRadius(6.dp.toPx())
                    )
                    drawRoundRect(
                        color = cor,
                        topLeft = Offset(leafLeft, top), size = Size(rectW, rectH), cornerRadius = CornerRadius(6.dp.toPx()),
                        style = Stroke(
                            width = if (naRota) 3.dp.toPx() else 1.5.dp.toPx(),
                            pathEffect = if (h == null) PathEffect.dashPathEffect(floatArrayOf(8f, 6f)) else null
                        )
                    )
                    val cx = leafLeft + rectW / 2f
                    if (rectH >= 26.dp.toPx() && h != null) {
                        drawCentered(
                            textMeasurer, id, cx, top + rectH / 2f - 11.dp.toPx(),
                            TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = onSurface), rectW - 4.dp.toPx()
                        )
                        drawCentered(
                            textMeasurer, h.status.label, cx, top + rectH / 2f + 1.dp.toPx(),
                            TextStyle(fontSize = 8.sp, color = cor), rectW - 4.dp.toPx()
                        )
                    } else {
                        drawCentered(
                            textMeasurer, id, cx, top + rectH / 2f - 6.dp.toPx(),
                            TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = onSurface), rectW - 4.dp.toPx()
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = routeText,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = primary
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Cards de AMV
// ---------------------------------------------------------------------------

@Composable
private fun SwitchCard(
    sw: SwitchPoint,
    hoppers: List<UnloadingHopper>,
    onToggle: () -> Unit,
    onSetLock: (Boolean) -> Unit
) {
    // RN009: motivo do bloqueio (null = pode comutar)
    val bloqueio = sw.canToggle(hoppers).exceptionOrNull()?.message
    val destinoNome = hoppers.firstOrNull { it.id == sw.currentTarget }?.let { " (${it.name})" } ?: ""

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (bloqueio != null) Color(0xFFF59E0B).copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(sw.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${sw.position.label} → ${sw.currentTarget}$destinoNome",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Normal: ${sw.normalTarget} • Reversa: ${sw.reverseTarget}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(onClick = onToggle, enabled = bloqueio == null) {
                    Text("Comutar")
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Travado",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Switch(checked = sw.isLocked, onCheckedChange = onSetLock)
            }
            // Aviso visual quando a comutação está bloqueada (RN009)
            if (bloqueio != null) {
                Text(
                    text = "Comutação bloqueada. $bloqueio",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFF59E0B)
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Cards de moega
// ---------------------------------------------------------------------------

@Composable
private fun HopperCard(
    hopper: UnloadingHopper,
    slots: List<PeraSlot>,
    numFmt: NumberFormat,
    onSetStatus: (HopperStatus) -> Unit
) {
    // Próxima janela: primeiro slot não concluído, ordenado pela hora de início
    val proxima = slots
        .filter { it.hopperId == hopper.id && it.status != PeraSlotStatus.CONCLUIDO }
        .minByOrNull { it.startHour }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(hopper.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${hopper.terminal} • ${hopper.branchName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ColoredChip(hopper.status.label, hopper.status.color)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                ColoredChip(hopper.cargoCategory.displayName, hopper.cargoCategory.color)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${numFmt.format(hopper.capacityTonsPerHour)} t/h",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Trem ocupante e progresso de descarga
            if (hopper.status == HopperStatus.DESCARREGANDO) {
                Text(
                    text = "Trem ${hopper.occupiedByPrefix ?: "—"} • descarga ${String.format(PtBr, "%.0f", hopper.unloadProgress * 100)}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = hopper.status.color
                )
                LinearProgressIndicator(
                    progress = { hopper.unloadProgress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = hopper.status.color
                )
            } else if (hopper.occupiedByPrefix != null) {
                Text(
                    text = "Trem ${hopper.occupiedByPrefix}",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Text(
                text = proxima?.let {
                    "Próxima janela: " + String.format(PtBr, "%02d:00–%02d:00 • %s", it.startHour, it.endHour, it.trainPrefix)
                } ?: "Próxima janela: sem janelas pendentes",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Troca de status
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HopperStatus.entries.forEach { st ->
                    FilterChip(
                        selected = hopper.status == st,
                        onClick = { if (hopper.status != st) onSetStatus(st) },
                        label = { Text(st.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = st.color.copy(alpha = 0.25f),
                            selectedLabelColor = st.color
                        )
                    )
                }
            }
        }
    }
}

/** Chip estático colorido (status/categoria). */
@Composable
private fun ColoredChip(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.22f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f))
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}
