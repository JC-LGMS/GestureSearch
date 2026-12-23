// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch.search

import android.content.Context

/** Un alias défini, avec le libellé de l'élément pour la liste des réglages. */
data class AliasEntry(val id: String, val label: String, val alias: String)

/** Alias personnalisés par contact / appli / réglage (identifiant d'élément -> texte). */
class AliasStore(context: Context) {
    private val prefs = context.getSharedPreferences("aliases", Context.MODE_PRIVATE)

    fun get(id: String): String? = prefs.getString(id, null)?.takeIf { it.isNotBlank() }

    fun set(id: String, alias: String?) {
        val clean = alias?.trim().orEmpty()
        prefs.edit().apply {
            if (clean.isEmpty()) remove(id) else putString(id, clean)
        }.apply()
    }

    fun all(): Map<String, String> =
        prefs.all.mapNotNull { (key, value) -> (value as? String)?.takeIf { it.isNotBlank() }?.let { key to it } }.toMap()

    fun replaceAll(aliases: Map<String, String>) {
        val editor = prefs.edit().clear()
        for ((id, alias) in aliases) {
            if (id.isNotBlank() && alias.isNotBlank()) editor.putString(id, alias)
        }
        editor.apply()
    }
}
