package com.example.navy.data.model

import androidx.compose.ui.graphics.Color
import com.example.navy.ui.theme.ShipStatusConfirmedColor
import com.example.navy.ui.theme.ShipStatusOperatingColor
import com.example.navy.ui.theme.ShipStatusScheduledColor
import kotlin.math.ceil

/**
 * 11 perfis de carga portuária compatíveis com os berços do Porto de Santos (RN003 / RNF012).
 */
enum class CargoCategory(
    val displayName: String,
    val badgeColorHex: Long
) {
    GRANEIS_SOLIDOS_VEGETAIS("Granéis Sólidos Vegetais", 0xFF10B981),
    CONTEINERES("Contêineres", 0xFF0EA5E9),
    CELULOSE("Celulose", 0xFF14B8A6),
    FERTILIZANTES("Fertilizantes & Minerais", 0xFFF59E0B),
    LIQUIDOS_GRANEL("Granéis Líquidos & Químicos", 0xFF6366F1),
    ACUCAR("Açúcar & Agronegócio", 0xFFEAB308),
    SUCOS_CITRICOS("Sucos Cítricos", 0xFFF97316),
    CARGA_GERAL_RORO("Carga Geral & Ro-Ro", 0xFF64748B),
    SIDERURGICOS("Siderúrgicos & Projetos", 0xFF3B82F6),
    PASSAGEIROS("Passageiros (Cruzeiros)", 0xFFEC4899),
    OFFSHORE("Apoio Offshore", 0xFF8B5CF6);

    val color: Color get() = Color(badgeColorHex)
}

/**
 * Status operacional normatizado para as faixas dos cascos no Lineup (RN005).
 */
enum class ShipStatus(
    val label: String,
    val color: Color
) {
    OPERANDO("Operando / Prioridade", ShipStatusOperatingColor),
    PROGRAMADO("Programado", ShipStatusScheduledColor),
    CONFIRMADO("Confirmado", ShipStatusConfirmedColor)
}

/**
 * Agendamento de atracação de um navio em um berço específico (janela dentro de [1, 30]).
 */
data class ShipSchedule(
    val id: String,
    val imoCode: String,
    val shipName: String,
    val dischargeCargo: String,
    val loadCargo: String,
    val tonnage: Int,
    val startDay: Int,
    val endDay: Int,
    val status: ShipStatus,
    val berthId: String
) {
    val durationDays: Int
        get() = (endDay - startDay).coerceAtLeast(1)
}

/**
 * Berço acostável do Porto de Santos com validações locais de RN001 e RN002.
 */
data class Berth(
    val id: String,
    val number: Int,
    val name: String,
    val sectorName: String,
    val margin: String,
    val maxDraft: Double,
    val dailyRate: Int,
    val category: CargoCategory,
    val schedules: List<ShipSchedule> = emptyList()
) {
    /**
     * RN001 — Anti-Sobreposição Temporal em Berços Acostáveis:
     * Sem sobreposição quando (FA <= IB) || (FB <= IA).
     */
    fun hasOverlap(startDay: Int, endDay: Int, ignoreScheduleId: String? = null): Boolean {
        return schedules.any { existing ->
            if (existing.id == ignoreScheduleId) return@any false
            !(endDay <= existing.startDay || existing.endDay <= startDay)
        }
    }

    /**
     * RN002 — Retorna o conjunto de dias bloqueados por Maré Baixa na tábua ativa.
     */
    fun getBlockedDays(tideTable: TideTable?): Set<Int> {
        return tideTable?.days
            ?.filter { it.isLowTideBlocked }
            ?.map { it.dayNumber }
            ?.toSet()
            ?: emptySet()
    }

    /**
     * RN002 — Retorna os dias em conflito com maré baixa no intervalo [startDay, endDay].
     */
    fun getLowTideConflictDays(startDay: Int, endDay: Int, tideTable: TideTable?): List<Int> {
        val blocked = getBlockedDays(tideTable)
        return (startDay..endDay).filter { it in blocked }
    }
}

/**
 * Leitura astronômica de maré de 30 em 30 minutos (timeSlot 0..47).
 */
data class TideMeasurement(
    val dayNumber: Int,
    val timeSlot: Int,
    val height: Double
) {
    val formattedTime: String
        get() {
            val hour = timeSlot / 2
            val minute = if (timeSlot % 2 == 0) "00" else "30"
            return "%02d:%s".format(hour, minute)
        }
}

/**
 * Consolidação diária das 48 leituras de maré (1..30).
 */
data class TideDaySummary(
    val dayNumber: Int,
    val minHeight: Double,
    val maxHeight: Double,
    val isLowTideBlocked: Boolean,
    val measurements: List<TideMeasurement>
)

/**
 * Tábua mensal de marés (1.440 leituras = 30 dias × 48 slots).
 */
data class TideTable(
    val id: String,
    val monthKey: String,
    val displayName: String,
    val isActive: Boolean,
    val days: List<TideDaySummary>
)

/**
 * Embarcação mercante cadastrada com código IMO único (RN007).
 */
data class RegisteredVessel(
    val imoCode: String,
    val shipName: String,
    val vesselClass: String,
    val maxDraft: Double,
    val defaultTonnage: Int,
    val defaultDischargeCargo: String,
    val defaultLoadCargo: String
)

/**
 * Perfil de carga portuária com taxa nominal diária em t/dia (RF006).
 */
data class PortCargoCatalogItem(
    val productCode: String,
    val name: String,
    val operationType: String,
    val avgDailyRate: Int,
    val category: CargoCategory
)

/**
 * RN004 — Cálculo determinístico da duração da atracação em dias: ceil(Ton / TaxaDia).
 */
fun calculateDeterministicStayDays(tonnage: Int, dailyRate: Int): Int {
    if (tonnage <= 0 || dailyRate <= 0) return 1
    return ceil(tonnage.toDouble() / dailyRate.toDouble()).toInt().coerceIn(1, 29)
}

/**
 * Par auxiliar (Berço, Atracação) para a lista consolidada de Programação de Atracações (RF009).
 */
data class ArrivalEntry(
    val berth: Berth,
    val schedule: ShipSchedule
)
