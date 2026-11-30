package com.example.navy.ui.navigation

/**
 * Rotas das telas do Módulo Marítimo (Lineup de Navios) e Configurações (RNF012).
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

    data object Settings : Screen(
        route = "settings",
        title = "Configurações & Modo Mockado",
        group = "Porto de Santos • SISTEMA"
    )
}
