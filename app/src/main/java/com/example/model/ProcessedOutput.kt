package com.example.model

import android.graphics.Bitmap
import java.io.File

data class ProcessedOutput(
    val file: File,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val originalSizeBytes: Long? = null,
    val previewBitmap: Bitmap?,
    val originalPreviewBitmap: Bitmap? = null,
    val detailSummary: String,
    val isPdf: Boolean = false,
    val hasTransparency: Boolean = false,
    val warningMessage: String? = null
)

sealed interface ProcessingState {
    data object Idle : ProcessingState
    data class Running(val statusText: String) : ProcessingState
    data class Success(val output: ProcessedOutput) : ProcessingState
    data class Error(val message: String) : ProcessingState
}
