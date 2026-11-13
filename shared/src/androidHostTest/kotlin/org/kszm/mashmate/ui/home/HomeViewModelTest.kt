package org.kszm.mashmate.ui.home

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import org.kszm.mashmate.service.BarrelInput
import org.kszm.mashmate.service.SampleInput
import org.kszm.mashmate.service.ServiceFixture
import org.kszm.mashmate.ui.ViewModelScope
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours

/** The fixture's clock says 2026-09-28, so the current year is 2026. */
class HomeViewModelTest {

    private val fixture = ServiceFixture()
    private val scope = ViewModelScope()

    @AfterTest
    fun tearDown() {
        scope.close()
        fixture.close()
    }

    private fun viewModel() = scope.track(HomeViewModel(fixture.years, fixture.barrels, fixture.samples, fixture.clock, TimeZone.UTC))

    /** The first state that has loaded and matches [condition]. */
    private suspend fun HomeViewModel.stateWhere(condition: (HomeState) -> Boolean = { true }) =
        state.first { !it.loading && condition(it) }

    @Test
    fun theCurrentYearIsSelectedByDefault() = runTest {
        fixture.years.createYear(2025)
        fixture.years.createYear(2026)

        val state = viewModel().stateWhere()

        assertEquals(listOf(2026, 2025), state.years.map { it.value })
        assertEquals(2026, state.selectedYear?.value)
        assertFalse(state.canAddCurrentYear)
    }

    @Test
    fun withoutTheCurrentYearTheNewestIsSelectedAndTheCurrentCanBeAdded() = runTest {
        fixture.years.createYear(2024)
        fixture.years.createYear(2025)

        val state = viewModel().stateWhere()

        assertEquals(2025, state.selectedYear?.value)
        assertTrue(state.canAddCurrentYear)
    }

    @Test
    fun anEmptyAppSelectsNothingAndOffersTheCurrentYear() = runTest {
        val state = viewModel().stateWhere()

        assertEquals(emptyList(), state.years)
        assertNull(state.selectedYear)
        assertTrue(state.canAddCurrentYear)
    }

    @Test
    fun addingTheCurrentYearSelectsIt() = runTest {
        fixture.years.createYear(2025)
        val viewModel = viewModel()
        viewModel.stateWhere()

        viewModel.addCurrentYear()

        val state = viewModel.stateWhere { it.years.size == 2 }
        assertEquals(2026, state.selectedYear?.value)
        assertFalse(state.canAddCurrentYear)
    }

    @Test
    fun aPickedYearStaysSelected() = runTest {
        val older = fixture.years.createYear(2024)
        fixture.years.createYear(2026)
        val viewModel = viewModel()

        viewModel.selectYear(older.id)

        assertEquals(2024, viewModel.stateWhere { it.selectedYear == older }.selectedYear?.value)
    }

    @Test
    fun deletingThePickedYearFallsBackToTheDefault() = runTest {
        val older = fixture.years.createYear(2024)
        fixture.years.createYear(2026)
        val viewModel = viewModel()
        viewModel.selectYear(older.id)
        viewModel.stateWhere { it.selectedYear == older }

        fixture.years.deleteYear(older.id)

        assertEquals(2026, viewModel.stateWhere { it.years.size == 1 }.selectedYear?.value)
    }

    @Test
    fun theSelectedYearsBarrelsAreListed() = runTest {
        val older = fixture.years.createYear(2025)
        val current = fixture.years.createYear(2026)
        fixture.barrels.createBarrel(older.id, barrel("Quince"))
        fixture.barrels.createBarrel(current.id, barrel("Plum 1"))
        fixture.barrels.createBarrel(current.id, barrel("Apricot").copy(addedAt = fixture.clock.now))
        val viewModel = viewModel()

        assertEquals(listOf("Plum 1", "Apricot"), viewModel.stateWhere { it.barrels.size == 2 }.barrels.map { it.barrel.name })

        viewModel.selectYear(older.id)
        assertEquals(listOf("Quince"), viewModel.stateWhere { it.selectedYear == older }.barrels.map { it.barrel.name })
    }

    @Test
    fun aNewBarrelAppearsInTheList() = runTest {
        val year = fixture.years.createYear(2026)
        val viewModel = viewModel()
        viewModel.stateWhere()

        fixture.barrels.createBarrel(year.id, barrel("Plum 1"))

        assertEquals(listOf("Plum 1"), viewModel.stateWhere { it.barrels.isNotEmpty() }.barrels.map { it.barrel.name })
    }

    private fun barrel(name: String) = BarrelInput(name = name, addedAt = fixture.clock.now - 1.hours)

    @Test
    fun closedBarrelsAreApartFromTheOpenOnesNewestClosedFirst() = runTest {
        val year = fixture.years.createYear(2026)
        val plum = fixture.barrels.createBarrel(year.id, barrel("Plum 1"))
        fixture.barrels.createBarrel(year.id, barrel("Apricot"))
        val pear = fixture.barrels.createBarrel(year.id, barrel("Pear"))
        fixture.barrels.closeBarrel(plum.id, fixture.clock.now - 2.hours, "Distilled")
        fixture.barrels.closeBarrel(pear.id, fixture.clock.now - 1.hours, null)

        val state = viewModel().stateWhere { it.barrels.size == 3 && it.closedBarrels.size == 2 }

        assertEquals(listOf("Apricot"), state.openBarrels.map { it.barrel.name })
        assertEquals(listOf("Pear", "Plum 1"), state.closedBarrels.map { it.barrel.name })
    }

    @Test
    fun eachBarrelShowsItsSampleCountAndLatestValues() = runTest {
        val year = fixture.years.createYear(2026)
        val barrel = fixture.barrels.createBarrel(year.id, barrel("Plum 1"))
        val viewModel = viewModel()
        viewModel.stateWhere { it.barrels.isNotEmpty() }

        fixture.samples.createSample(barrel.id, SampleInput(takenAt = fixture.clock.now - 1.hours, brix = 18.2))
        fixture.samples.createSample(barrel.id, SampleInput(takenAt = fixture.clock.now, temperatureC = 19.0))

        val summary = viewModel.stateWhere { it.barrels.single().summary.sampleCount == 2 }.barrels.single().summary
        assertEquals(listOf(19.0, 18.2), listOf(summary.temperatureC, summary.brix))
    }
}
