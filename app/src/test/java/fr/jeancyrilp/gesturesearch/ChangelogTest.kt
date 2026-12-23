// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch

import org.junit.Assert.assertEquals
import org.junit.Test

class ChangelogTest {

    @Test
    fun `lit les versions et leurs changements`() {
        val entries = parseChangelog(
            """
            # Changelog

            ## 0.2
            - Deuxième version
            - Autre chose

            ## 0.1
            * Première version
            """.trimIndent()
        )
        assertEquals(
            listOf(
                ChangelogEntry("0.2", listOf("Deuxième version", "Autre chose")),
                ChangelogEntry("0.1", listOf("Première version")),
            ),
            entries,
        )
    }

    @Test
    fun `ignore le texte hors version`() {
        assertEquals(emptyList<ChangelogEntry>(), parseChangelog("rien\n- pas de version"))
    }
}
