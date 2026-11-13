package org.kszm.mashmate.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.kszm.mashmate.domain.Barrel
import org.kszm.mashmate.domain.DuplicateYearException
import org.kszm.mashmate.domain.Year
import org.kszm.mashmate.service.BarrelService
import org.kszm.mashmate.service.SampleService
import org.kszm.mashmate.service.YearService
import org.kszm.mashmate.ui.barrel.BarrelSummary
import kotlin.time.Clock

/** A barrel on the home screen with what its card shows of its samples. */
data class BarrelItem(val barrel: Barrel, val summary: BarrelSummary)

data class HomeState(
    /** Newest first. */
    val years: List<Year> = emptyList(),
    val selectedYear: Year? = null,
    /** The selected year's barrels, in the order they were added. */
    val barrels: List<BarrelItem> = emptyList(),
    /** The calendar year today; the only one the UI lets the user add. */
    val currentYear: Int,
    val loading: Boolean = true,
) {
    val canAddCurrentYear get() = !loading && years.none { it.value == currentYear }

    /** The barrels still in work, in the order they were added. */
    val openBarrels get() = barrels.filterNot { it.barrel.closed }

    /** The closed barrels, most recently closed first; Home shows them folded below the open ones. */
    val closedBarrels get() = barrels.filter { it.barrel.closed }.sortedByDescending { it.barrel.closedAt }
}

/**
 * The home screen: the years, and the selected year's barrels with their latest values. The current year is
 * selected by default; without it, the newest year is, and the current year is offered for adding. A year the user
 * picked stays selected while it exists.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val yearService: YearService,
    private val barrelService: BarrelService,
    private val sampleService: SampleService,
    clock: Clock,
    timeZone: TimeZone,
) : ViewModel() {
    private val currentYear = clock.now().toLocalDateTime(timeZone).year
    private val pickedYearId = MutableStateFlow<String?>(null)

    val state: StateFlow<HomeState> = combine(yearService.observeYears(), pickedYearId) { years, picked ->
        val selected = years.firstOrNull { it.id == picked }
            ?: years.firstOrNull { it.value == currentYear }
            ?: years.firstOrNull()
        years to selected
    }.flatMapLatest { (years, selected) ->
        val barrels = if (selected == null) flowOf(emptyList()) else barrelItems(selected.id)
        barrels.map { HomeState(years, selected, it, currentYear, loading = false) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState(currentYear = currentYear))

    private fun barrelItems(yearId: String): Flow<List<BarrelItem>> = barrelService.observeBarrels(yearId).flatMapLatest { barrels ->
        if (barrels.isEmpty()) {
            flowOf(emptyList())
        } else {
            combine(barrels.map { barrel -> sampleService.observeSamples(barrel.id).map { BarrelItem(barrel, BarrelSummary.of(it)) } }) {
                it.toList()
            }
        }
    }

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
