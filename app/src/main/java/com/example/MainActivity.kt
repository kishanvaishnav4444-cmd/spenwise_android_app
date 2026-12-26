package com.example

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.LocalSpendWiseSoundPlayer
import com.example.audio.SpendWiseSoundPlayer
import com.example.data.export.MonthlyArchiveManager
import com.example.data.local.SpendWiseDatabase
import com.example.data.preferences.SettingsDataStore
import com.example.data.repository.SpendWiseRepository
import com.example.domain.model.FontSizeOption
import com.example.domain.model.FontStyleOption
import com.example.domain.model.IconColorTheme
import com.example.domain.model.IconPackOption
import com.example.domain.model.TextColorTheme
import com.example.domain.model.ThemeMode
import com.example.domain.model.ThemePalette
import com.example.notifications.DailyReminderScheduler
import com.example.ui.components.SpendWiseLogoBadge
import com.example.ui.navigation.SpendWiseRootApp
import com.example.ui.security.AppLockScreen
import com.example.ui.security.AppPermissionsHelper
import com.example.ui.security.BiometricHelper
import com.example.ui.security.RequiredPermissionsScreen
import com.example.ui.theme.SpendWiseTheme
import com.example.ui.theme.SpendWiseThemeExtras
import com.example.ui.viewmodel.SpendWiseViewModel
import com.example.widget.SpendWiseWidgetUpdater
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class MainActivity : FragmentActivity() {

    private val pendingDestination = MutableStateFlow<String?>(null)
    private var soundPlayer: SpendWiseSoundPlayer? = null

    private val viewModel: SpendWiseViewModel by viewModels {
        val db = SpendWiseDatabase.getInstance(applicationContext)
        val settingsStore = SettingsDataStore(applicationContext)
        val repo = SpendWiseRepository(
            database = db,
            settingsDataStore = settingsStore,
            archiveManager = MonthlyArchiveManager(applicationContext.filesDir),
            onLedgerDataChanged = { SpendWiseWidgetUpdater.requestUpdate(applicationContext) },
            onRemindersChanged = { DailyReminderScheduler.syncReminders(applicationContext, it) }
        )
        SpendWiseViewModel.Factory(repo)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashScreenView ->
                splashScreenView.remove()
            }
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        configureFullEdgeToEdgeWindow()
        captureIntentDestination(intent)
        SpendWiseWidgetUpdater.requestUpdate(applicationContext)
        DailyReminderScheduler.ensureNotificationChannel(applicationContext)
        val player = SpendWiseSoundPlayer(applicationContext)
        soundPlayer = player

        val canUseBiometric = BiometricHelper.canAuthenticate(this)

        setContent {
            val loadedSettings by viewModel.loadedSettings.collectAsStateWithLifecycle()
            val storageTreeUri by viewModel.storageTreeUri.collectAsStateWithLifecycle()
            val storageUriLoaded by viewModel.storageTreeUriLoaded.collectAsStateWithLifecycle()
            val pendingRoute by pendingDestination.collectAsStateWithLifecycle()
            var isUnlocked by rememberSaveable { mutableStateOf(false) }
            var lockError by rememberSaveable { mutableStateOf<String?>(null) }
            var splashFinished by rememberSaveable { mutableStateOf(false) }
            var folderAccessGranted by remember(storageTreeUri, storageUriLoaded) {
                mutableStateOf(
                    storageUriLoaded && AppPermissionsHelper.hasFolderAccess(this@MainActivity, storageTreeUri)
                )
            }

            val activeSettings = loadedSettings
            val startupReady = activeSettings != null && storageUriLoaded

            LaunchedEffect(activeSettings) {
                if (activeSettings != null && activeSettings.dailyReminderEnabled) {
                    DailyReminderScheduler.syncReminders(applicationContext, activeSettings)
                }
            }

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

            LaunchedEffect(needsLock, splashFinished, folderAccessGranted) {
                if (needsLock && splashFinished && folderAccessGranted) {
                    triggerAuth()
                }
            }

            val systemDark = isSystemInDarkTheme()
            val activeThemeMode = activeSettings?.themeMode ?: ThemeMode.SYSTEM
            val activePalette = activeSettings?.themePalette ?: ThemePalette.EMERALD
            val isDarkTheme = if (activePalette.isAmoled) {
                true
            } else {
                when (activeThemeMode) {
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                    ThemeMode.SYSTEM -> systemDark
                }
            }
            val useDarkSystemBarScrim = !splashFinished || activeSettings == null || isDarkTheme

            LaunchedEffect(useDarkSystemBarScrim) {
                val barStyle = if (useDarkSystemBarScrim) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
                configureFullEdgeToEdgeWindow()
            }

            SpendWiseTheme(
                themeMode = activeThemeMode,
                themePalette = activePalette,
                textColorTheme = activeSettings?.textColorTheme ?: TextColorTheme.DEFAULT,
                iconColorTheme = activeSettings?.iconColorTheme ?: IconColorTheme.THEME_MATCHED,
                fontStyle = activeSettings?.fontStyle ?: FontStyleOption.DEFAULT,
                fontSizeOption = activeSettings?.fontSize ?: FontSizeOption.NORMAL,
                iconPack = activeSettings?.iconPack ?: IconPackOption.ROUNDED
            ) {
                CompositionLocalProvider(LocalSpendWiseSoundPlayer provides player) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        if (startupReady && splashFinished) {
                            if (!folderAccessGranted) {
                                RequiredPermissionsScreen(
                                    savedStorageTreeUri = storageTreeUri,
                                    onStorageFolderGranted = { uri ->
                                        viewModel.setStorageTreeUri(uri)
                                        folderAccessGranted = true
                                    },
                                    onContinueToApp = {
                                        folderAccessGranted = true
                                    }
                                )
                            } else if (needsLock) {
                                AppLockScreen(
                                    errorMessage = lockError,
                                    onUnlockClick = { triggerAuth() }
                                )
                            } else {
                                SpendWiseRootApp(
                                    viewModel = viewModel,
                                    canUseBiometricLock = canUseBiometric,
                                    pendingDestination = pendingRoute,
                                    onConsumePendingDestination = { pendingDestination.value = null }
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = !splashFinished || !startupReady,
                            enter = fadeIn(tween(150)),
                            exit = fadeOut(tween(340)) + scaleOut(targetScale = 1.06f, animationSpec = tween(340))
                        ) {
                            SpendWiseStartupSplash(
                                settingsReady = startupReady,
                                onAnimationComplete = { splashFinished = true }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        soundPlayer?.release()
        soundPlayer = null
        super.onDestroy()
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

    private fun configureFullEdgeToEdgeWindow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
    }

    companion object {
        const val EXTRA_NAV_DESTINATION = "com.example.EXTRA_NAV_DESTINATION"
        const val ACTION_WIDGET_ADD_TRANSACTION = "com.example.ACTION_WIDGET_ADD_TRANSACTION"
        const val ACTION_WIDGET_OPEN_BUDGETS = "com.example.ACTION_WIDGET_OPEN_BUDGETS"
    }
}

@Composable
private fun SpendWiseStartupSplash(
    settingsReady: Boolean,
    onAnimationComplete: () -> Unit
) {
    val semantic = SpendWiseThemeExtras.colors
    val logoScale = remember { Animatable(0.70f) }
    val logoAlpha = remember { Animatable(0f) }
    val ringScale = remember { Animatable(0.85f) }
    val ringAlpha = remember { Animatable(0.55f) }
    val textAlpha = remember { Animatable(0f) }
    val textOffsetY = remember { Animatable(24f) }

    LaunchedEffect(Unit) {
        launch {
            logoAlpha.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            ringScale.animateTo(1.38f, tween(780, easing = FastOutSlowInEasing))
        }
        launch {
            ringAlpha.animateTo(0f, tween(780, easing = FastOutSlowInEasing))
        }
        delay(220)
        launch {
            textAlpha.animateTo(1f, tween(360, easing = FastOutSlowInEasing))
        }
        launch {
            textOffsetY.animateTo(0f, tween(380, easing = FastOutSlowInEasing))
        }
    }

    LaunchedEffect(settingsReady) {
        if (settingsReady) {
            delay(760)
            onAnimationComplete()
        }
    }

    val splashGradient = Brush.verticalGradient(
        colors = listOf(
            semantic.heroGradientStart,
            semantic.heroGradientMid,
            semantic.heroGradientEnd
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(splashGradient),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(contentAlignment = Alignment.Center) {
                // Expanding soft rounded halo ring behind the rounded logo
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .scale(ringScale.value)
                        .alpha(ringAlpha.value)
                        .border(
                            width = 2.dp,
                            color = Color.White.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(34.dp)
                        )
                )

                SpendWiseLogoBadge(
                    size = 98.dp,
                    cornerRadius = 28.dp,
                    borderColor = Color.White.copy(alpha = 0.55f),
                    borderWidth = 2.5.dp,
                    shadowElevation = 14.dp,
                    modifier = Modifier
                        .scale(logoScale.value)
                        .alpha(logoAlpha.value)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .alpha(textAlpha.value)
                    .offset { IntOffset(0, textOffsetY.value.roundToInt()) }
            ) {
                Text(
                    text = "SpendWise",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Private Personal Finance · India",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.80f)
                )
            }
        }
    }
}
