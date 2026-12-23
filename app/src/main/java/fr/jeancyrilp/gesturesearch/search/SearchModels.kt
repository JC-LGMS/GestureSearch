// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch.search

enum class Category { Contacts, Apps, Settings }

sealed interface SearchItem {
    val id: String
    val label: String
    val category: Category

    data class Contact(
        override val id: String,
        override val label: String,
        val numbers: List<String>,
        val contactUri: String,
        val photoUri: String? = null,
    ) : SearchItem {
        override val category: Category get() = Category.Contacts
    }

    data class App(
        override val id: String,
        override val label: String,
        val packageName: String,
    ) : SearchItem {
        override val category: Category get() = Category.Apps
    }

    data class SettingShortcut(
        override val id: String,
        override val label: String,
        val action: String,
    ) : SearchItem {
        override val category: Category get() = Category.Settings
    }
}
