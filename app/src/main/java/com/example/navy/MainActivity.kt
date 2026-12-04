package com.example.navy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.navy.data.local.SharedPreferencesServerSettingsStore
import com.example.navy.data.remote.ApiConnectionState
import com.example.navy.ui.MainViewModel
import com.example.navy.ui.RailViewModel
import com.example.navy.ui.components.AppDrawerContent
import com.example.navy.ui.navigation.Screen
import com.example.navy.ui.screens.port.LineupScreen
import com.example.navy.ui.screens.port.PortArrivalsScreen
import com.example.navy.ui.screens.port.PortBerthsScreen
import com.example.navy.ui.screens.port.PortCargosScreen
import com.example.navy.ui.screens.port.PortShipsScreen
import com.example.navy.ui.screens.port.PortTidesScreen
import com.example.navy.ui.screens.rail.RailAllocationScreen
import com.example.navy.ui.screens.rail.RailArrivalsScreen
import com.example.navy.ui.screens.rail.RailAxesScreen
import com.example.navy.ui.screens.rail.RailBranchesScreen
import com.example.navy.ui.screens.rail.RailLocomotivesScreen
import com.example.navy.ui.screens.rail.RailPeraScreen
import com.example.navy.ui.screens.settings.SettingsScreen
import com.example.navy.ui.theme.NavyTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel(
                factory = viewModelFactory {
                    initializer { MainViewModel(SharedPreferencesServerSettingsStore(applicationContext)) }
                }
            )
            // Módulo Ferroviário com estado próprio (construtor sem argumentos)
            val railViewModel: RailViewModel = viewModel()
            NavyTheme(darkTheme = viewModel.isDarkTheme) {
                NavyLineupApp(viewModel = viewModel, railViewModel = railViewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NavyLineupApp(viewModel: MainViewModel, railViewModel: RailViewModel) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Teste inicial para o indicador abrir com o estado real; não repete na recriação da Activity.
    LaunchedEffect(Unit) {
        if (viewModel.apiConnectionState == ApiConnectionState.NotTested) {
            viewModel.testConnection(announce = false)
        }
    }

    val message = viewModel.snackbarMessage
    LaunchedEffect(message) {
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbar()
        }
    }

    // Mensagens do Módulo Ferroviário compartilham o mesmo SnackbarHost
    val railMessage = railViewModel.snackbarMessage
    LaunchedEffect(railMessage) {
        if (railMessage != null) {
            snackbarHostState.showSnackbar(railMessage)
            railViewModel.clearSnackbar()
        }
    }

    // Recarrega as duas massas mocadas (marítima e ferroviária)
    val reloadAllMockData = {
        viewModel.loadMockData(showFeedback = true)
        railViewModel.loadMockData(showFeedback = false)
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AppDrawerContent(
                currentScreen = viewModel.currentScreen,
                berthsCount = viewModel.berths.size,
                arrivalsCount = viewModel.allArrivals.size,
                locomotivesCount = railViewModel.locomotives.size,
                compositionsCount = railViewModel.compositions.size,
                locomotiveArrivalsCount = railViewModel.locomotiveArrivals.size,
                apiConnectionState = viewModel.apiConnectionState,
                onSelectScreen = { screen ->
                    viewModel.navigateTo(screen)
                    scope.launch { drawerState.close() }
                }
            )
        }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                        navigationIconContentColor = MaterialTheme.colorScheme.primary,
                        actionIconContentColor = MaterialTheme.colorScheme.primary
                    ),
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Abrir menu lateral")
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = viewModel.currentScreen.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = viewModel.currentScreen.group,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = reloadAllMockData) {
                            Icon(Icons.Default.Refresh, contentDescription = "Recarregar dados mocados")
                        }
                    }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (viewModel.currentScreen) {
                    Screen.Lineup -> LineupScreen(
                        allBerths = viewModel.berths,
                        filteredBerths = viewModel.filteredBerths,
                        vessels = viewModel.vessels,
                        tideTables = viewModel.tideTables,
                        activeTideTable = viewModel.activeTideTable,
                        searchQuery = viewModel.searchQuery,
                        selectedCategory = viewModel.selectedCategory,
                        currentPage = viewModel.currentPage,
                        onSearchChange = viewModel::updateSearchQuery,
                        onCategorySelect = viewModel::selectCategoryFilter,
                        onSelectTideTable = viewModel::selectTideTable,
                        onPageChange = viewModel::setPage,
                        onAddOrUpdateShip = viewModel::addOrUpdateShip,
                        onMoveOrResizeShip = viewModel::moveOrResizeShip,
                        onDeleteShip = viewModel::deleteShip,
                        onNavigateToBerths = { viewModel.navigateTo(Screen.PortBerths) },
                        onShowFeedback = viewModel::postFeedback
                    )

                    Screen.PortBerths -> PortBerthsScreen(
                        berths = viewModel.berths,
                        onSaveBerth = viewModel::addOrUpdateBerth,
                        onDeleteBerth = viewModel::deleteBerth
                    )

                    Screen.PortCargos -> PortCargosScreen(
                        cargos = viewModel.portCargos,
                        berths = viewModel.berths,
                        onSaveCargo = viewModel::addOrUpdatePortCargo,
                        onDeleteCargo = viewModel::deletePortCargo
                    )

                    Screen.PortShips -> PortShipsScreen(
                        vessels = viewModel.vessels,
                        onSaveVessel = viewModel::addOrUpdateVessel,
                        onDeleteVessel = viewModel::deleteVessel
                    )

                    Screen.PortTides -> PortTidesScreen(
                        tideTables = viewModel.tideTables,
                        activeTideTable = viewModel.activeTideTable,
                        onSelectTideTable = viewModel::selectTideTable
                    )

                    Screen.PortArrivals -> PortArrivalsScreen(
                        arrivals = viewModel.allArrivals,
                        berths = viewModel.berths,
                        vessels = viewModel.vessels,
                        activeTideTable = viewModel.activeTideTable,
                        onAddOrUpdateShip = viewModel::addOrUpdateShip,
                        onDeleteShip = viewModel::deleteShip
                    )

                    // --- Módulo Ferroviário (RF010..RF016) ---
                    Screen.RailPera -> RailPeraScreen(
                        slots = railViewModel.peraSlots,
                        hoppers = railViewModel.hoppers,
                        switches = railViewModel.switches,
                        compositions = railViewModel.compositions,
                        onSaveSlot = railViewModel::savePeraSlot,
                        onDeleteSlot = railViewModel::deletePeraSlot,
                        onNavigateToBranches = { viewModel.navigateTo(Screen.RailBranches) }
                    )

                    Screen.RailBranches -> RailBranchesScreen(
                        hoppers = railViewModel.hoppers,
                        switches = railViewModel.switches,
                        slots = railViewModel.peraSlots,
                        onToggleSwitch = railViewModel::toggleSwitch,
                        onSetSwitchLock = railViewModel::setSwitchLock,
                        onSetHopperStatus = railViewModel::setHopperStatus,
                        onShowFeedback = railViewModel::postFeedback
                    )

                    Screen.RailAxes -> RailAxesScreen(
                        axes = railViewModel.axes,
                        yards = railViewModel.yards,
                        arrivals = railViewModel.locomotiveArrivals,
                        onCycleAxisStatus = railViewModel::cycleAxisStatus,
                        onAdjustYardWagons = railViewModel::adjustYardWagons,
                        onShowFeedback = railViewModel::postFeedback
                    )

                    Screen.RailLocomotives -> RailLocomotivesScreen(
                        locomotives = railViewModel.locomotives,
                        compositions = railViewModel.compositions,
                        arrivals = railViewModel.locomotiveArrivals,
                        onSaveLocomotive = railViewModel::saveLocomotive,
                        onDeleteLocomotive = railViewModel::deleteLocomotive
                    )

                    Screen.RailAllocation -> RailAllocationScreen(
                        compositions = railViewModel.compositions,
                        wagons = railViewModel.wagons,
                        locomotives = railViewModel.locomotives,
                        axes = railViewModel.axes,
                        hoppers = railViewModel.hoppers,
                        availableWagonsFor = railViewModel::availableWagonsFor,
                        onSaveComposition = railViewModel::saveComposition,
                        onDeleteComposition = railViewModel::deleteComposition,
                        onAllocateWagon = railViewModel::allocateWagon,
                        onReleaseWagon = railViewModel::releaseWagon,
                        onSaveWagon = railViewModel::saveWagon,
                        onInspectWagon = railViewModel::inspectWagon,
                        onDeleteWagon = railViewModel::deleteWagon,
                        onShowFeedback = railViewModel::postFeedback
                    )

                    Screen.RailArrivals -> RailArrivalsScreen(
                        arrivals = railViewModel.locomotiveArrivals,
                        locomotives = railViewModel.locomotives,
                        compositions = railViewModel.compositions,
                        yards = railViewModel.yards,
                        onSaveArrival = railViewModel::saveLocomotiveArrival,
                        onUpdateStatus = railViewModel::updateArrivalStatus,
                        onDeleteArrival = railViewModel::deleteLocomotiveArrival
                    )

                    Screen.Settings -> SettingsScreen(
                        isDarkTheme = viewModel.isDarkTheme,
                        serverBaseUrl = viewModel.serverBaseUrl,
                        apiConnectionState = viewModel.apiConnectionState,
                        berthsCount = viewModel.berths.size,
                        arrivalsCount = viewModel.allArrivals.size,
                        vesselsCount = viewModel.vessels.size,
                        onToggleDarkTheme = viewModel::toggleDarkTheme,
                        onSaveServerUrl = viewModel::saveServerUrl,
                        onTestConnection = { viewModel.testConnection(it) },
                        onReloadMockData = reloadAllMockData
                    )
                }
            }
        }
    }
}
