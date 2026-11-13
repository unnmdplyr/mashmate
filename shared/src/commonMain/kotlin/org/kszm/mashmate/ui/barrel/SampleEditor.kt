package org.kszm.mashmate.ui.barrel

import org.kszm.mashmate.domain.BarrelClosedException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.kszm.mashmate.domain.AbvEstimator
import org.kszm.mashmate.domain.Field
import org.kszm.mashmate.domain.NotFoundException
import org.kszm.mashmate.domain.Sample
import org.kszm.mashmate.domain.ValidationError
import org.kszm.mashmate.domain.ValidationException
import org.kszm.mashmate.service.SampleInput
import org.kszm.mashmate.service.SampleService
import org.kszm.mashmate.ui.format.Formats
import kotlin.time.Clock
import kotlin.time.Instant

/** The sample sheet as typed. The numbers are text, so "18," can be typed on the way to "18,2". */
data class SampleForm(
    /** Null for a new sample. */
    val sampleId: String?,
    val takenAt: Instant,
    val temperature: String = "",
    val ph: String = "",
    val brix: String = "",
    val note: String = "",
    /** Fields whose text is not a number, found before saving. */
    val notANumber: Set<Field> = emptySet(),
    /** Per field, the rule the last save broke. Cleared when the field is edited. */
    val errors: Map<Field, ValidationError> = emptyMap(),
    /** The last save had no value and no note. */
    val nothingMeasured: Boolean = false,
    val saving: Boolean = false,
)

/**
 * Adds, edits and deletes the samples of one barrel through a sheet. [form] is null while the sheet is closed.
 * The rules are checked by [SampleService] on save; only "is it a number" is checked here.
 */
class SampleEditor(
    private val barrelId: String,
    private val sampleService: SampleService,
    private val clock: Clock,
    private val scope: CoroutineScope,
) {
    private val _form = MutableStateFlow<SampleForm?>(null)
    val form: StateFlow<SampleForm?> = _form.asStateFlow()

    fun startNew() {
        _form.value = SampleForm(sampleId = null, takenAt = clock.now())
    }

    fun startEdit(sample: Sample) {
        _form.value = SampleForm(
            sampleId = sample.id,
            takenAt = sample.takenAt,
            temperature = sample.temperatureC?.let(Formats::editable).orEmpty(),
            ph = sample.ph?.let(Formats::editable).orEmpty(),
            brix = sample.brix?.let(Formats::editable).orEmpty(),
            note = sample.note.orEmpty(),
        )
    }

    fun close() {
        _form.value = null
    }

    fun onTakenAtChange(value: Instant) = edit { it.copy(takenAt = value) }

    fun onTemperatureChange(value: String) = edit(Field.TEMPERATURE_C) { it.copy(temperature = value) }

    fun onPhChange(value: String) = edit(Field.PH) { it.copy(ph = value) }

    fun onBrixChange(value: String) = edit(Field.BRIX) { it.copy(brix = value) }

    fun onNoteChange(value: String) = edit(Field.NOTE) { it.copy(note = value.take(Sample.NOTE_MAX_LENGTH)) }

    fun save() {
        val form = _form.value ?: return
        if (form.saving) return
        val texts = mapOf(Field.TEMPERATURE_C to form.temperature, Field.PH to form.ph, Field.BRIX to form.brix)
        val notANumber = texts.filterValues { it.isNotBlank() && Formats.parseDecimal(it) == null }.keys
        if (notANumber.isNotEmpty()) {
            _form.update { it?.copy(notANumber = notANumber) }
            return
        }
        val input = SampleInput(
            takenAt = form.takenAt,
            temperatureC = Formats.parseDecimal(form.temperature),
            ph = Formats.parseDecimal(form.ph),
            brix = Formats.parseDecimal(form.brix),
            note = form.note,
        )

        _form.update { it?.copy(saving = true) }
        scope.launch {
            try {
                if (form.sampleId == null) sampleService.createSample(barrelId, input) else sampleService.updateSample(form.sampleId, input)
                _form.value = null
            } catch (e: ValidationException) {
                _form.update { current ->
                    current?.copy(
                        saving = false,
                        errors = e.errors.mapNotNull { error -> error.field?.let { it to error } }.toMap(),
                        nothingMeasured = ValidationError.NothingMeasured in e.errors,
                    )
                }
            } catch (_: NotFoundException) {
                // The barrel or the sample was deleted meanwhile.
                _form.value = null
            } catch (_: BarrelClosedException) {
                // Closed meanwhile (e.g. by an import); the screen now shows it as read only.
                _form.value = null
            }
        }
    }

    /** Deletes the sample being edited and closes the sheet. */
    fun delete() {
        val sampleId = _form.value?.sampleId ?: return
        _form.value = null
        scope.launch {
            try {
                sampleService.deleteSample(sampleId)
            } catch (_: NotFoundException) {
                // Already gone.
            } catch (_: BarrelClosedException) {
                // Closed meanwhile; the screen now shows it as read only.
            }
        }
    }

    private fun edit(field: Field? = null, change: (SampleForm) -> SampleForm) = _form.update { form ->
        form?.let(change)?.let {
            if (field == null) it else it.copy(notANumber = it.notANumber - field, errors = it.errors - field, nothingMeasured = false)
        }
    }

    companion object {
        /**
         * The ABV the sheet shows while typing, and the Brix it starts from: the barrel's earliest Brix reading,
         * counting the typed one. Null without a Brix typed in.
         */
        fun previewAbv(form: SampleForm, samples: List<Sample>): Pair<Double, Double>? {
            val brix = Formats.parseDecimal(form.brix) ?: return null
            val typed = Sample("typed", "", form.takenAt, null, null, brix, null, form.takenAt, form.takenAt)
            val start = AbvEstimator.originalBrix(samples.filter { it.id != form.sampleId } + typed) ?: return null
            return AbvEstimator.estimate(start, brix) to start
        }
    }
}

internal val ValidationError.field: Field?
    get() = when (this) {
        is ValidationError.Required -> field
        is ValidationError.TooLong -> field
        is ValidationError.OutOfRange -> field
        ValidationError.NothingMeasured -> null
    }
