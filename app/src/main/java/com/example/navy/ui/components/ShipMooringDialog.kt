package com.example.navy.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.navy.data.model.Berth
import com.example.navy.data.model.RegisteredVessel
import com.example.navy.data.model.ShipSchedule
import com.example.navy.data.model.ShipStatus
import com.example.navy.data.model.TideTable
import com.example.navy.data.model.calculateDeterministicStayDays

/**
 * Diálogo modal (RF004) para cadastrar, editar ou excluir atracação de navio no Lineup.
 * Valida em tempo real RN001 (sobreposição) e RN002 (maré baixa), além do cálculo RN004.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShipMooringDialog(
    berths: List<Berth>,
    vessels: List<RegisteredVessel>,
    activeTideTable: TideTable?,
    initialBerthId: String,
    initialStartDay: Int = 1,
    existingSchedule: ShipSchedule? = null,
    onSave: (targetBerthId: String, schedule: ShipSchedule) -> Result<String>,
    onDelete: ((berthId: String, scheduleId: String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val defaultBerth = berths.firstOrNull { it.id == initialBerthId } ?: berths.first()
    var selectedBerthId by remember { mutableStateOf(defaultBerth.id) }
    var berthMenuExpanded by remember { mutableStateOf(false) }

    var imoCode by remember { mutableStateOf(existingSchedule?.imoCode ?: vessels.firstOrNull()?.imoCode ?: "IMO-9810100") }
    var shipName by remember { mutableStateOf(existingSchedule?.shipName ?: vessels.firstOrNull()?.shipName ?: "") }
    var vesselMenuExpanded by remember { mutableStateOf(false) }

    var dischargeCargo by remember { mutableStateOf(existingSchedule?.dischargeCargo ?: "Trigo Importação") }
    var loadCargo by remember { mutableStateOf(existingSchedule?.loadCargo ?: "Soja em Grãos") }
    var tonnageText by remember { mutableStateOf((existingSchedule?.tonnage ?: 55000).toString()) }

    var startDay by remember { mutableIntStateOf(existingSchedule?.startDay ?: initialStartDay.coerceIn(1, 29)) }
    var endDay by remember {
        mutableIntStateOf(
            existingSchedule?.endDay ?: (initialStartDay + 3).coerceIn(2, 30)
        )
    }
    var status by remember { mutableStateOf(existingSchedule?.status ?: ShipStatus.PROGRAMADO) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val selectedBerth = berths.firstOrNull { it.id == selectedBerthId } ?: defaultBerth
    val liveLowTideConflicts = remember(selectedBerthId, startDay, endDay, activeTideTable) {
        selectedBerth.getLowTideConflictDays(startDay, endDay, activeTideTable)
    }
    val liveOverlap = remember(selectedBerthId, startDay, endDay, existingSchedule?.id) {
        selectedBerth.hasOverlap(startDay, endDay, ignoreScheduleId = existingSchedule?.id)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existingSchedule == null) "Nova Atracação" else "Editar Atracação",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (existingSchedule != null && onDelete != null) {
                    IconButton(
                        onClick = {
                            onDelete(existingSchedule.berthId, existingSchedule.id)
                            onDismiss()
                        }
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Excluir atracação",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Seletor de Berço
                Box {
                    OutlinedTextField(
                        value = selectedBerth.name,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Berço Acostável") },
                        trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { berthMenuExpanded = true },
                        enabled = false
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { berthMenuExpanded = true }
                    )
                    DropdownMenu(
                        expanded = berthMenuExpanded,
                        onDismissRequest = { berthMenuExpanded = false },
                        modifier = Modifier.heightIn(max = 280.dp)
                    ) {
                        berths.forEach { berth ->
                            DropdownMenuItem(
                                text = { Text("${berth.name} (${berth.category.displayName})") },
                                onClick = {
                                    selectedBerthId = berth.id
                                    berthMenuExpanded = false
                                    errorMessage = null
                                }
                            )
                        }
                    }
                }

                // Seletor rápido de navio do catálogo
                Box {
                    OutlinedButton(
                        onClick = { vesselMenuExpanded = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Selecionar do Catálogo IMO (${vessels.size} navios)")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(
                        expanded = vesselMenuExpanded,
                        onDismissRequest = { vesselMenuExpanded = false },
                        modifier = Modifier.heightIn(max = 280.dp)
                    ) {
                        vessels.forEach { v ->
                            DropdownMenuItem(
                                text = { Text("${v.shipName} • ${v.imoCode}") },
                                onClick = {
                                    imoCode = v.imoCode
                                    shipName = v.shipName
                                    dischargeCargo = v.defaultDischargeCargo
                                    loadCargo = v.defaultLoadCargo
                                    tonnageText = v.defaultTonnage.toString()
                                    vesselMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = shipName,
                    onValueChange = { shipName = it; errorMessage = null },
                    label = { Text("Nome do Navio") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = imoCode,
                        onValueChange = { imoCode = it },
                        label = { Text("Código IMO") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tonnageText,
                        onValueChange = { tonnageText = it.filter(Char::isDigit) },
                        label = { Text("Tonelagem (t)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Cálculo determinístico RN004
                OutlinedButton(
                    onClick = {
                        val ton = tonnageText.toIntOrNull() ?: 0
                        val days = calculateDeterministicStayDays(ton, selectedBerth.dailyRate)
                        endDay = (startDay + days).coerceIn(startDay + 1, 30)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Calculate, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Calcular Duração (RN004: ${selectedBerth.dailyRate} t/dia)")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dischargeCargo,
                        onValueChange = { dischargeCargo = it },
                        label = { Text("↓ Descarga") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = loadCargo,
                        onValueChange = { loadCargo = it },
                        label = { Text("↑ Carregamento") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Controles de Dia Inicial e Dia Final (1..30)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Janela de Atracação (Duração: ${(endDay - startDay).coerceAtLeast(1)} dias)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DayStepper(
                                label = "Dia Início",
                                value = startDay,
                                onDecrement = {
                                    if (startDay > 1) {
                                        startDay -= 1
                                        errorMessage = null
                                    }
                                },
                                onIncrement = {
                                    if (startDay < endDay - 1) {
                                        startDay += 1
                                        errorMessage = null
                                    }
                                }
                            )
                            DayStepper(
                                label = "Dia Fim",
                                value = endDay,
                                onDecrement = {
                                    if (endDay > startDay + 1) {
                                        endDay -= 1
                                        errorMessage = null
                                    }
                                },
                                onIncrement = {
                                    if (endDay < 30) {
                                        endDay += 1
                                        errorMessage = null
                                    }
                                }
                            )
                        }
                    }
                }

                // Seletor de Status Normatizado (RN005)
                Text(
                    text = "Status Operacional (RN005)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ShipStatus.entries.forEach { st ->
                        val isSelected = status == st
                        FilterChip(
                            selected = isSelected,
                            onClick = { status = st },
                            label = { Text(st.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = st.color.copy(alpha = 0.25f),
                                selectedLabelColor = st.color
                            )
                        )
                    }
                }

                // Alertas instantâneos de RN001 / RN002
                if (liveOverlap || liveLowTideConflicts.isNotEmpty() || errorMessage != null) {
                    val warningText = buildString {
                        if (liveOverlap) append("• RN001: Conflito com outro navio neste berço.\n")
                        if (liveLowTideConflicts.isNotEmpty()) {
                            append("• RN002: Maré baixa bloqueada nos dias ${liveLowTideConflicts.joinToString(", ")}.\n")
                        }
                        if (errorMessage != null) append("• $errorMessage")
                    }.trim()

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = warningText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val ton = tonnageText.toIntOrNull() ?: 50000
                    val schedule = ShipSchedule(
                        id = existingSchedule?.id ?: "",
                        imoCode = imoCode.trim().ifBlank { "IMO-0000000" },
                        shipName = shipName.trim(),
                        dischargeCargo = dischargeCargo.trim().ifBlank { "Nenhum (Lastro)" },
                        loadCargo = loadCargo.trim().ifBlank { "Nenhum" },
                        tonnage = ton,
                        startDay = startDay,
                        endDay = endDay,
                        status = status,
                        berthId = selectedBerthId
                    )
                    val result = onSave(selectedBerthId, schedule)
                    if (result.isSuccess) {
                        onDismiss()
                    } else {
                        errorMessage = result.exceptionOrNull()?.message ?: "Erro ao salvar atracação."
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text("Salvar Atracação")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun DayStepper(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.clickable(onClick = onDecrement)
            ) {
                Text(
                    " - ",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "Dia %02d".format(value),
                modifier = Modifier.padding(horizontal = 10.dp),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyMedium
            )
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.clickable(onClick = onIncrement)
            ) {
                Text(
                    " + ",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
