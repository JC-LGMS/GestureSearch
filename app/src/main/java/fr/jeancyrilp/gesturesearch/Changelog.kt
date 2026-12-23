// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch

/** Une version et ses changements tirés du changelog Markdown (`## version` puis lignes `- ...`). */
data class ChangelogEntry(val version: String, val changes: List<String>)

fun parseChangelog(markdown: String): List<ChangelogEntry> {
    val entries = mutableListOf<ChangelogEntry>()
    var version: String? = null
    var changes = mutableListOf<String>()

    fun flush() {
        version?.let { entries += ChangelogEntry(it, changes.toList()) }
    }

    for (raw in markdown.lineSequence()) {
        val line = raw.trim()
        if (line.startsWith("## ")) {
            flush()
            version = line.removePrefix("## ").trim()
            changes = mutableListOf()
        } else if (version != null && (line.startsWith("- ") || line.startsWith("* "))) {
            changes += line.substring(2).trim()
        }
    }
    flush()
    return entries
}
