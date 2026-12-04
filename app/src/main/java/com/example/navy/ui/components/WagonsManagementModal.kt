package com.example.navy.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.navy.data.model.RailGauge
import com.example.navy.data.model.TrainComposition
import com.example.navy.data.model.Wagon
import com.example.navy.data.model.WagonCondition
import com.example.navy.data.model.WagonInspection
import com.example.navy.data.model.WagonType
import java.util.Locale

/** Locale pt-BR usado em toda a formatação numérica do modal. */
private val PtBr = Locale("pt", "BR")

/** Formata toneladas com 1 casa decimal e vírgula (ex.: 27,0). */
private fun fmtTons(value: Double): String = String.format(PtBr, "%.1f", value)

/**
 * RF014 — Modal em tela cheia de Cadastro e Inspeção de Vagões.
 * Não guarda a lista de vagões: apenas filtros e diálogos; as escritas vão pelos callbacks.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WagonsManagementModal(
    wagons: List<Wagon>,
    compositions: List<TrainComposition>,
    onSaveWagon: (Wagon, String?) -> Result<String>,     // (vagão, códigoOriginal ou null se novo)
    onInspectWagon: (String, WagonInspection) -> Result<String>,
    onDeleteWagon: (String) -> Unit,
    onDismiss: () -> Unit
) {
    // Estado local de busca, filtros e diálogos
    var search by remember { mutableStateOf("") }
    var conditionFilter by remember { mutableStateOf<WagonCondition?>(null) }
    var typeFilter by remember { mutableStateOf<WagonType?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var editingWagon by remember { mutableStateOf<Wagon?>(null) }
    var inspectingWagon by remember { mutableStateOf<Wagon?>(null) }
    var deletingWagon by remember { mutableStateOf<Wagon?>(null) }

    // Código do vagão -> prefixo da composição onde está alocado (calculado a cada recomposição,
    // pois as listas recebidas podem ser SnapshotStateList mutadas no lugar)
    val allocation: Map<String, String> = compositions
        .flatMap { c -> c.wagonCodes.map { it to c.prefix } }
        .toMap()

    // Lista filtrada por busca, condição e tipo
    val query = search.trim().lowercase()
    val filtered = wagons.filter { w ->
        (conditionFilter == null || w.condition == conditionFilter) &&
            (typeFilter == null || w.type == typeFilter) &&
            (query.isEmpty() ||
                w.code.lowercase().contains(query) ||
                w.type.code.lowercase().contains(query) ||
                w.type.displayName.lowercase().contains(query) ||
                w.operator.lowercase().contains(query))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Barra superior: título, contador e botão fechar
                Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Cadastro e Inspeção de Vagões",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${filtered.size} de ${wagons.size} vagões",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Fechar")
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // KPIs
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            WagonKpi("Total", wagons.size.toString(), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                            WagonKpi("Aptos", wagons.count { it.condition == WagonCondition.APTO }.toString(), WagonCondition.APTO.color, Modifier.weight(1f))
                            WagonKpi("Restritos", wagons.count { it.condition == WagonCondition.RESTRITO }.toString(), WagonCondition.RESTRITO.color, Modifier.weight(1f))
                            WagonKpi("Avariados", wagons.count { it.condition == WagonCondition.AVARIADO }.toString(), WagonCondition.AVARIADO.color, Modifier.weight(1f))
                            WagonKpi("Alocados", wagons.count { it.code in allocation }.toString(), MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                        }
                    }

                    // Novo vagão + busca
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    editingWagon = null
                                    showForm = true
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Novo Vagão")
                            }
                            OutlinedTextField(
                                value = search,
                                onValueChange = { search = it },
                                placeholder = { Text("Buscar por código, tipo ou operadora...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (search.isNotEmpty()) {
                                        IconButton(onClick = { search = "" }) {
                                            Icon(Icons.Default.Close, contentDescription = "Limpar")
                                        }
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    // Filtros por condição e por tipo
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                FilterChip(
                                    selected = conditionFilter == null,
                                    onClick = { conditionFilter = null },
                                    label = { Text("Todos") }
                                )
                                WagonCondition.entries.forEach { cond ->
                                    FilterChip(
                                        selected = conditionFilter == cond,
                                        onClick = { conditionFilter = if (conditionFilter == cond) null else cond },
                                        label = { Text(cond.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = cond.color.copy(alpha = 0.25f),
                                            selectedLabelColor = cond.color
                                        )
                                    )
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                FilterChip(
                                    selected = typeFilter == null,
                                    onClick = { typeFilter = null },
                                    label = { Text("Todos os tipos") }
                                )
                                WagonType.entries.forEach { t ->
                                    FilterChip(
                                        selected = typeFilter == t,
                                        onClick = { typeFilter = if (typeFilter == t) null else t },
                                        label = { Text(t.code) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = t.color.copy(alpha = 0.25f),
                                            selectedLabelColor = t.color
                                        )
                                    )
                                }
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            Text(
                                text = "Nenhum vagão encontrado para os filtros atuais.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 24.dp)
                            )
                        }
                    }

                    // Lista de vagões
                    items(filtered, key = { it.code }) { wagon ->
                        WagonCard(
                            wagon = wagon,
                            allocatedIn = allocation[wagon.code],
                            onInspect = { inspectingWagon = wagon },
                            onEdit = {
                                editingWagon = wagon
                                showForm = true
                            },
                            onDelete = { deletingWagon = wagon }
                        )
                    }
                }
            }
        }
    }

    // Formulário de cadastro/edição
    if (showForm) {
        WagonFormDialog(
            existing = editingWagon,
            onSave = onSaveWagon,
            onDismiss = {
                showForm = false
                editingWagon = null
            }
        )
    }

    // Diálogo de inspeção
    inspectingWagon?.let { wagon ->
        WagonInspectionDialog(
            wagon = wagon,
            allocatedIn = allocation[wagon.code],
            onSave = onInspectWagon,
            onDismiss = { inspectingWagon = null }
        )
    }

    // Confirmação de exclusão (avisa se o vagão estiver alocado)
    deletingWagon?.let { wagon ->
        val owner = allocation[wagon.code]
        ConfirmDeleteDialog(
            title = "Excluir vagão?",
            message = buildString {
                append("O vagão ${wagon.code} será removido do cadastro.")
                if (owner != null) append(" Ele está alocado na composição $owner e será retirado dela.")
            },
            onConfirm = {
                onDeleteWagon(wagon.code)
                deletingWagon = null
            },
            onDismiss = { deletingWagon = null }
        )
    }
}

/** Cartão de KPI compacto (valor + rótulo). */
@Composable
private fun WagonKpi(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = accent)
            Text(
                label,
                fontSize = 10.sp,
                maxLines = 1,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Chip colorido com a condição do vagão. */
@Composable
private fun ConditionBadge(condition: WagonCondition) {
    Surface(
        shape = RoundedCornerShape(50),
        color = condition.color.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, condition.color.copy(alpha = 0.6f))
    ) {
        Text(
            text = condition.label,
            color = condition.color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

/** Cartão de um vagão com dados, condição e ações. */
@Composable
private fun WagonCard(
    wagon: Wagon,
    allocatedIn: String?,
    onInspect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val failed = wagon.inspection.failedItems
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = wagon.code,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                ConditionBadge(wagon.condition)
            }
            // Tipo com a cor do tipo
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(wagon.type.color, CircleShape)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${wagon.type.code} — ${wagon.type.displayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = wagon.type.color,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = "Bitola ${wagon.gauge.shortLabel} • Tara ${fmtTons(wagon.tareTons)} t • " +
                    "Cap. ${wagon.capacityTons} t • Bruto ${fmtTons(wagon.grossTons)} t",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Operadora: ${wagon.operator}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Última inspeção: dia ${wagon.inspection.day}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (failed.isNotEmpty()) {
                Text(
                    text = "Reprovado: ${failed.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = WagonCondition.AVARIADO.color,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (allocatedIn != null) {
                Text(
                    text = "Alocado na composição $allocatedIn",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onInspect) {
                    Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Inspecionar")
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Editar")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Excluir", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

/**
 * Formulário de vagão (RN010). Em cadastro novo, trocar o tipo preenche tara/capacidade com os
 * padrões do tipo; em edição, a inspeção existente é preservada.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WagonFormDialog(
    existing: Wagon?,
    onSave: (Wagon, String?) -> Result<String>,
    onDismiss: () -> Unit
) {
    val initialType = existing?.type ?: WagonType.HFT
    var code by remember { mutableStateOf(existing?.code ?: "") }
    var type by remember { mutableStateOf(initialType) }
    var gauge by remember { mutableStateOf(existing?.gauge ?: RailGauge.LARGA) }
    var tareText by remember {
        mutableStateOf(String.format(PtBr, "%.1f", existing?.tareTons ?: initialType.defaultTareTons))
    }
    var capacityText by remember {
        mutableStateOf((existing?.capacityTons ?: initialType.defaultCapacityTons).toString())
    }
    var operator by remember { mutableStateOf(existing?.operator ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (existing == null) "Novo Vagão" else "Editar Vagão", fontWeight = FontWeight.Bold)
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
                    value = code,
                    onValueChange = { code = it.uppercase(); errorMsg = null },
                    label = { Text("Código (RN010)") },
                    placeholder = { Text("HFT 652345-3") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Tipo", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    WagonType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = {
                                type = t
                                // Cadastro novo: aplica os padrões do tipo
                                if (existing == null) {
                                    tareText = fmtTons(t.defaultTareTons)
                                    capacityText = t.defaultCapacityTons.toString()
                                }
                            },
                            label = { Text(t.code) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = t.color.copy(alpha = 0.25f),
                                selectedLabelColor = t.color
                            )
                        )
                    }
                }
                Text(
                    text = type.displayName,
                    style = MaterialTheme.typography.bodySmall,
                    color = type.color
                )

                Text("Bitola", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    RailGauge.entries.forEach { g ->
                        FilterChip(
                            selected = gauge == g,
                            onClick = { gauge = g },
                            label = { Text(g.label) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = tareText,
                        onValueChange = { tareText = it.filter { c -> c.isDigit() || c == ',' || c == '.' }; errorMsg = null },
                        label = { Text("Tara (t)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = capacityText,
                        onValueChange = { capacityText = it.filter(Char::isDigit); errorMsg = null },
                        label = { Text("Capacidade (t)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = operator,
                    onValueChange = { operator = it; errorMsg = null },
                    label = { Text("Operadora") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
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
                    val tare = tareText.replace(',', '.').toDoubleOrNull()
                    val capacity = capacityText.toIntOrNull()
                    when {
                        tare == null || tare <= 0.0 -> errorMsg = "Informe uma tara válida (maior que zero)."
                        capacity == null || capacity <= 0 -> errorMsg = "Informe uma capacidade válida (maior que zero)."
                        operator.isBlank() -> errorMsg = "Informe a operadora do vagão."
                        else -> {
                            val wagon = Wagon(
                                code = code.trim().uppercase(),
                                type = type,
                                gauge = gauge,
                                tareTons = tare,
                                capacityTons = capacity,
                                operator = operator.trim(),
                                // Novo: inspeção inicial no dia 1; edição: mantém a existente
                                inspection = existing?.inspection ?: WagonInspection(day = 1)
                            )
                            val res = onSave(wagon, existing?.code)
                            if (res.isFailure) {
                                errorMsg = res.exceptionOrNull()?.message ?: "Não foi possível salvar o vagão."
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

/** Diálogo de inspeção com checklist, dia, observações e prévia da condição resultante. */
@Composable
private fun WagonInspectionDialog(
    wagon: Wagon,
    allocatedIn: String?,
    onSave: (String, WagonInspection) -> Result<String>,
    onDismiss: () -> Unit
) {
    val initial = wagon.inspection
    var brakesOk by remember { mutableStateOf(initial.brakesOk) }
    var wheelsetsOk by remember { mutableStateOf(initial.wheelsetsOk) }
    var couplersOk by remember { mutableStateOf(initial.couplersOk) }
    var hatchesOk by remember { mutableStateOf(initial.hatchesOk) }
    var day by remember { mutableStateOf(initial.day.coerceIn(1, 30)) }
    var notes by remember { mutableStateOf(initial.notes) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // Prévia ao vivo da inspeção e da condição resultante
    val draft = WagonInspection(
        brakesOk = brakesOk,
        wheelsetsOk = wheelsetsOk,
        couplersOk = couplersOk,
        hatchesOk = hatchesOk,
        day = day,
        notes = notes.trim()
    )
    val preview = draft.resultingCondition
    val explanation = when (preview) {
        WagonCondition.AVARIADO -> "Freios, rodeiros ou engates reprovados: vagão não circula (Bad Order)."
        WagonCondition.RESTRITO -> "Somente escotilhas reprovadas: circula vazio, mas não pode carregar."
        WagonCondition.APTO -> "Todos os itens aprovados: vagão liberado para operar."
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Inspeção de Vagão", fontWeight = FontWeight.Bold)
                Text(
                    text = wagon.code,
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                InspectionRow("Freios", brakesOk) { brakesOk = it; errorMsg = null }
                InspectionRow("Rodeiros", wheelsetsOk) { wheelsetsOk = it; errorMsg = null }
                InspectionRow("Engates", couplersOk) { couplersOk = it; errorMsg = null }
                InspectionRow("Escotilhas", hatchesOk) { hatchesOk = it; errorMsg = null }

                // Stepper do dia da inspeção (1..30)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Dia da inspeção",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { if (day > 1) day-- }, enabled = day > 1) {
                        Icon(Icons.Default.Remove, contentDescription = "Dia anterior")
                    }
                    Text(
                        text = day.toString(),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.width(28.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    IconButton(onClick = { if (day < 30) day++ }, enabled = day < 30) {
                        Icon(Icons.Default.Add, contentDescription = "Próximo dia")
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observações") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                // Prévia da condição resultante
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = preview.color.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, preview.color.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Condição resultante: ${preview.label}",
                            color = preview.color,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = explanation,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Aviso de liberação automática (RN011)
                if (allocatedIn != null && preview != WagonCondition.APTO) {
                    Text(
                        text = "Atenção: o vagão será liberado da composição $allocatedIn (RN011).",
                        style = MaterialTheme.typography.bodySmall,
                        color = WagonCondition.RESTRITO.color,
                        fontWeight = FontWeight.SemiBold
                    )
                }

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
                    val res = onSave(wagon.code, draft)
                    if (res.isFailure) {
                        errorMsg = res.exceptionOrNull()?.message ?: "Não foi possível registrar a inspeção."
                    } else {
                        onDismiss()
                    }
                }
            ) { Text("Salvar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

/** Linha do checklist: ligado = item aprovado; desligado = reprovado. */
@Composable
private fun InspectionRow(label: String, ok: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(
                text = if (ok) "Aprovado" else "Reprovado",
                style = MaterialTheme.typography.bodySmall,
                color = if (ok) WagonCondition.APTO.color else WagonCondition.AVARIADO.color
            )
        }
        Switch(checked = ok, onCheckedChange = onChange)
    }
}
