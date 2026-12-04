package com.example.navy.ui.screens.rail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.navy.data.model.Locomotive
import com.example.navy.data.model.PERA_USEFUL_LENGTH_METERS
import com.example.navy.data.model.RailAxis
import com.example.navy.data.model.TrainComposition
import com.example.navy.data.model.UnloadingHopper
import com.example.navy.data.model.Wagon
import com.example.navy.data.model.WagonCondition
import com.example.navy.data.model.WagonInspection
import com.example.navy.data.model.WagonType
import com.example.navy.data.model.grossTons
import com.example.navy.data.model.lengthMeters
import com.example.navy.data.model.tractionCapacityTons
import com.example.navy.data.model.wagonAllocationBlocker
import com.example.navy.ui.components.ConfirmDeleteDialog
import com.example.navy.ui.components.WagonsManagementModal
import java.text.NumberFormat
import java.util.Locale

/** Locale pt-BR para toda a formatação numérica da tela. */
private val PtBr = Locale("pt", "BR")

/** Limite (90%) acima do qual os medidores de tração/comprimento ficam vermelhos. */
private const val GAUGE_ALERT_RATIO = 0.9f

/**
 * RF015 — Alocação de Vagões em Composições.
 * Mostra o seletor de composições, o painel da selecionada (medidores RN013), vagões alocados,
 * vagões disponíveis (RN011/RN012) e a lista de bloqueados com o motivo.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RailAllocationScreen(
    compositions: List<TrainComposition>,
    wagons: List<Wagon>,
    locomotives: List<Locomotive>,
    axes: List<RailAxis>,
    hoppers: List<UnloadingHopper>,
    availableWagonsFor: (String) -> List<Wagon>,
    onSaveComposition: (TrainComposition) -> Result<String>,
    onDeleteComposition: (String) -> Unit,
    onAllocateWagon: (String, String) -> Result<String>,   // (compositionId, wagonCode)
    onReleaseWagon: (String, String) -> Unit,
    onSaveWagon: (Wagon, String?) -> Result<String>,
    onInspectWagon: (String, WagonInspection) -> Result<String>,
    onDeleteWagon: (String) -> Unit,
    onShowFeedback: (String) -> Unit
) {
    // Estado local da tela
    var selectedId by remember { mutableStateOf<String?>(null) }
    var showCompositionForm by remember { mutableStateOf(false) }
    var editingComposition by remember { mutableStateOf<TrainComposition?>(null) }
    var deletingComposition by remember { mutableStateOf<TrainComposition?>(null) }
    var showWagonsModal by remember { mutableStateOf(false) }
    var typeFilter by remember { mutableStateOf<WagonType?>(null) }
    var showBlocked by remember { mutableStateOf(false) }

    val intFmt = remember { NumberFormat.getIntegerInstance(PtBr) }

    // Composição selecionada: se a escolhida sumir, cai para a primeira
    val selected: TrainComposition? = compositions.firstOrNull { it.id == selectedId } ?: compositions.firstOrNull()

    // KPIs (calculados a cada recomposição: as listas podem ser SnapshotStateList mutadas no lugar)
    val allocatedCodes: Set<String> = compositions.flatMap { it.wagonCodes }.toSet()
    val allocatedCount = wagons.count { it.code in allocatedCodes }
    val freeAptCount = wagons.count {
        it.condition == WagonCondition.APTO && it.code !in allocatedCodes
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Cabeçalho com ações
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column {
                    Text(
                        text = "Alocação de Vagões em Composições",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Monte os trens respeitando RN011 a RN014",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            editingComposition = null
                            showCompositionForm = true
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Nova Composição", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { showWagonsModal = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Gerenciar Vagões", maxLines = 1)
                    }
                }
            }
        }

        // 2. KPIs
        item(key = "kpis") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RailKpi("Composições", intFmt.format(compositions.size), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                RailKpi("Alocados / Total", "${intFmt.format(allocatedCount)} / ${intFmt.format(wagons.size)}", MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                RailKpi("Aptos livres", intFmt.format(freeAptCount), WagonCondition.APTO.color, Modifier.weight(1f))
            }
        }

        // 3. Seletor de composição
        item(key = "selector") {
            if (compositions.isEmpty()) {
                Text(
                    text = "Nenhuma composição cadastrada. Use \"Nova Composição\" para começar.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(compositions, key = { it.id }) { comp ->
                        val isSelected = comp.id == selected?.id
                        Card(
                            onClick = {
                                selectedId = comp.id
                                typeFilter = null
                            },
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                else MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(
                                if (isSelected) 2.dp else 1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                                Text(comp.prefix, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                Text(
                                    text = "${comp.wagonCodes.size} vagões",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        if (selected != null) {
            val comp = selected
            val axis = axes.firstOrNull { it.id == comp.axisId }
            val hopper = hoppers.firstOrNull { it.id == comp.destinationHopperId }
            val locos = locomotives.filter { it.id in comp.locomotiveIds }
            val wagonsByCode = wagons.associateBy { it.code }
            val compWagons = comp.wagonCodes.mapNotNull { wagonsByCode[it] }
            val gross = comp.grossTons(wagons)
            val traction = comp.tractionCapacityTons(locomotives)
            val length = comp.lengthMeters(wagons)

            // 4. Painel da composição selecionada
            item(key = "panel") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = comp.prefix,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = comp.cargoDescription,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        InfoLine("Eixo", axis?.name ?: "Não definido")
                        InfoLine("Moega destino", hopper?.let { "${it.name} • ${it.terminal}" } ?: "Não definida")

                        // Locomotivas da composição
                        Text("Locomotivas", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        if (locos.isEmpty()) {
                            Text(
                                "Nenhuma locomotiva escalada.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            locos.forEach { loco ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${loco.fleetNumber} • ${loco.model}",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatusPill(loco.status.label, loco.status.color)
                                }
                            }
                        }

                        // Medidores RN013: tração e comprimento da pera
                        val tractionRatio = when {
                            traction > 0 -> (gross / traction).toFloat()
                            gross > 0 -> 2f
                            else -> 0f
                        }
                        UsageGauge(
                            label = "Peso bruto x tração (RN013)",
                            valueText = "${fmt1(gross)} t / ${intFmt.format(traction)} t",
                            ratio = tractionRatio
                        )
                        UsageGauge(
                            label = "Comprimento x linha útil da pera",
                            valueText = "${fmt1(length)} m / ${fmt1(PERA_USEFUL_LENGTH_METERS)} m",
                            ratio = (length / PERA_USEFUL_LENGTH_METERS).toFloat()
                        )

                        // Faixa visual do trem: locomotivas e depois vagões
                        Text("Composição", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            locos.forEach { loco ->
                                Box(
                                    modifier = Modifier
                                        .size(width = 26.dp, height = 18.dp)
                                        .background(loco.status.color, RoundedCornerShape(topStart = 8.dp, topEnd = 3.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                                )
                            }
                            compWagons.forEach { w ->
                                Box(
                                    modifier = Modifier
                                        .size(width = 16.dp, height = 14.dp)
                                        .background(w.type.color, RoundedCornerShape(2.dp))
                                )
                            }
                            if (locos.isEmpty() && compWagons.isEmpty()) {
                                Text(
                                    "Composição vazia",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "${locos.size} loc. + ${compWagons.size} vagões",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Ações da composição
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = {
                                editingComposition = comp
                                showCompositionForm = true
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Editar")
                            }
                            TextButton(onClick = { deletingComposition = comp }) {
                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                Spacer(Modifier.width(4.dp))
                                Text("Excluir", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            // 5. Vagões alocados
            item(key = "allocated-title") {
                SectionTitle("Vagões alocados (${compWagons.size})")
            }
            if (compWagons.isEmpty()) {
                item(key = "allocated-empty") {
                    Text(
                        "Nenhum vagão alocado nesta composição.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(compWagons, key = { "alloc-${it.code}" }) { w ->
                WagonRow(w) {
                    TextButton(onClick = { onReleaseWagon(comp.id, w.code) }) { Text("Liberar") }
                }
            }

            // 6. Vagões disponíveis (aptos, livres e de bitola compatível)
            val available = availableWagonsFor(comp.id)
            val availableFiltered = available.filter { typeFilter == null || it.type == typeFilter }
            item(key = "available-title") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SectionTitle("Vagões disponíveis (${available.size})")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        FilterChip(
                            selected = typeFilter == null,
                            onClick = { typeFilter = null },
                            label = { Text("Todos") }
                        )
                        WagonType.entries.forEach { t ->
                            FilterChip(
                                selected = typeFilter == t,
                                onClick = { typeFilter = if (typeFilter == t) null else t },
                                label = { Text("${t.code} (${available.count { it.type == t }})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = t.color.copy(alpha = 0.25f),
                                    selectedLabelColor = t.color
                                )
                            )
                        }
                    }
                }
            }
            if (availableFiltered.isEmpty()) {
                item(key = "available-empty") {
                    Text(
                        "Nenhum vagão disponível para este filtro.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(availableFiltered, key = { "avail-${it.code}" }) { w ->
                WagonRow(w) {
                    Button(onClick = {
                        // Sucesso e falha geram feedback (o ViewModel não mostra snackbar no sucesso)
                        val res = onAllocateWagon(comp.id, w.code)
                        onShowFeedback(
                            res.fold(
                                onSuccess = { it },
                                onFailure = { e -> e.message ?: "Não foi possível alocar o vagão ${w.code}." }
                            )
                        )
                    }) { Text("Alocar") }
                }
            }

            // Vagões bloqueados, com o motivo (RN011/RN012), em seção recolhível
            val blocked = wagons.mapNotNull { w ->
                if (w.code in comp.wagonCodes) null
                else wagonAllocationBlocker(w, comp, compositions, locomotives)?.let { reason -> w to reason }
            }
            item(key = "blocked-title") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showBlocked = !showBlocked }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        SectionTitle("Vagões bloqueados (${blocked.size})")
                    }
                    Icon(
                        imageVector = if (showBlocked) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (showBlocked) "Recolher" else "Expandir"
                    )
                }
            }
            if (showBlocked) {
                items(blocked, key = { (w, _) -> "blk-${w.code}" }) { (w, reason) ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "${w.code} • ${w.type.code} • ${w.gauge.shortLabel}",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }

    // 7. Diálogo de composição (nova / edição)
    if (showCompositionForm) {
        CompositionFormDialog(
            existing = editingComposition,
            axes = axes,
            hoppers = hoppers,
            locomotives = locomotives,
            onSave = onSaveComposition,
            onDismiss = {
                showCompositionForm = false
                editingComposition = null
            }
        )
    }

    // Confirmação de exclusão da composição
    deletingComposition?.let { comp ->
        ConfirmDeleteDialog(
            title = "Excluir composição?",
            message = "A composição ${comp.prefix} será desfeita e os ${comp.wagonCodes.size} vagões serão liberados.",
            onConfirm = {
                onDeleteComposition(comp.id)
                deletingComposition = null
            },
            onDismiss = { deletingComposition = null }
        )
    }

    // Modal de cadastro e inspeção de vagões
    if (showWagonsModal) {
        WagonsManagementModal(
            wagons = wagons,
            compositions = compositions,
            onSaveWagon = onSaveWagon,
            onInspectWagon = onInspectWagon,
            onDeleteWagon = onDeleteWagon,
            onDismiss = { showWagonsModal = false }
        )
    }
}

/** Formata número com 1 casa decimal em pt-BR (ex.: 1.234,5). */
private fun fmt1(value: Double): String = String.format(PtBr, "%,.1f", value)

/** Cartão de KPI da tela. */
@Composable
private fun RailKpi(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = accent, maxLines = 1)
            Text(label, fontSize = 11.sp, maxLines = 1, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Título de seção. */
@Composable
private fun SectionTitle(text: String) {
    Text(text = text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
}

/** Linha "rótulo: valor". */
@Composable
private fun InfoLine(label: String, value: String) {
    Row {
        Text(
            text = "$label: ",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

/** Pílula colorida (status de locomotiva). */
@Composable
private fun StatusPill(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.6f))
    ) {
        Text(
            text = text,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

/** Medidor com barra de progresso; fica vermelho acima de 90% do limite. */
@Composable
private fun UsageGauge(label: String, valueText: String, ratio: Float) {
    val alert = ratio > GAUGE_ALERT_RATIO
    val color = if (alert) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Text(
                text = "$valueText (${String.format(PtBr, "%.0f", ratio * 100)}%)",
                style = MaterialTheme.typography.labelMedium,
                color = color,
                fontWeight = FontWeight.SemiBold
            )
        }
        LinearProgressIndicator(
            progress = { ratio.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

/** Linha de vagão (código, tipo, bitola, peso bruto) com ação à direita. */
@Composable
private fun WagonRow(wagon: Wagon, action: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 6.dp, height = 36.dp)
                    .background(wagon.type.color, RoundedCornerShape(3.dp))
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = wagon.code,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "${wagon.type.code} • ${wagon.gauge.shortLabel} • Bruto ${fmt1(wagon.grossTons)} t",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            action()
        }
    }
}

/**
 * Formulário de composição. Em edição preserva wagonCodes; em nova composição usa id = "" e
 * wagonCodes vazio (o ViewModel gera o id). Locomotivas não escaláveis ficam desabilitadas (RN014).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompositionFormDialog(
    existing: TrainComposition?,
    axes: List<RailAxis>,
    hoppers: List<UnloadingHopper>,
    locomotives: List<Locomotive>,
    onSave: (TrainComposition) -> Result<String>,
    onDismiss: () -> Unit
) {
    var prefix by remember { mutableStateOf(existing?.prefix ?: "") }
    var cargo by remember { mutableStateOf(existing?.cargoDescription ?: "") }
    var axisId by remember { mutableStateOf(existing?.axisId ?: axes.firstOrNull()?.id ?: "") }
    var hopperId by remember { mutableStateOf(existing?.destinationHopperId ?: hoppers.firstOrNull()?.id ?: "") }
    var locoIds by remember { mutableStateOf(existing?.locomotiveIds?.toSet() ?: emptySet()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (existing == null) "Nova Composição" else "Editar Composição", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = prefix,
                    onValueChange = { prefix = it.uppercase(); errorMsg = null },
                    label = { Text("Prefixo do trem (ex.: R-430)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cargo,
                    onValueChange = { cargo = it },
                    label = { Text("Descrição da carga") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Eixo", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    axes.forEach { a ->
                        FilterChip(
                            selected = axisId == a.id,
                            onClick = { axisId = a.id; errorMsg = null },
                            label = { Text(a.name) }
                        )
                    }
                }

                Text("Moega destino", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    hoppers.forEach { h ->
                        FilterChip(
                            selected = hopperId == h.id,
                            onClick = { hopperId = h.id; errorMsg = null },
                            label = { Text("${h.name} • ${h.terminal}") }
                        )
                    }
                }

                Text("Locomotivas", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    locomotives.forEach { l ->
                        val isSelected = l.id in locoIds
                        FilterChip(
                            selected = isSelected,
                            // Não escaláveis ficam desabilitadas (mas podem ser desmarcadas se já estavam na composição)
                            enabled = l.status.isSchedulable || isSelected,
                            onClick = {
                                locoIds = if (isSelected) locoIds - l.id else locoIds + l.id
                                errorMsg = null
                            },
                            label = { Text("${l.fleetNumber} • ${l.model} • ${l.gauge.shortLabel}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = l.status.color.copy(alpha = 0.25f),
                                selectedLabelColor = l.status.color
                            )
                        )
                    }
                }
                Text(
                    text = "RN014: apenas locomotivas Em Operação ou Disponíveis podem compor trem; " +
                        "as demais ficam desabilitadas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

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
                    when {
                        axisId.isBlank() -> errorMsg = "Selecione o eixo ferroviário."
                        hopperId.isBlank() -> errorMsg = "Selecione a moega de destino."
                        else -> {
                            val comp = TrainComposition(
                                id = existing?.id ?: "",
                                prefix = prefix.trim(),
                                cargoDescription = cargo.trim(),
                                axisId = axisId,
                                destinationHopperId = hopperId,
                                // Mantém a ordem da frota; ignora ids que não existem mais
                                locomotiveIds = locomotives.filter { it.id in locoIds }.map { it.id },
                                // Edição preserva os vagões; nova composição começa vazia
                                wagonCodes = existing?.wagonCodes ?: emptyList()
                            )
                            val res = onSave(comp)
                            if (res.isFailure) {
                                errorMsg = res.exceptionOrNull()?.message ?: "Não foi possível salvar a composição."
                            } else {
                                onDismiss()
                            }
                        }
                    }
                }
            ) { Text("Salvar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
