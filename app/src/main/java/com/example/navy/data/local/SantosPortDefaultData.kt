package com.example.navy.data.local

import com.example.navy.data.model.Berth
import com.example.navy.data.model.CargoCategory
import com.example.navy.data.model.PortCargoCatalogItem
import com.example.navy.data.model.RegisteredVessel
import com.example.navy.data.model.ShipSchedule
import com.example.navy.data.model.ShipStatus
import com.example.navy.data.model.TideDaySummary
import com.example.navy.data.model.TideMeasurement
import com.example.navy.data.model.TideTable
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Fonte de dados mocados de contingência e demonstração do Porto de Santos (APS).
 * Simula os 60 berços, tábuas de marés (30 min), catálogo de cargas e navios mercantes.
 */
object SantosPortDefaultData {

    fun createTideTables(): List<TideTable> {
        return listOf(
            buildTideTable(
                id = "tide-nov-2026",
                monthKey = "2026-11",
                displayName = "Novembro / 2026",
                isActive = true,
                lowTideBlockedDays = setOf(12, 23, 30),
                phaseShift = 0.0
            ),
            buildTideTable(
                id = "tide-jun-2026",
                monthKey = "2026-06",
                displayName = "Junho / 2026",
                isActive = false,
                lowTideBlockedDays = setOf(7, 18, 28),
                phaseShift = 1.2
            ),
            buildTideTable(
                id = "tide-set-2026",
                monthKey = "2026-09",
                displayName = "Setembro / 2026",
                isActive = false,
                lowTideBlockedDays = setOf(5, 16, 26),
                phaseShift = 2.4
            )
        )
    }

    private fun buildTideTable(
        id: String,
        monthKey: String,
        displayName: String,
        isActive: Boolean,
        lowTideBlockedDays: Set<Int>,
        phaseShift: Double
    ): TideTable {
        val days = (1..30).map { day ->
            val isLowDay = day in lowTideBlockedDays
            val measurements = (0 until 48).map { slot ->
                // Maré semidiurna (~2 ciclos por dia) + modulação lunar de sizígia/quadratura
                val angle = (slot / 48.0) * 4.0 * PI + day * 0.42 + phaseShift
                val rawHeight = if (isLowDay) {
                    0.52 + 0.18 * sin(angle) + 0.04 * sin(angle * 2.0)
                } else {
                    1.38 + 0.42 * sin(angle) + 0.12 * sin(day * 0.3 + phaseShift)
                }
                val rounded = ((rawHeight.coerceIn(0.18, 1.98)) * 100.0).roundToInt() / 100.0
                TideMeasurement(dayNumber = day, timeSlot = slot, height = rounded)
            }
            val minH = measurements.minOf { it.height }
            val maxH = measurements.maxOf { it.height }
            TideDaySummary(
                dayNumber = day,
                minHeight = minH,
                maxHeight = maxH,
                isLowTideBlocked = isLowDay,
                measurements = measurements
            )
        }
        return TideTable(
            id = id,
            monthKey = monthKey,
            displayName = displayName,
            isActive = isActive,
            days = days
        )
    }

    fun createPortCargos(): List<PortCargoCatalogItem> = listOf(
        PortCargoCatalogItem("CRG-01", "Soja em Grãos (Exportação)", "Descarga & Carga", 28000, CargoCategory.GRANEIS_SOLIDOS_VEGETAIS),
        PortCargoCatalogItem("CRG-02", "Milho Granel Exportação", "Descarga & Carga", 26000, CargoCategory.GRANEIS_SOLIDOS_VEGETAIS),
        PortCargoCatalogItem("CRG-03", "Açúcar VHP / Cristal", "Descarga & Carga", 22000, CargoCategory.ACUCAR),
        PortCargoCatalogItem("CRG-04", "Trigo & Malte Importado", "Descarga", 18000, CargoCategory.GRANEIS_SOLIDOS_VEGETAIS),
        PortCargoCatalogItem("CRG-05", "Cloreto de Potássio / MAP", "Descarga", 16500, CargoCategory.FERTILIZANTES),
        PortCargoCatalogItem("CRG-06", "Farelo de Soja Peletizado", "Carga", 24000, CargoCategory.GRANEIS_SOLIDOS_VEGETAIS),
        PortCargoCatalogItem("CRG-07", "Contêineres Full / Reefer (TEUs)", "Descarga & Carga", 32000, CargoCategory.CONTEINERES),
        PortCargoCatalogItem("CRG-08", "Celulose Fibra Curta (Fardos)", "Carga", 20000, CargoCategory.CELULOSE),
        PortCargoCatalogItem("CRG-09", "Diesel S10 / Gasolina / Químicos", "Descarga & Carga", 19000, CargoCategory.LIQUIDOS_GRANEL),
        PortCargoCatalogItem("CRG-10", "Suco de Laranja Concentrado (FCOJ)", "Carga", 14000, CargoCategory.SUCOS_CITRICOS),
        PortCargoCatalogItem("CRG-11", "Bobinas, Chapas e Siderúrgicos", "Descarga & Carga", 15000, CargoCategory.SIDERURGICOS),
        PortCargoCatalogItem("CRG-12", "Veículos Automotores & Máquinas (Ro-Ro)", "Descarga & Carga", 12000, CargoCategory.CARGA_GERAL_RORO),
        PortCargoCatalogItem("CRG-13", "Carga de Projeto & Multicargas", "Descarga & Carga", 11000, CargoCategory.CARGA_GERAL_RORO),
        PortCargoCatalogItem("CRG-14", "Bagagem & Suprimento Cruzeiros", "Embarque / Desembarque", 8500, CargoCategory.PASSAGEIROS),
        PortCargoCatalogItem("CRG-15", "Tubos Flexíveis & Suprimento Offshore", "Carga", 9500, CargoCategory.OFFSHORE)
    )

    fun createRegisteredVessels(): List<RegisteredVessel> = listOf(
        RegisteredVessel("IMO-9810100", "MV Atlantic Star", "Panamax Graneleiro", 14.2, 68500, "Trigo Importação", "Soja em Grãos"),
        RegisteredVessel("IMO-9810101", "MV Ocean Pioneer", "Panamax Graneleiro", 14.0, 52000, "Malte de Cevada", "Milho Exportação"),
        RegisteredVessel("IMO-9810102", "MV Nordic Trader", "Kamsarmax Graneleiro", 14.5, 64000, "Fertilizante Agrícola", "Farelo de Soja"),
        RegisteredVessel("IMO-9810103", "MV Brasil Express", "Panamax Graneleiro", 14.1, 58000, "Trigo Argentino", "Açúcar VHP"),
        RegisteredVessel("IMO-9810104", "MV Santos Horizon", "Kamsarmax Graneleiro", 14.6, 72000, "Nenhum (Lastro)", "Soja em Grãos"),
        RegisteredVessel("IMO-9810105", "MV Star Gran 72", "Handymax Graneleiro", 13.6, 46000, "Malte de Cevada", "Milho Exportação"),
        RegisteredVessel("IMO-9810106", "MV Bulk Santos 80", "Kamsarmax Graneleiro", 14.4, 69500, "Fertilizante Agrícola", "Açúcar VHP"),
        RegisteredVessel("IMO-9810107", "MSC Santos Bay", "Porta-Contêineres Post-Panamax", 14.8, 84000, "Contêineres Importação", "Contêineres Exportação"),
        RegisteredVessel("IMO-9810108", "Maersk Guanabara", "Porta-Contêineres Super Post-Panamax", 15.0, 96000, "Eletrônicos & Químicos", "Proteína Animal Reefer"),
        RegisteredVessel("IMO-9810109", "CMA CGM Paulista", "Porta-Contêineres Post-Panamax", 14.7, 79000, "Autopeças Importadas", "Café & Algodão"),
        RegisteredVessel("IMO-9810110", "Hapag-Lloyd Estuário", "Porta-Contêineres Panamax", 14.2, 62000, "Insumos Industriais", "Contêineres Exportação"),
        RegisteredVessel("IMO-9810111", "MV Saga Wind 64", "Handymax Celulose", 13.8, 48500, "Bobinas Papel Imprensa", "Celulose Fibra Curta"),
        RegisteredVessel("IMO-9810112", "MV Pulp Carrier I", "Handymax Especializado", 13.8, 49000, "Bobinas Papel Imprensa", "Fardos de Celulose"),
        RegisteredVessel("IMO-9810113", "MV Star Lygra 79", "Open Hatch Celulose", 13.9, 55800, "Insumos Químicos", "Celulose Fibra Longa"),
        RegisteredVessel("IMO-9810114", "MT Alemoa Tanker", "Navio Tanque Químico", 13.4, 38000, "Diesel S10", "Etanol Anidro"),
        RegisteredVessel("IMO-9810115", "MT Saboó Petro", "MR2 Product Tanker", 13.6, 41500, "Nafta Petroquímica", "Gasolina Exportação"),
        RegisteredVessel("IMO-9810116", "MV Citrus Ocean", "Fruit Juice Carrier", 12.8, 29000, "Nenhum (Lastro)", "Suco FCOJ Refrigerado"),
        RegisteredVessel("IMO-9810117", "MV Orange Breeze", "Fruit Juice Carrier", 12.6, 26500, "Nenhum (Lastro)", "Suco FCOJ & Óleo Cítrico"),
        RegisteredVessel("IMO-9810118", "MV Sugar Queen", "Supramax Açucareiro", 13.7, 51000, "Nenhum (Lastro)", "Açúcar VHP"),
        RegisteredVessel("IMO-9810119", "MV Serra do Mar", "Supramax Fertilizantes", 13.5, 47000, "Cloreto de Potássio", "Nenhum (Lastro)"),
        RegisteredVessel("IMO-9810120", "MV Paquetá Steel", "Handysize Siderúrgico", 13.0, 34000, "Chapas Naviais", "Bobinas de Aço"),
        RegisteredVessel("IMO-9810121", "MV Viking Ro-Ro", "Pure Car & Truck Carrier", 12.5, 22000, "Máquinas Pesadas", "Automóveis Exportação"),
        RegisteredVessel("IMO-9810122", "MSC Preziosa", "Cruzeiro Marítimo", 12.0, 18000, "Passageiros & Bagagem", "Suprimentos Bordo"),
        RegisteredVessel("IMO-9810123", "Costa Diadema", "Cruzeiro Marítimo", 12.0, 17500, "Passageiros & Bagagem", "Suprimentos Bordo"),
        RegisteredVessel("IMO-9810124", "PLSV Skandi Santos", "Apoio Subsea Offshore", 13.5, 24000, "Bobinas Vazias", "Dutos Flexíveis Pré-Sal"),
        RegisteredVessel("IMO-9810125", "PSV Bram Offshore", "PSV Suprimento", 13.2, 14500, "Contentores Retorno", "Diesel & Lama Pré-Sal"),
        RegisteredVessel("IMO-9810126", "AHTS Far Scout", "AHTS Manuseio Âncoras", 13.5, 19000, "Amarras & Âncoras", "Árvores de Natal Molhadas"),
        RegisteredVessel("IMO-9810127", "MV Guarujá Bulk", "Panamax Graneleiro", 14.3, 66000, "Ureia Granulada", "Soja em Grãos"),
        RegisteredVessel("IMO-9810128", "MV Anchieta Express", "Porta-Contêineres Feeder", 13.4, 39000, "Cabotagem Manaus", "Cabotagem Nordeste"),
        RegisteredVessel("IMO-9810129", "MV Macuco Star", "Supramax Graneleiro", 13.8, 54000, "Fosfato MAP", "Milho Exportação")
    )

    fun createBerthsWithMockSchedules(): List<Berth> {
        val rawBerths = build60Berths()
        val schedulesByBerthId = buildInitialMockSchedules().groupBy { it.berthId }
        return rawBerths.map { berth ->
            berth.copy(schedules = (schedulesByBerthId[berth.id] ?: emptyList()).sortedBy { it.startDay })
        }
    }

    private fun build60Berths(): List<Berth> {
        data class BerthSpec(
            val num: Int,
            val codeName: String,
            val sector: String,
            val margin: String,
            val draft: Double,
            val dailyRate: Int,
            val category: CargoCategory
        )

        val specs = listOf(
            BerthSpec(1, "Berço 12A (Corredor Exportação)", "Corredor de Exportação / Macuco", "Margem Direita (Santos)", 14.5, 28000, CargoCategory.GRANEIS_SOLIDOS_VEGETAIS),
            BerthSpec(2, "Berço 19 (Armazém 19)", "Corredor de Exportação / Macuco", "Margem Direita (Santos)", 14.2, 26000, CargoCategory.GRANEIS_SOLIDOS_VEGETAIS),
            BerthSpec(3, "Berço 20 (Armazém 20)", "Corredor de Exportação / Macuco", "Margem Direita (Santos)", 14.2, 26000, CargoCategory.GRANEIS_SOLIDOS_VEGETAIS),
            BerthSpec(4, "Berço 21 (T-Grão / Cargill)", "Corredor de Exportação / Macuco", "Margem Direita (Santos)", 14.5, 28000, CargoCategory.GRANEIS_SOLIDOS_VEGETAIS),
            BerthSpec(5, "Berço 38 (T39 / Corredor)", "Ponta da Praia / T39", "Margem Direita (Santos)", 14.8, 30000, CargoCategory.GRANEIS_SOLIDOS_VEGETAIS),
            BerthSpec(6, "Berço 39 (Cofco / ADM)", "Ponta da Praia / T39", "Margem Direita (Santos)", 14.8, 30000, CargoCategory.GRANEIS_SOLIDOS_VEGETAIS),
            BerthSpec(7, "Tecon 1 (Santos Brasil)", "Margem Esquerda — Tecon", "Margem Esquerda (Guarujá)", 15.0, 34000, CargoCategory.CONTEINERES),
            BerthSpec(8, "Tecon 2 (Santos Brasil)", "Margem Esquerda — Tecon", "Margem Esquerda (Guarujá)", 15.0, 34000, CargoCategory.CONTEINERES),
            BerthSpec(9, "Tecon 3 (Santos Brasil)", "Margem Esquerda — Tecon", "Margem Esquerda (Guarujá)", 14.8, 32000, CargoCategory.CONTEINERES),
            BerthSpec(10, "BTP 1 (Brasil Terminal Portuário)", "Alemoa / Barnabé", "Margem Direita (Santos)", 15.0, 34000, CargoCategory.CONTEINERES),
            BerthSpec(11, "BTP 2 (Brasil Terminal Portuário)", "Alemoa / Barnabé", "Margem Direita (Santos)", 15.0, 32000, CargoCategory.CONTEINERES),
            BerthSpec(12, "BTP 3 (Brasil Terminal Portuário)", "Alemoa / Barnabé", "Margem Direita (Santos)", 14.6, 30000, CargoCategory.CONTEINERES),
            BerthSpec(13, "DP World 1 (Embraport)", "Margem Esquerda — Barnabé", "Margem Esquerda (Guarujá)", 14.8, 32000, CargoCategory.CONTEINERES),
            BerthSpec(14, "DP World 2 (Embraport)", "Margem Esquerda — Barnabé", "Margem Esquerda (Guarujá)", 14.6, 30000, CargoCategory.CONTEINERES),
            BerthSpec(15, "Ecoporto 1 (Saboó)", "Saboó / Valongo", "Margem Direita (Santos)", 13.8, 25000, CargoCategory.CONTEINERES),
            BerthSpec(16, "Ecoporto 2 (Saboó)", "Saboó / Valongo", "Margem Direita (Santos)", 13.6, 24000, CargoCategory.CONTEINERES),
            BerthSpec(17, "Berço 13 (Paquetá Grãos)", "Paquetá / Outeirinhos", "Margem Direita (Santos)", 13.5, 22000, CargoCategory.GRANEIS_SOLIDOS_VEGETAIS),
            BerthSpec(18, "Berço 14 (Outeirinhos T14)", "Paquetá / Outeirinhos", "Margem Direita (Santos)", 13.8, 20000, CargoCategory.CELULOSE),
            BerthSpec(19, "Berço 15 (Outeirinhos T15)", "Paquetá / Outeirinhos", "Margem Direita (Santos)", 13.8, 20000, CargoCategory.CELULOSE),
            BerthSpec(20, "Berço 16 (Terminal Açúcar)", "Outeirinhos / Macuco", "Margem Direita (Santos)", 13.9, 22000, CargoCategory.ACUCAR),
            BerthSpec(21, "Berço 17 (TEAG Açúcar)", "Macuco / Ponta da Praia", "Margem Direita (Santos)", 14.1, 24000, CargoCategory.ACUCAR),
            BerthSpec(22, "Berço 18 (Rumo Açúcar)", "Macuco / Ponta da Praia", "Margem Direita (Santos)", 14.1, 24000, CargoCategory.ACUCAR),
            BerthSpec(23, "Berço 22 (TGG — Guarujá)", "Margem Esquerda — TGG", "Margem Esquerda (Guarujá)", 14.6, 28000, CargoCategory.GRANEIS_SOLIDOS_VEGETAIS),
            BerthSpec(24, "Berço 23 (TEG — Guarujá)", "Margem Esquerda — TEG", "Margem Esquerda (Guarujá)", 14.5, 27000, CargoCategory.GRANEIS_SOLIDOS_VEGETAIS),
            BerthSpec(25, "Berço 24 (Conceiçãozinha 1)", "Conceiçãozinha", "Margem Esquerda (Guarujá)", 13.8, 18000, CargoCategory.FERTILIZANTES),
            BerthSpec(26, "Berço 25 (Conceiçãozinha 2)", "Conceiçãozinha", "Margem Esquerda (Guarujá)", 13.8, 18000, CargoCategory.FERTILIZANTES),
            BerthSpec(27, "Berço 26 (Tiplam — Fertilizantes)", "Canal de Piaçaguera", "Margem Esquerda (Guarujá)", 14.0, 19500, CargoCategory.FERTILIZANTES),
            BerthSpec(28, "Berço 27 (Tiplam — Açúcar)", "Canal de Piaçaguera", "Margem Esquerda (Guarujá)", 14.0, 22000, CargoCategory.ACUCAR),
            BerthSpec(29, "Berço 35 (Macuco Celulose)", "Paquetá / Outeirinhos / Macuco", "Margem Direita (Santos)", 13.8, 21000, CargoCategory.CELULOSE),
            BerthSpec(30, "Berço 36 (Terminal Macuco)", "Paquetá / Outeirinhos / Macuco", "Margem Direita (Santos)", 13.8, 21000, CargoCategory.CELULOSE),
            BerthSpec(31, "Berço 37 (Outeirinhos Celulose)", "Outeirinhos", "Margem Direita (Santos)", 13.8, 20000, CargoCategory.CELULOSE),
            BerthSpec(32, "DP World Celulose (Suzano)", "Margem Esquerda — Barnabé", "Margem Esquerda (Guarujá)", 14.2, 22000, CargoCategory.CELULOSE),
            BerthSpec(33, "Alemoa Pier 1 (Granel Líquido)", "Alemoa (Químicos/Tanque)", "Margem Direita (Santos)", 13.5, 19000, CargoCategory.LIQUIDOS_GRANEL),
            BerthSpec(34, "Alemoa Pier 2 (Petrobras)", "Alemoa (Químicos/Tanque)", "Margem Direita (Santos)", 13.6, 20000, CargoCategory.LIQUIDOS_GRANEL),
            BerthSpec(35, "Alemoa Pier 3 (Ultracargo)", "Alemoa (Químicos/Tanque)", "Margem Direita (Santos)", 13.5, 19000, CargoCategory.LIQUIDOS_GRANEL),
            BerthSpec(36, "Alemoa Pier 4 (Vopak)", "Alemoa (Químicos/Tanque)", "Margem Direita (Santos)", 13.4, 18500, CargoCategory.LIQUIDOS_GRANEL),
            BerthSpec(37, "Ilha Barnabé 1 (Líquidos)", "Ilha Barnabé", "Margem Esquerda (Guarujá)", 13.5, 19000, CargoCategory.LIQUIDOS_GRANEL),
            BerthSpec(38, "Ilha Barnabé 2 (GLP / Químicos)", "Ilha Barnabé", "Margem Esquerda (Guarujá)", 13.4, 18000, CargoCategory.LIQUIDOS_GRANEL),
            BerthSpec(39, "Cutrale Berço 1 (FCOJ)", "Outeirinhos — Cítricos", "Margem Direita (Santos)", 12.9, 14500, CargoCategory.SUCOS_CITRICOS),
            BerthSpec(40, "Citrosuco Berço 2 (FCOJ)", "Macuco — Cítricos", "Margem Direita (Santos)", 12.9, 14500, CargoCategory.SUCOS_CITRICOS),
            BerthSpec(41, "Louis Dreyfus Sucos", "Ponta da Praia — Cítricos", "Margem Direita (Santos)", 12.8, 14000, CargoCategory.SUCOS_CITRICOS),
            BerthSpec(42, "Saboó 1 (Fertilizantes)", "Saboó / Valongo", "Margem Direita (Santos)", 13.4, 17000, CargoCategory.FERTILIZANTES),
            BerthSpec(43, "Saboó 2 (Sal & Minerais)", "Saboó / Valongo", "Margem Direita (Santos)", 13.4, 17000, CargoCategory.FERTILIZANTES),
            BerthSpec(44, "Saboó 3 (Siderúrgicos)", "Saboó / Valongo", "Margem Direita (Santos)", 13.2, 15000, CargoCategory.SIDERURGICOS),
            BerthSpec(45, "Saboó 4 (Bobinas & Projetos)", "Saboó / Valongo", "Margem Direita (Santos)", 13.2, 15000, CargoCategory.SIDERURGICOS),
            BerthSpec(46, "Paquetá 1 (Carga Geral)", "Paquetá", "Margem Direita (Santos)", 12.8, 12500, CargoCategory.CARGA_GERAL_RORO),
            BerthSpec(47, "Paquetá 2 (Multicargas)", "Paquetá", "Margem Direita (Santos)", 12.8, 12500, CargoCategory.CARGA_GERAL_RORO),
            BerthSpec(48, "Valongo 1 (Carga Geral)", "Valongo", "Margem Direita (Santos)", 12.6, 12000, CargoCategory.CARGA_GERAL_RORO),
            BerthSpec(49, "Valongo 2 (Projeto & Eólicos)", "Valongo", "Margem Direita (Santos)", 12.8, 13000, CargoCategory.SIDERURGICOS),
            BerthSpec(50, "TEV 1 (Terminal Veículos)", "Margem Esquerda — Santos Brasil", "Margem Esquerda (Guarujá)", 13.5, 13500, CargoCategory.CARGA_GERAL_RORO),
            BerthSpec(51, "Berço 28 (Trigo Moinho Paulista)", "Paquetá / Centro", "Margem Direita (Santos)", 13.2, 18000, CargoCategory.GRANEIS_SOLIDOS_VEGETAIS),
            BerthSpec(52, "Berço 29 (Trigo Bunge)", "Paquetá / Centro", "Margem Direita (Santos)", 13.2, 18000, CargoCategory.GRANEIS_SOLIDOS_VEGETAIS),
            BerthSpec(53, "Berço 30 (Açúcar Granéis)", "Macuco", "Margem Direita (Santos)", 13.8, 22000, CargoCategory.ACUCAR),
            BerthSpec(54, "Berço 31 (Milho & Farelo)", "Macuco", "Margem Direita (Santos)", 14.0, 25000, CargoCategory.GRANEIS_SOLIDOS_VEGETAIS),
            BerthSpec(55, "Berço 32 (Contêineres Feeder)", "Ponta da Praia", "Margem Direita (Santos)", 13.6, 26000, CargoCategory.CONTEINERES),
            BerthSpec(56, "Berço 33 (Dow Química)", "Margem Esquerda — Guarujá", "Margem Esquerda (Guarujá)", 13.5, 18500, CargoCategory.LIQUIDOS_GRANEL),
            BerthSpec(57, "Berço 34 (Adubos Guarujá)", "Margem Esquerda — Guarujá", "Margem Esquerda (Guarujá)", 13.6, 17500, CargoCategory.FERTILIZANTES),
            BerthSpec(58, "TEV 2 (Terminal Ro-Ro Santos Brasil)", "Margem Esquerda (Guarujá)", "Margem Esquerda (Guarujá)", 13.5, 13500, CargoCategory.CARGA_GERAL_RORO),
            BerthSpec(59, "Concais (Terminal Marítimo Passageiros)", "Outeirinhos — Concais", "Margem Direita (Santos)", 12.5, 9000, CargoCategory.PASSAGEIROS),
            BerthSpec(60, "Base Apoio Logístico Offshore (Pré-Sal)", "Valongo / Outeirinhos Offshore", "Margem Direita (Santos)", 13.5, 10000, CargoCategory.OFFSHORE)
        )

        return specs.map { spec ->
            val formattedNum = "%02d".format(spec.num)
            Berth(
                id = "berth-$formattedNum",
                number = spec.num,
                name = "Berço $formattedNum — ${spec.codeName}",
                sectorName = spec.sector,
                margin = spec.margin,
                maxDraft = spec.draft,
                dailyRate = spec.dailyRate,
                category = spec.category
            )
        }
    }

    /**
     * Atracações iniciais pensadas para evitar dias de Maré Baixa de Nov/2026 (12, 23, 30)
     * e exibir os três status normatizados (RN005) logo na primeira página do Lineup.
     */
    private fun buildInitialMockSchedules(): List<ShipSchedule> = listOf(
        // Berço 01
        ShipSchedule("sch-001", "IMO-9810100", "MV Atlantic Star", "Trigo Importação", "Soja em Grãos", 68500, 2, 10, ShipStatus.OPERANDO, "berth-01"),
        ShipSchedule("sch-002", "IMO-9810101", "MV Ocean Pioneer", "Malte de Cevada", "Milho Exportação", 52000, 14, 19, ShipStatus.PROGRAMADO, "berth-01"),
        ShipSchedule("sch-003", "IMO-9810102", "MV Nordic Trader", "Fertilizante Agrícola", "Farelo de Soja", 49000, 24, 28, ShipStatus.CONFIRMADO, "berth-01"),

        // Berço 02
        ShipSchedule("sch-004", "IMO-9810104", "MV Santos Horizon", "Nenhum (Lastro)", "Soja Transgênica", 72000, 3, 8, ShipStatus.OPERANDO, "berth-02"),
        ShipSchedule("sch-005", "IMO-9810103", "MV Brasil Express", "Trigo Argentino", "Açúcar VHP", 58000, 15, 21, ShipStatus.CONFIRMADO, "berth-02"),

        // Berço 03
        ShipSchedule("sch-006", "IMO-9810105", "MV Star Gran 72", "Malte de Cevada", "Milho Exportação", 46000, 1, 5, ShipStatus.CONFIRMADO, "berth-03"),
        ShipSchedule("sch-007", "IMO-9810127", "MV Guarujá Bulk", "Ureia Granulada", "Soja em Grãos", 66000, 6, 11, ShipStatus.PROGRAMADO, "berth-03"),
        ShipSchedule("sch-008", "IMO-9810129", "MV Macuco Star", "Fosfato MAP", "Milho Exportação", 54000, 14, 18, ShipStatus.CONFIRMADO, "berth-03"),

        // Berço 04
        ShipSchedule("sch-009", "IMO-9810106", "MV Bulk Santos 80", "Fertilizante Agrícola", "Açúcar VHP", 69500, 4, 9, ShipStatus.OPERANDO, "berth-04"),
        ShipSchedule("sch-010", "IMO-9810100", "MV Atlantic Star", "Trigo Importação", "Soja em Grãos", 64000, 16, 22, ShipStatus.PROGRAMADO, "berth-04"),

        // Berço 05
        ShipSchedule("sch-011", "IMO-9810103", "MV Brasil Express", "Trigo Importação", "Milho Exportação", 59000, 2, 7, ShipStatus.PROGRAMADO, "berth-05"),
        ShipSchedule("sch-012", "IMO-9810104", "MV Santos Horizon", "Nenhum (Lastro)", "Soja em Grãos", 71000, 15, 21, ShipStatus.CONFIRMADO, "berth-05"),

        // Berço 06
        ShipSchedule("sch-013", "IMO-9810102", "MV Nordic Trader", "Nenhum (Lastro)", "Farelo de Soja", 62000, 5, 10, ShipStatus.CONFIRMADO, "berth-06"),
        ShipSchedule("sch-014", "IMO-9810106", "MV Bulk Santos 80", "Trigo Importação", "Soja em Grãos", 67000, 24, 29, ShipStatus.PROGRAMADO, "berth-06"),

        // Berços Contêineres (07..16)
        ShipSchedule("sch-015", "IMO-9810107", "MSC Santos Bay", "Contêineres Importação", "Contêineres Exportação", 84000, 1, 4, ShipStatus.OPERANDO, "berth-07"),
        ShipSchedule("sch-016", "IMO-9810108", "Maersk Guanabara", "Eletrônicos & Químicos", "Proteína Animal Reefer", 96000, 6, 10, ShipStatus.CONFIRMADO, "berth-07"),
        ShipSchedule("sch-017", "IMO-9810109", "CMA CGM Paulista", "Autopeças Importadas", "Café & Algodão", 79000, 14, 18, ShipStatus.PROGRAMADO, "berth-07"),

        ShipSchedule("sch-018", "IMO-9810110", "Hapag-Lloyd Estuário", "Insumos Industriais", "Contêineres Exportação", 62000, 2, 6, ShipStatus.OPERANDO, "berth-08"),
        ShipSchedule("sch-019", "IMO-9810128", "MV Anchieta Express", "Cabotagem Manaus", "Cabotagem Nordeste", 39000, 15, 19, ShipStatus.CONFIRMADO, "berth-08"),

        ShipSchedule("sch-020", "IMO-9810108", "Maersk Guanabara", "Eletrônicos", "Contêineres Reefer", 88000, 14, 17, ShipStatus.CONFIRMADO, "berth-10"),
        ShipSchedule("sch-021", "IMO-9810107", "MSC Santos Bay", "Contêineres Importação", "Café Exportação", 81000, 24, 28, ShipStatus.PROGRAMADO, "berth-10"),

        ShipSchedule("sch-022", "IMO-9810109", "CMA CGM Paulista", "Autopeças", "Contêineres Exportação", 75000, 3, 7, ShipStatus.OPERANDO, "berth-13"),

        // Celulose (18, 19, 29, 30, 31, 32)
        ShipSchedule("sch-023", "IMO-9810111", "MV Saga Wind 64", "Bobinas Papel Imprensa", "Celulose Fibra Curta", 48500, 1, 5, ShipStatus.PROGRAMADO, "berth-29"),
        ShipSchedule("sch-024", "IMO-9810112", "MV Pulp Carrier I", "Bobinas Papel Imprensa", "Fardos de Celulose", 49000, 7, 10, ShipStatus.CONFIRMADO, "berth-29"),
        ShipSchedule("sch-025", "IMO-9810113", "MV Star Lygra 79", "Insumos Químicos", "Celulose Fibra Longa", 55800, 14, 20, ShipStatus.OPERANDO, "berth-30"),

        // Açúcar (20, 21, 22)
        ShipSchedule("sch-026", "IMO-9810118", "MV Sugar Queen", "Nenhum (Lastro)", "Açúcar VHP", 51000, 3, 8, ShipStatus.OPERANDO, "berth-21"),
        ShipSchedule("sch-027", "IMO-9810103", "MV Brasil Express", "Nenhum (Lastro)", "Açúcar Cristal", 48000, 16, 21, ShipStatus.CONFIRMADO, "berth-22"),

        // Fertilizantes (25, 26, 27)
        ShipSchedule("sch-028", "IMO-9810119", "MV Serra do Mar", "Cloreto de Potássio", "Nenhum (Lastro)", 47000, 2, 7, ShipStatus.CONFIRMADO, "berth-25"),
        ShipSchedule("sch-029", "IMO-9810129", "MV Macuco Star", "Fosfato MAP", "Nenhum (Lastro)", 44000, 24, 28, ShipStatus.PROGRAMADO, "berth-26"),

        // Líquidos (33, 34)
        ShipSchedule("sch-030", "IMO-9810114", "MT Alemoa Tanker", "Diesel S10", "Etanol Anidro", 38000, 4, 8, ShipStatus.OPERANDO, "berth-33"),
        ShipSchedule("sch-031", "IMO-9810115", "MT Saboó Petro", "Nafta Petroquímica", "Gasolina Exportação", 41500, 15, 20, ShipStatus.PROGRAMADO, "berth-34"),

        // Sucos Cítricos (39, 40)
        ShipSchedule("sch-032", "IMO-9810116", "MV Citrus Ocean", "Nenhum (Lastro)", "Suco FCOJ Refrigerado", 29000, 5, 9, ShipStatus.CONFIRMADO, "berth-39"),
        ShipSchedule("sch-033", "IMO-9810117", "MV Orange Breeze", "Nenhum (Lastro)", "Suco FCOJ", 26500, 17, 21, ShipStatus.PROGRAMADO, "berth-40"),

        // Siderúrgicos & Ro-Ro (44, 50, 58)
        ShipSchedule("sch-034", "IMO-9810120", "MV Paquetá Steel", "Chapas Naviais", "Bobinas de Aço", 34000, 3, 7, ShipStatus.CONFIRMADO, "berth-44"),
        ShipSchedule("sch-035", "IMO-9810121", "MV Viking Ro-Ro", "Máquinas Pesadas", "Automóveis Exportação", 22000, 14, 18, ShipStatus.OPERANDO, "berth-50"),
        ShipSchedule("sch-036", "IMO-9810121", "MV Viking Ro-Ro", "Tratores Agrícolas", "Automóveis Exportação", 21000, 24, 27, ShipStatus.PROGRAMADO, "berth-58"),

        // Passageiros & Offshore (59, 60)
        ShipSchedule("sch-037", "IMO-9810122", "MSC Preziosa", "Passageiros & Bagagem", "Suprimentos Bordo", 18000, 6, 8, ShipStatus.CONFIRMADO, "berth-59"),
        ShipSchedule("sch-038", "IMO-9810123", "Costa Diadema", "Passageiros & Bagagem", "Suprimentos Bordo", 17500, 19, 21, ShipStatus.PROGRAMADO, "berth-59"),
        ShipSchedule("sch-039", "IMO-9810124", "PLSV Skandi Santos", "Bobinas Vazias", "Dutos Flexíveis Pré-Sal", 24000, 2, 6, ShipStatus.OPERANDO, "berth-60"),
        ShipSchedule("sch-040", "IMO-9810125", "PSV Bram Offshore", "Contentores Retorno", "Diesel & Lama Pré-Sal", 14500, 17, 21, ShipStatus.CONFIRMADO, "berth-60"),
        ShipSchedule("sch-041", "IMO-9810126", "AHTS Far Scout", "Amarras & Âncoras", "Árvores de Natal Molhadas", 19000, 25, 29, ShipStatus.PROGRAMADO, "berth-60")
    )
}
