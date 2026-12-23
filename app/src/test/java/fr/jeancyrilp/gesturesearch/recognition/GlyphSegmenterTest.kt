// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch.recognition

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GlyphSegmenterTest {

    private fun stroke(start: Long, end: Long) = Stroke(
        listOf(StrokePoint(0f, 0f, start), StrokePoint(10f, 10f, end))
    )

    @Test
    fun `des traits rapproches forment un seul glyphe`() {
        val segmenter = GlyphSegmenter(maxGapMs = 700)
        assertNull(segmenter.add(stroke(0, 50)))
        assertNull(segmenter.add(stroke(300, 350)))
        assertNull(segmenter.add(stroke(600, 650)))
        assertEquals(3, segmenter.take().size)
        assertEquals(emptyList<Stroke>(), segmenter.pending)
    }

    @Test
    fun `une pause ferme le glyphe precedent`() {
        val segmenter = GlyphSegmenter(maxGapMs = 700)
        segmenter.add(stroke(0, 50))
        val closed = segmenter.add(stroke(900, 950))
        assertEquals(listOf(stroke(0, 50)), closed)
        assertEquals(listOf(stroke(900, 950)), segmenter.pending)
        assertEquals(listOf(stroke(900, 950)), segmenter.take())
    }

    @Test
    fun `la borne exacte ne ferme pas le glyphe`() {
        val segmenter = GlyphSegmenter(maxGapMs = 700)
        segmenter.add(stroke(0, 50))
        assertNull(segmenter.add(stroke(750, 800)))
        assertEquals(2, segmenter.take().size)
    }

    @Test
    fun `take vide le glyphe en cours`() {
        val segmenter = GlyphSegmenter()
        segmenter.add(stroke(0, 50))
        assertEquals(1, segmenter.take().size)
        assertEquals(emptyList<Stroke>(), segmenter.take())
        assertNull(segmenter.add(stroke(100, 150)))
    }
}
