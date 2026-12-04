package com.example.navy.ui.navigation

/**
 * Rotas das telas dos Módulos Marítimo (Lineup de Navios), Ferroviário (FIPS) e Configurações (RNF012).
 */
sealed class Screen(
    val route: String,
    val title: String,
    val group: String
) {
    data object Lineup : Screen(
        route = "lineup",
        title = "Lineup Portuário (60 Berços)",
        group = "Porto de Santos • PORTOS"
    )

    data object PortBerths : Screen(
        route = "port_berths",
        title = "Cadastro e Gestão de Berços",
        group = "Porto de Santos • PORTOS"
    )

    data object PortCargos : Screen(
        route = "port_cargos",
        title = "Catálogo de Perfis de Carga",
        group = "Porto de Santos • PORTOS"
    )

    data object PortShips : Screen(
        route = "port_ships",
        title = "Catálogo de Navios e Embarcações",
        group = "Porto de Santos • PORTOS"
    )

    data object PortTides : Screen(
        route = "port_tides",
        title = "Tábua de Marés e Restrições",
        group = "Porto de Santos • PORTOS"
    )

    data object PortArrivals : Screen(
        route = "port_arrivals",
        title = "Programação de Atracações",
        group = "Porto de Santos • PORTOS"
    )

    // --- Módulo Ferroviário (RF010..RF016) ---
    data object RailPera : Screen(
        route = "rail_pera",
        title = "Pera Ferroviária FIPS e Grade Horária",
        group = "Porto de Santos • FERROVIA"
    )

    data object RailBranches : Screen(
        route = "rail_branches",
        title = "Moegas Subterrâneas e Chaves AMV",
        group = "Porto de Santos • FERROVIA"
    )

    data object RailAxes : Screen(
        route = "rail_axes",
        title = "Eixos da Serra e Pátios de Triagem",
        group = "Porto de Santos • FERROVIA"
    )

    data object RailLocomotives : Screen(
        route = "rail_locomotives",
        title = "Cadastro e Gestão de Locomotivas",
        group = "Porto de Santos • FERROVIA"
    )

    data object RailAllocation : Screen(
        route = "rail_allocation",
        title = "Alocação de Vagões em Composições",
        group = "Porto de Santos • FERROVIA"
    )

    data object RailArrivals : Screen(
        route = "rail_arrivals",
        title = "Programação de Chegada de Locomotivas",
        group = "Porto de Santos • FERROVIA"
    )

    data object Settings : Screen(
        route = "settings",
        title = "Configurações & Modo Mockado",
        group = "Porto de Santos • SISTEMA"
    )
}
