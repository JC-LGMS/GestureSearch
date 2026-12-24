// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

private data class PausePreset(val ms: Long, val labelRes: Int)

private val PAUSE_PRESETS = listOf(
    PausePreset(SettingsStore.PAUSE_SHORT_MS, R.string.onboarding_pause_short),
    PausePreset(SettingsStore.PAUSE_MEDIUM_MS, R.string.onboarding_pause_medium),
    PausePreset(SettingsStore.PAUSE_LONG_MS, R.string.onboarding_pause_long),
)

/** Choix du premier lancement : pause par défaut et catégories de recherche. */
@Composable
fun OnboardingDialog(
    onConfirm: (pauseMs: Long, contacts: Boolean, apps: Boolean, settings: Boolean) -> Unit,
) {
    var pauseMs by remember { mutableStateOf(SettingsStore.DEFAULT_PAUSE_MS) }
    var contacts by remember { mutableStateOf(true) }
    var apps by remember { mutableStateOf(true) }
    var settings by remember { mutableStateOf(true) }

    LocalizedAlertDialog(
        onDismissRequest = {},
        title = { Text(stringResource(R.string.onboarding_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.onboarding_intro))
                Text(
                    stringResource(R.string.onboarding_pause_title),
                    style = MaterialTheme.typography.titleSmall,
                )
                for (preset in PAUSE_PRESETS) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { pauseMs = preset.ms },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = pauseMs == preset.ms,
                            onClick = { pauseMs = preset.ms },
                        )
                        Text(stringResource(preset.labelRes))
                    }
                }
                Text(
                    stringResource(R.string.onboarding_categories_title),
                    style = MaterialTheme.typography.titleSmall,
                )
                OnboardingCategoryRow(
                    label = stringResource(R.string.category_contacts),
                    checked = contacts,
                    onChange = { contacts = it },
                )
                OnboardingCategoryRow(
                    label = stringResource(R.string.category_apps),
                    checked = apps,
                    onChange = { apps = it },
                )
                OnboardingCategoryRow(
                    label = stringResource(R.string.category_settings),
                    checked = settings,
                    onChange = { settings = it },
                )
                Text(
                    stringResource(R.string.onboarding_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(pauseMs, contacts, apps, settings) }) {
                Text(stringResource(R.string.onboarding_start))
            }
        },
    )
}

@Composable
private fun OnboardingCategoryRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
