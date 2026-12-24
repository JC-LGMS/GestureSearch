// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch.search

import android.content.Context

/**
 * Apprentissage de l'écriture : quand l'utilisateur corrige le meilleur candidat [top] d'un glyphe
 * en choisissant [chosen], on mémorise le nombre de fois où cette correction a été faite.
 * Les candidats peuvent être une lettre ou plusieurs lettres écrites d'affilée.
 */
class LearningStore(context: Context) {
    private val prefs = context.getSharedPreferences("learning", Context.MODE_PRIVATE)

    fun count(top: String, chosen: String): Int = prefs.getInt(key(top, chosen), 0)

    fun record(top: String, chosen: String) {
        val prefix = "$top>"
        val editor = prefs.edit()
        for (key in prefs.all.keys) {
            if (key.startsWith(prefix)) editor.remove(key)
        }
        if (top != chosen) {
            val k = key(top, chosen)
            editor.putInt(k, prefs.getInt(k, 0) + 1)
        }
        editor.apply()
    }

    fun all(): Map<String, Int> =
        prefs.all.mapNotNull { (key, value) -> (value as? Int)?.takeIf { it > 0 }?.let { key to it } }.toMap()

    fun replaceAll(learned: Map<String, Int>) {
        val editor = prefs.edit().clear()
        for ((key, count) in learned) {
            if (count > 0) editor.putInt(key, count)
        }
        editor.apply()
    }

    private fun key(top: String, chosen: String): String = "$top>$chosen"
}
