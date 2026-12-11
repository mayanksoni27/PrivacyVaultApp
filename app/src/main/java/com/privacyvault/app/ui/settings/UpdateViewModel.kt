package com.privacyvault.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.privacyvault.app.data.update.UpdateChecker
import com.privacyvault.app.data.update.UpdateInfo
import com.privacyvault.app.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

sealed interface UpdateState {
    object Idle : UpdateState
    object Checking : UpdateState
    data class Done(val info: UpdateInfo) : UpdateState
    data class Failed(val message: String) : UpdateState
}

class UpdateViewModel(private val c: AppContainer) : ViewModel() {
    val state = MutableStateFlow<UpdateState>(UpdateState.Idle)

    val currentVersion: String = try {
        c.context.packageManager.getPackageInfo(c.context.packageName, 0).versionName ?: "0"
    } catch (e: Exception) {
        "0"
    }

    fun check() {
        if (state.value == UpdateState.Checking) return
        state.value = UpdateState.Checking
        viewModelScope.launch {
            state.value = try {
                UpdateState.Done(UpdateChecker.check(currentVersion))
            } catch (e: Exception) {
                UpdateState.Failed(e.message ?: "Could not reach GitHub. Check your internet connection.")
            }
        }
    }
}
