// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch

import android.content.Context
import fr.jeancyrilp.gesturesearch.recognition.defaultLanguageTag
import java.io.Reader
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** Langues d'écriture proposées (tag BCP 47 -> libellé) ; source unique pour les réglages et la restauration. */
val WRITING_LANGUAGE_OPTIONS: List<Pair<String, String>> = listOf(
    "" to "",
    "fr-FR" to "Français",
    "en-US" to "English (US)",
    "en-GB" to "English (UK)",
    "es-ES" to "Español",
    "de-DE" to "Deutsch",
    "it-IT" to "Italiano",
    "pt-PT" to "Português",
    "nl-NL" to "Nederlands",
    "ar" to "العربية",
    "hi" to "हिन्दी",
    "zh-Hani" to "中文",
    "ja" to "日本語",
    "ko" to "한국어",
    "tr-TR" to "Türkçe",
    "sv-SE" to "Svenska",
    "da" to "Dansk",
    "fi" to "Suomi",
    "cs" to "Čeština",
    "el" to "Ελληνικά",
)

val WRITING_LANGUAGE_TAGS: List<String> = WRITING_LANGUAGE_OPTIONS.map { it.first }

enum class ThemeMode { System, Light, Dark }

/** Tous les réglages de l'application (persistés et sauvegardables en un bloc). */
data class SettingsSnapshot(
    val pauseMs: Long = SettingsStore.DEFAULT_PAUSE_MS,
    val themeMode: ThemeMode = ThemeMode.System,
    /** Tag BCP 47 du modèle d'écriture ; vide = langue du système. */
    val languageTag: String = "",
    val contactsEnabled: Boolean = true,
    val appsEnabled: Boolean = true,
    val settingsEnabled: Boolean = true,
    val strokeWidthDp: Float = SettingsStore.DEFAULT_STROKE_WIDTH_DP,
    /** Langue de l'interface : vide = système, "fr" ou "en". */
    val appLanguageTag: String = "",
)

enum class BackupPart { Settings, Aliases, Usage, Learning, Exclusions }

/** Sauvegarde : réglages, alias, fréquences d'usage, apprentissage et exclusions (parties choisies). */
data class AppBackup(
    val settings: SettingsSnapshot = SettingsSnapshot(),
    val aliases: Map<String, String> = emptyMap(),
    val usage: Map<String, Int> = emptyMap(),
    val learning: Map<String, Int> = emptyMap(),
    val exclusions: Map<String, String> = emptyMap(),
    val parts: Set<BackupPart> = BackupPart.entries.toSet(),
)

/** Paramètres persistés dans les SharedPreferences (sauvegarde cloud désactivée, transfert appareil-à-appareil autorisé). */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun load(): SettingsSnapshot = SettingsSnapshot(
        pauseMs = prefs.getLong(KEY_PAUSE_MS, DEFAULT_PAUSE_MS).coerceIn(MIN_PAUSE_MS, MAX_PAUSE_MS),
        themeMode = runCatching {
            ThemeMode.valueOf(prefs.getString(KEY_THEME, ThemeMode.System.name)!!)
        }.getOrDefault(ThemeMode.System),
        languageTag = prefs.getString(KEY_LANGUAGE, "")
            ?.takeIf { it in WRITING_LANGUAGE_TAGS } ?: "",
        contactsEnabled = prefs.getBoolean(KEY_CONTACTS, true),
        appsEnabled = prefs.getBoolean(KEY_APPS, true),
        settingsEnabled = prefs.getBoolean(KEY_SETTINGS, true),
        strokeWidthDp = prefs.getFloat(KEY_STROKE_WIDTH, DEFAULT_STROKE_WIDTH_DP)
            .coerceIn(MIN_STROKE_WIDTH_DP, MAX_STROKE_WIDTH_DP),
        appLanguageTag = prefs.getString(KEY_APP_LANGUAGE, "")?.takeIf { it in APP_LANGUAGES } ?: "",
    )

    fun save(snapshot: SettingsSnapshot) {
        prefs.edit()
            .putLong(KEY_PAUSE_MS, snapshot.pauseMs.coerceIn(MIN_PAUSE_MS, MAX_PAUSE_MS))
            .putString(KEY_THEME, snapshot.themeMode.name)
            .putString(KEY_LANGUAGE, snapshot.languageTag.takeIf { it in WRITING_LANGUAGE_TAGS } ?: "")
            .putBoolean(KEY_CONTACTS, snapshot.contactsEnabled)
            .putBoolean(KEY_APPS, snapshot.appsEnabled)
            .putBoolean(KEY_SETTINGS, snapshot.settingsEnabled)
            .putFloat(
                KEY_STROKE_WIDTH,
                snapshot.strokeWidthDp.coerceIn(MIN_STROKE_WIDTH_DP, MAX_STROKE_WIDTH_DP),
            )
            .putString(KEY_APP_LANGUAGE, snapshot.appLanguageTag.takeIf { it in APP_LANGUAGES } ?: "")
            .apply()
    }

    /** Vrai une fois le choix de premier lancement (pause + catégories) validé. */
    fun isOnboardingDone(): Boolean = prefs.getBoolean(KEY_ONBOARDING, false)

    fun setOnboardingDone(done: Boolean) {
        prefs.edit().putBoolean(KEY_ONBOARDING, done).apply()
    }

    fun isContactsPermissionAsked(): Boolean = prefs.getBoolean(KEY_CONTACTS_ASKED, false)

    fun setContactsPermissionAsked() {
        prefs.edit().putBoolean(KEY_CONTACTS_ASKED, true).apply()
    }

    /** Langues dont l'utilisateur a supprimé le modèle : ne pas les retélécharger automatiquement. */
    fun deletedModelLanguages(): Set<String> =
        prefs.getStringSet(KEY_DELETED_MODELS, emptySet())?.toSet() ?: emptySet()

    fun setModelDeleted(languageTag: String, deleted: Boolean) {
        val updated = deletedModelLanguages().toMutableSet()
        if (deleted) updated += languageTag else updated -= languageTag
        prefs.edit().putStringSet(KEY_DELETED_MODELS, updated).apply()
    }

    companion object {
        const val PAUSE_SHORT_MS = 350L
        const val PAUSE_MEDIUM_MS = 500L
        const val PAUSE_LONG_MS = 650L
        const val DEFAULT_PAUSE_MS = PAUSE_MEDIUM_MS
        const val MIN_PAUSE_MS = 200L
        const val MAX_PAUSE_MS = 1500L
        const val DEFAULT_STROKE_WIDTH_DP = 6f
        const val MIN_STROKE_WIDTH_DP = 2f
        const val MAX_STROKE_WIDTH_DP = 14f
        const val APP_LANGUAGE_FRENCH = "fr"
        const val APP_LANGUAGE_ENGLISH = "en"
        val APP_LANGUAGES = setOf("", APP_LANGUAGE_FRENCH, APP_LANGUAGE_ENGLISH)
        private const val KEY_PAUSE_MS = "pause_ms"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_LANGUAGE = "language_tag"
        private const val KEY_CONTACTS = "contacts_enabled"
        private const val KEY_APPS = "apps_enabled"
        private const val KEY_SETTINGS = "settings_enabled"
        private const val KEY_STROKE_WIDTH = "stroke_width_dp"
        private const val KEY_ONBOARDING = "onboarding_done"
        private const val KEY_APP_LANGUAGE = "app_language_tag"
        private const val KEY_CONTACTS_ASKED = "contacts_permission_asked"
        private const val KEY_DELETED_MODELS = "deleted_models"
    }
}

/**
 * Langue effective du modèle d'écriture : la langue d'écriture choisie, sinon celle de
 * l'application, sinon la langue du système.
 */
fun effectiveModelLanguageTag(settings: SettingsSnapshot): String = when {
    settings.languageTag.isNotBlank() -> settings.languageTag
    settings.appLanguageTag == SettingsStore.APP_LANGUAGE_FRENCH -> "fr-FR"
    settings.appLanguageTag == SettingsStore.APP_LANGUAGE_ENGLISH -> "en-US"
    else -> defaultLanguageTag()
}

/** Arrondit une valeur de curseur au pas de 10 ms et la borne à la plage réglable. */
fun snapPauseMs(ms: Float): Long =
    (ms / 10f).roundToLong().times(10).coerceIn(
        SettingsStore.MIN_PAUSE_MS,
        SettingsStore.MAX_PAUSE_MS,
    )

/** Arrondit l'épaisseur du trait au pas de 0,5 dp et la borne. */
fun snapStrokeWidthDp(dp: Float): Float =
    ((dp * 2f).roundToInt() / 2f).coerceIn(
        SettingsStore.MIN_STROKE_WIDTH_DP,
        SettingsStore.MAX_STROKE_WIDTH_DP,
    )

/** Sérialise les parties choisies de la sauvegarde en texte simple (`clé=valeur`). */
fun encodeBackup(backup: AppBackup, parts: Set<BackupPart> = backup.parts): String = buildString {
    appendLine("# parts=" + parts.joinToString(",") { it.name })
    val s = backup.settings
    if (BackupPart.Settings in parts) {
        appendLine("pause_ms=${s.pauseMs}")
        appendLine("theme_mode=${s.themeMode.name}")
        appendLine("language_tag=${s.languageTag}")
        appendLine("contacts_enabled=${s.contactsEnabled}")
        appendLine("apps_enabled=${s.appsEnabled}")
        appendLine("settings_enabled=${s.settingsEnabled}")
        appendLine("stroke_width_dp=${s.strokeWidthDp}")
        appendLine("app_language_tag=${s.appLanguageTag}")
    }
    if (BackupPart.Aliases in parts) {
        for ((id, alias) in backup.aliases) {
            val safeAlias = alias.replace('\n', ' ').replace('\r', ' ').trim()
            if (safeAlias.isNotEmpty()) appendLine("alias:$id=$safeAlias")
        }
    }
    if (BackupPart.Usage in parts) {
        for ((id, count) in backup.usage) {
            if (count > 0) appendLine("usage:$id=$count")
        }
    }
    if (BackupPart.Learning in parts) {
        for ((key, count) in backup.learning) {
            if (count > 0) appendLine("learn:$key=$count")
        }
    }
    if (BackupPart.Exclusions in parts) {
        for ((id, label) in backup.exclusions) {
            val safeLabel = label.replace('\n', ' ').replace('\r', ' ').trim()
            if (safeLabel.isNotEmpty()) appendLine("exclude:$id=$safeLabel")
        }
    }
}

/** Lit une sauvegarde ; rend `null` si une valeur requise est absente ou invalide. */
fun decodeBackup(text: String): AppBackup? {
    val values = LinkedHashMap<String, String>()
    var parts: Set<BackupPart>? = null
    for (raw in text.lineSequence()) {
        val line = raw.trim()
        if (line.isEmpty()) continue
        if (line.startsWith("#")) {
            if (line.startsWith("# parts=")) {
                val names = line.removePrefix("# parts=").split(',').map { it.trim() }.filter { it.isNotEmpty() }
                val parsed = names.map { name ->
                    BackupPart.entries.firstOrNull { it.name == name } ?: return null
                }.toSet()
                if (parsed.isEmpty()) return null
                parts = parsed
            }
            continue
        }
        if (!line.contains('=')) continue
        val (key, value) = line.split('=', limit = 2)
        values[key.trim()] = value.trim()
    }
    val included = parts ?: BackupPart.entries.toSet()

    val settings = if (BackupPart.Settings in included) {
        val pauseMs = values["pause_ms"]?.toLongOrNull()
            ?.takeIf { it in SettingsStore.MIN_PAUSE_MS..SettingsStore.MAX_PAUSE_MS }
            ?: return null
        val themeMode = values["theme_mode"]?.let { name ->
            ThemeMode.entries.firstOrNull { it.name == name }
        } ?: return null
        val languageTag = values["language_tag"] ?: ""
        if (languageTag !in WRITING_LANGUAGE_TAGS) return null
        fun flag(key: String): Boolean? = when (values[key]) {
            null -> true
            "true" -> true
            "false" -> false
            else -> null
        }
        val strokeWidthDp = values["stroke_width_dp"]?.toFloatOrNull()
            ?.takeIf { it in SettingsStore.MIN_STROKE_WIDTH_DP..SettingsStore.MAX_STROKE_WIDTH_DP }
            ?: if (values.containsKey("stroke_width_dp")) return null else SettingsStore.DEFAULT_STROKE_WIDTH_DP
        val appLanguageTag = values["app_language_tag"] ?: ""
        if (appLanguageTag !in SettingsStore.APP_LANGUAGES) return null
        SettingsSnapshot(
            pauseMs = pauseMs,
            themeMode = themeMode,
            languageTag = languageTag,
            contactsEnabled = flag("contacts_enabled") ?: return null,
            appsEnabled = flag("apps_enabled") ?: return null,
            settingsEnabled = flag("settings_enabled") ?: return null,
            strokeWidthDp = strokeWidthDp,
            appLanguageTag = appLanguageTag,
        )
    } else {
        SettingsSnapshot()
    }

    val aliases = LinkedHashMap<String, String>()
    val usage = LinkedHashMap<String, Int>()
    val learning = LinkedHashMap<String, Int>()
    val exclusions = LinkedHashMap<String, String>()
    for ((key, value) in values) {
        when {
            key.startsWith("alias:") -> {
                val id = key.removePrefix("alias:")
                if (id.isBlank() || value.isBlank()) return null
                aliases[id] = value
            }
            key.startsWith("usage:") -> {
                val id = key.removePrefix("usage:")
                val count = value.toIntOrNull()?.takeIf { it >= 0 } ?: return null
                if (id.isNotBlank() && count > 0) usage[id] = count
            }
            key.startsWith("learn:") -> {
                val learned = key.removePrefix("learn:")
                if (!Regex("[^>]+>[^>]+").matches(learned)) return null
                val count = value.toIntOrNull()?.takeIf { it >= 0 } ?: return null
                if (count > 0) learning[learned] = count
            }
            key.startsWith("exclude:") -> {
                val id = key.removePrefix("exclude:")
                if (id.isBlank() || value.isBlank()) return null
                exclusions[id] = value
            }
        }
    }
    return AppBackup(settings, aliases, usage, learning, exclusions, included)
}

/** Lit un fichier de sauvegarde texte en refusant au-delà de [maxChars] caractères. */
internal fun readBackupText(reader: Reader, maxChars: Int = 1_000_000): String? {
    val out = StringBuilder()
    val buffer = CharArray(8192)
    while (true) {
        val count = reader.read(buffer)
        if (count < 0) break
        if (out.length + count > maxChars) return null
        out.append(buffer, 0, count)
    }
    return out.toString()
}
