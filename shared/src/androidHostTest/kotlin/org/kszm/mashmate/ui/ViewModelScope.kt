package org.kszm.mashmate.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

/**
 * View models run on Dispatchers.Main, which host tests do not have. This sets a test dispatcher in its place,
 * and [close] stops the tracked view models' work and waits for it to end while that dispatcher is still there.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelScope {
    private val viewModels = mutableListOf<ViewModel>()

    init {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    fun <T : ViewModel> track(viewModel: T): T = viewModel.also { viewModels += it }

    fun close() {
        // Database queries finish on their own threads and then resume on Main, so wait for them to end.
        runBlocking {
            for (viewModel in viewModels) {
                viewModel.viewModelScope.cancel()
                viewModel.viewModelScope.coroutineContext.job.join()
            }
        }
        Dispatchers.resetMain()
    }
}
