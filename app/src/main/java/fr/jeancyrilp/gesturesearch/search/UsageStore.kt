// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch.search

import android.content.Context

/** Fréquence d'ouverture locale (aucune donnée ne quitte l'appareil). */
class UsageStore(context: Context) {
    private val prefs = context.getSharedPreferences("usage", Context.MODE_PRIVATE)

    fun count(id: String): Int = prefs.getInt(id, 0)

    fun record(id: String) {
        prefs.edit().putInt(id, count(id) + 1).apply()
    }

    fun reset(id: String) {
        prefs.edit().remove(id).apply()
    }

    fun all(): Map<String, Int> =
        prefs.all.mapNotNull { (key, value) -> (value as? Int)?.takeIf { it > 0 }?.let { key to it } }.toMap()

    fun replaceAll(usage: Map<String, Int>) {
        val editor = prefs.edit().clear()
        for ((id, count) in usage) {
            if (id.isNotBlank() && count > 0) editor.putInt(id, count)
        }
        editor.apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }
}
