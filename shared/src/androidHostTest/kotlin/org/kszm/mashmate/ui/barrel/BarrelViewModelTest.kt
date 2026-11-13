package org.kszm.mashmate.ui.barrel

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.kszm.mashmate.service.BarrelInput
import org.kszm.mashmate.service.SampleInput
import org.kszm.mashmate.service.ServiceFixture
import org.kszm.mashmate.ui.ViewModelScope
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class BarrelViewModelTest {

    private val fixture = ServiceFixture()
    private val scope = ViewModelScope()

    @AfterTest
    fun tearDown() {
        scope.close()
        fixture.close()
    }

    private suspend fun createBarrel(name: String = "Plum 1"): String {
        val year = fixture.years.createYear(2026)
        return fixture.barrels.createBarrel(year.id, BarrelInput(name = name, addedAt = fixture.clock.now)).id
    }

    private fun viewModel(barrelId: String) = scope.track(BarrelViewModel(barrelId, fixture.barrels, fixture.samples, fixture.clock))

    @Test
    fun showsTheBarrelAndItsSampleCount() = runTest {
        val id = createBarrel()
        fixture.samples.createSample(id, SampleInput(takenAt = fixture.clock.now, brix = 18.2))
        fixture.samples.createSample(id, SampleInput(takenAt = fixture.clock.now, note = "Stirred"))

        val state = viewModel(id).state.first { !it.loading }

        assertEquals("Plum 1", state.barrel?.name)
        assertEquals(2, state.summary.sampleCount)
        // Newest first; both were taken at the same time, so the later created one comes first.
        assertEquals(listOf("Stirred", null), state.samples.map { it.sample.note })
    }

    @Test
    fun anEditShowsUpRightAway() = runTest {
        val id = createBarrel()
        val viewModel = viewModel(id)
        viewModel.state.first { !it.loading }

        fixture.barrels.updateBarrel(id, BarrelInput(name = "Plum 2", addedAt = fixture.clock.now))

        assertEquals("Plum 2", viewModel.state.first { it.barrel?.name == "Plum 2" }.barrel?.name)
    }

    @Test
    fun deletingRemovesTheBarrelAndTheScreenIsGone() = runTest {
        val id = createBarrel()
        val viewModel = viewModel(id)
        viewModel.state.first { !it.loading }

        viewModel.delete()

        assertTrue(viewModel.state.first { it.gone }.gone)
        assertNull(fixture.barrels.getBarrel(id))
    }

    @Test
    fun aMissingBarrelIsGoneAtOnce() = runTest {
        assertTrue(viewModel("missing").state.first { !it.loading }.gone)
    }

    @Test
    fun theCloseDialogStartsWithTodayAndNoNote() = runTest {
        val viewModel = viewModel(createBarrel())
        viewModel.state.first { !it.loading }

        assertEquals(ClosingDraft(fixture.clock.now, ""), viewModel.closingDraft())
    }

    @Test
    fun closingAndReopeningShowUpAndTheNextCloseOffersTheEarlierDateAndNote() = runTest {
        val id = createBarrel()
        val viewModel = viewModel(id)
        viewModel.state.first { !it.loading }
        val closedAt = Instant.parse("2026-10-25T10:00:00Z")

        viewModel.close(closedAt, "Distilled")
        val closed = viewModel.state.first { it.barrel?.closed == true }.barrel
        assertEquals(listOf(closedAt, "Distilled"), listOf(closed?.closedAt, closed?.closedNote))

        viewModel.reopen()
        viewModel.state.first { it.barrel?.closed == false }
        assertEquals(ClosingDraft(closedAt, "Distilled"), viewModel.closingDraft())
    }
}
