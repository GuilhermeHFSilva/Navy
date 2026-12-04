package com.example.navy.data.local

import com.example.navy.data.model.AxisStatus
import com.example.navy.data.model.CargoCategory
import com.example.navy.data.model.HopperStatus
import com.example.navy.data.model.Locomotive
import com.example.navy.data.model.LocomotiveArrival
import com.example.navy.data.model.LocomotiveArrivalStatus
import com.example.navy.data.model.LocomotiveStatus
import com.example.navy.data.model.PeraSlot
import com.example.navy.data.model.PeraSlotStatus
import com.example.navy.data.model.RailAxis
import com.example.navy.data.model.RailGauge
import com.example.navy.data.model.SortingYard
import com.example.navy.data.model.SwitchPoint
import com.example.navy.data.model.SwitchPosition
import com.example.navy.data.model.TrainComposition
import com.example.navy.data.model.UnloadingHopper
import com.example.navy.data.model.Wagon
import com.example.navy.data.model.WagonCondition
import com.example.navy.data.model.WagonInspection
import com.example.navy.data.model.WagonType

/**
 * Massa de dados mocados do Módulo Ferroviário (FIPS / Pera / Serra).
 * Todos os dados são fictícios e determinísticos para testes visuais e unitários.
 */
object FipsRailDefaultData {

    // --- Moegas subterrâneas dos ramais (RF011) ---
    fun createHoppers(): List<UnloadingHopper> = listOf(
        UnloadingHopper("MOE-01", "Moega 01", "Terminal de Grãos Ponta da Praia", "Ramal Macuco", CargoCategory.GRANEIS_SOLIDOS_VEGETAIS, 1500, HopperStatus.DESCARREGANDO, "R-401", 0.62f),
        UnloadingHopper("MOE-02", "Moega 02", "Terminal de Grãos Ponta da Praia", "Ramal Macuco", CargoCategory.GRANEIS_SOLIDOS_VEGETAIS, 1500, HopperStatus.LIVRE),
        UnloadingHopper("MOE-03", "Moega 03", "Terminal de Açúcar Outeirinhos", "Ramal Outeirinhos", CargoCategory.ACUCAR, 1200, HopperStatus.LIVRE),
        UnloadingHopper("MOE-04", "Moega 04", "Terminal de Açúcar Outeirinhos", "Ramal Outeirinhos", CargoCategory.ACUCAR, 1200, HopperStatus.MANUTENCAO),
        UnloadingHopper("MOE-05", "Moega 05", "Terminal de Fertilizantes Paquetá", "Ramal Paquetá", CargoCategory.FERTILIZANTES, 900, HopperStatus.LIVRE),
        UnloadingHopper("MOE-06", "Moega 06", "Terminal de Celulose Valongo", "Ramal Valongo", CargoCategory.CELULOSE, 800, HopperStatus.DESCARREGANDO, "C-215", 0.28f)
    )

    /**
     * AMVs em árvore a partir da entrada da pera (AMV-01).
     * AMV-01 → (N) AMV-02 / (R) AMV-03; AMV-02 → MOE-01 / MOE-02; AMV-03 → AMV-04 / AMV-05;
     * AMV-04 → MOE-03 / MOE-04; AMV-05 → MOE-05 / MOE-06.
     */
    fun createSwitches(): List<SwitchPoint> = listOf(
        SwitchPoint("AMV-01", "AMV-01 Entrada da Pera", SwitchPosition.REVERSA, "AMV-02", "AMV-03"),
        SwitchPoint("AMV-02", "AMV-02 Ramal Macuco", SwitchPosition.NORMAL, "MOE-01", "MOE-02", isLocked = true),
        SwitchPoint("AMV-03", "AMV-03 Bifurcação Sul", SwitchPosition.NORMAL, "AMV-04", "AMV-05"),
        SwitchPoint("AMV-04", "AMV-04 Ramal Outeirinhos", SwitchPosition.NORMAL, "MOE-03", "MOE-04"),
        SwitchPoint("AMV-05", "AMV-05 Paquetá/Valongo", SwitchPosition.NORMAL, "MOE-05", "MOE-06")
    )

    // --- Locomotivas (RF013) ---
    fun createLocomotives(): List<Locomotive> = listOf(
        Locomotive("loc-01", "8101", "GE AC44i", "Operadora Malha Paulista", 4400, 4200, RailGauge.LARGA, LocomotiveStatus.OPERANDO, 310),
        Locomotive("loc-02", "8102", "GE AC44i", "Operadora Malha Paulista", 4400, 4200, RailGauge.LARGA, LocomotiveStatus.OPERANDO, 520),
        Locomotive("loc-03", "8117", "GE AC44i", "Operadora Malha Paulista", 4400, 4200, RailGauge.LARGA, LocomotiveStatus.DISPONIVEL, 140),
        Locomotive("loc-04", "8125", "GE AC44i", "Operadora Malha Paulista", 4400, 4200, RailGauge.LARGA, LocomotiveStatus.MANUTENCAO, 1980),
        Locomotive("loc-05", "9032", "GE Dash-9 C44-9W", "Operadora Malha Paulista", 4400, 4000, RailGauge.LARGA, LocomotiveStatus.OPERANDO, 860),
        Locomotive("loc-06", "9041", "GE Dash-9 C44-9W", "Operadora Malha Paulista", 4400, 4000, RailGauge.LARGA, LocomotiveStatus.DISPONIVEL, 75),
        Locomotive("loc-07", "3305", "EMD SD70ACe", "Operadora Serra Cremalheira", 4300, 4100, RailGauge.LARGA, LocomotiveStatus.OPERANDO, 410),
        Locomotive("loc-08", "3312", "EMD SD70ACe", "Operadora Serra Cremalheira", 4300, 4100, RailGauge.LARGA, LocomotiveStatus.INSPECAO, 1210),
        Locomotive("loc-09", "1201", "Stadler Rack (Cremalheira)", "Operadora Serra Cremalheira", 6800, 1100, RailGauge.LARGA, LocomotiveStatus.OPERANDO, 230),
        Locomotive("loc-10", "1202", "Stadler Rack (Cremalheira)", "Operadora Serra Cremalheira", 6800, 1100, RailGauge.LARGA, LocomotiveStatus.DISPONIVEL, 95),
        Locomotive("loc-11", "7710", "GE C30-7MP", "Operadora Corredor Centro", 3000, 2600, RailGauge.METRICA, LocomotiveStatus.OPERANDO, 640),
        Locomotive("loc-12", "7718", "GE C30-7MP", "Operadora Corredor Centro", 3000, 2600, RailGauge.METRICA, LocomotiveStatus.DISPONIVEL, 180),
        Locomotive("loc-13", "7724", "GE AC44i Métrica", "Operadora Corredor Centro", 4400, 3600, RailGauge.METRICA, LocomotiveStatus.MANUTENCAO, 2400),
        Locomotive("loc-14", "0021", "GE U20C Manobra", "FIPS Manobras", 2000, 1800, RailGauge.MISTA, LocomotiveStatus.OPERANDO, 330),
        Locomotive("loc-15", "0022", "GE U20C Manobra", "FIPS Manobras", 2000, 1800, RailGauge.MISTA, LocomotiveStatus.DISPONIVEL, 60)
    )

    // --- Vagões (RF014): 60 vagões determinísticos ---
    fun createWagons(): List<Wagon> {
        // (tipo, bitola, quantidade, prefixo numérico, operadora)
        val batches = listOf(
            WagonBatch(WagonType.HFT, RailGauge.LARGA, 24, 652000, "Operadora Malha Paulista"),
            WagonBatch(WagonType.GDT, RailGauge.LARGA, 8, 540000, "Operadora Malha Paulista"),
            WagonBatch(WagonType.FHT, RailGauge.LARGA, 8, 710000, "Operadora Serra Cremalheira"),
            WagonBatch(WagonType.HFT, RailGauge.METRICA, 10, 351000, "Operadora Corredor Centro"),
            WagonBatch(WagonType.TCT, RailGauge.METRICA, 5, 880000, "Operadora Corredor Centro"),
            WagonBatch(WagonType.PCT, RailGauge.LARGA, 5, 930000, "Operadora Malha Paulista")
        )
        var globalIndex = 0
        return batches.flatMap { batch ->
            (1..batch.count).map { i ->
                globalIndex++
                val number = batch.baseNumber + i * 17
                val checkDigit = (number.toString().sumOf { it.digitToInt() }) % 10
                // A cada 9 vagões, um é reprovado em freios; a cada 13, um tem escotilha restrita
                val inspection = WagonInspection(
                    brakesOk = globalIndex % 9 != 0,
                    wheelsetsOk = true,
                    couplersOk = globalIndex % 23 != 0,
                    hatchesOk = globalIndex % 13 != 0,
                    day = (globalIndex % 28) + 1,
                    notes = if (globalIndex % 9 == 0) "Sapata de freio desgastada além do limite." else ""
                )
                Wagon(
                    code = "${batch.type.code} %06d-%d".format(number, checkDigit),
                    type = batch.type,
                    gauge = batch.gauge,
                    tareTons = batch.type.defaultTareTons,
                    capacityTons = batch.type.defaultCapacityTons,
                    operator = batch.operator,
                    inspection = inspection
                )
            }
        }
    }

    /**
     * Composições iniciais (RF015). Os vagões são escolhidos entre os APTOS e compatíveis,
     * sem repetição, para não violar RN011/RN012/RN013 já na carga inicial.
     */
    fun createCompositions(wagons: List<Wagon> = createWagons()): List<TrainComposition> {
        val used = mutableSetOf<String>()
        fun pick(type: WagonType, gauge: RailGauge, count: Int): List<String> =
            wagons.filter { it.type == type && it.gauge == gauge && it.condition == WagonCondition.APTO && it.code !in used }
                .take(count)
                .map { it.code }
                .also { used += it }

        return listOf(
            TrainComposition("cmp-01", "R-401", "Soja em Grãos (exportação)", "axis-01", "MOE-01", listOf("loc-01", "loc-02"), pick(WagonType.HFT, RailGauge.LARGA, 12)),
            TrainComposition("cmp-02", "C-215", "Celulose fardada", "axis-02", "MOE-06", listOf("loc-07"), pick(WagonType.FHT, RailGauge.LARGA, 6)),
            TrainComposition("cmp-03", "R-417", "Fertilizantes (importação)", "axis-01", "MOE-05", listOf("loc-05"), pick(WagonType.GDT, RailGauge.LARGA, 5)),
            TrainComposition("cmp-04", "M-088", "Açúcar VHP", "axis-03", "MOE-03", listOf("loc-11"), pick(WagonType.HFT, RailGauge.METRICA, 6)),
            TrainComposition("cmp-05", "R-422", "Milho em Grãos", "axis-01", "MOE-02", emptyList(), emptyList())
        )
    }

    // --- Grade horária da pera (RF010): janelas sem conflito por moega (RN008) ---
    fun createPeraSlots(): List<PeraSlot> = listOf(
        PeraSlot("ps-01", "R-401", "cmp-01", "MOE-01", 6, 11, 12, PeraSlotStatus.EM_DESCARGA),
        PeraSlot("ps-02", "R-422", "cmp-05", "MOE-01", 13, 18, 40, PeraSlotStatus.PROGRAMADO),
        PeraSlot("ps-03", "R-409", null, "MOE-02", 2, 7, 60, PeraSlotStatus.CONCLUIDO),
        PeraSlot("ps-04", "M-088", "cmp-04", "MOE-03", 9, 13, 6, PeraSlotStatus.CONFIRMADO),
        PeraSlot("ps-05", "M-091", null, "MOE-03", 16, 21, 40, PeraSlotStatus.PROGRAMADO),
        PeraSlot("ps-06", "R-417", "cmp-03", "MOE-05", 10, 15, 5, PeraSlotStatus.CONFIRMADO),
        PeraSlot("ps-07", "C-215", "cmp-02", "MOE-06", 4, 10, 6, PeraSlotStatus.EM_DESCARGA),
        PeraSlot("ps-08", "C-219", null, "MOE-06", 18, 23, 30, PeraSlotStatus.PROGRAMADO)
    )

    // --- Eixos da Serra e pátios de triagem (RF012) ---
    fun createAxes(): List<RailAxis> = listOf(
        RailAxis("axis-01", "Eixo Malha Paulista", "Operadora Malha Paulista", "Planalto → Serra do Mar → Perequê → Pera FIPS", RailGauge.LARGA, 92, 1.8, 760, 34, 27, 6.5, AxisStatus.NORMAL),
        RailAxis("axis-02", "Eixo Cremalheira", "Operadora Serra Cremalheira", "Paranapiacaba → Raiz da Serra → Piaçaguera → Valongo", RailGauge.LARGA, 48, 10.4, 796, 18, 16, 4.0, AxisStatus.RESTRICAO),
        RailAxis("axis-03", "Eixo Corredor Centro", "Operadora Corredor Centro", "Corredor Centro → Paratinga → Conceiçãozinha (Guarujá)", RailGauge.METRICA, 110, 2.1, 720, 14, 9, 8.0, AxisStatus.NORMAL)
    )

    fun createYards(): List<SortingYard> = listOf(
        SortingYard("yard-01", "Pátio Perequê", "Margem Esquerda (Guarujá)", "axis-01", 14, 12, 480, 352, 7.5),
        SortingYard("yard-02", "Pátio Valongo", "Margem Direita (Santos)", "axis-02", 3, 8, 260, 231, 5.0),
        SortingYard("yard-03", "Pátio Paratinga", "Margem Direita (Santos)", "axis-03", 9, 10, 360, 140, 9.5),
        SortingYard("yard-04", "Pátio Conceiçãozinha", "Margem Esquerda (Guarujá)", "axis-03", 5, 6, 220, 98, 6.0),
        SortingYard("yard-05", "Pátio Piaçaguera", "Cubatão", "axis-02", 21, 9, 300, 276, 11.0),
        SortingYard("yard-06", "Pátio Raiz da Serra", "Cubatão", "axis-01", 28, 7, 240, 120, 4.5)
    )

    // --- Chegadas programadas de locomotivas (RF016), respeitando RN014/RN016 ---
    fun createLocomotiveArrivals(): List<LocomotiveArrival> = listOf(
        LocomotiveArrival("arr-01", "loc-01", "cmp-01", "yard-01", 1, 4, LocomotiveArrivalStatus.CHEGOU),
        LocomotiveArrival("arr-02", "loc-02", "cmp-01", "yard-01", 1, 4, LocomotiveArrivalStatus.CHEGOU),
        LocomotiveArrival("arr-03", "loc-07", "cmp-02", "yard-02", 1, 2, LocomotiveArrivalStatus.CHEGOU),
        LocomotiveArrival("arr-04", "loc-05", "cmp-03", "yard-01", 1, 8, LocomotiveArrivalStatus.EM_TRANSITO),
        LocomotiveArrival("arr-05", "loc-11", "cmp-04", "yard-03", 1, 7, LocomotiveArrivalStatus.ATRASADA, "Restrição de velocidade no km 64."),
        LocomotiveArrival("arr-06", "loc-03", "cmp-05", "yard-06", 1, 11, LocomotiveArrivalStatus.PREVISTA),
        LocomotiveArrival("arr-07", "loc-06", "cmp-05", "yard-06", 1, 11, LocomotiveArrivalStatus.PREVISTA),
        LocomotiveArrival("arr-08", "loc-09", null, "yard-05", 2, 6, LocomotiveArrivalStatus.PREVISTA, "Recolhimento para auxílio na cremalheira."),
        LocomotiveArrival("arr-09", "loc-12", null, "yard-04", 2, 14, LocomotiveArrivalStatus.PREVISTA),
        LocomotiveArrival("arr-10", "loc-01", null, "yard-01", 3, 5, LocomotiveArrivalStatus.PREVISTA),
        LocomotiveArrival("arr-11", "loc-10", null, "yard-05", 3, 20, LocomotiveArrivalStatus.PREVISTA),
        LocomotiveArrival("arr-12", "loc-07", null, "yard-02", 4, 9, LocomotiveArrivalStatus.PREVISTA),
        LocomotiveArrival("arr-13", "loc-14", null, "yard-03", 5, 6, LocomotiveArrivalStatus.PREVISTA),
        LocomotiveArrival("arr-14", "loc-05", null, "yard-01", 6, 16, LocomotiveArrivalStatus.PREVISTA)
    )

    private data class WagonBatch(
        val type: WagonType,
        val gauge: RailGauge,
        val count: Int,
        val baseNumber: Int,
        val operator: String
    )
}
