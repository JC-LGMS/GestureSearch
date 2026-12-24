// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import fr.jeancyrilp.gesturesearch.search.UsageStore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { GestureSearchApp() }
    }
}

@Composable
private fun GestureSearchApp() {
    val context = LocalContext.current
    val store = remember { SettingsStore(context) }
    val usageStore = remember { UsageStore(context) }
    var settings by remember { mutableStateOf(store.load()) }
    var onboardingDone by remember { mutableStateOf(store.isOnboardingDone()) }

    val dark = when (settings.themeMode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }

    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }

    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
        ProvideAppLocale(settings.appLanguageTag) {
            Surface(modifier = Modifier.fillMaxSize()) {
                if (onboardingDone) {
                    SearchScreen(
                        settings = settings,
                        onSettingsChange = {
                            settings = it
                            store.save(it)
                        },
                        usageStore = usageStore,
                        settingsStore = store,
                    )
                } else {
                    OnboardingDialog(
                        onConfirm = { pauseMs, contacts, apps, settingsEnabled ->
                            val updated = settings.copy(
                                pauseMs = pauseMs,
                                contactsEnabled = contacts,
                                appsEnabled = apps,
                                settingsEnabled = settingsEnabled,
                            )
                            settings = updated
                            store.save(updated)
                            store.setOnboardingDone(true)
                            onboardingDone = true
                        },
                    )
                }
            }
        }
    }
}
