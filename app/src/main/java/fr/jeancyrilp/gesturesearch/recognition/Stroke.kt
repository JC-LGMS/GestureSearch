// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch.recognition

/** Un point du tracé, dans les coordonnées de la zone de dessin (pixels), avec son horodatage (ms). */
data class StrokePoint(val x: Float, val y: Float, val t: Long)

/** Un trait continu tracé du doigt, entre l'appui et le relâchement. */
data class Stroke(val points: List<StrokePoint>) {
    val startTime: Long get() = points.first().t
    val endTime: Long get() = points.last().t
}

/** Un texte reconnu pour un glyphe et sa confiance (plus grand = plus sûr). */
data class Candidate(val text: String, val score: Float)

/** Moteur de reconnaissance d'un glyphe (tous les traits d'un même caractère). */
interface CharacterRecognizer {
    /** Prépare le modèle (téléchargement si nécessaire) et le client de reconnaissance. */
    suspend fun prepare(): Result<Unit>

    /** Reconnaît un glyphe ; les candidats sont triés du plus probable au moins probable. */
    suspend fun recognize(strokes: List<Stroke>): Result<List<Candidate>>
}
