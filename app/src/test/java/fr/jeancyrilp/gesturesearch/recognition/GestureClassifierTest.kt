// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch.recognition

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GestureClassifierTest {

    private fun line(fromX: Float, fromY: Float, toX: Float, toY: Float, duration: Long = 150L): Stroke =
        Stroke(
            listOf(
                StrokePoint(fromX, fromY, 0L),
                StrokePoint((fromX + toX) / 2, (fromY + toY) / 2, duration / 2),
                StrokePoint(toX, toY, duration),
            )
        )

    @Test
    fun `glissement vers la gauche efface la derniere lettre`() {
        assertEquals(ScreenGesture.Backspace, classifyGesture(line(500f, 300f, 100f, 305f), 200f))
    }

    @Test
    fun `un trace horizontal de gauche a droite reste un trace manuscrit`() {
        assertNull(classifyGesture(line(100f, 300f, 500f, 295f), 200f))
        assertNull(classifyGesture(line(100f, 300f, 500f, 300f, duration = 120L), 200f))
    }

    @Test
    fun `glissement vers le haut ajoute un espace`() {
        assertEquals(ScreenGesture.Space, classifyGesture(line(300f, 500f, 305f, 100f), 200f))
    }

    @Test
    fun `un glissement vers le bas n'est pas un geste`() {
        assertNull(classifyGesture(line(300f, 100f, 305f, 500f), 200f))
    }

    @Test
    fun `un trait court courbe ou lent reste une lettre`() {
        assertNull(classifyGesture(line(300f, 300f, 450f, 300f), 200f))
        val curved = Stroke(
            listOf(
                StrokePoint(500f, 300f, 0L),
                StrokePoint(300f, 500f, 50L),
                StrokePoint(100f, 300f, 100L),
            )
        )
        assertNull(classifyGesture(curved, 200f))
        assertNull(classifyGesture(line(500f, 300f, 100f, 300f, duration = 900L), 200f))
        assertNull(classifyGesture(Stroke(listOf(StrokePoint(0f, 0f, 0L))), 200f))
    }
}
