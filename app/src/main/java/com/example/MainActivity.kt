package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.SpendWiseDatabase
import com.example.data.preferences.SettingsDataStore
import com.example.data.repository.SpendWiseRepository
import com.example.domain.model.ThemeMode
import com.example.ui.navigation.SpendWiseRootApp
import com.example.ui.security.AppLockScreen
import com.example.ui.security.BiometricHelper
import com.example.ui.theme.SpendWiseTheme
import com.example.ui.viewmodel.SpendWiseViewModel
import com.example.widget.SpendWiseWidgetUpdater
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : FragmentActivity() {

    private val pendingDestination = MutableStateFlow<String?>(null)

    private val viewModel: SpendWiseViewModel by viewModels {
        val db = SpendWiseDatabase.getInstance(applicationContext)
        val settingsStore = SettingsDataStore(applicationContext)
        val repo = SpendWiseRepository(
            database = db,
            settingsDataStore = settingsStore,
            onLedgerDataChanged = { SpendWiseWidgetUpdater.requestUpdate(applicationContext) }
        )
        SpendWiseViewModel.Factory(repo)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        captureIntentDestination(intent)
        SpendWiseWidgetUpdater.requestUpdate(applicationContext)

        val canUseBiometric = BiometricHelper.canAuthenticate(this)

        setContent {
            val loadedSettings by viewModel.loadedSettings.collectAsStateWithLifecycle()
            val pendingRoute by pendingDestination.collectAsStateWithLifecycle()
            var isUnlocked by rememberSaveable { mutableStateOf(false) }
            var lockError by rememberSaveable { mutableStateOf<String?>(null) }

            val activeSettings = loadedSettings
            val needsLock = activeSettings != null &&
                activeSettings.biometricLockEnabled &&
                canUseBiometric &&
                !isUnlocked

            fun triggerAuth() {
                lockError = null
                BiometricHelper.showPrompt(
                    activity = this@MainActivity,
                    onSuccess = {
                        isUnlocked = true
                        lockError = null
                    },
                    onError = { err ->
                        lockError = err
                    }
                )
            }

            LaunchedEffect(needsLock) {
                if (needsLock) {
                    triggerAuth()
                }
            }

            SpendWiseTheme(themeMode = activeSettings?.themeMode ?: ThemeMode.SYSTEM) {
                when {
                    activeSettings == null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                        )
                    }
                    needsLock -> {
                        AppLockScreen(
                            errorMessage = lockError,
                            onUnlockClick = { triggerAuth() }
                        )
                    }
                    else -> {
                        SpendWiseRootApp(
                            viewModel = viewModel,
                            canUseBiometricLock = canUseBiometric,
                            pendingDestination = pendingRoute,
                            onConsumePendingDestination = { pendingDestination.value = null }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureIntentDestination(intent)
    }

    private fun captureIntentDestination(intent: Intent?) {
        val target = intent?.getStringExtra(EXTRA_NAV_DESTINATION)
        if (!target.isNullOrBlank()) {
            pendingDestination.value = target
            intent.removeExtra(EXTRA_NAV_DESTINATION)
        }
    }

    companion object {
        const val EXTRA_NAV_DESTINATION = "com.example.EXTRA_NAV_DESTINATION"
        const val ACTION_WIDGET_ADD_TRANSACTION = "com.example.ACTION_WIDGET_ADD_TRANSACTION"
        const val ACTION_WIDGET_OPEN_BUDGETS = "com.example.ACTION_WIDGET_OPEN_BUDGETS"
    }
}
