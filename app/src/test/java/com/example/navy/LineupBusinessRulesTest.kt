package com.example.navy

import com.example.navy.data.local.SantosPortDefaultData
import com.example.navy.data.model.CargoCategory
import com.example.navy.data.model.RegisteredVessel
import com.example.navy.data.model.ShipSchedule
import com.example.navy.data.model.ShipStatus
import com.example.navy.data.model.calculateDeterministicStayDays
import com.example.navy.ui.MainViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LineupBusinessRulesTest {

    @Test
    fun mockDataset_has60Berths_andValidTideTables_withoutInitialConflicts() {
        val berths = SantosPortDefaultData.createBerthsWithMockSchedules()
        val tides = SantosPortDefaultData.createTideTables()
        val activeTide = tides.first { it.isActive }

        assertEquals(60, berths.size)
        assertEquals(3, tides.size)
        tides.forEach { table ->
            assertEquals(30, table.days.size)
            assertEquals(1440, table.days.sumOf { it.measurements.size })
        }

        // Nenhum berço pode iniciar com sobreposição (RN001) ou em maré baixa (RN002)
        berths.forEach { berth ->
            berth.schedules.forEach { sch ->
                assertFalse(
                    "Sobreposição inicial detectada em ${berth.name} para ${sch.shipName}",
                    berth.hasOverlap(sch.startDay, sch.endDay, ignoreScheduleId = sch.id)
                )
                assertTrue(
                    "Conflito de maré baixa inicial em ${berth.name} para ${sch.shipName}",
                    berth.getLowTideConflictDays(sch.startDay, sch.endDay, activeTide).isEmpty()
                )
            }
        }
    }

    @Test
    fun rn001_berthHasOverlap_respectsBoundaryAndDetectsCollisions() {
        val berths = SantosPortDefaultData.createBerthsWithMockSchedules()
        val berth01 = berths.first() // tem sch-001 (2..10), sch-002 (14..19), sch-003 (24..28)

        assertFalse(berth01.hasOverlap(10, 14)) // Toca exatamente nas bordas (FA <= IB)
        assertTrue(berth01.hasOverlap(9, 13))  // Sobrepõe sch-001
        assertFalse(berth01.hasOverlap(2, 10, ignoreScheduleId = "sch-001")) // Ignora a si mesmo
    }

    @Test
    fun rn002_and_rn001_viewModelBlocksInvalidSchedules_andAllowsValidMoves() {
        val vm = MainViewModel()

        // Dia 12 é bloqueado na tábua Novembro/2026 (RN002)
        val lowTideAttempt = vm.addOrUpdateShip(
            "berth-01",
            ShipSchedule(
                id = "",
                imoCode = "IMO-9810100",
                shipName = "MV Teste Maré",
                dischargeCargo = "Trigo",
                loadCargo = "Soja",
                tonnage = 30000,
                startDay = 11,
                endDay = 13,
                status = ShipStatus.PROGRAMADO,
                berthId = "berth-01"
            )
        )
        assertTrue(lowTideAttempt.isFailure)
        assertTrue(lowTideAttempt.exceptionOrNull()?.message?.contains("RN002") == true)

        // Colisão no mesmo berço (sch-001 ocupa 2..10 no berth-01) (RN001)
        val overlapAttempt = vm.addOrUpdateShip(
            "berth-01",
            ShipSchedule(
                id = "",
                imoCode = "IMO-9810101",
                shipName = "MV Teste Colisão",
                dischargeCargo = "Trigo",
                loadCargo = "Soja",
                tonnage = 30000,
                startDay = 5,
                endDay = 8,
                status = ShipStatus.CONFIRMADO,
                berthId = "berth-01"
            )
        )
        assertTrue(overlapAttempt.isFailure)
        assertTrue(overlapAttempt.exceptionOrNull()?.message?.contains("RN001") == true)

        // Movimento válido no berth-01 para sch-002 (14..19 -> 15..20)
        val validMove = vm.moveOrResizeShip("berth-01", "sch-002", 15, 20)
        assertTrue(validMove.isSuccess)
        val updated = vm.berths.first { it.id == "berth-01" }.schedules.first { it.id == "sch-002" }
        assertEquals(15, updated.startDay)
        assertEquals(20, updated.endDay)
    }

    @Test
    fun rn004_stayDaysCalculation_usesCeilDivision() {
        assertEquals(3, calculateDeterministicStayDays(68500, 28000))
        assertEquals(2, calculateDeterministicStayDays(56000, 28000))
        assertEquals(1, calculateDeterministicStayDays(10000, 28000))
    }

    @Test
    fun rn007_duplicateImoIsRejected_andCategoryFilterWorks() {
        val vm = MainViewModel()
        val duplicate = vm.addOrUpdateVessel(
            RegisteredVessel(
                imoCode = "IMO-9810100",
                shipName = "MV Duplicado",
                vesselClass = "Panamax",
                maxDraft = 14.0,
                defaultTonnage = 50000,
                defaultDischargeCargo = "Trigo",
                defaultLoadCargo = "Soja"
            )
        )
        assertTrue(duplicate.isFailure)

        vm.selectCategoryFilter(CargoCategory.CONTEINERES)
        assertTrue(vm.filteredBerths.isNotEmpty())
        assertTrue(vm.filteredBerths.all { it.category == CargoCategory.CONTEINERES })
    }
}
