package com.example.navy.ui.screens.port

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.navy.data.model.Berth
import com.example.navy.data.model.CargoCategory
import com.example.navy.data.model.PortCargoCatalogItem
import com.example.navy.ui.components.ConfirmDeleteDialog
import java.text.NumberFormat
import java.util.Locale

@Composable
fun PortCargosScreen(
    cargos: List<PortCargoCatalogItem>,
    berths: List<Berth>,
    onSaveCargo: (PortCargoCatalogItem, String?) -> Unit,
    onDeleteCargo: (String) -> Unit
) {
    var editingCargo by remember { mutableStateOf<PortCargoCatalogItem?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var deletingCargo by remember { mutableStateOf<PortCargoCatalogItem?>(null) }
    val numFmt = remember { NumberFormat.getIntegerInstance(Locale("pt", "BR")) }
    var search by remember { mutableStateOf("") }

    // `cargos` é uma SnapshotStateList mutada no lugar: toList() garante o recálculo após o CRUD.
    val snapshot = cargos.toList()
    val filtered = remember(snapshot, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) snapshot
        else snapshot.filter {
            it.productCode.lowercase().contains(q) ||
                it.name.lowercase().contains(q) ||
                it.operationType.lowercase().contains(q) ||
                it.category.displayName.lowercase().contains(q)
        }
    }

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
                        text = "Catálogo de Cargas Portuárias",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${cargos.size} tipos de mercadorias movimentadas",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(onClick = {
                    editingCargo = null
                    showForm = true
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
                placeholder = { Text("Buscar por código, mercadoria, operação ou categoria...") },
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

        items(filtered, key = { it.productCode }) { item ->
            val compatibleBerths = berths.filter { it.category == item.category }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${item.productCode} • ${item.operationType} • Prancha Média: ${numFmt.format(item.avgDailyRate)} t/dia",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = item.category.color.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = item.category.displayName,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = item.category.color
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Berços/Píeres compatíveis: ${compatibleBerths.size}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (compatibleBerths.isNotEmpty()) {
                            Text(
                                text = compatibleBerths.joinToString(" • ") { it.name },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row {
                        IconButton(onClick = {
                            editingCargo = item
                            showForm = true
                        }) {
                            Icon(Icons.Default.Edit, contentDescription = "Editar", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { deletingCargo = item }) {
                            Icon(Icons.Default.Delete, contentDescription = "Excluir", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        CargoFormDialog(
            existing = editingCargo,
            onSave = {
                onSaveCargo(it, editingCargo?.productCode)
                showForm = false
            },
            onDismiss = { showForm = false }
        )
    }

    deletingCargo?.let { target ->
        ConfirmDeleteDialog(
            title = "Excluir Perfil de Carga",
            message = "Remover ${target.name} (${target.productCode})?",
            onConfirm = {
                onDeleteCargo(target.productCode)
                deletingCargo = null
            },
            onDismiss = { deletingCargo = null }
        )
    }
}

@Composable
private fun CargoFormDialog(
    existing: PortCargoCatalogItem?,
    onSave: (PortCargoCatalogItem) -> Unit,
    onDismiss: () -> Unit
) {
    var code by remember { mutableStateOf(existing?.productCode ?: "CRG-16") }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var operationType by remember { mutableStateOf(existing?.operationType ?: "Descarga & Carga") }
    var rateText by remember { mutableStateOf((existing?.avgDailyRate ?: 20000).toString()) }
    var category by remember { mutableStateOf(existing?.category ?: CargoCategory.GRANEIS_SOLIDOS_VEGETAIS) }
    var menuExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Novo Perfil de Carga" else "Editar Perfil de Carga", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Código (ex: CRG-16)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Descrição da Mercadoria") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = operationType,
                    onValueChange = { operationType = it },
                    label = { Text("Operação (Descarga / Carga)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it.filter(Char::isDigit) },
                    label = { Text("Taxa Nominal (t/dia)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Box {
                    OutlinedTextField(
                        value = category.displayName,
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        label = { Text("Categoria") },
                        trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(modifier = Modifier.matchParentSize().clickable { menuExpanded = true })
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        modifier = Modifier.heightIn(max = 260.dp)
                    ) {
                        CargoCategory.entries.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.displayName) },
                                onClick = {
                                    category = cat
                                    menuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        PortCargoCatalogItem(
                            productCode = code.trim().ifBlank { "CRG-99" },
                            name = name.trim().ifBlank { "Carga Portuária" },
                            operationType = operationType.trim().ifBlank { "Descarga & Carga" },
                            avgDailyRate = rateText.toIntOrNull() ?: 20000,
                            category = category
                        )
                    )
                }
            ) { Text("Salvar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
