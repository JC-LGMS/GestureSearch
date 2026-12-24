// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch.search

sealed interface SearchItem {
    val id: String
    val label: String

    data class Contact(
        override val id: String,
        override val label: String,
        val numbers: List<String>,
        val contactUri: String,
        val photoUri: String? = null,
    ) : SearchItem

    data class App(
        override val id: String,
        override val label: String,
        val packageName: String,
    ) : SearchItem

    data class SettingShortcut(
        override val id: String,
        override val label: String,
        val action: String,
    ) : SearchItem
}
