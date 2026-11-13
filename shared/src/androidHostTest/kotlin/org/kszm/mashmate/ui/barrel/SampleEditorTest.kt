package org.kszm.mashmate.ui.barrel

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.kszm.mashmate.domain.AbvEstimator
import org.kszm.mashmate.domain.Field
import org.kszm.mashmate.domain.Sample
import org.kszm.mashmate.domain.ValidationError
import org.kszm.mashmate.service.BarrelInput
import org.kszm.mashmate.service.SampleInput
import org.kszm.mashmate.service.ServiceFixture
import org.kszm.mashmate.ui.ViewModelScope
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/** The sample sheet's logic, through the barrel screen's view model that owns it. */
class SampleEditorTest {

    private val fixture = ServiceFixture()
    private val scope = ViewModelScope()
    private val day0 = Instant.parse("2026-09-28T08:10:00Z")

    @AfterTest
    fun tearDown() {
        scope.close()
        fixture.close()
    }

    private suspend fun barrel(): String {
        val year = fixture.years.createYear(2026)
        return fixture.barrels.createBarrel(year.id, BarrelInput(name = "Plum 1", addedAt = day0)).id
    }

    private fun editor(barrelId: String) =
        scope.track(BarrelViewModel(barrelId, fixture.barrels, fixture.samples, fixture.clock)).samples

    private suspend fun samples(barrelId: String) = fixture.samples.observeSamples(barrelId).first().map { it.sample }

    @Test
    fun aNewSampleStartsNowAndIsSavedWithADecimalComma() = runTest {
        val id = barrel()
        val editor = editor(id)

        editor.startNew()
        assertEquals(fixture.clock.now, editor.form.value?.takenAt)
        editor.onBrixChange("18,2")
        editor.onTemperatureChange(" 18.5 ")
        editor.onNoteChange("Mash filled")
        editor.save()

        assertNull(editor.form.first { it == null })
        val sample = samples(id).single()
        assertEquals(listOf(18.5, null, 18.2, "Mash filled"), with(sample) { listOf(temperatureC, ph, brix, note) })
    }

    @Test
    fun anEmptySampleIsRejectedUntilSomethingIsEntered() = runTest {
        val id = barrel()
        val editor = editor(id)
        editor.startNew()

        editor.save()

        assertTrue(editor.form.first { it?.nothingMeasured == true }!!.nothingMeasured)
        editor.onNoteChange("Stirred")
        assertEquals(false, editor.form.value?.nothingMeasured)
        assertEquals(emptyList(), samples(id))
    }

    @Test
    fun textThatIsNotANumberIsShownAndNothingIsSaved() = runTest {
        val id = barrel()
        val editor = editor(id)
        editor.startNew()
        editor.onPhChange("3.6.2")

        editor.save()

        assertEquals(setOf(Field.PH), editor.form.value?.notANumber)
        assertEquals(emptyList(), samples(id))
        editor.onPhChange("3.62")
        assertEquals(emptySet(), editor.form.value?.notANumber)
    }

    @Test
    fun aValueOutOfRangeIsReportedAtItsField() = runTest {
        val editor = editor(barrel())
        editor.startNew()
        editor.onPhChange("15")

        editor.save()

        val form = editor.form.first { it?.errors?.isNotEmpty() == true }
        assertEquals(ValidationError.OutOfRange(Field.PH, 0.0, 14.0), form?.errors?.get(Field.PH))
    }

    @Test
    fun editingShowsTheValuesAsTypedAndSavesChanges() = runTest {
        val id = barrel()
        val sample = fixture.samples.createSample(id, SampleInput(takenAt = day0, temperatureC = 18.0, ph = 3.62))
        val editor = editor(id)

        editor.startEdit(sample)
        val form = assertNotNull(editor.form.value)
        assertEquals(listOf("18", "3.62", "", ""), with(form) { listOf(temperature, ph, brix, note) })
        editor.onPhChange("")
        editor.onBrixChange("17.6")
        editor.save()

        editor.form.first { it == null }
        val saved = fixture.samples.getSample(sample.id)
        assertEquals(listOf(18.0, null, 17.6), listOf(saved?.temperatureC, saved?.ph, saved?.brix))
    }

    @Test
    fun deletingRemovesTheSampleAndClosesTheSheet() = runTest {
        val id = barrel()
        val sample = fixture.samples.createSample(id, SampleInput(takenAt = day0, note = "Stirred"))
        val editor = editor(id)
        editor.startEdit(sample)

        editor.delete()

        assertNull(editor.form.value)
        fixture.samples.observeSamples(id).first { it.isEmpty() }
    }

    @Test
    fun savingIntoABarrelClosedMeanwhileClosesTheSheetWithoutSaving() = runTest {
        val id = barrel()
        val editor = editor(id)
        editor.startNew()
        editor.onBrixChange("18.2")
        fixture.barrels.closeBarrel(id, day0, "Distilled")

        editor.save()

        assertNull(editor.form.first { it == null })
        assertEquals(emptyList(), samples(id))
    }

    @Test
    fun theAbvPreviewStartsFromTheBarrelsFirstBrix() {
        val first = Sample("s1", "b", day0, null, null, 18.2, null, day0, day0)
        val later = SampleForm(sampleId = null, takenAt = day0 + 20.days, brix = "4.9")

        val (abv, start) = assertNotNull(SampleEditor.previewAbv(later, listOf(first)))

        assertEquals(18.2, start)
        assertEquals(AbvEstimator.estimate(18.2, 4.9), abv)
        // Typing the first Brix reading itself: it is the start, so the estimate is 0.
        assertEquals(0.0 to 16.0, SampleEditor.previewAbv(SampleForm("s1", day0, brix = "16"), listOf(first)))
        assertNull(SampleEditor.previewAbv(SampleForm(null, day0, brix = ""), listOf(first)))
    }
}
