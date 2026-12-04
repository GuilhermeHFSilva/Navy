package com.example.navy.data.model

import androidx.compose.ui.graphics.Color

/**
 * Modelos de domínio do Módulo Ferroviário (FIPS — Ferrovia Interna do Porto de Santos).
 * As regras locais seguem a numeração RN008..RN016, continuação das regras do Módulo Marítimo.
 */

/** Bitolas ferroviárias em operação na Baixada Santista. */
enum class RailGauge(val label: String, val shortLabel: String) {
    LARGA("Larga (1,60 m)", "1,60 m"),
    METRICA("Métrica (1,00 m)", "1,00 m"),
    MISTA("Mista (1,00/1,60 m)", "Mista");

    /** RN012 — Bitola mista aceita material rodante de ambas as bitolas. */
    fun isCompatibleWith(other: RailGauge): Boolean =
        this == other || this == MISTA || other == MISTA
}

/** Status operacional de locomotivas (RF013). */
enum class LocomotiveStatus(val label: String, val color: Color) {
    OPERANDO("Em Operação", Color(0xFF2ECC71)),
    DISPONIVEL("Disponível", Color(0xFF38BDF8)),
    MANUTENCAO("Em Manutenção", Color(0xFFE74C3C)),
    INSPECAO("Em Inspeção", Color(0xFFF59E0B));

    /** RN014 — Somente locomotivas operando ou disponíveis podem ser escaladas. */
    val isSchedulable: Boolean get() = this == OPERANDO || this == DISPONIVEL
}

/** Locomotiva cadastrada na frota que acessa a FIPS (RF013). */
data class Locomotive(
    val id: String,
    val fleetNumber: String,
    val model: String,
    val operator: String,
    val powerHp: Int,
    val tractionCapacityTons: Int,
    val gauge: RailGauge,
    val status: LocomotiveStatus,
    val hoursSinceMaintenance: Int
)

/** Tipos de vagão padronizados (classificação brasileira de 3 letras). */
enum class WagonType(
    val code: String,
    val displayName: String,
    val defaultCapacityTons: Int,
    val defaultTareTons: Double,
    val lengthMeters: Double,
    val color: Color
) {
    HFT("HFT", "Hopper Fechado (Grãos / Açúcar)", 100, 27.0, 18.0, Color(0xFF10B981)),
    GDT("GDT", "Gôndola (Fertilizantes / Minérios)", 95, 24.0, 15.5, Color(0xFFF59E0B)),
    TCT("TCT", "Tanque (Granéis Líquidos)", 80, 30.0, 17.0, Color(0xFF6366F1)),
    PCT("PCT", "Plataforma (Contêineres)", 70, 22.0, 19.0, Color(0xFF0EA5E9)),
    FHT("FHT", "Fechado (Celulose)", 90, 28.0, 18.5, Color(0xFF14B8A6))
}

/** Resultado consolidado da inspeção do vagão (RF014). */
enum class WagonCondition(val label: String, val color: Color) {
    APTO("Apto", Color(0xFF2ECC71)),
    RESTRITO("Restrito", Color(0xFFF59E0B)),
    AVARIADO("Avariado (Bad Order)", Color(0xFFE74C3C))
}

/** Checklist de inspeção técnica do vagão (RF014). */
data class WagonInspection(
    val brakesOk: Boolean = true,
    val wheelsetsOk: Boolean = true,
    val couplersOk: Boolean = true,
    val hatchesOk: Boolean = true,
    val day: Int = 1,
    val notes: String = ""
) {
    /**
     * Freios, rodeiros ou engates reprovados → AVARIADO (não circula).
     * Apenas escotilhas/tampas reprovadas → RESTRITO (circula vazio, não carrega).
     */
    val resultingCondition: WagonCondition
        get() = when {
            !brakesOk || !wheelsetsOk || !couplersOk -> WagonCondition.AVARIADO
            !hatchesOk -> WagonCondition.RESTRITO
            else -> WagonCondition.APTO
        }

    val failedItems: List<String>
        get() = buildList {
            if (!brakesOk) add("Freios")
            if (!wheelsetsOk) add("Rodeiros")
            if (!couplersOk) add("Engates")
            if (!hatchesOk) add("Escotilhas")
        }
}

/** Vagão ferroviário cadastrado (RF014). */
data class Wagon(
    val code: String,
    val type: WagonType,
    val gauge: RailGauge,
    val tareTons: Double,
    val capacityTons: Int,
    val operator: String,
    val inspection: WagonInspection
) {
    val condition: WagonCondition get() = inspection.resultingCondition

    /** Peso bruto considerando o vagão carregado na capacidade nominal. */
    val grossTons: Double get() = tareTons + capacityTons
}

/** Composição ferroviária (trem) formada por locomotivas e vagões (RF015). */
data class TrainComposition(
    val id: String,
    val prefix: String,
    val cargoDescription: String,
    val axisId: String,
    val destinationHopperId: String,
    val locomotiveIds: List<String>,
    val wagonCodes: List<String>
)

/** Situação operacional de uma moega subterrânea (RF011). */
enum class HopperStatus(val label: String, val color: Color) {
    LIVRE("Livre", Color(0xFF2ECC71)),
    DESCARREGANDO("Descarregando", Color(0xFFE67E22)),
    MANUTENCAO("Manutenção", Color(0xFFE74C3C))
}

/** Moega subterrânea de descarga ferroviária em um ramal de terminal (RF011). */
data class UnloadingHopper(
    val id: String,
    val name: String,
    val terminal: String,
    val branchName: String,
    val cargoCategory: CargoCategory,
    val capacityTonsPerHour: Int,
    val status: HopperStatus,
    val occupiedByPrefix: String? = null,
    val unloadProgress: Float = 0f
)

/** Posição da chave do Aparelho de Mudança de Via (AMV). */
enum class SwitchPosition(val label: String) {
    NORMAL("Normal (Reta)"),
    REVERSA("Reversa (Desvio)");

    fun toggled(): SwitchPosition = if (this == NORMAL) REVERSA else NORMAL
}

/**
 * AMV da pera/ramais. Na posição NORMAL segue para [normalTarget]; na REVERSA, para [reverseTarget].
 * Destinos podem ser outro AMV (id "AMV-..") ou uma moega (id "MOE-..").
 */
data class SwitchPoint(
    val id: String,
    val name: String,
    val position: SwitchPosition,
    val normalTarget: String,
    val reverseTarget: String,
    val isLocked: Boolean = false
) {
    val currentTarget: String get() = if (position == SwitchPosition.NORMAL) normalTarget else reverseTarget
}

/** Status da janela de ocupação da pera ferroviária (RF010). */
enum class PeraSlotStatus(val label: String, val color: Color) {
    PROGRAMADO("Programado", Color(0xFFE67E22)),
    CONFIRMADO("Confirmado", Color(0xFF2ECC71)),
    EM_DESCARGA("Em Descarga", Color(0xFFE74C3C)),
    CONCLUIDO("Concluído", Color(0xFF64748B))
}

/** Janela horária [startHour, endHour) de um trem em uma moega da pera (RF010). */
data class PeraSlot(
    val id: String,
    val trainPrefix: String,
    val compositionId: String?,
    val hopperId: String,
    val startHour: Int,
    val endHour: Int,
    val wagonsCount: Int,
    val status: PeraSlotStatus
) {
    val durationHours: Int get() = (endHour - startHour).coerceAtLeast(1)
}

/** Situação de circulação de um eixo ferroviário da Serra (RF012). */
enum class AxisStatus(val label: String, val color: Color) {
    NORMAL("Circulação Normal", Color(0xFF2ECC71)),
    RESTRICAO("Restrição de Velocidade", Color(0xFFF59E0B)),
    INTERDITADO("Interditado", Color(0xFFE74C3C));

    fun next(): AxisStatus = entries[(ordinal + 1) % entries.size]
}

/** Eixo ferroviário de descida/subida da Serra do Mar até o Porto (RF012). */
data class RailAxis(
    val id: String,
    val name: String,
    val operator: String,
    val route: String,
    val gauge: RailGauge,
    val lengthKm: Int,
    val maxGradePercent: Double,
    val topAltitudeMeters: Int,
    val dailyTrainCapacity: Int,
    val trainsScheduledToday: Int,
    val avgTransitHours: Double,
    val status: AxisStatus
) {
    val utilization: Float
        get() = if (dailyTrainCapacity <= 0) 0f
        else (trainsScheduledToday.toFloat() / dailyTrainCapacity).coerceIn(0f, 1.5f)
}

/** Pátio de triagem/formação de trens na Baixada (RF012). */
data class SortingYard(
    val id: String,
    val name: String,
    val margin: String,
    val axisId: String,
    val kmFromPort: Int,
    val tracksCount: Int,
    val capacityWagons: Int,
    val currentWagons: Int,
    val avgDwellHours: Double
) {
    val occupancy: Float
        get() = if (capacityWagons <= 0) 0f else (currentWagons.toFloat() / capacityWagons).coerceIn(0f, 1f)
}

/** Status de uma chegada programada de locomotiva (RF016). */
enum class LocomotiveArrivalStatus(val label: String, val color: Color) {
    PREVISTA("Prevista", Color(0xFF38BDF8)),
    EM_TRANSITO("Em Trânsito", Color(0xFFE67E22)),
    ATRASADA("Atrasada", Color(0xFFE74C3C)),
    CHEGOU("Chegou", Color(0xFF2ECC71))
}

/** Programação de chegada de uma locomotiva ao porto (RF016). Dia 1..30, hora 0..23. */
data class LocomotiveArrival(
    val id: String,
    val locomotiveId: String,
    val compositionId: String?,
    val originYardId: String,
    val day: Int,
    val hour: Int,
    val status: LocomotiveArrivalStatus,
    val notes: String = ""
) {
    /** Instante absoluto em horas desde o início do mês (usado na RN016). */
    val absoluteHour: Int get() = (day - 1) * 24 + hour

    val formattedEta: String get() = "Dia %02d • %02d:00".format(day, hour)
}

// ---------------------------------------------------------------------------
// Regras de negócio puras do Módulo Ferroviário (testáveis sem Android)
// ---------------------------------------------------------------------------

/** RN010 — Código de vagão: 3 letras + espaço + 6 dígitos + hífen + dígito (ex.: HFT 652345-3). */
val WAGON_CODE_PATTERN = Regex("[A-Z]{3} \\d{6}-\\d")

/** Limites da grade horária da pera (24 h do dia operacional). */
const val PERA_DAY_HOURS = 24

/** RN013 — Comprimento útil da linha da pera: a composição precisa caber inteira. */
const val PERA_USEFUL_LENGTH_METERS = 1500.0

/** RN016 — Intervalo mínimo entre duas chegadas da mesma locomotiva. */
const val MIN_HOURS_BETWEEN_LOCOMOTIVE_ARRIVALS = 12

/**
 * RN008 — Anti-sobreposição horária na moega da pera:
 * sem conflito quando (FA <= IB) || (FB <= IA), na mesma moega.
 */
fun List<PeraSlot>.findPeraConflict(candidate: PeraSlot): PeraSlot? =
    firstOrNull { existing ->
        existing.id != candidate.id &&
            existing.hopperId == candidate.hopperId &&
            !(candidate.endHour <= existing.startHour || existing.endHour <= candidate.startHour)
    }

/**
 * RN009 — Intertravamento: um AMV travado (rota ocupada) não pode ser comutado,
 * e nenhum AMV pode ser comutado sob trem que descarrega na moega à qual ele dá acesso.
 */
fun SwitchPoint.canToggle(hoppers: List<UnloadingHopper>): Result<Unit> {
    if (isLocked) {
        return Result.failure(IllegalStateException("RN009: $name está travado (rota ocupada / intertravamento ativo)."))
    }
    val busy = hoppers.firstOrNull { it.id == currentTarget && it.status == HopperStatus.DESCARREGANDO }
    if (busy != null) {
        return Result.failure(
            IllegalStateException("RN009: $name dá acesso à ${busy.name}, que está descarregando o trem ${busy.occupiedByPrefix ?: ""}.")
        )
    }
    return Result.success(Unit)
}

/**
 * Resolve a rota alinhada a partir de [startSwitchId], seguindo a posição atual de cada AMV
 * até chegar a uma moega (ou a um destino desconhecido). Retorna a sequência de ids visitados.
 */
fun resolveAlignedRoute(startSwitchId: String, switches: List<SwitchPoint>): List<String> {
    val byId = switches.associateBy { it.id }
    val route = mutableListOf<String>()
    var current: String? = startSwitchId
    // Proteção contra ciclos de configuração
    while (current != null && current !in route && route.size <= switches.size) {
        route += current
        current = byId[current]?.currentTarget
    }
    return route
}

/**
 * RN011 / RN012 / RN014 — Motivo pelo qual o vagão não pode entrar na composição, ou null se pode.
 */
fun wagonAllocationBlocker(
    wagon: Wagon,
    composition: TrainComposition,
    allCompositions: List<TrainComposition>,
    locomotives: List<Locomotive>
): String? {
    if (wagon.condition != WagonCondition.APTO) {
        return "RN011: Vagão ${wagon.code} está ${wagon.condition.label} na última inspeção."
    }
    val owner = allCompositions.firstOrNull { it.id != composition.id && wagon.code in it.wagonCodes }
    if (owner != null) {
        return "RN011: Vagão ${wagon.code} já está alocado na composição ${owner.prefix}."
    }
    val composLocos = locomotives.filter { it.id in composition.locomotiveIds }
    val incompatible = composLocos.firstOrNull { !it.gauge.isCompatibleWith(wagon.gauge) }
    if (incompatible != null) {
        return "RN012: Bitola do vagão (${wagon.gauge.shortLabel}) incompatível com a locomotiva ${incompatible.fleetNumber} (${incompatible.gauge.shortLabel})."
    }
    return null
}

/** RN013 — Peso bruto total (t) da composição considerando os vagões carregados. */
fun TrainComposition.grossTons(wagons: List<Wagon>): Double =
    wagons.filter { it.code in wagonCodes }.sumOf { it.grossTons }

/** RN013 — Capacidade de tração somada das locomotivas da composição. */
fun TrainComposition.tractionCapacityTons(locomotives: List<Locomotive>): Int =
    locomotives.filter { it.id in locomotiveIds }.sumOf { it.tractionCapacityTons }

/** Comprimento aproximado (m) da composição: vagões + 22 m por locomotiva. */
fun TrainComposition.lengthMeters(wagons: List<Wagon>): Double =
    wagons.filter { it.code in wagonCodes }.sumOf { it.type.lengthMeters } + locomotiveIds.size * 22.0

/**
 * RN016 — Retorna a chegada conflitante da mesma locomotiva a menos de
 * [MIN_HOURS_BETWEEN_LOCOMOTIVE_ARRIVALS] horas, ou null.
 */
fun List<LocomotiveArrival>.findArrivalConflict(candidate: LocomotiveArrival): LocomotiveArrival? =
    firstOrNull { existing ->
        existing.id != candidate.id &&
            existing.locomotiveId == candidate.locomotiveId &&
            kotlin.math.abs(existing.absoluteHour - candidate.absoluteHour) < MIN_HOURS_BETWEEN_LOCOMOTIVE_ARRIVALS
    }
