package com.example.navy.ui.screens.settings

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.example.navy.data.remote.ApiConnectionState
import com.example.navy.data.remote.normalizeBaseUrl
import com.example.navy.ui.components.ApiStatusIndicator
import com.example.navy.ui.theme.MockBadgeAmber

@Composable
fun SettingsScreen(
    isDarkTheme: Boolean,
    serverBaseUrl: String,
    apiConnectionState: ApiConnectionState,
    berthsCount: Int,
    arrivalsCount: Int,
    vesselsCount: Int,
    onToggleDarkTheme: (Boolean) -> Unit,
    onSaveServerUrl: (String) -> Result<String>,
    onTestConnection: (String) -> Unit,
    onReloadMockData: () -> Unit
) {
    var urlInput by remember(serverBaseUrl) { mutableStateOf(serverBaseUrl) }
    val urlError = normalizeBaseUrl(urlInput).exceptionOrNull()?.message

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Configurações do Sistema",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Entrega 1 • Front-end Mobile com Dados Mocados em Memória",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Modo Escuro (Navy Dark)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.DarkMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Modo Escuro (Navy Dark)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Tema marítimo escuro ativado por padrão para conforto operacional.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = isDarkTheme,
                        onCheckedChange = onToggleDarkTheme
                    )
                }
            }
        }

        // Status dos Dados Mocados
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MockBadgeAmber.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "Dados operacionais mocados em memória",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MockBadgeAmber
                        )
                    }

                    Text(
                        text = "• $berthsCount berços portuários carregados\n" +
                            "• $arrivalsCount atracações iniciais distribuídas no Lineup\n" +
                            "• $vesselsCount navios mercantes com código IMO único\n" +
                            "• 3 tábuas de marés (1.440 leituras de 30 min cada)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = onReloadMockData,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Restaurar Dados Mocados Originais")
                    }
                }
            }
        }

        // RF002 — Endereço da API REST e teste de conexão
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Endereço da API REST",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Usado para configuração e teste de conexão; os cadastros continuam locais.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("URL Base") },
                        singleLine = true,
                        isError = urlError != null,
                        supportingText = urlError?.let { { Text(it) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { urlInput = "http://10.0.2.2:8080" },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Emulador")
                        }
                        OutlinedButton(
                            onClick = { urlInput = "http://localhost:8080" },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Local (ADB)")
                        }
                    }

                    Spacer(Modifier.height(2.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onSaveServerUrl(urlInput) },
                            enabled = urlError == null,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Salvar")
                        }
                        Button(
                            onClick = { onTestConnection(urlInput) },
                            enabled = urlError == null && apiConnectionState != ApiConnectionState.Testing,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Testar Conexão")
                        }
                    }

                    ApiStatusIndicator(state = apiConnectionState)
                    Text(
                        text = when (apiConnectionState) {
                            ApiConnectionState.NotTested -> "Endereço salvo: $serverBaseUrl"
                            ApiConnectionState.Testing -> "Testando $serverBaseUrl"
                            is ApiConnectionState.Online ->
                                "$serverBaseUrl respondeu HTTP ${apiConnectionState.httpCode} em ${apiConnectionState.latencyMs} ms"
                            is ApiConnectionState.Offline -> "$serverBaseUrl: ${apiConnectionState.reason}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
