package com.zhengxu.snapreview.domain

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * On-device OCR. The bundled ML Kit model is used on purpose: the unbundled
 * play-services variant needs Google Play services and fails on phones sold in mainland China.
 */
interface TextExtractor {
    suspend fun extract(uri: Uri): String?
}

class MlKitTextExtractor(private val context: Context) : TextExtractor {

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    override suspend fun extract(uri: Uri): String? = suspendCancellableCoroutine { continuation ->
        val image = runCatching { InputImage.fromFilePath(context, uri) }.getOrElse {
            Log.w(TAG, "cannot read image", it)
            continuation.resume(null)
            return@suspendCancellableCoroutine
        }
        recognizer.process(image)
            .addOnSuccessListener { text ->
                val cleaned = text.text.trim()
                if (continuation.isActive) continuation.resume(cleaned.ifBlank { null })
            }
            .addOnFailureListener { error ->
                Log.w(TAG, "ocr failed", error)
                if (continuation.isActive) continuation.resume(null)
            }
    }

    private companion object {
        const val TAG = "MlKitTextExtractor"
    }
}
