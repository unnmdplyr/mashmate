package org.kszm.mashmate.ui.barrel

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.kszm.mashmate.domain.Field
import org.kszm.mashmate.domain.ValidationError
import org.kszm.mashmate.service.BarrelInput
import org.kszm.mashmate.service.ServiceFixture
import org.kszm.mashmate.ui.ViewModelScope
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class BarrelFormViewModelTest {

    private val fixture = ServiceFixture()
    private val scope = ViewModelScope()
    private val addedAt = Instant.parse("2026-09-28T06:00:00Z")

    @AfterTest
    fun tearDown() {
        scope.close()
        fixture.close()
    }

    private fun viewModel(mode: BarrelFormMode) = scope.track(BarrelFormViewModel(mode, fixture.barrels, fixture.years, fixture.clock))

    private suspend fun BarrelFormViewModel.settled() = state.first { !it.loading && !it.saving }

    @Test
    fun aNewBarrelIsSavedWithTheEnteredFields() = runTest {
        val year = fixture.years.createYear(2026)
        val viewModel = viewModel(BarrelFormMode.New(year.id))
        viewModel.onNameChange(" Plum 1 ")
        viewModel.onNoteChange("Bistrica")
        viewModel.onVolumeChange("200")
        viewModel.onAddedAtChange(addedAt)

        viewModel.save()

        assertTrue(viewModel.state.first { it.done }.done)
        val barrel = fixture.barrels.observeBarrels(year.id).first().single()
        assertEquals(listOf("Plum 1", "Bistrica", null, 200, addedAt), with(barrel) { listOf(name, note, fruitType, volumeLiters, addedAt) })
    }

    @Test
    fun aNewBarrelStartsAtTheCurrentTimeAndShowsItsYear() = runTest {
        val year = fixture.years.createYear(2026)

        val state = viewModel(BarrelFormMode.New(year.id)).state.first { it.year != null }

        assertEquals(fixture.clock.now, state.addedAt)
        assertEquals(2026, state.year)
    }

    @Test
    fun aMissingNameIsShownAndEditingTheNameClearsIt() = runTest {
        val year = fixture.years.createYear(2026)
        val viewModel = viewModel(BarrelFormMode.New(year.id))

        viewModel.save()

        val state = viewModel.state.first { it.errors.isNotEmpty() }
        assertEquals(ValidationError.Required(Field.NAME), state.errors[Field.NAME])
        assertFalse(state.done)
        viewModel.onNameChange("P")
        assertEquals(emptyMap(), viewModel.state.value.errors)
    }

    @Test
    fun aVolumeThatIsNotAWholeNumberIsRejectedBeforeSaving() = runTest {
        val year = fixture.years.createYear(2026)
        val viewModel = viewModel(BarrelFormMode.New(year.id))
        viewModel.onNameChange("Plum 1")
        viewModel.onVolumeChange("12.5")

        viewModel.save()

        assertEquals(ValidationError.OutOfRange(Field.VOLUME_LITERS, 1.0, 1000.0), viewModel.state.value.errors[Field.VOLUME_LITERS])
        assertEquals(emptyList(), fixture.barrels.observeBarrels(year.id).first())
    }

    @Test
    fun aVolumeOutOfRangeIsReportedByTheService() = runTest {
        val year = fixture.years.createYear(2026)
        val viewModel = viewModel(BarrelFormMode.New(year.id))
        viewModel.onNameChange("Plum 1")
        viewModel.onVolumeChange("1001")

        viewModel.save()

        val state = viewModel.state.first { it.errors.isNotEmpty() }
        assertEquals(ValidationError.OutOfRange(Field.VOLUME_LITERS, 1.0, 1000.0), state.errors[Field.VOLUME_LITERS])
    }

    @Test
    fun aNameTheYearAlreadyHasIsReported() = runTest {
        val year = fixture.years.createYear(2026)
        fixture.barrels.createBarrel(year.id, BarrelInput(name = "Plum 1", addedAt = addedAt))
        val viewModel = viewModel(BarrelFormMode.New(year.id))
        viewModel.onNameChange("PLUM 1")

        viewModel.save()

        val state = viewModel.state.first { it.duplicateName }
        assertFalse(state.done)
        viewModel.onNameChange("Plum 2")
        assertFalse(viewModel.state.value.duplicateName)
    }

    @Test
    fun editingLoadsTheBarrelAndSavesTheChanges() = runTest {
        val year = fixture.years.createYear(2026)
        val barrel = fixture.barrels.createBarrel(
            year.id,
            BarrelInput(name = "Plum 1", fruitType = "Plum", volumeLiters = 200, addedAt = addedAt),
        )
        val viewModel = viewModel(BarrelFormMode.Edit(barrel.id))

        val loaded = viewModel.settled()
        assertEquals(listOf("Plum 1", "", "Plum", "200", addedAt), with(loaded) { listOf(name, note, fruitType, volume, addedAt) })
        assertEquals(2026, loaded.year)

        viewModel.onVolumeChange("")
        viewModel.onNoteChange("Destoned")
        viewModel.save()

        viewModel.state.first { it.done }
        val saved = fixture.barrels.getBarrel(barrel.id)
        assertEquals(listOf(null, "Destoned"), listOf(saved?.volumeLiters, saved?.note))
    }

    @Test
    fun editingABarrelThatNoLongerExistsClosesTheForm() = runTest {
        assertTrue(viewModel(BarrelFormMode.Edit("missing")).state.first { it.done }.done)
    }
}
