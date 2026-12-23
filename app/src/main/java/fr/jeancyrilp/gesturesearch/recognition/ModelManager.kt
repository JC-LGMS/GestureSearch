// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch.recognition

import android.content.Context
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognitionModel
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognitionModelIdentifier
import java.io.File

internal fun digitalInkModel(languageTag: String): DigitalInkRecognitionModel {
    val id = DigitalInkRecognitionModelIdentifier.fromLanguageTag(languageTag)
        ?: error("Pas de modèle d'écriture pour la langue $languageTag")
    return DigitalInkRecognitionModel.builder(id).build()
}

/** Supprime le modèle hors ligne téléchargé pour cette langue (le prochain prepare le retéléchargera). */
suspend fun deleteOfflineModel(languageTag: String): Result<Unit> =
    runCatching {
        RemoteModelManager.getInstance().deleteDownloadedModel(digitalInkModel(languageTag)).await()
    }.map { }

/** Taille approximative du dossier où ML Kit stocke les modèles d'écriture téléchargés. */
fun offlineModelSizeBytes(context: Context): Long {
    val dir = File(context.filesDir, "mlkit_digital_ink_recognition")
    if (!dir.exists()) return 0L
    return dir.walkBottomUp().filter { it.isFile }.sumOf { it.length() }
}

/** Formate une taille en octets pour l'affichage (« 18,4 Mo »). */
fun formatModelSize(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format(java.util.Locale.getDefault(), "%.1f Mo", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format(java.util.Locale.getDefault(), "%.0f Ko", bytes / 1024.0)
    else -> "$bytes o"
}
