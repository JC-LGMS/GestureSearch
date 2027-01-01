// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import fr.jeancyrilp.gesturesearch.search.UsageStore
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UsageStoreTest {

    @Test
    fun resetRemovesUsageCount() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = UsageStore(context)
        val testId = "test-usage-reset"
        try {
            store.reset(testId)
            store.record(testId)
            store.record(testId)
            assertEquals(2, store.count(testId))
            store.reset(testId)
            assertEquals(0, store.count(testId))
        } finally {
            store.reset(testId)
        }
    }
}
