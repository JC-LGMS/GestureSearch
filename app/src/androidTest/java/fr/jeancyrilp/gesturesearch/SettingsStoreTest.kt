// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsStoreTest {

    @Test
    fun deletedModelLanguagesPersistAcrossStoreInstances() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SettingsStore(context)
        val testTag = "test-deleted-model"
        val originallyDeleted = testTag in store.deletedModelLanguages()
        try {
            store.setModelDeleted(testTag, true)
            assertTrue(testTag in SettingsStore(context).deletedModelLanguages())
            store.setModelDeleted(testTag, false)
            assertFalse(testTag in SettingsStore(context).deletedModelLanguages())
        } finally {
            if (originallyDeleted != (testTag in store.deletedModelLanguages())) {
                store.setModelDeleted(testTag, originallyDeleted)
            }
        }
    }
}
