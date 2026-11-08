package org.kszm.mashmate.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

/** The Open-source licenses list; null while loading. */
class LicensesViewModel(source: LicenseSource) : ViewModel() {
    val sections: StateFlow<LicenseSections?> = flow { emit(LicenseSections.of(source.load())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

/** One entry's licenses, by its [id] (any of its modules'). */
sealed interface LicenseState {
    data object Loading : LicenseState
    data object Missing : LicenseState
    data class Loaded(val entry: LicenseEntry) : LicenseState
}

class LicenseViewModel(id: String, source: LicenseSource) : ViewModel() {
    val state: StateFlow<LicenseState> = flow {
        emit(LicenseSections.of(source.load()).find(id)?.let { LicenseState.Loaded(it) } ?: LicenseState.Missing)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LicenseState.Loading)
}
