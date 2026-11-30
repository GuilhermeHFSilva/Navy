package com.example.navy.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.navy.data.local.InMemoryServerSettingsStore
import com.example.navy.data.local.SantosPortDefaultData
import com.example.navy.data.local.ServerSettingsStore
import com.example.navy.data.model.ArrivalEntry
import com.example.navy.data.model.Berth
import com.example.navy.data.model.CargoCategory
import com.example.navy.data.model.PortCargoCatalogItem
import com.example.navy.data.model.RegisteredVessel
import com.example.navy.data.model.ShipSchedule
import com.example.navy.data.model.TideTable
import com.example.navy.data.remote.ApiConnectionState
import com.example.navy.data.remote.ConnectionTester
import com.example.navy.data.remote.HttpConnectionTester
import com.example.navy.data.remote.normalizeBaseUrl
import com.example.navy.ui.navigation.Screen
import java.util.UUID
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * ViewModel principal responsável pelo estado reativo do módulo de Lineup Marítimo
 * operando integralmente com dados mocados em memória nesta primeira entrega.
 */
class MainViewModel(
    private val settingsStore: ServerSettingsStore = InMemoryServerSettingsStore(),
    private val connectionTester: ConnectionTester = HttpConnectionTester()
) : ViewModel() {

    var currentScreen by mutableStateOf<Screen>(Screen.Lineup)
        private set

    var isDarkTheme by mutableStateOf(true)
        private set

    var isMockMode by mutableStateOf(true)
        private set

    var serverBaseUrl by mutableStateOf(settingsStore.loadBaseUrl() ?: DEFAULT_BASE_URL)
        private set

    var apiConnectionState by mutableStateOf<ApiConnectionState>(ApiConnectionState.NotTested)
        private set

    private var connectionJob: Job? = null

    var searchQuery by mutableStateOf("")
        private set

    var selectedCategory by mutableStateOf<CargoCategory?>(null)
        private set

    var currentPage by mutableIntStateOf(0)
        private set

    var snackbarMessage by mutableStateOf<String?>(null)
        private set

    val berths = mutableStateListOf<Berth>()
    val tideTables = mutableStateListOf<TideTable>()
    val vessels = mutableStateListOf<RegisteredVessel>()
    val portCargos = mutableStateListOf<PortCargoCatalogItem>()

    init {
        loadMockData(showFeedback = false)
    }

    val activeTideTable: TideTable?
        get() = tideTables.firstOrNull { it.isActive } ?: tideTables.firstOrNull()

    val filteredBerths: List<Berth>
        get() {
            val query = searchQuery.trim().lowercase()
            return berths.filter { berth ->
                val matchesCategory = selectedCategory == null || berth.category == selectedCategory
                val matchesQuery = query.isEmpty() ||
                    berth.name.lowercase().contains(query) ||
                    berth.sectorName.lowercase().contains(query) ||
                    berth.margin.lowercase().contains(query) ||
                    berth.category.displayName.lowercase().contains(query) ||
                    berth.schedules.any { it.shipName.lowercase().contains(query) || it.imoCode.lowercase().contains(query) }
                matchesCategory && matchesQuery
            }
        }

    val allArrivals: List<ArrivalEntry>
        get() = berths.flatMap { berth ->
            berth.schedules.map { schedule -> ArrivalEntry(berth = berth, schedule = schedule) }
        }.sortedWith(compareBy({ it.schedule.startDay }, { it.berth.number }))

    fun navigateTo(screen: Screen) {
        currentScreen = screen
    }

    fun toggleDarkTheme(enabled: Boolean) {
        isDarkTheme = enabled
    }

    /** RF002 — Valida e persiste o endereço da API REST. */
    fun saveServerUrl(raw: String): Result<String> =
        normalizeBaseUrl(raw)
            .onSuccess { url ->
                applyServerUrl(url)
                snackbarMessage = "Endereço da API salvo: $url"
            }
            .onFailure { snackbarMessage = it.message }

    /** RF002 — Salva o endereço e testa se o servidor responde. */
    fun testConnection(raw: String = serverBaseUrl, announce: Boolean = true) {
        val url = normalizeBaseUrl(raw).getOrElse {
            snackbarMessage = it.message
            return
        }
        applyServerUrl(url)
        connectionJob?.cancel()
        apiConnectionState = ApiConnectionState.Testing
        connectionJob = viewModelScope.launch {
            val result = connectionTester.test(url)
            apiConnectionState = result
            if (announce) {
                snackbarMessage = when (result) {
                    is ApiConnectionState.Online -> "Conexão OK: HTTP ${result.httpCode} em ${result.latencyMs} ms."
                    is ApiConnectionState.Offline -> "Falha na conexão: ${result.reason}."
                    else -> null
                }
            }
        }
    }

    private fun applyServerUrl(url: String) {
        if (url != serverBaseUrl) {
            connectionJob?.cancel()
            apiConnectionState = ApiConnectionState.NotTested
            serverBaseUrl = url
        }
        settingsStore.saveBaseUrl(url)
    }

    fun updateSearchQuery(query: String) {
        searchQuery = query
        currentPage = 0
    }

    fun selectCategoryFilter(category: CargoCategory?) {
        selectedCategory = category
        currentPage = 0
    }

    fun setPage(page: Int) {
        val totalPages = ((filteredBerths.size - 1).coerceAtLeast(0) / PAGE_SIZE) + 1
        currentPage = page.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
    }

    fun clearSnackbar() {
        snackbarMessage = null
    }

    fun postFeedback(message: String) {
        snackbarMessage = message
    }

    fun loadMockData(showFeedback: Boolean = true) {
        berths.clear()
        berths.addAll(SantosPortDefaultData.createBerthsWithMockSchedules())

        tideTables.clear()
        tideTables.addAll(SantosPortDefaultData.createTideTables())

        vessels.clear()
        vessels.addAll(SantosPortDefaultData.createRegisteredVessels())

        portCargos.clear()
        portCargos.addAll(SantosPortDefaultData.createPortCargos())

        currentPage = 0
        if (showFeedback) {
            snackbarMessage = "Dados mocados recarregados (${berths.size} berços e ${allArrivals.size} atracações)."
        }
    }

    /**
     * RF008 / RF003 — Ativa a tábua de marés selecionada e atualiza o Canvas do Lineup.
     */
    fun selectTideTable(tideId: String) {
        val updated = tideTables.map { it.copy(isActive = it.id == tideId) }
        tideTables.clear()
        tideTables.addAll(updated)
        val activeName = activeTideTable?.displayName ?: "Selecionada"
        val blockedCount = activeTideTable?.days?.count { it.isLowTideBlocked } ?: 0
        snackbarMessage = "Tábua ativa: $activeName ($blockedCount dias com bloqueio por maré baixa)."
    }

    /**
     * RF004 — Cria ou edita uma atracação validando RN001 (sobreposição) e RN002 (maré baixa).
     */
    fun addOrUpdateShip(targetBerthId: String, schedule: ShipSchedule): Result<String> {
        if (schedule.shipName.isBlank()) {
            return Result.failure(IllegalArgumentException("Informe o nome do navio."))
        }
        if (schedule.startDay !in 1..29 || schedule.endDay !in 2..30 || schedule.endDay <= schedule.startDay) {
            return Result.failure(IllegalArgumentException("A janela deve manter Dia Final > Dia Inicial dentro de [1, 30]."))
        }

        val targetIndex = berths.indexOfFirst { it.id == targetBerthId }
        if (targetIndex < 0) {
            return Result.failure(IllegalArgumentException("Berço de destino não encontrado."))
        }

        val targetBerth = berths[targetIndex]
        val tide = activeTideTable

        // RN002 — Bloqueio Hidrodinâmico em Dias de Maré Baixa
        val lowTideConflicts = targetBerth.getLowTideConflictDays(schedule.startDay, schedule.endDay, tide)
        if (lowTideConflicts.isNotEmpty()) {
            val daysFormatted = lowTideConflicts.joinToString(", ") { "Dia $it" }
            return Result.failure(
                IllegalStateException("RN002: Bloqueio por Maré Baixa ($daysFormatted) na tábua ${tide?.displayName ?: ""}.")
            )
        }

        // RN001 — Anti-Sobreposição Temporal
        if (targetBerth.hasOverlap(schedule.startDay, schedule.endDay, ignoreScheduleId = schedule.id)) {
            return Result.failure(
                IllegalStateException("RN001: Colisão de janela com outro navio já programado no ${targetBerth.name}.")
            )
        }

        // Remove de eventual berço anterior (caso o usuário tenha trocado o berço na edição)
        for (i in berths.indices) {
            val b = berths[i]
            if (b.id != targetBerthId && b.schedules.any { it.id == schedule.id }) {
                berths[i] = b.copy(schedules = b.schedules.filterNot { it.id == schedule.id })
            }
        }

        val updatedBerth = berths[targetIndex]
        val finalSchedule = schedule.copy(
            id = schedule.id.ifBlank { "sch-${UUID.randomUUID().toString().take(8)}" },
            berthId = targetBerthId
        )
        val newList = (updatedBerth.schedules.filterNot { it.id == finalSchedule.id } + finalSchedule)
            .sortedBy { it.startDay }
        berths[targetIndex] = updatedBerth.copy(schedules = newList)

        val msg = "Atracação salva: ${finalSchedule.shipName} (Dia ${finalSchedule.startDay}–${finalSchedule.endDay})."
        snackbarMessage = msg
        return Result.success(msg)
    }

    /**
     * RF004 — Arraste ou alteração direta de início/fim no Canvas do Lineup.
     */
    fun moveOrResizeShip(
        berthId: String,
        scheduleId: String,
        newStartDay: Int,
        newEndDay: Int
    ): Result<String> {
        val berth = berths.firstOrNull { it.id == berthId }
            ?: return Result.failure(IllegalArgumentException("Berço não encontrado."))
        val current = berth.schedules.firstOrNull { it.id == scheduleId }
            ?: return Result.failure(IllegalArgumentException("Atracação não encontrada."))

        val updated = current.copy(startDay = newStartDay, endDay = newEndDay)
        val result = addOrUpdateShip(berthId, updated)
        result.onFailure { snackbarMessage = it.message }
        return result
    }

    fun deleteShip(berthId: String, scheduleId: String) {
        val idx = berths.indexOfFirst { it.id == berthId }
        if (idx >= 0) {
            val berth = berths[idx]
            val removed = berth.schedules.firstOrNull { it.id == scheduleId }
            berths[idx] = berth.copy(schedules = berth.schedules.filterNot { it.id == scheduleId })
            snackbarMessage = "Atracação removida: ${removed?.shipName ?: scheduleId}."
        }
    }

    // --- CRUD de Berços (RF005) ---
    fun addOrUpdateBerth(berth: Berth) {
        val idx = berths.indexOfFirst { it.id == berth.id }
        if (idx >= 0) {
            val existingSchedules = berths[idx].schedules
            berths[idx] = berth.copy(schedules = existingSchedules)
            snackbarMessage = "Berço atualizado: ${berth.name}"
        } else {
            val nextNumber = (berths.maxOfOrNull { it.number } ?: 0) + 1
            val newBerth = berth.copy(
                id = berth.id.ifBlank { "berth-${"%02d".format(nextNumber)}-${UUID.randomUUID().toString().take(4)}" },
                number = if (berth.number > 0) berth.number else nextNumber
            )
            berths.add(newBerth)
            snackbarMessage = "Novo berço cadastrado: ${newBerth.name}"
        }
    }

    fun deleteBerth(berthId: String) {
        val removed = berths.firstOrNull { it.id == berthId }
        berths.removeAll { it.id == berthId }
        snackbarMessage = "Berço excluído: ${removed?.name ?: berthId}"
    }

    // --- CRUD de Navios / IMO (RF007) ---
    fun addOrUpdateVessel(vessel: RegisteredVessel, originalImo: String? = null): Result<String> {
        val normalizedImo = vessel.imoCode.trim().uppercase()
        if (!IMO_PATTERN.matches(normalizedImo)) {
            return Result.failure(IllegalArgumentException("RN007: O código deve seguir o padrão IMO-xxxxxxx (7 dígitos)."))
        }
        val duplicate = vessels.any { it.imoCode.equals(normalizedImo, ignoreCase = true) && !it.imoCode.equals(originalImo, ignoreCase = true) }
        if (duplicate) {
            return Result.failure(IllegalStateException("RN007: Já existe um navio cadastrado com $normalizedImo."))
        }
        val clean = vessel.copy(imoCode = normalizedImo)
        val idx = vessels.indexOfFirst { it.imoCode.equals(originalImo ?: normalizedImo, ignoreCase = true) }
        if (idx >= 0) {
            vessels[idx] = clean
            snackbarMessage = "Navio atualizado: ${clean.shipName} ($normalizedImo)"
        } else {
            vessels.add(0, clean)
            snackbarMessage = "Navio cadastrado: ${clean.shipName} ($normalizedImo)"
        }
        return Result.success("Salvo")
    }

    fun deleteVessel(imoCode: String) {
        vessels.removeAll { it.imoCode == imoCode }
        snackbarMessage = "Embarcação removida: $imoCode"
    }

    // --- CRUD de Perfis de Carga (RF006) ---
    fun addOrUpdatePortCargo(item: PortCargoCatalogItem, originalCode: String? = null) {
        val code = item.productCode.trim().uppercase()
        val clean = item.copy(productCode = code)
        val idx = portCargos.indexOfFirst { it.productCode.equals(originalCode ?: code, ignoreCase = true) }
        if (idx >= 0) {
            portCargos[idx] = clean
            snackbarMessage = "Perfil de carga atualizado: ${clean.name}"
        } else {
            portCargos.add(0, clean)
            snackbarMessage = "Perfil de carga cadastrado: ${clean.name}"
        }
    }

    fun deletePortCargo(productCode: String) {
        portCargos.removeAll { it.productCode == productCode }
        snackbarMessage = "Perfil de carga removido: $productCode"
    }

    companion object {
        const val PAGE_SIZE = 5
        const val DEFAULT_BASE_URL = "http://10.0.2.2:8080"
        private val IMO_PATTERN = Regex("IMO-\\d{7}")
    }
}
