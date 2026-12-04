package com.example.navy.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.navy.data.local.FipsRailDefaultData
import com.example.navy.data.model.HopperStatus
import com.example.navy.data.model.Locomotive
import com.example.navy.data.model.LocomotiveArrival
import com.example.navy.data.model.LocomotiveArrivalStatus
import com.example.navy.data.model.PERA_DAY_HOURS
import com.example.navy.data.model.PERA_USEFUL_LENGTH_METERS
import com.example.navy.data.model.PeraSlot
import com.example.navy.data.model.RailAxis
import com.example.navy.data.model.SortingYard
import com.example.navy.data.model.SwitchPoint
import com.example.navy.data.model.TrainComposition
import com.example.navy.data.model.UnloadingHopper
import com.example.navy.data.model.WAGON_CODE_PATTERN
import com.example.navy.data.model.Wagon
import com.example.navy.data.model.WagonCondition
import com.example.navy.data.model.WagonInspection
import com.example.navy.data.model.canToggle
import com.example.navy.data.model.findArrivalConflict
import com.example.navy.data.model.findPeraConflict
import com.example.navy.data.model.grossTons
import com.example.navy.data.model.lengthMeters
import com.example.navy.data.model.tractionCapacityTons
import com.example.navy.data.model.wagonAllocationBlocker
import java.util.UUID

/**
 * ViewModel do Módulo Ferroviário (RF009..RF016) com estado reativo em memória (dados mocados).
 * Todas as operações de escrita validam as regras RN008..RN016 e retornam [Result] com a mensagem.
 */
class RailViewModel : ViewModel() {

    var snackbarMessage by mutableStateOf<String?>(null)
        private set

    val locomotives = mutableStateListOf<Locomotive>()
    val wagons = mutableStateListOf<Wagon>()
    val compositions = mutableStateListOf<TrainComposition>()
    val hoppers = mutableStateListOf<UnloadingHopper>()
    val switches = mutableStateListOf<SwitchPoint>()
    val peraSlots = mutableStateListOf<PeraSlot>()
    val axes = mutableStateListOf<RailAxis>()
    val yards = mutableStateListOf<SortingYard>()
    val locomotiveArrivals = mutableStateListOf<LocomotiveArrival>()

    init {
        loadMockData(showFeedback = false)
    }

    fun clearSnackbar() {
        snackbarMessage = null
    }

    fun postFeedback(message: String) {
        snackbarMessage = message
    }

    /** Restaura toda a massa ferroviária mocada. */
    fun loadMockData(showFeedback: Boolean = true) {
        val initialWagons = FipsRailDefaultData.createWagons()
        locomotives.resetTo(FipsRailDefaultData.createLocomotives())
        wagons.resetTo(initialWagons)
        compositions.resetTo(FipsRailDefaultData.createCompositions(initialWagons))
        hoppers.resetTo(FipsRailDefaultData.createHoppers())
        switches.resetTo(FipsRailDefaultData.createSwitches())
        peraSlots.resetTo(FipsRailDefaultData.createPeraSlots())
        axes.resetTo(FipsRailDefaultData.createAxes())
        yards.resetTo(FipsRailDefaultData.createYards())
        locomotiveArrivals.resetTo(FipsRailDefaultData.createLocomotiveArrivals())
        if (showFeedback) {
            snackbarMessage = "Ferrovia recarregada (${locomotives.size} locomotivas e ${wagons.size} vagões)."
        }
    }

    // -----------------------------------------------------------------------
    // RF010 — Grade horária da Pera (RN008)
    // -----------------------------------------------------------------------

    fun savePeraSlot(slot: PeraSlot): Result<String> {
        if (slot.trainPrefix.isBlank()) return fail("Informe o prefixo do trem.")
        if (slot.startHour !in 0 until PERA_DAY_HOURS || slot.endHour !in 1..PERA_DAY_HOURS || slot.endHour <= slot.startHour) {
            return fail("A janela deve manter Hora Final > Hora Inicial dentro de [00:00, 24:00].")
        }
        val hopper = hoppers.firstOrNull { it.id == slot.hopperId } ?: return fail("Moega não encontrada.")
        if (hopper.status == HopperStatus.MANUTENCAO) {
            return fail("${hopper.name} está em manutenção e não pode receber trens.")
        }
        peraSlots.findPeraConflict(slot)?.let { other ->
            return fail(
                "RN008: Conflito na ${hopper.name} com o trem ${other.trainPrefix} " +
                    "(%02d:00–%02d:00).".format(other.startHour, other.endHour)
            )
        }
        val final = slot.copy(
            id = slot.id.ifBlank { newId("ps") },
            trainPrefix = slot.trainPrefix.trim().uppercase()
        )
        peraSlots.upsert(final) { it.id == final.id }
        peraSlots.resetTo(peraSlots.sortedWith(compareBy({ it.hopperId }, { it.startHour })))
        return ok("Janela salva: ${final.trainPrefix} na ${hopper.name} (%02d:00–%02d:00).".format(final.startHour, final.endHour))
    }

    fun deletePeraSlot(slotId: String) {
        val removed = peraSlots.firstOrNull { it.id == slotId }
        peraSlots.removeAll { it.id == slotId }
        snackbarMessage = "Janela removida: ${removed?.trainPrefix ?: slotId}."
    }

    // -----------------------------------------------------------------------
    // RF011 — Moegas e AMVs (RN009)
    // -----------------------------------------------------------------------

    fun toggleSwitch(switchId: String): Result<String> {
        val idx = switches.indexOfFirst { it.id == switchId }
        if (idx < 0) return fail("AMV não encontrado.")
        val current = switches[idx]
        current.canToggle(hoppers).onFailure { return fail(it.message ?: "RN009: comutação bloqueada.") }
        val updated = current.copy(position = current.position.toggled())
        switches[idx] = updated
        return ok("${updated.name} comutado para ${updated.position.label} → ${updated.currentTarget}.")
    }

    fun setSwitchLock(switchId: String, locked: Boolean) {
        val idx = switches.indexOfFirst { it.id == switchId }
        if (idx < 0) return
        switches[idx] = switches[idx].copy(isLocked = locked)
        snackbarMessage = "${switches[idx].name} ${if (locked) "travado" else "destravado"}."
    }

    fun setHopperStatus(hopperId: String, status: HopperStatus): Result<String> {
        val idx = hoppers.indexOfFirst { it.id == hopperId }
        if (idx < 0) return fail("Moega não encontrada.")
        val hopper = hoppers[idx]
        if (status == HopperStatus.MANUTENCAO && hopper.status == HopperStatus.DESCARREGANDO) {
            return fail("${hopper.name} está descarregando; finalize a descarga antes da manutenção.")
        }
        hoppers[idx] = if (status == HopperStatus.DESCARREGANDO) {
            hopper.copy(status = status, unloadProgress = hopper.unloadProgress.coerceAtLeast(0.05f))
        } else {
            hopper.copy(status = status, occupiedByPrefix = null, unloadProgress = 0f)
        }
        return ok("${hopper.name}: ${status.label}.")
    }

    // -----------------------------------------------------------------------
    // RF012 — Eixos da Serra e Pátios de Triagem
    // -----------------------------------------------------------------------

    fun cycleAxisStatus(axisId: String) {
        val idx = axes.indexOfFirst { it.id == axisId }
        if (idx < 0) return
        axes[idx] = axes[idx].copy(status = axes[idx].status.next())
        snackbarMessage = "${axes[idx].name}: ${axes[idx].status.label}."
    }

    fun adjustYardWagons(yardId: String, delta: Int): Result<String> {
        val idx = yards.indexOfFirst { it.id == yardId }
        if (idx < 0) return fail("Pátio não encontrado.")
        val yard = yards[idx]
        val target = yard.currentWagons + delta
        if (target < 0) return fail("${yard.name} não possui vagões suficientes.")
        if (target > yard.capacityWagons) return fail("${yard.name} atingiu a capacidade de ${yard.capacityWagons} vagões.")
        yards[idx] = yard.copy(currentWagons = target)
        return Result.success("${yard.name}: $target vagões.")
    }

    // -----------------------------------------------------------------------
    // RF013 — Locomotivas (RN015)
    // -----------------------------------------------------------------------

    fun saveLocomotive(locomotive: Locomotive): Result<String> {
        val fleet = locomotive.fleetNumber.trim()
        if (!FLEET_NUMBER_PATTERN.matches(fleet)) return fail("O número de frota deve ter 4 dígitos (ex.: 8101).")
        if (locomotive.model.isBlank()) return fail("Informe o modelo da locomotiva.")
        if (locomotive.powerHp <= 0 || locomotive.tractionCapacityTons <= 0) {
            return fail("Potência e capacidade de tração devem ser maiores que zero.")
        }
        if (locomotives.any { it.fleetNumber == fleet && it.id != locomotive.id }) {
            return fail("RN015: Já existe locomotiva com o número de frota $fleet.")
        }
        val final = locomotive.copy(id = locomotive.id.ifBlank { newId("loc") }, fleetNumber = fleet, model = locomotive.model.trim())
        val isNew = locomotives.none { it.id == final.id }
        locomotives.upsert(final) { it.id == final.id }
        return ok(if (isNew) "Locomotiva cadastrada: ${final.fleetNumber}." else "Locomotiva atualizada: ${final.fleetNumber}.")
    }

    /** Remove a locomotiva, desacoplando-a das composições e cancelando suas chegadas. */
    fun deleteLocomotive(locomotiveId: String) {
        val removed = locomotives.firstOrNull { it.id == locomotiveId } ?: return
        locomotives.removeAll { it.id == locomotiveId }
        compositions.resetTo(compositions.map { it.copy(locomotiveIds = it.locomotiveIds - locomotiveId) })
        val cancelled = locomotiveArrivals.count { it.locomotiveId == locomotiveId }
        locomotiveArrivals.removeAll { it.locomotiveId == locomotiveId }
        snackbarMessage = "Locomotiva ${removed.fleetNumber} removida ($cancelled chegadas canceladas)."
    }

    // -----------------------------------------------------------------------
    // RF014 — Vagões e inspeção (RN010)
    // -----------------------------------------------------------------------

    fun saveWagon(wagon: Wagon, originalCode: String? = null): Result<String> {
        val code = wagon.code.trim().uppercase()
        if (!WAGON_CODE_PATTERN.matches(code)) {
            return fail("RN010: O código deve seguir o padrão AAA 000000-0 (ex.: HFT 652345-3).")
        }
        if (wagons.any { it.code == code && it.code != originalCode }) {
            return fail("RN010: Já existe um vagão com o código $code.")
        }
        if (wagon.capacityTons <= 0 || wagon.tareTons <= 0.0) return fail("Tara e capacidade devem ser maiores que zero.")
        val final = wagon.copy(code = code)
        val idx = wagons.indexOfFirst { it.code == (originalCode ?: code) }
        if (idx >= 0) {
            wagons[idx] = final
            // Renomeação do código propaga para as composições
            if (originalCode != null && originalCode != code) {
                compositions.resetTo(compositions.map { c -> c.copy(wagonCodes = c.wagonCodes.map { if (it == originalCode) code else it }) })
            }
        } else {
            wagons.add(0, final)
        }
        val released = releaseIfNotApt(final)
        return ok("Vagão salvo: $code.$released")
    }

    /** Registra uma nova inspeção; vagão reprovado é liberado da composição (RN011). */
    fun inspectWagon(code: String, inspection: WagonInspection): Result<String> {
        val idx = wagons.indexOfFirst { it.code == code }
        if (idx < 0) return fail("Vagão não encontrado.")
        if (inspection.day !in 1..30) return fail("O dia da inspeção deve estar entre 1 e 30.")
        val updated = wagons[idx].copy(inspection = inspection)
        wagons[idx] = updated
        val released = releaseIfNotApt(updated)
        return ok("Inspeção de $code: ${updated.condition.label}.$released")
    }

    fun deleteWagon(code: String) {
        wagons.removeAll { it.code == code }
        compositions.resetTo(compositions.map { it.copy(wagonCodes = it.wagonCodes - code) })
        snackbarMessage = "Vagão removido: $code."
    }

    private fun releaseIfNotApt(wagon: Wagon): String {
        if (wagon.condition == WagonCondition.APTO) return ""
        val owner = compositions.firstOrNull { wagon.code in it.wagonCodes } ?: return ""
        compositions.upsert(owner.copy(wagonCodes = owner.wagonCodes - wagon.code)) { it.id == owner.id }
        return " RN011: liberado da composição ${owner.prefix}."
    }

    // -----------------------------------------------------------------------
    // RF015 — Composições e alocação de vagões (RN011..RN014)
    // -----------------------------------------------------------------------

    fun compositionOfWagon(code: String): TrainComposition? = compositions.firstOrNull { code in it.wagonCodes }

    /** Vagões que podem entrar na composição agora (aptos, livres e de bitola compatível). */
    fun availableWagonsFor(compositionId: String): List<Wagon> {
        val comp = compositions.firstOrNull { it.id == compositionId } ?: return emptyList()
        return wagons.filter { wagonAllocationBlocker(it, comp, compositions, locomotives) == null && it.code !in comp.wagonCodes }
    }

    fun saveComposition(composition: TrainComposition): Result<String> {
        val prefix = composition.prefix.trim().uppercase()
        if (prefix.isBlank()) return fail("Informe o prefixo do trem (ex.: R-430).")
        if (compositions.any { it.prefix == prefix && it.id != composition.id }) {
            return fail("Já existe composição com o prefixo $prefix.")
        }
        val locos = locomotives.filter { it.id in composition.locomotiveIds }
        locos.firstOrNull { !it.status.isSchedulable }?.let {
            return fail("RN014: Locomotiva ${it.fleetNumber} está ${it.status.label} e não pode compor trem.")
        }
        val compWagons = wagons.filter { it.code in composition.wagonCodes }
        for (loco in locos) {
            compWagons.firstOrNull { !loco.gauge.isCompatibleWith(it.gauge) }?.let {
                return fail("RN012: Locomotiva ${loco.fleetNumber} (${loco.gauge.shortLabel}) incompatível com o vagão ${it.code} (${it.gauge.shortLabel}).")
            }
        }
        val final = composition.copy(id = composition.id.ifBlank { newId("cmp") }, prefix = prefix)
        checkTraction(final)?.let { return fail(it) }
        compositions.upsert(final) { it.id == final.id }
        return ok("Composição salva: $prefix (${final.locomotiveIds.size} loc. + ${final.wagonCodes.size} vagões).")
    }

    /** Exclui a composição, liberando vagões e removendo os vínculos de pera/chegadas. */
    fun deleteComposition(compositionId: String) {
        val removed = compositions.firstOrNull { it.id == compositionId } ?: return
        compositions.removeAll { it.id == compositionId }
        peraSlots.resetTo(peraSlots.map { if (it.compositionId == compositionId) it.copy(compositionId = null) else it })
        locomotiveArrivals.resetTo(locomotiveArrivals.map { if (it.compositionId == compositionId) it.copy(compositionId = null) else it })
        snackbarMessage = "Composição ${removed.prefix} desfeita (${removed.wagonCodes.size} vagões liberados)."
    }

    fun allocateWagon(compositionId: String, code: String): Result<String> {
        val comp = compositions.firstOrNull { it.id == compositionId } ?: return fail("Composição não encontrada.")
        val wagon = wagons.firstOrNull { it.code == code } ?: return fail("Vagão não encontrado.")
        if (code in comp.wagonCodes) return fail("Vagão $code já está nesta composição.")
        wagonAllocationBlocker(wagon, comp, compositions, locomotives)?.let { return fail(it) }
        val updated = comp.copy(wagonCodes = comp.wagonCodes + code)
        checkTraction(updated)?.let { return fail(it) }
        compositions.upsert(updated) { it.id == comp.id }
        return Result.success("$code alocado em ${comp.prefix}.")
    }

    fun releaseWagon(compositionId: String, code: String) {
        val comp = compositions.firstOrNull { it.id == compositionId } ?: return
        compositions.upsert(comp.copy(wagonCodes = comp.wagonCodes - code)) { it.id == comp.id }
    }

    /** RN013 — Peso bruto ≤ tração disponível e comprimento ≤ linha útil da pera. */
    private fun checkTraction(comp: TrainComposition): String? {
        val gross = comp.grossTons(wagons)
        val traction = comp.tractionCapacityTons(locomotives)
        if (comp.wagonCodes.isNotEmpty() && gross > traction) {
            return "RN013: Peso bruto de %.0f t excede a tração de %d t das locomotivas de ${comp.prefix}.".format(gross, traction)
        }
        val length = comp.lengthMeters(wagons)
        if (length > PERA_USEFUL_LENGTH_METERS) {
            return "RN013: Composição com %.0f m excede a linha útil da pera (%.0f m).".format(length, PERA_USEFUL_LENGTH_METERS)
        }
        return null
    }

    // -----------------------------------------------------------------------
    // RF016 — Chegadas de locomotivas (RN014, RN016)
    // -----------------------------------------------------------------------

    fun saveLocomotiveArrival(arrival: LocomotiveArrival): Result<String> {
        if (arrival.day !in 1..30 || arrival.hour !in 0..23) return fail("Informe dia entre 1 e 30 e hora entre 0 e 23.")
        val loco = locomotives.firstOrNull { it.id == arrival.locomotiveId } ?: return fail("Selecione uma locomotiva.")
        if (yards.none { it.id == arrival.originYardId }) return fail("Selecione o pátio de origem.")
        val isNew = locomotiveArrivals.none { it.id == arrival.id }
        if (!loco.status.isSchedulable && arrival.status != LocomotiveArrivalStatus.CHEGOU) {
            return fail("RN014: Locomotiva ${loco.fleetNumber} está ${loco.status.label} e não pode ser programada.")
        }
        locomotiveArrivals.findArrivalConflict(arrival)?.let {
            return fail("RN016: ${loco.fleetNumber} já tem chegada em ${it.formattedEta}; intervalo mínimo de 12 h.")
        }
        val final = arrival.copy(id = arrival.id.ifBlank { newId("arr") })
        locomotiveArrivals.upsert(final) { it.id == final.id }
        locomotiveArrivals.resetTo(locomotiveArrivals.sortedWith(compareBy({ it.absoluteHour }, { it.locomotiveId })))
        return ok("${if (isNew) "Chegada programada" else "Chegada atualizada"}: ${loco.fleetNumber} em ${final.formattedEta}.")
    }

    fun updateArrivalStatus(arrivalId: String, status: LocomotiveArrivalStatus) {
        val idx = locomotiveArrivals.indexOfFirst { it.id == arrivalId }
        if (idx < 0) return
        locomotiveArrivals[idx] = locomotiveArrivals[idx].copy(status = status)
        snackbarMessage = "Chegada ${locomotiveArrivals[idx].formattedEta}: ${status.label}."
    }

    fun deleteLocomotiveArrival(arrivalId: String) {
        locomotiveArrivals.removeAll { it.id == arrivalId }
        snackbarMessage = "Chegada removida."
    }

    // -----------------------------------------------------------------------
    // Utilitários
    // -----------------------------------------------------------------------

    private fun ok(message: String): Result<String> {
        snackbarMessage = message
        return Result.success(message)
    }

    private fun fail(message: String): Result<String> = Result.failure(IllegalStateException(message))

    private fun newId(prefix: String) = "$prefix-${UUID.randomUUID().toString().take(8)}"

    private fun <T> MutableList<T>.resetTo(items: List<T>) {
        clear()
        addAll(items)
    }

    private inline fun <T> MutableList<T>.upsert(item: T, predicate: (T) -> Boolean) {
        val idx = indexOfFirst(predicate)
        if (idx >= 0) set(idx, item) else add(item)
    }

    companion object {
        private val FLEET_NUMBER_PATTERN = Regex("\\d{4}")
    }
}
