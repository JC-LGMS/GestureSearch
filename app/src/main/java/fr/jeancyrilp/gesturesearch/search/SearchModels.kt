// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch.search

/** Un numéro de contact avec le libellé Android de son type (« Mobile », « Travail »...). */
data class ContactNumber(
    val number: String,
    val label: String = "",
    val normalizedNumber: String = "",
) {
    fun display(includeLabel: Boolean): String =
        if (includeLabel && label.isNotBlank()) "$label · $number" else number
}

/** Résultat de l'ouverture d'une conversation dans une appli de messagerie. */
enum class MessagingOpenResult { ChatOpened, AppOpened, Failed }

/** Applications de messagerie reconnues pour envoyer un message à un numéro. */
enum class MessagingApp(val packageName: String, val displayName: String) {
    WhatsApp("com.whatsapp", "WhatsApp"),
    Signal("org.thoughtcrime.securesms", "Signal"),
    Telegram("org.telegram.messenger", "Telegram"),
    Snapchat("com.snapchat.android", "Snapchat"),
}

sealed interface SearchItem {
    val id: String
    val label: String
    val normalizedLabel: String

    data class Contact(
        override val id: String,
        override val label: String,
        val numbers: List<ContactNumber>,
        val contactUri: String,
        val photoUri: String? = null,
        override val normalizedLabel: String = normalizeText(label),
    ) : SearchItem

    data class App(
        override val id: String,
        override val label: String,
        val packageName: String,
        override val normalizedLabel: String = normalizeText(label),
    ) : SearchItem

    data class SettingShortcut(
        override val id: String,
        override val label: String,
        val action: String,
        override val normalizedLabel: String = normalizeText(label),
    ) : SearchItem
}
