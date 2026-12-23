// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

/** Context de l'activité (services, démarrage d'écrans) avec les ressources de la langue choisie. */
private class LocalizedContext(base: Context, private val localized: Context) : ContextWrapper(base) {
    override fun getResources(): Resources = localized.resources
}

/** Applique la langue de l'interface choisie dans les réglages (vide = langue du système). */
@Composable
fun ProvideAppLocale(languageTag: String, content: @Composable () -> Unit) {
    val locale = remember(languageTag) {
        when (languageTag) {
            SettingsStore.APP_LANGUAGE_FRENCH -> Locale.FRENCH
            SettingsStore.APP_LANGUAGE_ENGLISH -> Locale.ENGLISH
            else -> null
        }
    }
    if (locale == null) {
        content()
        return
    }
    val context = LocalContext.current
    val baseConfiguration = LocalConfiguration.current
    val localizedContext = remember(context, baseConfiguration, locale) {
        val configuration = Configuration(baseConfiguration).apply { setLocale(locale) }
        LocalizedContext(context, context.createConfigurationContext(configuration))
    }
    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedContext.resources.configuration,
        content = content,
    )
}

/** AlertDialog dont chaque emplacement hérite de la langue de l'application (les dialogues ont leur propre contexte). */
@Composable
fun LocalizedAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    @Composable
    fun Localized(content: @Composable () -> Unit) {
        CompositionLocalProvider(
            LocalContext provides context,
            LocalConfiguration provides configuration,
            content = content,
        )
    }
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = { Localized(confirmButton) },
        modifier = modifier,
        dismissButton = dismissButton?.let { button -> { Localized(button) } },
        icon = icon?.let { iconContent -> { Localized(iconContent) } },
        title = title?.let { titleContent -> { Localized(titleContent) } },
        text = text?.let { textContent -> { Localized(textContent) } },
    )
}
