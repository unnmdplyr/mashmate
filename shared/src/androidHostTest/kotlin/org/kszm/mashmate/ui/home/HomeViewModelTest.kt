package org.kszm.mashmate.ui.home

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.TimeZone
import org.kszm.mashmate.service.ServiceFixture
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The fixture's clock says 2026-09-28, so the current year is 2026. */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val fixture = ServiceFixture()
    private val viewModels = mutableListOf<HomeViewModel>()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() {
        // Stop the view models' work while the test dispatcher is still there to cancel it on.
        viewModels.forEach { it.viewModelScope.cancel() }
        Dispatchers.resetMain()
        fixture.close()
    }

    private fun viewModel() = HomeViewModel(fixture.years, fixture.clock, TimeZone.UTC).also { viewModels += it }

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
}
