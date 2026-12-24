// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch.recognition

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class ModelManagerTest {

    @Test
    fun `formate les tailles de modele selon la locale et les unites`() {
        assertEquals("18,4 Mo", formatModelSize((18.4 * 1024 * 1024).toLong(), Locale.FRANCE, "Mo", "Ko", "o"))
        assertEquals("512 Ko", formatModelSize(512L * 1024L, Locale.FRANCE, "Mo", "Ko", "o"))
        assertEquals("10 o", formatModelSize(10L, Locale.FRANCE, "Mo", "Ko", "o"))
        assertEquals("18.4 MB", formatModelSize((18.4 * 1024 * 1024).toLong(), Locale.US, "MB", "KB", "B"))
    }
}
