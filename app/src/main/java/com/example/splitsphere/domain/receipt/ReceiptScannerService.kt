package com.example.splitsphere.domain.receipt

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.example.splitsphere.domain.model.ParsedReceipt
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

interface ReceiptScannerService {
    suspend fun scanReceipt(bitmap: Bitmap): Result<ParsedReceipt>
    suspend fun scanReceipt(context: Context, uri: Uri): Result<ParsedReceipt>
    fun parseReceiptText(text: String): ParsedReceipt
}

class ReceiptScannerServiceImpl(
    private val parser: ReceiptParser = ReceiptParser
) : ReceiptScannerService {

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    override suspend fun scanReceipt(bitmap: Bitmap): Result<ParsedReceipt> {
        return runCatching {
            val inputImage = InputImage.fromBitmap(bitmap, 0)
            val visionText = processImage(inputImage)
            parser.parse(visionText.text)
        }
    }

    override suspend fun scanReceipt(context: Context, uri: Uri): Result<ParsedReceipt> {
        return runCatching {
            val inputImage = InputImage.fromFilePath(context, uri)
            val visionText = processImage(inputImage)
            parser.parse(visionText.text)
        }
    }

    override fun parseReceiptText(text: String): ParsedReceipt {
        return parser.parse(text)
    }

    private suspend fun processImage(image: InputImage): Text =
        suspendCancellableCoroutine { continuation ->
            recognizer.process(image)
                .addOnSuccessListener { text ->
                    continuation.resume(text)
                }
                .addOnFailureListener { exception ->
                    continuation.resumeWithException(exception)
                }
        }
}
