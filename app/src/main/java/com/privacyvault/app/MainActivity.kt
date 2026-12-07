package com.privacyvault.app

import android.os.Bundle
import android.view.WindowManager
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.activity.compose.setContent
import com.privacyvault.app.di.AppContainer
import com.privacyvault.app.security.ShakeDetector
import com.privacyvault.app.ui.auth.CalculatorScreen
import com.privacyvault.app.ui.auth.LockScreen
import com.privacyvault.app.ui.auth.SetupScreen
import com.privacyvault.app.ui.navigation.VaultNavHost
import com.privacyvault.app.ui.theme.PrivacyVaultTheme
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private lateinit var container: AppContainer
    private lateinit var shake: ShakeDetector

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Screenshot / screen-recording / recent-apps thumbnail prevention for every vault screen.
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)

        container = (application as VaultApp).container
        shake = ShakeDetector(this) { container.session.lock() }

        // Purge Bin items older than 30 days each time the vault is unlocked.
        lifecycleScope.launch {
            container.session.unlocked.collect { if (it) container.repo.purgeExpired() }
        }

        setContent {
            val mode by container.prefs.themeMode.collectAsStateWithLifecycle()
            PrivacyVaultTheme(mode) { AppRoot(container) }
        }
    }

    override fun onResume() {
        super.onResume()
        container.session.onActivityResume()
        if (container.prefs.shake.value) shake.start()
    }

    override fun onPause() {
        super.onPause()
        shake.stop()
        // Auto-lock the moment the app is minimized.
        container.session.onActivityPause(isChangingConfigurations)
    }
}

@Composable
private fun AppRoot(c: AppContainer) {
    val setupDone by c.prefs.setupDone.collectAsStateWithLifecycle()
    val unlocked by c.session.unlocked.collectAsStateWithLifecycle()
    val disguise by c.prefs.disguise.collectAsStateWithLifecycle()

    val state = when {
        !setupDone -> 0
        !unlocked -> if (disguise) 1 else 2
        else -> 3
    }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Crossfade(targetState = state, label = "root") {
            when (it) {
                0 -> SetupScreen()
                1 -> CalculatorScreen()
                2 -> LockScreen()
                else -> VaultNavHost()
            }
        }
    }
}
