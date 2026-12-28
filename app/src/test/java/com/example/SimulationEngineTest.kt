package com.example

import com.example.domain.model.*
import com.example.domain.simulation.RealTimeClock
import com.example.domain.simulation.SimulationEngine
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class SimulationEngineTest {

    @Test
    fun realTimeClock_startsOnJan1OfChosenYearAndAdvances1To1() {
        val createdAt = 1_700_000_000_000L
        val dt0 = RealTimeClock.computeGameDateTime(createdAt, 2028, createdAt)
        assertEquals(2028, dt0.year)
        assertEquals(1, dt0.month)
        assertEquals(1, dt0.dayOfMonth)
        assertTrue(dt0.isLeapYear)

        val dtLater = RealTimeClock.computeGameDateTime(createdAt, 2028, createdAt + 86_400_000L + 3_600_000L)
        assertEquals(2, dtLater.dayOfMonth)
        assertEquals(10, dtLater.hour)
    }

    @Test
    fun realTimeClock_supportsHistoricalYearsAndCenturyLeapRules() {
        val createdAt = 1_700_000_000_000L
        val y1990 = RealTimeClock.computeGameDateTime(createdAt, 1990, createdAt)
        assertEquals(1990, y1990.year)
        assertEquals(1, y1990.month)
        assertEquals(1, y1990.dayOfMonth)
        assertFalse(y1990.isLeapYear)

        val y2010 = RealTimeClock.computeGameDateTime(createdAt, 2010, createdAt + 2L * 86_400_000L)
        assertEquals(2010, y2010.year)
        assertEquals(3, y2010.dayOfMonth)

        val y1900 = RealTimeClock.computeGameDateTime(createdAt, 1900, createdAt)
        assertEquals(1900, y1900.year)
        assertFalse(y1900.isLeapYear)

        val y2000 = RealTimeClock.computeGameDateTime(createdAt, 2000, createdAt)
        assertEquals(2000, y2000.year)
        assertTrue(y2000.isLeapYear)
    }

    @Test
    fun constructionValidation_blocksUnownedPlotsAndCollisions() {
        val bundle = SimulationEngine.createInitialWorld(
            institutionName = "Colegio Test",
            startYear = 2026,
            mode = GameMode.CAREER,
            cityPreset = AcademicCatalog.globalCities.first(),
            nowEpochMs = 1_700_000_000_000L,
            seed = 7
        )
        // Unowned plot at (0,0) must fail
        assertFalse(
            SimulationEngine.canPlaceBuilding(
                FacilityType.CLASSROOM, 0, 0, 0, bundle.plots, bundle.buildings
            )
        )
        // Overlapping starter building at (8,8) must fail
        assertFalse(
            SimulationEngine.canPlaceBuilding(
                FacilityType.CLASSROOM, 8, 8, 0, bundle.plots, bundle.buildings
            )
        )
        // Free spot inside owned center parcel (8..15, 8..15): try (11,10) with small room
        assertTrue(
            SimulationEngine.canPlaceBuilding(
                FacilityType.OFFICE, 12, 10, 0, bundle.plots, bundle.buildings
            )
        )
    }

    @Test
    fun offlineSimulation_advancesEconomyPopulationAndEvents() {
        val t0 = 1_700_000_000_000L
        val bundle = SimulationEngine.createInitialWorld(
            institutionName = "Liceo Global",
            startYear = 2026,
            mode = GameMode.CAREER,
            cityPreset = AcademicCatalog.globalCities.first(),
            nowEpochMs = t0,
            seed = 123
        )
        val threeDaysLater = t0 + 3L * 86_400_000L
        val result = SimulationEngine.simulateOfflineProgress(
            save = bundle.save,
            buildings = bundle.buildings,
            students = bundle.students,
            staff = bundle.staff,
            events = bundle.events,
            research = bundle.research,
            nowEpochMs = threeDaysLater,
            rng = Random(42)
        )
        assertNotNull(result)
        val res = result!!
        assertEquals(3, res.report.daysAdvanced)
        assertTrue(res.report.income > 0.0)
        assertTrue(res.report.expenses > 0.0)
        assertTrue(res.report.eventsHeld >= 1)
        assertEquals(threeDaysLater, res.updatedSave.lastSimulatedEpochMs)
        assertTrue(res.newTransactions.isNotEmpty())
    }

    @Test
    fun economyAndSchedule_generateValidResults() {
        val bundle = SimulationEngine.createInitialWorld(
            institutionName = "Universidad Test",
            startYear = 2026,
            mode = GameMode.CAREER,
            cityPreset = AcademicCatalog.globalCities.first(),
            nowEpochMs = 1_700_000_000_000L,
            seed = 5
        )
        val income = SimulationEngine.calculateDailyIncome(bundle.students, bundle.buildings, 35.0)
        val expense = SimulationEngine.calculateDailyExpenses(bundle.staff, bundle.buildings, 0.0, WeatherType.SUNNY, false)
        assertTrue(income > 0.0)
        assertTrue(expense > 0.0)

        val slots = SimulationEngine.generateAutoSchedule(
            bundle.buildings, bundle.staff, listOf(EducationStage.PRIM_1, EducationStage.ESO_1)
        )
        assertTrue(slots.isNotEmpty())
    }
}
