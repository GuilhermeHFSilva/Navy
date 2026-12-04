package com.example.navy.ui.screens.port

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.navy.data.model.ArrivalEntry
import com.example.navy.data.model.Berth
import com.example.navy.data.model.RegisteredVessel
import com.example.navy.data.model.ShipSchedule
import com.example.navy.data.model.ShipStatus
import com.example.navy.data.model.TideTable
import com.example.navy.ui.components.ConfirmDeleteDialog
import com.example.navy.ui.components.ShipMooringDialog
import java.text.NumberFormat
import java.util.Locale

@Composable
fun PortArrivalsScreen(
    arrivals: List<ArrivalEntry>,
    berths: List<Berth>,
    vessels: List<RegisteredVessel>,
    activeTideTable: TideTable?,
    onAddOrUpdateShip: (String, ShipSchedule) -> Result<String>,
    onDeleteShip: (String, String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    // RF009 — Filtro por status normatizado (RN005); null = todos
    var statusFilter by remember { mutableStateOf<ShipStatus?>(null) }
    var showMooringDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<ArrivalEntry?>(null) }
    var deletingEntry by remember { mutableStateOf<ArrivalEntry?>(null) }
    val numFmt = remember { NumberFormat.getIntegerInstance(Locale("pt", "BR")) }

    val filtered = remember(arrivals, search, statusFilter) {
        val q = search.trim().lowercase()
        arrivals.filter {
            val matchesStatus = statusFilter == null || it.schedule.status == statusFilter
            val matchesQuery = q.isEmpty() ||
                it.schedule.shipName.lowercase().contains(q) ||
                it.schedule.imoCode.lowercase().contains(q) ||
                it.berth.name.lowercase().contains(q) ||
                it.schedule.dischargeCargo.lowercase().contains(q) ||
                it.schedule.loadCargo.lowercase().contains(q)
            matchesStatus && matchesQuery
        }
    }
    // KPIs consolidados da programação filtrada
    val totalTonnage = filtered.sumOf { it.schedule.tonnage.toLong() }
    val totalShipDays = filtered.sumOf { it.schedule.durationDays }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Programação Geral de Atracações",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${arrivals.size} navios programados nos ${berths.size} berços (sincronizado com Lineup)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(onClick = {
                    editingEntry = null
                    showMooringDialog = true
                }) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Novo")
                }
            }
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Buscar navio, IMO, berço ou carga...") },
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

        // KPIs da programação (reagem à busca e ao filtro de status)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ArrivalKpi("Atracações", "${filtered.size}", Modifier.weight(1f))
                ArrivalKpi("Toneladas", numFmt.format(totalTonnage), Modifier.weight(1f))
                ArrivalKpi("Navio-dias", "$totalShipDays", Modifier.weight(1f))
            }
        }

        // Filtro por status normatizado (RN005)
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                        label = { Text("Todos (${arrivals.size})") }
                    )
                }
                items(ShipStatus.entries) { status ->
                    val count = arrivals.count { it.schedule.status == status }
                    FilterChip(
                        selected = statusFilter == status,
                        onClick = { statusFilter = if (statusFilter == status) null else status },
                        label = { Text("${status.label} ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = status.color.copy(alpha = 0.22f),
                            selectedLabelColor = status.color
                        )
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Text(
                    text = "Nenhuma atracação encontrada para os filtros atuais.",
                    modifier = Modifier.padding(vertical = 24.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(filtered, key = { it.schedule.id }) { entry ->
            val sch = entry.schedule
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.DirectionsBoat,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = sch.shipName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Local: ${entry.berth.name} (${entry.berth.sectorName})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Período: Dia ${sch.startDay} ao Dia ${sch.endDay} (${sch.durationDays} dias) • ${sch.imoCode}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "↓ Descarga: ${sch.dischargeCargo} | ↑ Carga: ${sch.loadCargo} (${numFmt.format(sch.tonnage)} t)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = sch.status.color.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, sch.status.color.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = sch.status.label,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = sch.status.color
                            )
                        }
                    }

                    Row {
                        IconButton(onClick = {
                            editingEntry = entry
                            showMooringDialog = true
                        }) {
                            Icon(Icons.Default.Edit, contentDescription = "Editar", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { deletingEntry = entry }) {
                            Icon(Icons.Default.Delete, contentDescription = "Excluir", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showMooringDialog && berths.isNotEmpty()) {
        ShipMooringDialog(
            berths = berths,
            vessels = vessels,
            activeTideTable = activeTideTable,
            initialBerthId = editingEntry?.berth?.id ?: berths.first().id,
            initialStartDay = editingEntry?.schedule?.startDay ?: 1,
            existingSchedule = editingEntry?.schedule,
            onSave = onAddOrUpdateShip,
            onDelete = onDeleteShip,
            onDismiss = { showMooringDialog = false }
        )
    }

    deletingEntry?.let { target ->
        ConfirmDeleteDialog(
            title = "Excluir Atracação",
            message = "Remover a programação de ${target.schedule.shipName} no ${target.berth.name}?",
            onConfirm = {
                onDeleteShip(target.berth.id, target.schedule.id)
                deletingEntry = null
            },
            onDismiss = { deletingEntry = null }
        )
    }
}

/** Cartão compacto de indicador (KPI) da Programação Geral de Atracações. */
@Composable
private fun ArrivalKpi(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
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
