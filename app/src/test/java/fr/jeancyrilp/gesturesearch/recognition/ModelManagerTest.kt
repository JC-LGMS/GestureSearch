// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch.recognition

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class ModelManagerTest {

    @Test
    fun `formate les tailles de modele`() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.FRANCE)
            assertEquals("18,4 Mo", formatModelSize((18.4 * 1024 * 1024).toLong()))
            assertEquals("512 Ko", formatModelSize(512L * 1024L))
            assertEquals("10 o", formatModelSize(10L))
        } finally {
            Locale.setDefault(previous)
        }
    }
}
