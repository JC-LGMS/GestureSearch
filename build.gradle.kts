// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
// Top-level build file for Gesture Search
plugins {
    // AGP 9 fournit le compilateur Kotlin : ne jamais appliquer `org.jetbrains.kotlin.android`.
    id("com.android.application") version "9.5.1" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.20" apply false
}
