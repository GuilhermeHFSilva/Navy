package com.example.navy

import com.example.navy.data.local.FipsRailDefaultData
import com.example.navy.data.model.HopperStatus
import com.example.navy.data.model.LocomotiveArrival
import com.example.navy.data.model.LocomotiveArrivalStatus
import com.example.navy.data.model.LocomotiveStatus
import com.example.navy.data.model.PeraSlot
import com.example.navy.data.model.PeraSlotStatus
import com.example.navy.data.model.RailGauge
import com.example.navy.data.model.TrainComposition
import com.example.navy.data.model.WAGON_CODE_PATTERN
import com.example.navy.data.model.WagonCondition
import com.example.navy.data.model.WagonInspection
import com.example.navy.data.model.findArrivalConflict
import com.example.navy.data.model.findPeraConflict
import com.example.navy.data.model.grossTons
import com.example.navy.data.model.resolveAlignedRoute
import com.example.navy.data.model.tractionCapacityTons
import com.example.navy.data.model.wagonAllocationBlocker
import com.example.navy.ui.RailViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Testes das regras do Módulo Ferroviário (RN008..RN016) e da integridade da massa mocada. */
class RailBusinessRulesTest {

    @Test
    fun mockDataset_isConsistent_withoutInitialRuleViolations() {
        val wagons = FipsRailDefaultData.createWagons()
        val locos = FipsRailDefaultData.createLocomotives()
        val comps = FipsRailDefaultData.createCompositions(wagons)
        val slots = FipsRailDefaultData.createPeraSlots()
        val arrivals = FipsRailDefaultData.createLocomotiveArrivals()

        assertEquals(60, wagons.size)
        assertEquals(wagons.size, wagons.map { it.code }.toSet().size)
        wagons.forEach { assertTrue("Código inválido: ${it.code}", WAGON_CODE_PATTERN.matches(it.code)) }
        assertEquals(locos.size, locos.map { it.fleetNumber }.toSet().size)

        // RN008 — nenhuma janela inicial em conflito
        slots.forEach { assertNull("Conflito inicial em ${it.trainPrefix}", slots.findPeraConflict(it)) }

        // RN011/RN012/RN013 — composições iniciais válidas
        comps.forEach { comp ->
            comp.wagonCodes.forEach { code ->
                val wagon = wagons.first { it.code == code }
                assertNull(wagonAllocationBlocker(wagon, comp, comps, locos))
            }
            if (comp.wagonCodes.isNotEmpty()) {
                assertTrue(comp.grossTons(wagons) <= comp.tractionCapacityTons(locos))
            }
        }

        // RN016 — nenhuma chegada inicial em conflito
        arrivals.forEach { assertNull(arrivals.findArrivalConflict(it)) }
    }

    @Test
    fun rn008_peraSlots_respectBoundaries_andDetectOverlapPerHopper() {
        val vm = RailViewModel()
        // MOE-01 tem R-401 (06–11) e R-422 (13–18)
        val touching = PeraSlot("", "R-500", null, "MOE-01", 11, 13, 10, PeraSlotStatus.PROGRAMADO)
        assertTrue(vm.savePeraSlot(touching).isSuccess)

        val overlapping = PeraSlot("", "R-501", null, "MOE-01", 10, 12, 10, PeraSlotStatus.PROGRAMADO)
        val result = vm.savePeraSlot(overlapping)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()!!.message!!.startsWith("RN008"))

        // A mesma faixa horária em outra moega é permitida
        assertTrue(vm.savePeraSlot(overlapping.copy(hopperId = "MOE-02", startHour = 8, endHour = 12)).isSuccess)

        // Moega em manutenção (MOE-04) não recebe janelas
        assertTrue(vm.savePeraSlot(overlapping.copy(hopperId = "MOE-04")).isFailure)
    }

    @Test
    fun rn009_lockedOrBusySwitch_cannotToggle_andRouteFollowsPositions() {
        val vm = RailViewModel()
        // AMV-02 está travado
        assertTrue(vm.toggleSwitch("AMV-02").isFailure)
        vm.setSwitchLock("AMV-02", false)
        // Destravado, mas aponta para MOE-01 que está descarregando
        assertTrue(vm.toggleSwitch("AMV-02").isFailure)

        // AMV-04 aponta para MOE-03 (livre) → comuta para MOE-04
        assertTrue(vm.toggleSwitch("AMV-04").isSuccess)
        assertEquals(listOf("AMV-01", "AMV-03", "AMV-04", "MOE-04"), resolveAlignedRoute("AMV-01", vm.switches))
    }

    @Test
    fun rn010_wagonCode_formatAndUniqueness() {
        val vm = RailViewModel()
        val template = vm.wagons.first()
        assertTrue(vm.saveWagon(template.copy(code = "HFT12345"), null).isFailure)
        assertTrue(vm.saveWagon(template.copy(code = template.code), null).isFailure)
        assertTrue(vm.saveWagon(template.copy(code = "hft 999999-9"), null).isSuccess)
        assertNotNull(vm.wagons.firstOrNull { it.code == "HFT 999999-9" })
    }

    @Test
    fun rn011_failedInspection_releasesWagonFromComposition_andBlocksAllocation() {
        val vm = RailViewModel()
        val comp = vm.compositions.first { it.wagonCodes.isNotEmpty() }
        val code = comp.wagonCodes.first()

        vm.inspectWagon(code, WagonInspection(brakesOk = false, day = 5))
        assertEquals(WagonCondition.AVARIADO, vm.wagons.first { it.code == code }.condition)
        assertFalse(code in vm.compositions.first { it.id == comp.id }.wagonCodes)
        assertTrue(vm.allocateWagon(comp.id, code).isFailure)

        // Escotilha reprovada isolada → RESTRITO
        assertEquals(WagonCondition.RESTRITO, WagonInspection(hatchesOk = false).resultingCondition)
    }

    @Test
    fun rn011_wagonCannotBeInTwoCompositions() {
        val vm = RailViewModel()
        val owner = vm.compositions.first { it.wagonCodes.isNotEmpty() }
        val code = owner.wagonCodes.first()
        val other = vm.compositions.first { it.id != owner.id && it.wagonCodes.isEmpty() }
        val result = vm.allocateWagon(other.id, code)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()!!.message!!.startsWith("RN011"))
    }

    @Test
    fun rn012_gaugeCompatibility_andMixedGaugeAcceptsBoth() {
        assertTrue(RailGauge.MISTA.isCompatibleWith(RailGauge.LARGA))
        assertTrue(RailGauge.METRICA.isCompatibleWith(RailGauge.MISTA))
        assertFalse(RailGauge.LARGA.isCompatibleWith(RailGauge.METRICA))

        val vm = RailViewModel()
        val broadComp = vm.compositions.first { it.id == "cmp-01" } // locomotivas de bitola larga
        val meterWagon = vm.wagons.first { it.gauge == RailGauge.METRICA && it.condition == WagonCondition.APTO && vm.compositionOfWagon(it.code) == null }
        val result = vm.allocateWagon(broadComp.id, meterWagon.code)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()!!.message!!.startsWith("RN012"))
    }

    @Test
    fun rn013_tractionLimit_blocksOverweightComposition() {
        val vm = RailViewModel()
        // Composição com uma única locomotiva de cremalheira (1.100 t de tração)
        val saved = vm.saveComposition(
            TrainComposition("", "T-900", "Teste", "axis-02", "MOE-02", listOf("loc-10"), emptyList())
        )
        assertTrue(saved.isSuccess)
        val comp = vm.compositions.first { it.prefix == "T-900" }
        val candidates = vm.availableWagonsFor(comp.id).take(12)
        val results = candidates.map { vm.allocateWagon(comp.id, it.code) }
        assertTrue(results.any { it.isFailure && it.exceptionOrNull()!!.message!!.startsWith("RN013") })
        val finalComp = vm.compositions.first { it.id == comp.id }
        assertTrue(finalComp.grossTons(vm.wagons) <= finalComp.tractionCapacityTons(vm.locomotives))
    }

    @Test
    fun rn014_locomotiveInMaintenance_cannotBeScheduled() {
        val vm = RailViewModel()
        val inMaintenance = vm.locomotives.first { it.status == LocomotiveStatus.MANUTENCAO }
        val arrival = LocomotiveArrival("", inMaintenance.id, null, "yard-01", 10, 8, LocomotiveArrivalStatus.PREVISTA)
        assertTrue(vm.saveLocomotiveArrival(arrival).exceptionOrNull()!!.message!!.startsWith("RN014"))

        val comp = TrainComposition("", "T-901", "Teste", "axis-01", "MOE-02", listOf(inMaintenance.id), emptyList())
        assertTrue(vm.saveComposition(comp).exceptionOrNull()!!.message!!.startsWith("RN014"))
    }

    @Test
    fun rn015_fleetNumber_mustBeUnique() {
        val vm = RailViewModel()
        val existing = vm.locomotives.first()
        assertTrue(vm.saveLocomotive(existing.copy(id = "")).exceptionOrNull()!!.message!!.startsWith("RN015"))
        assertTrue(vm.saveLocomotive(existing.copy(id = "", fleetNumber = "5555")).isSuccess)
        assertTrue(vm.saveLocomotive(existing.copy(id = "", fleetNumber = "55A")).isFailure)
    }

    @Test
    fun rn016_sameLocomotive_needs12HoursBetweenArrivals() {
        val vm = RailViewModel()
        // loc-01 chega no Dia 3 às 05:00
        val tooClose = LocomotiveArrival("", "loc-01", null, "yard-01", 3, 14, LocomotiveArrivalStatus.PREVISTA)
        assertTrue(vm.saveLocomotiveArrival(tooClose).exceptionOrNull()!!.message!!.startsWith("RN016"))
        assertTrue(vm.saveLocomotiveArrival(tooClose.copy(hour = 17)).isSuccess)
    }

    @Test
    fun deletingComposition_releasesLinks_inPeraAndArrivals() {
        val vm = RailViewModel()
        vm.deleteComposition("cmp-01")
        assertTrue(vm.compositions.none { it.id == "cmp-01" })
        assertTrue(vm.peraSlots.none { it.compositionId == "cmp-01" })
        assertTrue(vm.locomotiveArrivals.none { it.compositionId == "cmp-01" })
    }

    @Test
    fun hopperUnloading_cannotEnterMaintenance() {
        val vm = RailViewModel()
        assertTrue(vm.setHopperStatus("MOE-01", HopperStatus.MANUTENCAO).isFailure)
        assertTrue(vm.setHopperStatus("MOE-01", HopperStatus.LIVRE).isSuccess)
        assertTrue(vm.setHopperStatus("MOE-01", HopperStatus.MANUTENCAO).isSuccess)
    }
}
