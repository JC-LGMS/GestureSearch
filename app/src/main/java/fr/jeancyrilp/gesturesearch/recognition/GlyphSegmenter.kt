// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch.recognition

/**
 * Découpe le flux de traits en glyphes : une pause de plus de [maxGapMs] entre la fin d'un trait
 * et le début du suivant ferme le glyphe précédent (permet les lettres en plusieurs traits, comme
 * « i » ou « A »).
 */
class GlyphSegmenter(var maxGapMs: Long = 700L) {

    var pending: List<Stroke> = emptyList()
        private set

    private var lastEndMs: Long = 0L

    /**
     * Ajoute un trait. Rend le glyphe que la pause avant ce trait vient de fermer, ou `null` ;
     * le trait appartient alors au nouveau glyphe en cours.
     */
    fun add(stroke: Stroke): List<Stroke>? {
        val closed = if (pending.isNotEmpty() && stroke.startTime - lastEndMs > maxGapMs) {
            pending.also { pending = emptyList() }
        } else {
            null
        }
        pending = pending + stroke
        lastEndMs = stroke.endTime
        return closed
    }

    /** Vide et rend le glyphe en cours (appelé quand la pause est écoulée). */
    fun take(): List<Stroke> {
        val result = pending
        pending = emptyList()
        lastEndMs = 0L
        return result
    }
}
