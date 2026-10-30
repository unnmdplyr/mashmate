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

data class BarrelState(
    /** Null while loading, and once the barrel is deleted. */
    val barrel: Barrel? = null,
    val sampleCount: Int = 0,
    val loading: Boolean = true,
) {
    /** The barrel no longer exists, so the screen should close. */
    val gone get() = !loading && barrel == null
}

/** One barrel and how many samples it has; deleting it deletes them too. */
class BarrelViewModel(
    private val barrelId: String,
    private val barrelService: BarrelService,
    sampleService: SampleService,
) : ViewModel() {

    val state: StateFlow<BarrelState> =
        combine(barrelService.observeBarrel(barrelId), sampleService.observeSamples(barrelId)) { barrel, samples ->
            BarrelState(barrel, samples.size, loading = false)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BarrelState())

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
