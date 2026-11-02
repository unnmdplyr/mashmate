package org.kszm.mashmate.ui.barrel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.kszm.mashmate.domain.Barrel
import org.kszm.mashmate.domain.NotFoundException
import org.kszm.mashmate.service.BarrelService
import org.kszm.mashmate.service.SampleService
import org.kszm.mashmate.service.SampleWithAbv
import kotlin.time.Clock

data class BarrelState(
    /** Null while loading, and once the barrel is deleted. */
    val barrel: Barrel? = null,
    /** Newest first, as the list shows them. */
    val samples: List<SampleWithAbv> = emptyList(),
    val summary: BarrelSummary = BarrelSummary.Empty,
    val loading: Boolean = true,
) {
    /** The barrel no longer exists, so the screen should close. */
    val gone get() = !loading && barrel == null
}

/** One barrel with its samples; deleting it deletes them too. Samples are added and edited through [samples]. */
class BarrelViewModel(
    private val barrelId: String,
    private val barrelService: BarrelService,
    sampleService: SampleService,
    clock: Clock,
) : ViewModel() {

    val state: StateFlow<BarrelState> =
        combine(barrelService.observeBarrel(barrelId), sampleService.observeSamples(barrelId)) { barrel, samples ->
            BarrelState(barrel, samples.reversed(), BarrelSummary.of(samples), loading = false)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BarrelState())

    val samples = SampleEditor(barrelId, sampleService, clock, viewModelScope)

    fun delete() {
        viewModelScope.launch {
            try {
                barrelService.deleteBarrel(barrelId)
            } catch (_: NotFoundException) {
                // Already gone, which is what the user wanted.
            }
        }
    }
}
