package com.privacyvault.app.ui.settings

import android.content.ComponentName
import android.content.pm.PackageManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.privacyvault.app.di.AppContainer
import com.privacyvault.app.domain.IntruderLog
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val c: AppContainer) : ViewModel() {
    val prefs = c.prefs

    /** Returns an error message, or null on success. */
    fun changePin(old: String, newPin: String): String? {
        if (!c.prefs.verifyPin(old)) return "Current PIN is incorrect"
        if (newPin.length !in 4..6) return "New PIN must be 4–6 digits"
        if (c.prefs.hasDecoy() && c.prefs.verifyDecoy(newPin)) return "New PIN must differ from your decoy PIN"
        c.prefs.setPin(newPin)
        return null
    }

    fun setDecoy(pin: String): String? {
        if (pin.length !in 4..6) return "Decoy PIN must be 4–6 digits"
        if (c.prefs.verifyPin(pin)) return "Decoy PIN must differ from your real PIN"
        c.prefs.setDecoyPin(pin)
        return null
    }

    fun removeDecoy() = c.prefs.clearDecoy()

    fun setDisguise(on: Boolean) {
        val pm = c.context.packageManager
        val pkg = c.context.packageName
        val enable = PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        val disable = PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        // Enable the new launcher entry first so the app is never without one.
        if (on) {
            pm.setComponentEnabledSetting(ComponentName(pkg, "$pkg.CalculatorAlias"), enable, PackageManager.DONT_KILL_APP)
            pm.setComponentEnabledSetting(ComponentName(pkg, "$pkg.VaultAlias"), disable, PackageManager.DONT_KILL_APP)
        } else {
            pm.setComponentEnabledSetting(ComponentName(pkg, "$pkg.VaultAlias"), enable, PackageManager.DONT_KILL_APP)
            pm.setComponentEnabledSetting(ComponentName(pkg, "$pkg.CalculatorAlias"), disable, PackageManager.DONT_KILL_APP)
        }
        c.prefs.setDisguise(on)
    }
}

class IntruderViewModel(private val c: AppContainer) : ViewModel() {
    val logs: StateFlow<List<IntruderLog>> = c.repo.intruderLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    suspend fun bitmap(id: String) = c.repo.intruderBitmap(id)

    fun delete(id: String) {
        c.appScope.launch { c.repo.deleteIntruder(id) }
    }
}
