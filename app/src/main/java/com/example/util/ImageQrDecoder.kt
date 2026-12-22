package com.example.util

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

object ImageQrDecoder {

    suspend fun decodeQrFromUri(context: Context, uri: Uri): Result<String?> =
        withContext(Dispatchers.IO) {
            try {
                val inputImage = InputImage.fromFilePath(context, uri)
                val options = BarcodeScannerOptions.Builder()
                    .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                    .build()
                val scanner = BarcodeScanning.getClient(options)

                val decoded = suspendCancellableCoroutine<Result<String?>> { continuation ->
                    scanner.process(inputImage)
                        .addOnSuccessListener { barcodes ->
                            val value = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                            scanner.close()
                            if (continuation.isActive) {
                                continuation.resume(Result.success(value))
                            }
                        }
                        .addOnFailureListener { error ->
                            scanner.close()
                            if (continuation.isActive) {
                                continuation.resume(Result.failure(error))
                            }
                        }
                    continuation.invokeOnCancellation {
                        runCatching { scanner.close() }
                    }
                }
                decoded
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
