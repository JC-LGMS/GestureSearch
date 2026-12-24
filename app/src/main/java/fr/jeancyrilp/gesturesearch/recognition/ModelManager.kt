// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch.recognition

import android.content.Context
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognitionModel
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognitionModelIdentifier
import kotlinx.coroutines.CancellationException
import java.io.File
import java.util.Locale

internal fun digitalInkModel(languageTag: String): DigitalInkRecognitionModel {
    val id = DigitalInkRecognitionModelIdentifier.fromLanguageTag(languageTag)
        ?: error("Pas de modèle d'écriture pour la langue $languageTag")
    return DigitalInkRecognitionModel.builder(id).build()
}

/** Supprime le modèle hors ligne téléchargé pour cette langue (le prochain prepare le retéléchargera). */
suspend fun deleteOfflineModel(languageTag: String): Result<Unit> = try {
    RemoteModelManager.getInstance().deleteDownloadedModel(digitalInkModel(languageTag)).await()
    Result.success(Unit)
} catch (e: CancellationException) {
    throw e
} catch (e: Throwable) {
    Result.failure(e)
}

/** Taille approximative du dossier où ML Kit stocke les modèles d'écriture téléchargés. */
fun offlineModelSizeBytes(context: Context): Long {
    val dir = File(context.filesDir, "mlkit_digital_ink_recognition")
    if (!dir.exists()) return 0L
    return dir.walkBottomUp().filter { it.isFile }.sumOf { it.length() }
}

/** Formate une taille en octets avec la locale et les unités de l'interface (« 18,4 Mo », « 18.4 MB »). */
fun formatModelSize(
    bytes: Long,
    locale: Locale,
    mbUnit: String,
    kbUnit: String,
    byteUnit: String,
): String = when {
    bytes >= 1024L * 1024L -> String.format(locale, "%.1f %s", bytes / (1024.0 * 1024.0), mbUnit)
    bytes >= 1024L -> String.format(locale, "%.0f %s", bytes / 1024.0, kbUnit)
    else -> "$bytes $byteUnit"
}
