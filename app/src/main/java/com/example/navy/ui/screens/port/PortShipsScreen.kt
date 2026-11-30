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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.example.navy.data.model.RegisteredVessel
import com.example.navy.ui.components.ConfirmDeleteDialog
import java.text.NumberFormat
import java.util.Locale

@Composable
fun PortShipsScreen(
    vessels: List<RegisteredVessel>,
    onSaveVessel: (RegisteredVessel, String?) -> Result<String>,
    onDeleteVessel: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var editingVessel by remember { mutableStateOf<RegisteredVessel?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var deletingVessel by remember { mutableStateOf<RegisteredVessel?>(null) }
    val numFmt = remember { NumberFormat.getIntegerInstance(Locale("pt", "BR")) }

    val filtered = remember(vessels, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) vessels
        else vessels.filter {
            it.shipName.lowercase().contains(q) ||
                it.imoCode.lowercase().contains(q) ||
                it.vesselClass.lowercase().contains(q)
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
                        text = "Navios & Embarcações Registradas",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${vessels.size} navios com código IMO único (RN007)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(onClick = {
                    editingVessel = null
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
                placeholder = { Text("Buscar por nome do navio, IMO ou classe...") },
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

        items(filtered, key = { it.imoCode }) { vessel ->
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
                            text = vessel.shipName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${vessel.imoCode} • ${vessel.vesselClass} • Calado: ${vessel.maxDraft}m",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Padrão: ↓ ${vessel.defaultDischargeCargo} | ↑ ${vessel.defaultLoadCargo} (${numFmt.format(vessel.defaultTonnage)} t)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row {
                        IconButton(onClick = {
                            editingVessel = vessel
                            showForm = true
                        }) {
                            Icon(Icons.Default.Edit, contentDescription = "Editar", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { deletingVessel = vessel }) {
                            Icon(Icons.Default.Delete, contentDescription = "Excluir", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        VesselFormDialog(
            existing = editingVessel,
            onSave = { vessel ->
                val result = onSaveVessel(vessel, editingVessel?.imoCode)
                if (result.isSuccess) showForm = false
                result
            },
            onDismiss = { showForm = false }
        )
    }

    deletingVessel?.let { target ->
        ConfirmDeleteDialog(
            title = "Excluir Embarcação",
            message = "Remover ${target.shipName} (${target.imoCode}) do catálogo?",
            onConfirm = {
                onDeleteVessel(target.imoCode)
                deletingVessel = null
            },
            onDismiss = { deletingVessel = null }
        )
    }
}

@Composable
private fun VesselFormDialog(
    existing: RegisteredVessel?,
    onSave: (RegisteredVessel) -> Result<String>,
    onDismiss: () -> Unit
) {
    var imo by remember { mutableStateOf(existing?.imoCode ?: "IMO-9810999") }
    var name by remember { mutableStateOf(existing?.shipName ?: "") }
    var vesselClass by remember { mutableStateOf(existing?.vesselClass ?: "Panamax Graneleiro") }
    var draftText by remember { mutableStateOf((existing?.maxDraft ?: 14.2).toString()) }
    var tonnageText by remember { mutableStateOf((existing?.defaultTonnage ?: 60000).toString()) }
    var discharge by remember { mutableStateOf(existing?.defaultDischargeCargo ?: "Trigo Importação") }
    var load by remember { mutableStateOf(existing?.defaultLoadCargo ?: "Soja em Grãos") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Nova Embarcação" else "Editar Embarcação", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = imo,
                    onValueChange = { imo = it; errorMsg = null },
                    label = { Text("Código IMO (ex: IMO-9810999)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome do Navio") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = vesselClass,
                    onValueChange = { vesselClass = it },
                    label = { Text("Classe (Panamax, Conteiner...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draftText,
                        onValueChange = { draftText = it },
                        label = { Text("Calado (m)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tonnageText,
                        onValueChange = { tonnageText = it.filter(Char::isDigit) },
                        label = { Text("Tonelagem") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = discharge,
                    onValueChange = { discharge = it },
                    label = { Text("Descarga Padrão") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = load,
                    onValueChange = { load = it },
                    label = { Text("Carga Padrão") },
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
                    val res = onSave(
                        RegisteredVessel(
                            imoCode = imo.trim(),
                            shipName = name.trim().ifBlank { "MV Novo Navio" },
                            vesselClass = vesselClass.trim().ifBlank { "Graneleiro" },
                            maxDraft = draftText.replace(',', '.').toDoubleOrNull() ?: 14.0,
                            defaultTonnage = tonnageText.toIntOrNull() ?: 55000,
                            defaultDischargeCargo = discharge.trim().ifBlank { "Nenhum" },
                            defaultLoadCargo = load.trim().ifBlank { "Soja" }
                        )
                    )
                    if (res.isFailure) {
                        errorMsg = res.exceptionOrNull()?.message
                    }
                }
            ) { Text("Salvar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
