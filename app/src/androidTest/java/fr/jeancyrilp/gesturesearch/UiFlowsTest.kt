// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class UiFlowsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun onboardingConfirmsDefaultChoices() {
        var confirmed: List<Any>? = null
        composeRule.setContent {
            ProvideAppLocale(SettingsStore.APP_LANGUAGE_FRENCH) {
                OnboardingDialog { pauseMs, contacts, apps, settings ->
                    confirmed = listOf(pauseMs, contacts, apps, settings)
                }
            }
        }
        composeRule.onNodeWithText("Bienvenue dans Gesture Search").assertExists()
        composeRule.onNodeWithText("Commencer").performClick()
        composeRule.runOnIdle {
            assertEquals(listOf(500L, true, true, true), confirmed)
        }
    }

    @Test
    fun aliasDialogSavesEditedText() {
        var saved: String? = null
        var dismissed = false
        composeRule.setContent {
            ProvideAppLocale(SettingsStore.APP_LANGUAGE_FRENCH) {
                AliasEditDialog(
                    title = "Alias pour Bob",
                    initial = "Mamie",
                    onSave = { saved = it },
                    onDismiss = { dismissed = true },
                )
            }
        }
        composeRule.onNodeWithText("Alias pour Bob").assertExists()
        composeRule.onNode(hasSetTextAction()).performTextReplacement("Mamie 2")
        composeRule.onNodeWithText("Enregistrer").performClick()
        composeRule.runOnIdle {
            assertEquals("Mamie 2", saved)
            assertTrue(dismissed)
        }
    }

    @Test
    fun aliasDialogCanExcludeItem() {
        var excluded = false
        composeRule.setContent {
            ProvideAppLocale(SettingsStore.APP_LANGUAGE_FRENCH) {
                AliasEditDialog(
                    title = "Alias pour Bob",
                    initial = "",
                    onSave = {},
                    onDismiss = {},
                    onExclude = { excluded = true },
                )
            }
        }
        composeRule.onNodeWithText("Exclure des recherches").performClick()
        composeRule.runOnIdle { assertTrue(excluded) }
    }

    @Test
    fun aliasDialogCanResetUsage() {
        var reset = false
        var dismissed = false
        composeRule.setContent {
            ProvideAppLocale(SettingsStore.APP_LANGUAGE_FRENCH) {
                AliasEditDialog(
                    title = "Alias pour Bob",
                    initial = "",
                    onSave = {},
                    onDismiss = { dismissed = true },
                    onResetUsage = { reset = true },
                )
            }
        }
        composeRule.onNodeWithText("Remettre l'utilisation à 0").performClick()
        composeRule.runOnIdle {
            assertTrue(reset)
            assertTrue(dismissed)
        }
    }

    @Test
    fun settingsPreparingModelShowsMessageWithoutDownloadButton() {
        composeRule.setContent {
            ProvideAppLocale(SettingsStore.APP_LANGUAGE_FRENCH) {
                SettingsDialog(
                    settings = SettingsSnapshot(),
                    onSettingsChange = {},
                    onClearUsage = {},
                    aliases = emptyList(),
                    onSetAlias = { _, _ -> },
                    exclusions = emptyList(),
                    onRestoreExclusion = {},
                    backupProvider = { AppBackup() },
                    onRestoreBackup = {},
                    modelEpoch = 0,
                    modelReady = false,
                    modelPreparing = true,
                    onDownloadModel = {},
                    onDeleteModel = {},
                    onShowChangelog = {},
                    onDismiss = {},
                )
            }
        }
        composeRule.onNodeWithText("Téléchargement du modèle", substring = true).assertExists()
        composeRule.onNodeWithText("Télécharger").assertDoesNotExist()
    }

    @Test
    fun settingsReadyModelShowsTotalSizeAndDeleteButton() {
        composeRule.setContent {
            ProvideAppLocale(SettingsStore.APP_LANGUAGE_FRENCH) {
                SettingsDialog(
                    settings = SettingsSnapshot(),
                    onSettingsChange = {},
                    onClearUsage = {},
                    aliases = emptyList(),
                    onSetAlias = { _, _ -> },
                    exclusions = emptyList(),
                    onRestoreExclusion = {},
                    backupProvider = { AppBackup() },
                    onRestoreBackup = {},
                    modelEpoch = 0,
                    modelReady = true,
                    modelPreparing = false,
                    onDownloadModel = {},
                    onDeleteModel = {},
                    onShowChangelog = {},
                    onDismiss = {},
                )
            }
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Taille totale", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Supprimer le modèle").assertExists()
    }
}
