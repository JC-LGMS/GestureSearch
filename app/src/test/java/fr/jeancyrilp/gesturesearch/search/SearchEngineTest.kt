// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch.search

import fr.jeancyrilp.gesturesearch.recognition.Candidate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SearchEngineTest {

    private fun glyph(vararg chars: Char) = QueryGlyph(chars.map { it.toString() })

    private fun contact(id: String, name: String) = SearchItem.Contact(
        id = "contact:$id",
        label = name,
        numbers = listOf(ContactNumber("0102030405")),
        contactUri = "content://contact/$id",
    )

    private fun app(id: String, label: String) = SearchItem.App("app:$id", label, id)

    @Test
    fun `normalise casse accents et ponctuation`() {
        assertEquals("elise jean pierre", normalizeText("  Élise   Jean-Pierre ! "))
        assertEquals("e", normalizeGlyphText("É"))
        assertEquals("a", normalizeGlyphText("a"))
        assertEquals("bonjour", normalizeGlyphText("Bonjour !"))
        assertNull(normalizeGlyphText("--"))
        assertEquals("2048", normalizeText("2048"))
    }

    @Test
    fun `reconnait un prefixe sans accent et classe prefixe avant presence`() {
        val items = listOf(
            contact("1", "Marie"),
            contact("2", "Élise"),
            contact("3", "Marc"),
            contact("4", "Léa"),
        )
        // Glyphe unique candidat 'm'
        val results = SearchEngine.search(items, listOf(glyph('m')), { 0 })
        assertEquals(listOf("Marc", "Marie"), results.map { it.label })
    }

    @Test
    fun `essaie toutes les interpretations plausibles d'un glyphe`() {
        val items = listOf(contact("1", "Hugo"), contact("2", "Anna"), contact("3", "Zoé"))
        // Un glyphe ambigu : A ou H
        val results = SearchEngine.search(items, listOf(glyph('a', 'h')), { 0 })
        assertEquals(listOf("Anna", "Hugo"), results.map { it.label })
    }

    @Test
    fun `plusieurs glyphes avec espace filtrent par mots`() {
        val items = listOf(
            contact("1", "Jean Paul"),
            contact("2", "Jean"),
            contact("3", "Paul Jean"),
        )
        val query = listOf(glyph('j'), glyph('e'), QueryGlyph.SPACE, glyph('p'))
        val results = SearchEngine.search(items, query, { 0 })
        assertEquals(listOf("Jean Paul", "Paul Jean"), results.map { it.label })
    }

    @Test
    fun `le classement departage par frequence puis alphabet`() {
        val items = listOf(
            app("1", "Messages"),
            app("2", "Musique"),
            app("3", "Maps"),
        )
        val results = SearchEngine.search(items, listOf(glyph('m')), { id ->
            when (id) {
                "app:2" -> 5
                "app:1" -> 2
                else -> 0
            }
        })
        assertEquals(listOf("Musique", "Messages", "Maps"), results.map { it.label })
    }

    @Test
    fun `un debut de mot passe avant une simple presence`() {
        val items = listOf(
            contact("1", "Thomas"),
            contact("2", "Mathis"),
        )
        val results = SearchEngine.search(items, listOf(glyph('m')), { 0 })
        assertEquals(listOf("Mathis", "Thomas"), results.map { it.label })
    }

    @Test
    fun `requete vide trie par frequence puis alphabet`() {
        val items = listOf(app("1", "Zèbre"), app("2", "Alpha"), app("3", "Beta"))
        val results = SearchEngine.search(items, emptyList(), usageCount = { id ->
            if (id == "app:3") 10 else 0
        })
        assertEquals(listOf("Beta", "Alpha", "Zèbre"), results.map { it.label })
    }

    @Test
    fun `un glyphe inconnu ou un candidat absent ne matche rien`() {
        val items = listOf(contact("1", "Marc"))
        assertEquals(emptyList<SearchItem>(), SearchEngine.search(items, listOf(QueryGlyph(emptyList())), { 0 }))
        assertEquals(emptyList<SearchItem>(), SearchEngine.search(items, listOf(glyph('z')), { 0 }))
        assertEquals(emptyList<SearchItem>(), SearchEngine.search(items, listOf(QueryGlyph.SPACE), { 0 }))
    }

    @Test
    fun `respecte la limite de resultats`() {
        val items = (1..100).map { contact("$it", "Marc $it") }
        assertEquals(40, SearchEngine.search(items, listOf(glyph('m')), { 0 }).size)
        assertEquals(5, SearchEngine.search(items, listOf(glyph('m')), { 0 }, limit = 5).size)
    }

    @Test
    fun `O trouve 0 et i trouve l et 1`() {
        val items = listOf(
            contact("1", "007"),
            contact("2", "Léa"),
            contact("3", "1Password"),
            contact("4", "Sam"),
        )
        assertEquals(
            listOf("007"),
            SearchEngine.search(items.filter { it.label == "007" || it.label == "Sam" }, listOf(glyph('o')), { 0 })
                .map { it.label },
        )
        assertEquals(
            listOf("1Password", "Léa"),
            SearchEngine.search(items.filter { it.label != "007" }, listOf(glyph('i')), { 0 }).map { it.label },
        )
    }

    @Test
    fun `autres confusions manuscrites S 5 B 8 Z 2 G 6 9`() {
        val items = listOf(
            contact("1", "5 sur 5"),
            contact("2", "Sam"),
            contact("3", "8 Ball"),
            contact("4", "Bonjour"),
            contact("5", "2 Zoo"),
            contact("6", "Zèbre"),
            contact("7", "6ix"),
            contact("8", "9lives"),
            contact("9", "Gmail"),
        )
        assertEquals(
            listOf("5 sur 5", "Sam"),
            SearchEngine.search(items.filter { it.label == "5 sur 5" || it.label == "Sam" }, listOf(glyph('s')), { 0 })
                .map { it.label },
        )
        assertEquals(
            listOf("8 Ball", "Bonjour"),
            SearchEngine.search(items.filter { it.label == "8 Ball" || it.label == "Bonjour" }, listOf(glyph('b')), { 0 })
                .map { it.label },
        )
        assertEquals(
            listOf("2 Zoo", "Zèbre"),
            SearchEngine.search(items.filter { it.label == "2 Zoo" || it.label == "Zèbre" }, listOf(glyph('z')), { 0 })
                .map { it.label },
        )
        assertEquals(
            listOf("6ix", "9lives", "Gmail"),
            SearchEngine.search(items.filter { it.label in setOf("6ix", "9lives", "Gmail") }, listOf(glyph('g')), { 0 })
                .map { it.label },
        )
    }

    @Test
    fun `les plages en gras suivent accents confusions et groupes de lettres`() {
        val o = QueryGlyph(listOf("o"))
        assertEquals(listOf(1..1, 4..4), SearchEngine.matchedRanges("Bonjour", listOf(o)))
        assertEquals(listOf(0..0, 4..4), SearchEngine.matchedRanges("Élise", listOf(glyph('e'))))
        assertEquals(listOf(0..1), SearchEngine.matchedRanges("007", listOf(o)))
        assertEquals(listOf(0..2), SearchEngine.matchedRanges("Bonjour", listOf(QueryGlyph(listOf("bon")))))
        assertEquals(listOf(5..6), SearchEngine.matchedRanges("Jean-Pierre", listOf(QueryGlyph(listOf("pi")))))
        assertEquals(emptyList<IntRange>(), SearchEngine.matchedRanges("Bonjour", emptyList()))
    }

    @Test
    fun `normalise le libelle une seule fois a la creation`() {
        assertEquals("elise jean pierre", contact("1", "Élise Jean-Pierre").normalizedLabel)
        assertEquals("maps", app("1", "Maps").normalizedLabel)
    }

    @Test
    fun `un alias deja normalise est utilise tel quel`() {
        val items = listOf(contact("1", "Jean Dupont"), contact("2", "Marie"))
        val results = SearchEngine.search(
            items = items,
            glyphs = listOf(glyph('m'), glyph('a')),
            usageCount = { 0 },
            normalizedAliasOf = { id -> if (id == "contact:1") "maman" else null },
        )
        assertEquals(listOf("Jean Dupont", "Marie"), results.map { it.label })
    }

    @Test
    fun `un numero de contact affiche son libelle si demande`() {
        val mobile = ContactNumber("0612345678", "Mobile", "+33612345678")
        val sansLibelle = ContactNumber("0123456789")
        assertEquals("Mobile · 0612345678", mobile.display(includeLabel = true))
        assertEquals("0612345678", mobile.display(includeLabel = false))
        assertEquals("0123456789", sansLibelle.display(includeLabel = true))
    }

    @Test
    fun `construit les uri de messagerie et utilise le numero normalise`() {
        assertEquals("https://wa.me/33612345678", messagingUri(MessagingApp.WhatsApp, "33612345678"))
        assertEquals("sgnl://signal.me/#p/+33612345678", messagingUri(MessagingApp.Signal, "33612345678"))
        assertEquals("tg://resolve?phone=33612345678", messagingUri(MessagingApp.Telegram, "33612345678"))
        assertNull(messagingUri(MessagingApp.Snapchat, "33612345678"))
        val number = ContactNumber("06 12 34 56 78", "Mobile", "+33 6 12 34 56 78")
        assertEquals("33612345678", contactMessagingDigits(number, "US"))
    }

    @Test
    fun `une recherche annulee rend une liste vide et s arrete tot`() {
        var checks = 0
        val items = (1..20).map { contact("$it", "Marc $it") }
        val results = SearchEngine.search(
            items = items,
            glyphs = listOf(glyph('m')),
            usageCount = { 0 },
            isCancelled = {
                checks++
                checks > 1
            },
        )
        assertEquals(emptyList<SearchItem>(), results)
        assertEquals(2, checks)
    }

    @Test
    fun `requete longue et ambigue echoue sans explosion combinatoire`() {
        val ambiguous = QueryGlyph(listOf("l", "i", "1"))
        val query = List(20) { ambiguous }
        val items = listOf(contact("1", "l".repeat(19) + "x"))
        assertEquals(emptyList<SearchItem>(), SearchEngine.search(items, query, { 0 }))
        assertEquals(emptyList<IntRange>(), SearchEngine.matchedRanges("l".repeat(19) + "x", query))
    }

    @Test
    fun `un alias est cherche comme le nom`() {
        val items = listOf(contact("1", "Jean Dupont"), contact("2", "Marie"))
        val results = SearchEngine.search(
            items = items,
            glyphs = listOf(glyph('m'), glyph('a')),
            usageCount = { 0 },
            aliasOf = { id -> if (id == "contact:1") "Maman" else null },
        )
        assertEquals(listOf("Jean Dupont", "Marie"), results.map { it.label })
    }

    @Test
    fun `l apprentissage remonte le candidat corrige`() {
        val candidates = listOf(
            Candidate("o", 0.9f),
            Candidate("a", 0.8f),
            Candidate("e", 0.7f),
        )
        val learned = QueryGlyph.fromCandidates(candidates) { top, chosen ->
            if (top == "o" && chosen == "a") 3 else 0
        }
        assertEquals(listOf("a", "o", "e"), learned.candidates)
        assertEquals("o", learned.originalTop)
        assertEquals(listOf("o", "a", "e"), QueryGlyph.fromCandidates(candidates).candidates)
        val learnedWords = QueryGlyph.fromCandidates(
            listOf(Candidate("bonjour", 0.9f), Candidate("bonsoir", 0.8f))
        ) { top, chosen ->
            if (top == "bonjour" && chosen == "bonsoir") 2 else 0
        }
        assertEquals(listOf("bonsoir", "bonjour"), learnedWords.candidates)
    }

    @Test
    fun `plusieurs lettres ecrites sans pause forment un seul morceau reconnu`() {
        val items = listOf(contact("1", "Bonjour"), contact("2", "Bonjours"), contact("3", "Jour"))
        val glyph = QueryGlyph.fromCandidates(
            listOf(Candidate("Bonjour", 0.9f), Candidate("bonsoir", 0.5f))
        )
        val results = SearchEngine.search(items, listOf(glyph), { 0 })
        assertEquals(listOf("Bonjour", "Bonjours"), results.map { it.label })
    }

    @Test
    fun `fromCandidates normalise et dedoublonne les candidats`() {
        val glyph = QueryGlyph.fromCandidates(
            listOf(
                Candidate("É", 0.9f),
                Candidate("e", 0.8f),
                Candidate("li", 0.7f),
                Candidate("A", 0.6f),
                Candidate("b", 0.5f),
                Candidate("c", 0.4f),
                Candidate("d", 0.3f),
                Candidate("f", 0.2f),
            )
        )
        assertEquals(listOf("e", "li", "a", "b", "c"), glyph.candidates)
    }
}
