// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch.search

import android.content.Context

/** Éléments exclus des recherches suivantes (identifiant -> libellé affiché dans les réglages). */
class ExclusionStore(context: Context) {
    private val prefs = context.getSharedPreferences("exclusions", Context.MODE_PRIVATE)

    fun isExcluded(id: String): Boolean = prefs.contains(id)

    fun exclude(id: String, label: String) {
        prefs.edit().putString(id, label).apply()
    }

    fun restore(id: String) {
        prefs.edit().remove(id).apply()
    }

    fun all(): Map<String, String> =
        prefs.all.mapNotNull { (key, value) -> (value as? String)?.let { key to it } }.toMap()

    fun replaceAll(exclusions: Map<String, String>) {
        val editor = prefs.edit().clear()
        for ((id, label) in exclusions) {
            if (id.isNotBlank() && label.isNotBlank()) editor.putString(id, label)
        }
        editor.apply()
    }
}
