package org.chlzhong.pawangler

import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** AppCompatActivity (rather than ComponentActivity) so AppCompatDelegate can switch the per-app language. */
class MainActivity : AppCompatActivity() {
    private val vm: CodexViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestHighRefreshRate()

        val font = loadAppFont(this)
        setContent {
            val settings by vm.settings.collectAsStateWithLifecycle()
            val dark = isDarkTheme(settings.themeMode)

            // Edge-to-edge system bars; the status/navigation bar icon colors follow the in-app light/dark setting, not just the system
            DisposableEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT,
                    ) { dark },
                    // The gesture-navigation bar is fully transparent (no white/gray scrim) so cards scroll under it;
                    // the system picks the handle color from the content underneath
                    navigationBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT,
                    ) { dark },
                )
                // Turn off the system contrast scrim on the navigation bar (with 3-button navigation it tints the bar white/gray)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                }
                onDispose { }
            }

            PawAnglerTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor,
                pureBlack = settings.pureBlack,
                fontFamily = font,
            ) {
                CodexApp(vm)
            }
        }
    }

    /**
     * Asks for the device's highest refresh rate at the current resolution. Many phones cap ordinary apps at 60Hz under
     * "adaptive refresh rate", which makes scrolling the codex and the detail cards look less smooth. This is only a
     * preference; the system may ignore it for power or thermal reasons.
     */
    private fun requestHighRefreshRate() {
        runCatching {
            @Suppress("DEPRECATION")
            val disp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) this.display else windowManager.defaultDisplay
            val current = disp?.mode ?: return
            val best = disp.supportedModes
                .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
                .maxByOrNull { it.refreshRate } ?: return
            if (best.refreshRate > current.refreshRate) {
                val attrs = window.attributes
                attrs.preferredDisplayModeId = best.modeId
                window.attributes = attrs
            }
        }
    }
}
