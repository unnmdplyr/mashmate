package org.kszm.mashmate.ui.barrel

import org.kszm.mashmate.domain.BarrelClosedException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.kszm.mashmate.domain.Barrel
import org.kszm.mashmate.domain.DuplicateBarrelNameException
import org.kszm.mashmate.domain.Field
import org.kszm.mashmate.domain.NotFoundException
import org.kszm.mashmate.domain.ValidationError
import org.kszm.mashmate.domain.ValidationException
import org.kszm.mashmate.service.BarrelInput
import org.kszm.mashmate.service.BarrelService
import org.kszm.mashmate.service.YearService
import kotlin.time.Clock
import kotlin.time.Instant

sealed interface BarrelFormMode {
    data class New(val yearId: String) : BarrelFormMode
    data class Edit(val barrelId: String) : BarrelFormMode
}

/** The form as typed: text fields hold exactly what the user entered. */
data class BarrelFormState(
    val name: String = "",
    val note: String = "",
    val fruitType: String = "",
    val volume: String = "",
    val addedAt: Instant,
    /** The year the barrel belongs to, e.g. 2026; null until loaded. */
    val year: Int? = null,
    /** Per field, the rule the last save broke; cleared when the field is edited. */
    val errors: Map<Field, ValidationError> = emptyMap(),
    val duplicateName: Boolean = false,
    val loading: Boolean = false,
    val saving: Boolean = false,
    /** Saved, or the barrel or its year disappeared meanwhile: either way the form should close. */
    val done: Boolean = false,
)

/** Creates a barrel in a year or edits one; the rules are checked by [BarrelService] on save. */
class BarrelFormViewModel(
    private val mode: BarrelFormMode,
    private val barrelService: BarrelService,
    yearService: YearService,
    clock: Clock,
) : ViewModel() {

    private val _state = MutableStateFlow(BarrelFormState(addedAt = clock.now(), loading = mode is BarrelFormMode.Edit))
    val state: StateFlow<BarrelFormState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            when (mode) {
                is BarrelFormMode.New -> {
                    val year = yearService.getYear(mode.yearId)
                    _state.update { it.copy(year = year?.value) }
                }
                is BarrelFormMode.Edit -> {
                    val barrel = barrelService.getBarrel(mode.barrelId)
                    val year = barrel?.let { yearService.getYear(it.yearId) }
                    _state.update { if (barrel == null) it.copy(loading = false, done = true) else barrel.toForm(it).copy(year = year?.value) }
                }
            }
        }
    }

    fun onNameChange(value: String) = _state.update { it.copy(name = value, errors = it.errors - Field.NAME, duplicateName = false) }

    fun onNoteChange(value: String) = _state.update { it.copy(note = value, errors = it.errors - Field.NOTE) }

    fun onFruitTypeChange(value: String) = _state.update { it.copy(fruitType = value, errors = it.errors - Field.FRUIT_TYPE) }

    fun onVolumeChange(value: String) = _state.update { it.copy(volume = value, errors = it.errors - Field.VOLUME_LITERS) }

    fun onAddedAtChange(value: Instant) = _state.update { it.copy(addedAt = value) }

    fun save() {
        val form = _state.value
        if (form.loading || form.saving || form.done) return
        val volumeText = form.volume.trim()
        val volume = volumeText.toIntOrNull()
        if (volumeText.isNotEmpty() && volume == null) {
            val range = Barrel.VOLUME_LITERS_RANGE
            val error = ValidationError.OutOfRange(Field.VOLUME_LITERS, range.first.toDouble(), range.last.toDouble())
            _state.update { it.copy(errors = it.errors + (Field.VOLUME_LITERS to error)) }
            return
        }
        val input = BarrelInput(form.name, form.note, form.fruitType, volume, form.addedAt)

        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            try {
                when (mode) {
                    is BarrelFormMode.New -> barrelService.createBarrel(mode.yearId, input)
                    is BarrelFormMode.Edit -> barrelService.updateBarrel(mode.barrelId, input)
                }
                _state.update { it.copy(saving = false, done = true) }
            } catch (e: ValidationException) {
                _state.update { it.copy(saving = false, errors = e.errors.mapNotNull { error -> error.field?.let { f -> f to error } }.toMap()) }
            } catch (_: DuplicateBarrelNameException) {
                _state.update { it.copy(saving = false, duplicateName = true) }
            } catch (_: NotFoundException) {
                _state.update { it.copy(saving = false, done = true) }
            } catch (_: BarrelClosedException) {
                // Closed meanwhile (e.g. by an import), so it cannot be edited; the form closes.
                _state.update { it.copy(saving = false, done = true) }
            }
        }
    }

    private fun Barrel.toForm(form: BarrelFormState) = form.copy(
        name = name,
        note = note.orEmpty(),
        fruitType = fruitType.orEmpty(),
        volume = volumeLiters?.toString().orEmpty(),
        addedAt = addedAt,
        loading = false,
    )
}
