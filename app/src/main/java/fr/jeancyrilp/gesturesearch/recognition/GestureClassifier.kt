// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch.recognition

/** Geste de correction / espace reconnu à la place d'un glyphe. */
enum class ScreenGesture { Backspace, Space }

/**
 * Reconnaît un glissement rapide et rectiligne : vers la gauche = effacer la dernière lettre,
 * vers le haut = espace. Un trait courbe, lent ou horizontal de gauche à droite reste une lettre.
 */
fun classifyGesture(stroke: Stroke, minSwipePx: Float): ScreenGesture? {
    if (stroke.points.size < 2) return null
    val start = stroke.points.first()
    val end = stroke.points.last()
    val dx = end.x - start.x
    val dy = end.y - start.y
    val distance = kotlin.math.hypot(dx, dy)
    if (distance < minSwipePx) return null
    if (stroke.endTime - stroke.startTime > 500L) return null
    var pathLength = 0f
    for (i in 1 until stroke.points.size) {
        val a = stroke.points[i - 1]
        val b = stroke.points[i]
        pathLength += kotlin.math.hypot(b.x - a.x, b.y - a.y)
    }
    if (pathLength <= 0f || distance / pathLength < 0.85f) return null
    return when {
        dx < 0f && kotlin.math.abs(dx) > kotlin.math.abs(dy) * 2.5f -> ScreenGesture.Backspace
        dy < 0f && kotlin.math.abs(dy) > kotlin.math.abs(dx) * 2.5f -> ScreenGesture.Space
        else -> null
    }
}
