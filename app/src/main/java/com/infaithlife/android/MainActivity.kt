package com.infaithlife.android

import android.content.Intent
import android.content.res.Configuration
import android.util.DisplayMetrics
import android.os.Bundle
import android.graphics.Color as AndroidColor
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.infaithlife.android.data.alarm.AlarmRingSessionStore
import com.infaithlife.android.domain.model.AppStartDestination
import com.infaithlife.android.presentation.alarm.AlarmRingActivity
import com.infaithlife.android.presentation.navigation.RootNavViewModel
import com.infaithlife.android.presentation.navigation.InFaithNavHost
import com.infaithlife.android.ui.theme.InFaithTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import javax.inject.Inject
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var alarmRingSessionStore: AlarmRingSessionStore

    override fun attachBaseContext(newBase: android.content.Context) {
        val config = Configuration(newBase.resources.configuration).apply {
            fontScale = 1f
            densityDpi = DisplayMetrics.DENSITY_DEVICE_STABLE
        }
        val normalizedContext = newBase.createConfigurationContext(config)
        super.attachBaseContext(normalizedContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.auto(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT,
            ),
        )
        setContent {
            var keepSplash by remember { mutableStateOf(true) }
            LaunchedEffect(Unit) {
                delay(SPLASH_HOLD_MS)
                keepSplash = false
            }
            SideEffect {
                splashScreen.setKeepOnScreenCondition { keepSplash }
            }

            InFaithTheme {
                val rootVm: RootNavViewModel = hiltViewModel()
                val lifecycleOwner = LocalLifecycleOwner.current
                LaunchedEffect(Unit) {
                    rootVm.hydrate()
                }
                DisposableEffect(lifecycleOwner, rootVm) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_START) {
                            rootVm.refreshOnForeground()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }
                val ready by rootVm.isReady.collectAsStateWithLifecycle()
                val startDest by rootVm.startDestination.collectAsStateWithLifecycle()

                DisposableEffect(lifecycleOwner, ready, startDest) {
                    if (!ready || startDest == AppStartDestination.Onboarding) {
                        onDispose { }
                    } else {
                        val ringStore = alarmRingSessionStore
                        val activity = this@MainActivity
                        val observer = LifecycleEventObserver { _, event ->
                            if (event == Lifecycle.Event.ON_RESUME) {
                                ringStore.peekSnapshot()?.let { snap ->
                                    val i = Intent(activity, AlarmRingActivity::class.java).apply {
                                        flags =
                                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                                Intent.FLAG_ACTIVITY_SINGLE_TOP
                                        putExtras(snap.toBundle())
                                    }
                                    activity.startActivity(i)
                                }
                            }
                        }
                        lifecycleOwner.lifecycle.addObserver(observer)
                        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                    }
                }

                if (!ready) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else {
                    val navController = rememberNavController()
                    val rootModifier = Modifier
                        .fillMaxSize()
                        // Keep all screens visually centered on devices that place system bars
                        // asymmetrically (e.g. landscape 3-button nav on one side).
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
                        )
                    InFaithNavHost(
                        navController = navController,
                        startDestination = startDest,
                        modifier = rootModifier
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Ensure foreground-notification deep links are visible to Compose after SINGLE_TOP resume.
        setIntent(intent)
    }

    /**
     * Force a fresh window-inset dispatch every time this activity regains focus.
     *
     * AlarmRingActivity shows over the lock screen (setShowWhenLocked / FLAG_SHOW_WHEN_LOCKED),
     * where the system navigation bar is in a different inset state (keyguard overlay mode).
     * When that activity finishes and MainActivity resumes, the Compose layout sometimes holds
     * stale inset values — making the bottom NavigationBar render flush against the screen edge
     * and overlap the system gesture / button area.
     *
     * Calling requestApplyInsets() here re-triggers the WindowInsetsCompat dispatch for the
     * entire view hierarchy, which causes Compose's WindowInsets.safeDrawing /
     * WindowInsets.navigationBars to update and the Scaffold to re-measure its bottom padding.
     */
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            ViewCompat.requestApplyInsets(window.decorView)
        }
    }

    private companion object {
        const val SPLASH_HOLD_MS = 1_000L
    }
}
