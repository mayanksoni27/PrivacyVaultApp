package com.privacyvault.app.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.privacyvault.app.security.BiometricHelper
import com.privacyvault.app.ui.components.PinField
import com.privacyvault.app.ui.components.VaultTopBar
import com.privacyvault.app.ui.util.appViewModel
import com.privacyvault.app.ui.util.armGuard
import com.privacyvault.app.ui.util.vaultApp

private enum class Dlg { NONE, CHANGE_PIN, DECOY, THEME, DISGUISE_ON }

@Composable
fun SettingsScreen(onBack: () -> Unit, onIntruders: () -> Unit) {
    val vm = appViewModel<SettingsViewModel>()
    val ctx = LocalContext.current
    val session = ctx.vaultApp().container.session
    val isDecoy by session.decoy.collectAsStateWithLifecycle()
    val bio by vm.prefs.biometric.collectAsStateWithLifecycle()
    val disguise by vm.prefs.disguise.collectAsStateWithLifecycle()
    val intruder by vm.prefs.intruder.collectAsStateWithLifecycle()
    val shake by vm.prefs.shake.collectAsStateWithLifecycle()
    val decoyOn by vm.prefs.decoyEnabled.collectAsStateWithLifecycle()
    val theme by vm.prefs.themeMode.collectAsStateWithLifecycle()
    var dlg by remember { mutableStateOf(Dlg.NONE) }
    val bioAvailable = remember { BiometricHelper.isAvailable(ctx) }

    val camPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.prefs.setIntruder(granted)
    }

    Scaffold(topBar = { VaultTopBar("Settings", onBack) }) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState())) {
            if (!isDecoy) {
                Section("Security")
                SwitchRow(
                    Icons.Filled.Fingerprint, "Biometric unlock",
                    if (bioAvailable) "Fingerprint or face" else "No biometrics enrolled on this device",
                    bio && bioAvailable, enabled = bioAvailable
                ) { vm.prefs.setBiometric(it) }
                ClickRow(Icons.Filled.Password, "Change PIN", "Update your 4–6 digit PIN") { dlg = Dlg.CHANGE_PIN }
                ClickRow(
                    Icons.Filled.Visibility, "Decoy vault PIN",
                    if (decoyOn) "Enabled · tap to change or remove" else "A second PIN that opens an empty dummy vault"
                ) { dlg = Dlg.DECOY }
                SwitchRow(
                    Icons.Filled.Vibration, "Shake to lock", "Instantly lock when the phone is shaken", shake
                ) { vm.prefs.setShake(it) }
                SwitchRow(
                    Icons.Filled.CameraAlt, "Intruder selfie",
                    "Silent front-camera photo after 3 wrong PINs", intruder
                ) { on ->
                    if (!on) vm.prefs.setIntruder(false)
                    else if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                        vm.prefs.setIntruder(true)
                    } else {
                        ctx.armGuard()
                        camPerm.launch(Manifest.permission.CAMERA)
                    }
                }
                ClickRow(Icons.Filled.Shield, "Intruder logs", "See who tried to get in", onIntruders)
                SwitchRow(
                    Icons.Filled.Calculate, "Calculator disguise",
                    "Icon and screen look like a calculator. Enter your PIN and press =", disguise
                ) { on -> if (on) dlg = Dlg.DISGUISE_ON else vm.setDisguise(false) }
                HorizontalDivider()
            }
            Section("Appearance")
            ClickRow(
                Icons.Filled.DarkMode, "Theme",
                when (theme) { 1 -> "Light"; 2 -> "Dark"; else -> "Follow system" }
            ) { dlg = Dlg.THEME }
            ClickRow(Icons.Filled.Lock, "Lock now", "Auto-lock is always on when the app is minimized") { session.lock() }
        }
    }

    when (dlg) {
        Dlg.CHANGE_PIN -> PinChangeDialog(vm) { dlg = Dlg.NONE }
        Dlg.DECOY -> DecoyDialog(vm, decoyOn) { dlg = Dlg.NONE }
        Dlg.THEME -> AlertDialog(
            onDismissRequest = { dlg = Dlg.NONE },
            title = { Text("Theme") },
            text = {
                Column {
                    listOf(0 to "Follow system", 1 to "Light", 2 to "Dark").forEach { (v, label) ->
                        ListItem(
                            headlineContent = { Text(label) },
                            leadingContent = { RadioButton(selected = theme == v, onClick = null) },
                            modifier = Modifier.clickable { vm.prefs.setThemeMode(v); dlg = Dlg.NONE }
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { dlg = Dlg.NONE }) { Text("Close") } }
        )
        Dlg.DISGUISE_ON -> AlertDialog(
            onDismissRequest = { dlg = Dlg.NONE },
            title = { Text("Enable calculator disguise?") },
            text = {
                Text(
                    "The launcher icon and name change to \"Calculator\" (some launchers take a few seconds to refresh). " +
                        "Opening the app shows a working calculator — type your PIN and press = to unlock. " +
                        "Biometric unlock is not offered in this mode. If you forget your PIN, long-press the AC key to reset it."
                )
            },
            confirmButton = { TextButton(onClick = { vm.setDisguise(true); dlg = Dlg.NONE }) { Text("Enable") } },
            dismissButton = { TextButton(onClick = { dlg = Dlg.NONE }) { Text("Cancel") } }
        )
        Dlg.NONE -> {}
    }
}

@Composable
private fun Section(title: String) {
    Text(
        title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp)
    )
}

@Composable
private fun ClickRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    ListItem(
        leadingContent = { Icon(icon, null) },
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) },
        modifier = Modifier.clickable(onClick = onClick)
    )
}

@Composable
private fun SwitchRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit
) {
    ListItem(
        leadingContent = { Icon(icon, null) },
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) },
        trailingContent = { Switch(checked = checked, onCheckedChange = onChange, enabled = enabled) }
    )
}

@Composable
private fun PinChangeDialog(vm: SettingsViewModel, onDismiss: () -> Unit) {
    var old by remember { mutableStateOf("") }
    var new1 by remember { mutableStateOf("") }
    var new2 by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change PIN") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PinField(old, "Current PIN", { old = it })
                PinField(new1, "New PIN", { new1 = it })
                PinField(new2, "Confirm new PIN", { new2 = it })
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (new1 != new2) error = "New PINs don't match"
                else {
                    error = vm.changePin(old, new1)
                    if (error == null) onDismiss()
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun DecoyDialog(vm: SettingsViewModel, enabled: Boolean, onDismiss: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Decoy vault PIN") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Entering this PIN opens a separate, empty vault. Use it if someone forces you to open the app.",
                    style = MaterialTheme.typography.bodyMedium
                )
                PinField(pin, "Decoy PIN (4–6 digits)", { pin = it })
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                error = vm.setDecoy(pin)
                if (error == null) onDismiss()
            }) { Text(if (enabled) "Change" else "Enable") }
        },
        dismissButton = {
            Column {
                if (enabled) TextButton(onClick = { vm.removeDecoy(); onDismiss() }) { Text("Remove") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}
