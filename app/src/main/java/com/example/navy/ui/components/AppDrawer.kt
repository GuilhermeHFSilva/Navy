package com.example.navy.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AltRoute
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.Commute
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Water
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.navy.data.remote.ApiConnectionState
import com.example.navy.ui.navigation.Screen

@Composable
fun AppDrawerContent(
    currentScreen: Screen,
    berthsCount: Int,
    arrivalsCount: Int,
    locomotivesCount: Int,
    compositionsCount: Int,
    locomotiveArrivalsCount: Int,
    apiConnectionState: ApiConnectionState,
    onSelectScreen: (Screen) -> Unit
) {
    val portItems = listOf(
        DrawerNavItem(Screen.Lineup, "Lineup (60 Berços)", Icons.Default.CalendarMonth, "$berthsCount berços"),
        DrawerNavItem(Screen.PortBerths, "Berços", Icons.Default.Anchor, "$berthsCount"),
        DrawerNavItem(Screen.PortCargos, "Cargas", Icons.Default.Inventory2, null),
        DrawerNavItem(Screen.PortShips, "Navios", Icons.Default.DirectionsBoat, null),
        DrawerNavItem(Screen.PortTides, "Marés", Icons.Default.Water, "30 min"),
        DrawerNavItem(Screen.PortArrivals, "Atracações", Icons.Default.Schedule, "$arrivalsCount")
    )
    // Módulo Ferroviário (RF010..RF016)
    val railItems = listOf(
        DrawerNavItem(Screen.RailPera, "Pera FIPS (Grade Horária)", Icons.Default.Loop, "24 h"),
        DrawerNavItem(Screen.RailBranches, "Moegas e AMVs", Icons.Default.AltRoute, null),
        DrawerNavItem(Screen.RailAxes, "Eixos da Serra e Pátios", Icons.Default.Terrain, null),
        DrawerNavItem(Screen.RailLocomotives, "Locomotivas", Icons.Default.Train, "$locomotivesCount"),
        DrawerNavItem(Screen.RailAllocation, "Composições e Vagões", Icons.Default.ViewModule, "$compositionsCount"),
        DrawerNavItem(Screen.RailArrivals, "Chegada de Locomotivas", Icons.Default.Commute, "$locomotiveArrivalsCount")
    )

    ModalDrawerSheet(
        modifier = Modifier
            .width(300.dp)
            .fillMaxHeight(),
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        drawerContentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp)
        ) {
            // Cabeçalho Navy Marítimo
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 18.dp, vertical = 20.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "PORTO DE SANTOS",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "APS • NAVY",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Gêmeo Digital de Santos",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Módulos Marítimo e Ferroviário",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

                // RF001 — Indicador de API; o toque abre as Configurações
                ApiStatusIndicator(
                    state = apiConnectionState,
                    onClick = { onSelectScreen(Screen.Settings) }
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Fonte de dados: mocados em memória",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "PORTOS • LINEUP MARÍTIMO",
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            portItems.forEach { item ->
                DrawerItemRow(item = item, selected = currentScreen == item.screen, onSelectScreen = onSelectScreen)
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "FERROVIA • FIPS & SERRA",
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            railItems.forEach { item ->
                DrawerItemRow(item = item, selected = currentScreen == item.screen, onSelectScreen = onSelectScreen)
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "PRÓXIMAS ENTREGAS",
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "• Rodovia 180 Docas",
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
            )

            Spacer(modifier = Modifier.weight(1f, fill = true))
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            NavigationDrawerItem(
                icon = { Icon(Icons.Default.Settings, contentDescription = "Configurações") },
                label = { Text("Configurações & Modo Mock") },
                selected = currentScreen == Screen.Settings,
                onClick = { onSelectScreen(Screen.Settings) },
                modifier = Modifier.padding(horizontal = 12.dp),
                colors = NavigationDrawerItemDefaults.colors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}

/** Item de navegação da gaveta com badge opcional à direita. */
@Composable
private fun DrawerItemRow(
    item: DrawerNavItem,
    selected: Boolean,
    onSelectScreen: (Screen) -> Unit
) {
    NavigationDrawerItem(
        icon = { Icon(item.icon, contentDescription = item.label) },
        label = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(item.label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                if (item.badge != null) {
                    Text(
                        text = item.badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        selected = selected,
        onClick = { onSelectScreen(item.screen) },
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
            selectedIconColor = MaterialTheme.colorScheme.primary,
            selectedTextColor = MaterialTheme.colorScheme.primary,
            unselectedContainerColor = Color.Transparent,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurface
        )
    )
}

private data class DrawerNavItem(
    val screen: Screen,
    val label: String,
    val icon: ImageVector,
    val badge: String?
)
