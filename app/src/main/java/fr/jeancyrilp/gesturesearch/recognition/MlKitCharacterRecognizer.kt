// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package fr.jeancyrilp.gesturesearch.recognition

import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognition
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognitionModel
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognitionModelIdentifier
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognizer
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognizerOptions
import com.google.mlkit.vision.digitalink.recognition.Ink
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.Closeable
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Moteur ML Kit Digital Ink Recognition (exécuté sur l'appareil).
 * Le modèle de langue (≈ 20 Mo) est téléchargé au premier [prepare].
 */
class MlKitCharacterRecognizer(
    private val languageTag: String = defaultLanguageTag(),
) : CharacterRecognizer, Closeable {

    private val model: DigitalInkRecognitionModel by lazy { digitalInkModel(languageTag) }

    private var client: DigitalInkRecognizer? = null

    override suspend fun prepare(): Result<Unit> = try {
        val manager = RemoteModelManager.getInstance()
        if (manager.isModelDownloaded(model).await() != true) {
            manager.download(model, DownloadConditions.Builder().build()).await()
        }
        client?.close()
        client = DigitalInkRecognition.getClient(DigitalInkRecognizerOptions.builder(model).build())
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(e)
    }

    override suspend fun recognize(strokes: List<Stroke>): Result<List<Candidate>> = try {
        val recognizer = client ?: error("prepare() doit être appelé avant recognize()")
        val result = recognizer.recognize(strokes.toInk()).await()
        Result.success(
            result.candidates
                .map { Candidate(it.text, it.score ?: 0f) }
                .sortedByDescending { it.score }
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(e)
    }

    override fun close() {
        client?.close()
        client = null
    }
}

/** Langue du système si ML Kit a un modèle pour elle, sinon l'anglais (lettres latines). */
fun defaultLanguageTag(): String {
    val tag = Locale.getDefault().toLanguageTag()
    return if (runCatching { DigitalInkRecognitionModelIdentifier.fromLanguageTag(tag) }.getOrNull() != null) {
        tag
    } else {
        "en-US"
    }
}

internal fun List<Stroke>.toInk(): Ink = Ink.builder().also { ink ->
    forEach { stroke ->
        val builder = Ink.Stroke.builder()
        stroke.points.forEach { p -> builder.addPoint(Ink.Point.create(p.x, p.y, p.t)) }
        ink.addStroke(builder.build())
    }
}.build()

internal suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { if (cont.isActive) cont.resume(it) }
    addOnFailureListener { if (cont.isActive) cont.resumeWithException(it) }
}
