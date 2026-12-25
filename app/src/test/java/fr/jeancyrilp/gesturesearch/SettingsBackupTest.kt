// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.StringReader

class SettingsBackupTest {

    @Test
    fun `passe par 10 ms et respecte les bornes`() {
        assertEquals(700L, snapPauseMs(700f))
        assertEquals(710L, snapPauseMs(707f))
        assertEquals(700L, snapPauseMs(704f))
        assertEquals(200L, snapPauseMs(0f))
        assertEquals(1500L, snapPauseMs(9999f))
    }

    @Test
    fun `arrondit l epaisseur au demi dp`() {
        assertEquals(6f, snapStrokeWidthDp(6f))
        assertEquals(6.5f, snapStrokeWidthDp(6.3f))
        assertEquals(2f, snapStrokeWidthDp(0f))
        assertEquals(14f, snapStrokeWidthDp(99f))
    }

    @Test
    fun `encode puis decode conserve tous les reglages`() {
        val snapshot = SettingsSnapshot(
            pauseMs = 1230L,
            themeMode = ThemeMode.Dark,
            languageTag = "fr-FR",
            contactsEnabled = false,
            appsEnabled = false,
            settingsEnabled = false,
            strokeWidthDp = 8.5f,
        )
        val encoded = encodeBackup(AppBackup(settings = snapshot), setOf(BackupPart.Settings))
        assertEquals(snapshot, decodeBackup(encoded)?.settings)
    }

    @Test
    fun `encode puis decode conserve alias usage et apprentissage`() {
        val backup = AppBackup(
            settings = SettingsSnapshot(pauseMs = 450L, themeMode = ThemeMode.Light),
            aliases = mapOf("contact:12" to "Maman", "app:com.example.mail" to "Courriel"),
            usage = mapOf("contact:12" to 7, "setting:wifi" to 2),
            learning = mapOf("a>o" to 3, "l>1" to 1, "bonjour>bonsoir" to 2),
        )
        assertEquals(backup, decodeBackup(encodeBackup(backup)))
    }

    @Test
    fun `sauvegarde partielle ne contient que les parties choisies`() {
        val backup = AppBackup(
            settings = SettingsSnapshot(pauseMs = 450L, appLanguageTag = SettingsStore.APP_LANGUAGE_FRENCH),
            aliases = mapOf("contact:1" to "Mamie"),
            usage = mapOf("contact:1" to 4),
            learning = mapOf("a>o" to 2),
            exclusions = mapOf("app:com.example" to "Exemple"),
        )
        val encoded = encodeBackup(
            backup,
            setOf(BackupPart.Aliases, BackupPart.Usage, BackupPart.Exclusions),
        )
        val decoded = decodeBackup(encoded)!!
        assertEquals(setOf(BackupPart.Aliases, BackupPart.Usage, BackupPart.Exclusions), decoded.parts)
        assertEquals(backup.aliases, decoded.aliases)
        assertEquals(backup.usage, decoded.usage)
        assertEquals(backup.exclusions, decoded.exclusions)
        assertEquals(emptyMap<String, Int>(), decoded.learning)
        val aliasesOnly = decodeBackup("# parts=Aliases\nalias:app:com.example=Mon appli")!!
        assertEquals(setOf(BackupPart.Aliases), aliasesOnly.parts)
        assertEquals(mapOf("app:com.example" to "Mon appli"), aliasesOnly.aliases)
        assertEquals(emptyMap<String, Int>(), aliasesOnly.usage)
    }

    @Test
    fun `decode une ancienne sauvegarde avec les valeurs par defaut des nouveaux champs`() {
        val text = "pause_ms=500\ntheme_mode=Light\n"
        assertEquals(
            AppBackup(SettingsSnapshot(pauseMs = 500L, themeMode = ThemeMode.Light)),
            decodeBackup(text),
        )
    }

    @Test
    fun `decode tolere espaces et commentaires`() {
        val text = "# sauvegarde\n\n pause_ms = 500 \ntheme_mode=Light\nlanguage_tag = \napps_enabled = false\n"
        assertEquals(
            SettingsSnapshot(
                pauseMs = 500L,
                themeMode = ThemeMode.Light,
                languageTag = "",
                appsEnabled = false,
            ),
            decodeBackup(text)?.settings,
        )
    }

    @Test
    fun `les langues d ecriture sont uniques et coherentes`() {
        assertEquals(WRITING_LANGUAGE_OPTIONS.size, WRITING_LANGUAGE_TAGS.size)
        assertEquals(WRITING_LANGUAGE_TAGS.size, WRITING_LANGUAGE_TAGS.distinct().size)
        assertEquals(WRITING_LANGUAGE_TAGS, WRITING_LANGUAGE_OPTIONS.map { it.first })
        assertTrue(WRITING_LANGUAGE_OPTIONS.first().first.isEmpty())
        assertTrue(WRITING_LANGUAGE_OPTIONS.drop(1).all { it.second.isNotBlank() })
    }

    @Test
    fun `lit un fichier de sauvegarde dans la limite`() {
        assertEquals("pause_ms=500", readBackupText(StringReader("pause_ms=500"), 20))
        assertNull(readBackupText(StringReader("0123456789"), 5))
    }

    @Test
    fun `decode refuse une sauvegarde invalide`() {
        assertNull(decodeBackup(""))
        assertNull(decodeBackup("pause_ms=700"))
        assertNull(decodeBackup("theme_mode=Dark"))
        assertNull(decodeBackup("pause_ms=abc\ntheme_mode=Dark"))
        assertNull(decodeBackup("pause_ms=100\ntheme_mode=Dark"))
        assertNull(decodeBackup("pause_ms=700\ntheme_mode=Pink"))
        assertNull(decodeBackup("pause_ms=700\ntheme_mode=Dark\ncontacts_enabled=peut-etre"))
        assertNull(decodeBackup("pause_ms=700\ntheme_mode=Dark\nlanguage_tag=fr FR"))
        assertNull(decodeBackup("pause_ms=700\ntheme_mode=Dark\nlanguage_tag=xx-XX"))
        assertNull(decodeBackup("pause_ms=700\ntheme_mode=Dark\nstroke_width_dp=50"))
        assertNull(decodeBackup("pause_ms=700\ntheme_mode=Dark\nusage:app:x=abc"))
        assertNull(decodeBackup("pause_ms=700\ntheme_mode=Dark\nlearn:ab=2"))
        assertNull(decodeBackup("pause_ms=700\ntheme_mode=Dark\napp_language_tag=de"))
        assertNull(decodeBackup("# parts=Unknown\nalias:app:x=Mon appli"))
        assertNull(decodeBackup("# parts="))
    }
}
