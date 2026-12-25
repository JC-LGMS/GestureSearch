// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch.search

import fr.jeancyrilp.gesturesearch.recognition.Candidate
import java.text.Normalizer
import java.util.Locale

/**
 * Un morceau reconnu : les textes plausibles (minuscules, sans accents ni espaces), d'une lettre
 * ou de plusieurs lettres écrites d'affilée sans pause, ou l'espace seul.
 */
data class QueryGlyph(
    val candidates: List<String>,
    /** Meilleur candidat ML Kit avant réordonnancement par l'apprentissage. */
    val originalTop: String = candidates.firstOrNull().orEmpty(),
) {
    val isSpace: Boolean get() = candidates.size == 1 && candidates[0] == " "

    /** Texte affiché pour ce morceau (meilleur candidat). */
    val displayText: String get() = candidates.firstOrNull() ?: "?"

    companion object {
        /**
         * Garde les meilleurs candidats d'un glyphe ML Kit, normalisés (lettres/chiffres minuscules
         * sans accents). [learningCount] (meilleur candidat, candidat) remonte les choix déjà
         * corrigés par l'utilisateur, à score ML Kit égal ensuite.
         */
        fun fromCandidates(
            candidates: List<Candidate>,
            maxAlternatives: Int = 5,
            learningCount: (String, String) -> Int = { _, _ -> 0 },
        ): QueryGlyph {
            val normalized = candidates.mapNotNull { normalizeGlyphText(it.text) }.distinct()
            val top = normalized.firstOrNull() ?: return QueryGlyph(emptyList())
            val ranked = if (normalized.size > 1) {
                normalized.sortedByDescending { learningCount(top, it) }
            } else {
                normalized
            }
            return QueryGlyph(ranked.take(maxAlternatives), top)
        }

        val SPACE = QueryGlyph(listOf(" "))
    }
}

/** Minuscules, sans accents ni ponctuation, espaces simples entre les mots. */
fun normalizeText(text: String): String {
    val decomposed = Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD)
    val out = StringBuilder()
    var pendingSpace = false
    for (c in decomposed) {
        when {
            Character.getType(c) == Character.NON_SPACING_MARK.toInt() -> Unit
            c.isLetterOrDigit() -> {
                if (pendingSpace && out.isNotEmpty()) out.append(' ')
                pendingSpace = false
                out.append(c)
            }
            else -> pendingSpace = true
        }
    }
    return out.toString()
}

/** Normalise un texte reconnu (une lettre ou plusieurs sans pause) : minuscules sans accents ni espaces. */
fun normalizeGlyphText(text: String): String? =
    normalizeText(text).replace(" ", "").ifEmpty { null }

// Lettres et chiffres manuscrits qui se ressemblent : une recherche sur l'un trouve aussi les autres.
private val CONFUSION_GROUPS = listOf(
    setOf('o', '0'),
    setOf('i', 'l', '1'),
    setOf('s', '5'),
    setOf('b', '8'),
    setOf('z', '2'),
    setOf('g', 'q', '6', '9'),
)

private val CONFUSIONS: Map<Char, Set<Char>> = buildMap {
    for (group in CONFUSION_GROUPS) {
        for (char in group) put(char, group)
    }
}

/** Vrai si [query] et [label] sont la même lettre/chiffre ou des confusions manuscrites proches. */
internal fun charsAreConfusable(query: Char, label: Char): Boolean =
    query == label || CONFUSIONS[query]?.contains(label) == true

object SearchEngine {

    /**
     * Filtre et classe [items] pour la requête ([glyphs], une entrée par morceau reconnu, lettre ou
     * groupe de lettres). Toutes les interprétations plausibles sont essayées. Classement : préfixe
     * du nom, puis début de mot, puis simple présence dans un mot ; à égalité, fréquence d'usage
     * décroissante puis ordre alphabétique.
     */
    fun search(
        items: List<SearchItem>,
        glyphs: List<QueryGlyph>,
        usageCount: (String) -> Int,
        limit: Int = 40,
        aliasOf: (String) -> String? = { null },
        isCancelled: () -> Boolean = { false },
        normalizedAliasOf: (String) -> String? = { null },
    ): List<SearchItem> {
        val tokens = splitTokens(glyphs)
        if (glyphs.isNotEmpty() && tokens.isEmpty()) return emptyList()
        val ranked = mutableListOf<Ranked>()
        for (item in items) {
            if (isCancelled()) return emptyList()
            val label = item.normalizedLabel
            if (label.isEmpty()) continue
            val priority = if (tokens.isEmpty()) {
                1
            } else {
                val labelPriority = matchPriority(tokens, label)
                val aliasPriority = (
                    normalizedAliasOf(item.id)
                        ?: aliasOf(item.id)?.let { normalizeText(it) }
                    )?.takeIf { it.isNotEmpty() }?.let { matchPriority(tokens, it) }
                listOfNotNull(labelPriority, aliasPriority).minOrNull() ?: continue
            }
            ranked += Ranked(item, priority, usageCount(item.id), label)
        }
        if (isCancelled()) return emptyList()
        return ranked
            .sortedWith(
                compareBy<Ranked>({ it.priority }, { -it.uses }, { it.normalizedLabel })
            )
            .take(limit)
            .map { it.item }
    }

    private data class Ranked(
        val item: SearchItem,
        val priority: Int,
        val uses: Int,
        val normalizedLabel: String,
    )

    private data class NormalizedWord(val chars: String, val originalIndices: List<Int>)

    /**
     * Plages de [text] (indices dans le texte d'origine) correspondant à la requête [glyphs],
     * confusions manuscrites et accents compris, pour mise en gras dans les résultats.
     */
    fun matchedRanges(text: String, glyphs: List<QueryGlyph>): List<IntRange> {
        val tokens = splitTokens(glyphs)
        if (tokens.isEmpty()) return emptyList()
        val ranges = mutableListOf<IntRange>()
        for (word in normalizedWords(text)) {
            for (token in tokens) {
                val failed = HashSet<Int>()
                for (start in word.chars.indices) {
                    val end = matchEnd(token, 0, word.chars, start, failed) ?: continue
                    if (end > start) {
                        ranges += word.originalIndices[start]..word.originalIndices[end - 1]
                    }
                }
            }
        }
        if (ranges.isEmpty()) return emptyList()
        val merged = mutableListOf<IntRange>()
        for (range in ranges.sortedBy { it.first }) {
            val last = merged.lastOrNull()
            if (last != null && range.first <= last.last + 1) {
                merged[merged.lastIndex] = last.first..maxOf(last.last, range.last)
            } else {
                merged += range
            }
        }
        return merged
    }

    private fun matchEnd(
        token: List<List<String>>,
        glyphIndex: Int,
        word: String,
        position: Int,
        failed: MutableSet<Int>,
    ): Int? {
        if (glyphIndex == token.size) return position
        val key = glyphIndex * (word.length + 1) + position
        if (key in failed) return null
        for (candidate in token[glyphIndex]) {
            if (candidate.isNotEmpty() &&
                matchesNormalized(word, candidate, position)
            ) {
                val end = matchEnd(token, glyphIndex + 1, word, position + candidate.length, failed)
                if (end != null) return end
            }
        }
        failed += key
        return null
    }

    private fun normalizedWords(text: String): List<NormalizedWord> {
        val words = mutableListOf<NormalizedWord>()
        val chars = StringBuilder()
        val indices = mutableListOf<Int>()
        fun flush() {
            if (chars.isNotEmpty()) {
                words += NormalizedWord(chars.toString(), indices.toList())
                chars.clear()
                indices.clear()
            }
        }
        for ((index, original) in text.withIndex()) {
            if (original.code < 128) {
                if (original.isLetterOrDigit()) {
                    chars.append(original.lowercaseChar())
                    indices += index
                } else {
                    flush()
                }
                continue
            }
            val decomposed = Normalizer.normalize(original.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            val base = decomposed.firstOrNull {
                Character.getType(it) != Character.NON_SPACING_MARK.toInt()
            }
            if (base != null && base.isLetterOrDigit()) {
                chars.append(base)
                indices += index
            } else {
                flush()
            }
        }
        flush()
        return words
    }

    /** Un token = la suite des morceaux d'un mot ; chaque morceau porte ses textes candidats. */
    private fun splitTokens(glyphs: List<QueryGlyph>): List<List<List<String>>> {
        val tokens = mutableListOf<List<List<String>>>()
        var current = mutableListOf<List<String>>()
        for (glyph in glyphs) {
            if (glyph.isSpace) {
                if (current.isNotEmpty()) {
                    tokens += current
                    current = mutableListOf()
                }
            } else if (glyph.candidates.isNotEmpty()) {
                current += glyph.candidates
            }
        }
        if (current.isNotEmpty()) tokens += current
        return tokens
    }

    /**
     * Rend la priorité de correspondance de toute la requête dans [label] normalisé, ou `null`.
     * 0 = le nom commence par le premier mot de la requête, 1 = un mot commence par une requête,
     * 2 = simple présence dans un mot.
     */
    private fun matchPriority(tokens: List<List<List<String>>>, label: String): Int? {
        val words = label.split(' ').filter { it.isNotEmpty() }
        var startsWithQuery = false
        var anyWordPrefix = false
        for ((tokenIndex, token) in tokens.withIndex()) {
            var tokenFound = false
            for (wordIndex in words.indices) {
                val word = words[wordIndex]
                val failed = HashSet<Int>()
                if (matchesAt(token, word, 0, failed)) {
                    tokenFound = true
                    if (tokenIndex == 0 && wordIndex == 0) startsWithQuery = true
                    anyWordPrefix = true
                    continue
                }
                for (start in 1 until word.length) {
                    if (matchesAt(token, word, start, failed)) {
                        tokenFound = true
                        break
                    }
                }
            }
            if (!tokenFound) return null
        }
        return when {
            startsWithQuery -> 0
            anyWordPrefix -> 1
            else -> 2
        }
    }

    private fun matchesAt(
        token: List<List<String>>,
        word: String,
        start: Int,
        failed: MutableSet<Int>,
    ): Boolean = matchesFrom(token, 0, word, start, failed)

    private fun matchesFrom(
        token: List<List<String>>,
        glyphIndex: Int,
        word: String,
        position: Int,
        failed: MutableSet<Int>,
    ): Boolean {
        if (glyphIndex == token.size) return true
        val key = glyphIndex * (word.length + 1) + position
        if (key in failed) return false
        for (candidate in token[glyphIndex]) {
            if (candidate.isNotEmpty() &&
                matchesNormalized(word, candidate, position) &&
                matchesFrom(token, glyphIndex + 1, word, position + candidate.length, failed)
            ) {
                return true
            }
        }
        failed += key
        return false
    }

    private fun matchesNormalized(word: String, candidate: String, position: Int): Boolean {
        if (position + candidate.length > word.length) return false
        for (i in candidate.indices) {
            if (!charsAreConfusable(candidate[i], word[position + i])) return false
        }
        return true
    }
}
