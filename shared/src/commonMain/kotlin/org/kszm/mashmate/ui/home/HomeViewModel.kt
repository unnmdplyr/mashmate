package org.kszm.mashmate.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.kszm.mashmate.domain.DuplicateYearException
import org.kszm.mashmate.domain.Year
import org.kszm.mashmate.service.YearService
import kotlin.time.Clock

data class HomeState(
    /** Newest first. */
    val years: List<Year> = emptyList(),
    val selectedYear: Year? = null,
    /** The calendar year today; the only one the UI lets the user add. */
    val currentYear: Int,
    val loading: Boolean = true,
) {
    val canAddCurrentYear get() = !loading && years.none { it.value == currentYear }
}

/**
 * The year selector on the home screen. The current year is selected by default; without it, the newest year is,
 * and the current year is offered for adding. A year the user picked stays selected while it exists.
 */
class HomeViewModel(private val yearService: YearService, clock: Clock, timeZone: TimeZone) : ViewModel() {
    private val currentYear = clock.now().toLocalDateTime(timeZone).year
    private val pickedYearId = MutableStateFlow<String?>(null)

    val state: StateFlow<HomeState> = combine(yearService.observeYears(), pickedYearId) { years, picked ->
        HomeState(
            years = years,
            selectedYear = years.firstOrNull { it.id == picked }
                ?: years.firstOrNull { it.value == currentYear }
                ?: years.firstOrNull(),
            currentYear = currentYear,
            loading = false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState(currentYear = currentYear))

    fun selectYear(id: String) {
        pickedYearId.value = id
    }

    /** Adds the current year and selects it. */
    fun addCurrentYear() {
        viewModelScope.launch {
            // If it was added meanwhile (e.g. by an import), no pick is needed: the current year is the default.
            pickedYearId.value = try {
                yearService.createYear(currentYear).id
            } catch (_: DuplicateYearException) {
                null
            }
        }
    }
}
