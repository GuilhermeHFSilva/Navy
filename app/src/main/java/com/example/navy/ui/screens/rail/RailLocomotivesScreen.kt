package com.example.navy.ui.screens.rail

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.navy.data.model.Locomotive
import com.example.navy.data.model.LocomotiveArrival
import com.example.navy.data.model.LocomotiveArrivalStatus
import com.example.navy.data.model.LocomotiveStatus
import com.example.navy.data.model.RailGauge
import com.example.navy.data.model.TrainComposition
import com.example.navy.ui.components.ConfirmDeleteDialog
import java.text.NumberFormat
import java.util.Locale

/** Limite de referência (h) para revisão preventiva da locomotiva. */
private const val MAINTENANCE_LIMIT_HOURS = 2000

/** Fração do limite a partir da qual a revisão é considerada vencendo. */
private const val MAINTENANCE_ALERT_RATIO = 0.9f

/**
 * RF013 — Cadastro e gestão de locomotivas da FIPS.
 * Exibe KPIs da frota, busca/filtros por status, cards com indicadores de manutenção e formulário CRUD.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RailLocomotivesScreen(
    locomotives: List<Locomotive>,
    compositions: List<TrainComposition>,
    arrivals: List<LocomotiveArrival>,
    onSaveLocomotive: (Locomotive) -> Result<String>,
    onDeleteLocomotive: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<LocomotiveStatus?>(null) }
    var editing by remember { mutableStateOf<Locomotive?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Locomotive?>(null) }
    val numFmt = remember { NumberFormat.getIntegerInstance(Locale("pt", "BR")) }

    // Agregados dos KPIs
    val totalPower = remember(locomotives.toList()) { locomotives.sumOf { it.powerHp } }
    val countByStatus = remember(locomotives.toList()) { locomotives.groupingBy { it.status }.eachCount() }

    // Busca por frota, modelo ou operadora + filtro de status
    val filtered = remember(locomotives.toList(), search, statusFilter) {
        val q = search.trim().lowercase()
        locomotives.filter { loco ->
            (statusFilter == null || loco.status == statusFilter) &&
                (q.isEmpty() ||
                    loco.fleetNumber.lowercase().contains(q) ||
                    loco.model.lowercase().contains(q) ||
                    loco.operator.lowercase().contains(q))
        }
    }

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
                        text = "Locomotivas da FIPS",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${locomotives.size} locomotivas com número de frota único (RN015)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(onClick = {
                    editing = null
                    showForm = true
                }) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Nova")
                }
            }
        }

        // KPIs: frota e potência
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                LocoKpiBox("Frota total", numFmt.format(locomotives.size), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                LocoKpiBox("Potência total", "${numFmt.format(totalPower)} HP", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            }
        }
        // KPIs: contagem por status
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                LocomotiveStatus.entries.forEach { st ->
                    LocoKpiBox(st.label, (countByStatus[st] ?: 0).toString(), st.color, Modifier.weight(1f))
                }
            }
        }

        // Busca
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Buscar por frota, modelo ou operadora...") },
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

        // Filtros por status (com contagem)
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
                    label = { Text("Todas (${locomotives.size})") }
                )
                LocomotiveStatus.entries.forEach { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = if (statusFilter == st) null else st },
                        label = { Text("${st.label} (${countByStatus[st] ?: 0})") }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Text(
                    text = "Nenhuma locomotiva encontrada.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            }
        }

        // Cards das locomotivas
        items(filtered, key = { it.id }) { loco ->
            val compositionPrefixes = compositions
                .filter { loco.id in it.locomotiveIds }
                .joinToString(", ") { it.prefix }
            val nextArrival = arrivals
                .filter { it.locomotiveId == loco.id && it.status != LocomotiveArrivalStatus.CHEGOU }
                .minByOrNull { it.absoluteHour }
            val maintenanceRatio = loco.hoursSinceMaintenance.toFloat() / MAINTENANCE_LIMIT_HOURS
            val maintenanceAlert = maintenanceRatio >= MAINTENANCE_ALERT_RATIO
            val progressColor = if (maintenanceAlert) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Linha principal: frota destacada, modelo/operadora e status
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = loco.fleetNumber,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = loco.model,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = loco.operator,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LocoColorChip(loco.status.label, loco.status.color)
                    }

                    Text(
                        text = "Bitola ${loco.gauge.shortLabel} • ${numFmt.format(loco.powerHp)} HP • " +
                            "Tração ${numFmt.format(loco.tractionCapacityTons)} t",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // Horas desde a última manutenção
                    Text(
                        text = "Última manutenção: ${numFmt.format(loco.hoursSinceMaintenance)} h de " +
                            "${numFmt.format(MAINTENANCE_LIMIT_HOURS)} h",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LinearProgressIndicator(
                        progress = { maintenanceRatio.coerceIn(0f, 1f) },
                        color = progressColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                    )
                    if (maintenanceAlert) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Revisão preventiva vencendo",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    // Composição atual e próxima chegada
                    Text(
                        text = "Composição: ${compositionPrefixes.ifBlank { "Sem composição" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Próxima chegada: ${nextArrival?.formattedEta ?: "Sem chegada programada"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Ações
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        IconButton(onClick = {
                            editing = loco
                            showForm = true
                        }) {
                            Icon(Icons.Default.Edit, contentDescription = "Editar", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { deleting = loco }) {
                            Icon(Icons.Default.Delete, contentDescription = "Excluir", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    // Formulário de cadastro/edição
    if (showForm) {
        LocomotiveFormDialog(
            existing = editing,
            onSave = { loco ->
                val result = onSaveLocomotive(loco)
                if (result.isSuccess) showForm = false
                result
            },
            onDismiss = { showForm = false }
        )
    }

    // Confirmação de exclusão com o impacto em composições e chegadas
    deleting?.let { target ->
        val linkedCompositions = compositions.count { target.id in it.locomotiveIds }
        val cancelledArrivals = arrivals.count { it.locomotiveId == target.id }
        ConfirmDeleteDialog(
            title = "Excluir Locomotiva",
            message = "Remover a locomotiva ${target.fleetNumber} (${target.model})? " +
                "Ela será desacoplada de $linkedCompositions composição(ões) e " +
                "$cancelledArrivals chegada(s) programada(s) serão canceladas.",
            onConfirm = {
                onDeleteLocomotive(target.id)
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
}

/** Caixa de KPI compacta (rótulo + valor colorido). */
@Composable
private fun LocoKpiBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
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
private fun LocoColorChip(text: String, color: Color) {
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

/** Formulário de locomotiva. Erros retornados por [onSave] aparecem inline e mantêm o diálogo aberto. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LocomotiveFormDialog(
    existing: Locomotive?,
    onSave: (Locomotive) -> Result<String>,
    onDismiss: () -> Unit
) {
    var fleet by remember { mutableStateOf(existing?.fleetNumber ?: "") }
    var model by remember { mutableStateOf(existing?.model ?: "") }
    var operatorName by remember { mutableStateOf(existing?.operator ?: "") }
    var powerText by remember { mutableStateOf(existing?.powerHp?.toString() ?: "") }
    var tractionText by remember { mutableStateOf(existing?.tractionCapacityTons?.toString() ?: "") }
    var gauge by remember { mutableStateOf(existing?.gauge ?: RailGauge.LARGA) }
    var status by remember { mutableStateOf(existing?.status ?: LocomotiveStatus.DISPONIVEL) }
    var hoursText by remember { mutableStateOf(existing?.hoursSinceMaintenance?.toString() ?: "0") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (existing == null) "Nova Locomotiva" else "Editar Locomotiva", fontWeight = FontWeight.Bold)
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
                    value = fleet,
                    // Somente dígitos, máximo de 4 (RN015)
                    onValueChange = { fleet = it.filter(Char::isDigit).take(4); errorMsg = null },
                    label = { Text("Nº de frota (4 dígitos)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it; errorMsg = null },
                    label = { Text("Modelo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = operatorName,
                    onValueChange = { operatorName = it; errorMsg = null },
                    label = { Text("Operadora") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = powerText,
                        onValueChange = { powerText = it.filter(Char::isDigit); errorMsg = null },
                        label = { Text("Potência (HP)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tractionText,
                        onValueChange = { tractionText = it.filter(Char::isDigit); errorMsg = null },
                        label = { Text("Tração (t)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Bitola", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RailGauge.entries.forEach { g ->
                        FilterChip(
                            selected = gauge == g,
                            onClick = { gauge = g; errorMsg = null },
                            label = { Text(g.shortLabel) }
                        )
                    }
                }

                Text("Status", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LocomotiveStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st; errorMsg = null },
                            label = { Text(st.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = hoursText,
                    onValueChange = { hoursText = it.filter(Char::isDigit); errorMsg = null },
                    label = { Text("Horas desde a última manutenção") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                // Erro inline (a validação das regras fica no ViewModel)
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
                    val res = onSave(
                        Locomotive(
                            id = existing?.id ?: "",
                            fleetNumber = fleet,
                            model = model,
                            operator = operatorName.trim(),
                            powerHp = powerText.toIntOrNull() ?: 0,
                            tractionCapacityTons = tractionText.toIntOrNull() ?: 0,
                            gauge = gauge,
                            status = status,
                            hoursSinceMaintenance = hoursText.toIntOrNull() ?: 0
                        )
                    )
                    if (res.isFailure) errorMsg = res.exceptionOrNull()?.message
                }
            ) { Text("Salvar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
