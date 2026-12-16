package com.example.processing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.exifinterface.media.ExifInterface
import com.example.model.AspectRatioOption
import com.example.model.BgBackdropOption
import com.example.model.DocScanMode
import com.example.model.DpiOption
import com.example.model.GovtDocumentSpec
import com.example.model.IdMergeLayout
import com.example.model.ImageFormatOption
import com.example.model.PassportSheetLayout
import com.example.model.ProcessedOutput
import com.example.model.RotationOption
import com.example.model.WatermarkColorOption
import com.example.model.WatermarkPlacement
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class ImageProcessor(
    private val context: Context,
    private val backgroundRemover: BackgroundRemover = BackgroundRemover()
) {

    private fun outputDir(): File {
        val dir = File(context.cacheDir, "outputs")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getUriFileSize(uri: Uri): Long? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !cursor.isNull(idx)) cursor.getLong(idx) else null
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun getImageDimensions(uri: Uri): Pair<Int, Int>? {
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }
            if (opts.outWidth > 0 && opts.outHeight > 0) {
                val orientation = try {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        ExifInterface(stream).getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL
                        )
                    } ?: ExifInterface.ORIENTATION_NORMAL
                } catch (_: Exception) {
                    ExifInterface.ORIENTATION_NORMAL
                }
                val rotated = orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
                    orientation == ExifInterface.ORIENTATION_ROTATE_270 ||
                    orientation == ExifInterface.ORIENTATION_TRANSPOSE ||
                    orientation == ExifInterface.ORIENTATION_TRANSVERSE
                if (rotated) opts.outHeight to opts.outWidth else opts.outWidth to opts.outHeight
            } else null
        } catch (_: Exception) {
            null
        }
    }

    fun decodeThumbnailFromUri(uri: Uri, maxEdge: Int = 360): Bitmap? {
        return try {
            val bmp = decodeBitmapFromUri(uri, maxDimension = maxEdge)
            if (max(bmp.width, bmp.height) <= maxEdge) {
                bmp
            } else {
                val preview = createPreviewBitmap(bmp, maxEdge = maxEdge)
                if (preview !== bmp) bmp.recycle()
                preview
            }
        } catch (_: Exception) {
            null
        }
    }

    fun decodeBitmapFromUri(uri: Uri, maxDimension: Int = 4096): Bitmap {
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        // decodeStream returns null when inJustDecodeBounds = true, so success is
        // judged by the stream opening and the bounds being filled in, not by its result.
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Unable to open selected image.")
        stream.use { BitmapFactory.decodeStream(it, null, boundsOptions) }
        if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
            throw IllegalStateException("Could not read the selected image.")
        }

        var sampleSize = 1
        val largest = max(boundsOptions.outWidth, boundsOptions.outHeight)
        while (largest / sampleSize > maxDimension) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: throw IllegalStateException("Could not decode image file.")

        val orientation = try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return rawBitmap
        }

        val oriented = Bitmap.createBitmap(
            rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true
        )
        if (oriented !== rawBitmap) {
            rawBitmap.recycle()
        }
        return oriented
    }

    private fun writeImageOutput(
        bitmap: Bitmap,
        fileName: String,
        mimeType: String = "image/jpeg",
        quality: Int = 95,
        rawBytesOverride: ByteArray? = null,
        originalSizeBytes: Long? = null,
        originalPreviewBitmap: Bitmap? = null,
        hasTransparency: Boolean = false,
        detailPrefix: String? = null,
        warningMessage: String? = null
    ): ProcessedOutput {
        val bytes = rawBytesOverride ?: encodeBitmap(bitmap, mimeType, quality)
        val outFile = File(outputDir(), "${System.currentTimeMillis()}_$fileName")
        FileOutputStream(outFile).use { it.write(bytes) }

        val preview = createPreviewBitmap(bitmap)
        val sizeText = formatBytes(bytes.size.toLong())
        val dimsText = "${bitmap.width}×${bitmap.height} px"
        val summary = if (detailPrefix != null) {
            "$detailPrefix • $dimsText • $sizeText"
        } else {
            "$dimsText • $sizeText"
        }
        return ProcessedOutput(
            file = outFile,
            fileName = fileName,
            mimeType = mimeType,
            sizeBytes = bytes.size.toLong(),
            originalSizeBytes = originalSizeBytes,
            previewBitmap = preview,
            originalPreviewBitmap = originalPreviewBitmap,
            detailSummary = summary,
            isPdf = false,
            hasTransparency = hasTransparency,
            warningMessage = warningMessage
        )
    }

    private fun encodeBitmap(bitmap: Bitmap, mimeType: String, quality: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val format = when (mimeType) {
            "image/png" -> Bitmap.CompressFormat.PNG
            "image/webp" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            else -> Bitmap.CompressFormat.JPEG
        }
        bitmap.compress(format, quality, out)
        return out.toByteArray()
    }

    private fun createPreviewBitmap(source: Bitmap, maxEdge: Int = 900): Bitmap {
        val largest = max(source.width, source.height)
        if (largest <= maxEdge) {
            return source.copy(Bitmap.Config.ARGB_8888, false)
        }
        val scale = maxEdge.toFloat() / largest.toFloat()
        val w = max(1, (source.width * scale).roundToInt())
        val h = max(1, (source.height * scale).roundToInt())
        return Bitmap.createScaledBitmap(source, w, h, true)
    }

    // 0. Human Portrait Background Remover
    suspend fun processBackgroundRemove(
        uri: Uri,
        backdrop: BgBackdropOption,
        sensitivity: Float,
        edgeFeather: Float,
        decontaminateEdges: Boolean
    ): ProcessedOutput = withContext(Dispatchers.Default) {
        val origSize = getUriFileSize(uri)
        val src = decodeBitmapFromUri(uri, maxDimension = 2048)
        val origPreview = createPreviewBitmap(src)

        val cutout = try {
            backgroundRemover.removeHumanBackground(
                source = src,
                backdrop = backdrop,
                sensitivity = sensitivity,
                edgeFeather = edgeFeather,
                decontaminateEdges = decontaminateEdges
            )
        } catch (e: Exception) {
            origPreview.recycle()
            throw e
        } finally {
            src.recycle()
        }

        val isTransparent = backdrop == BgBackdropOption.TRANSPARENT
        val mime = if (isTransparent) "image/png" else "image/jpeg"
        val ext = if (isTransparent) "png" else "jpg"
        val fileName = when {
            isTransparent -> "portrait_cutout.png"
            backdrop.isBlur -> "portrait_soft_blur.jpg"
            else -> "portrait_${backdrop.name.lowercase(Locale.US)}.$ext"
        }

        val output = writeImageOutput(
            bitmap = cutout,
            fileName = fileName,
            mimeType = mime,
            quality = 95,
            originalSizeBytes = origSize,
            originalPreviewBitmap = origPreview,
            hasTransparency = isTransparent,
            detailPrefix = backdrop.label
        )
        cutout.recycle()
        output
    }

    // 1. Govt Photo & Sig Resizer (with optional strict max KB limit)
    suspend fun processUniversal(
        uri: Uri,
        spec: GovtDocumentSpec,
        maxKbLimit: Int? = null
    ): ProcessedOutput = withContext(Dispatchers.Default) {
        val origSize = getUriFileSize(uri)
        val src = decodeBitmapFromUri(uri)
        val origPreview = createPreviewBitmap(src)
        val result = Bitmap.createBitmap(spec.widthPx, spec.heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val isSignature = spec.key.endsWith("_sig")
        if (isSignature) {
            // Center-fit signatures without clipping or stretching strokes
            val scale = min(
                spec.widthPx.toFloat() / src.width.toFloat(),
                spec.heightPx.toFloat() / src.height.toFloat()
            )
            val drawW = (src.width * scale).roundToInt().coerceAtLeast(1)
            val drawH = (src.height * scale).roundToInt().coerceAtLeast(1)
            val left = (spec.widthPx - drawW) / 2
            val top = (spec.heightPx - drawH) / 2
            canvas.drawBitmap(src, null, Rect(left, top, left + drawW, top + drawH), paint)
        } else {
            // Center-crop portraits to match preset aspect ratio so faces never stretch
            val cropped = centerCropToRatio(src, spec.widthPx, spec.heightPx)
            canvas.drawBitmap(cropped, null, Rect(0, 0, spec.widthPx, spec.heightPx), paint)
            if (cropped !== src) cropped.recycle()
        }
        src.recycle()

        var bytes = encodeBitmap(result, "image/jpeg", 95)
        var warning: String? = null
        if (maxKbLimit != null && maxKbLimit > 0) {
            var q = 90
            while (bytes.size / 1024.0 > maxKbLimit && q >= 5) {
                bytes = encodeBitmap(result, "image/jpeg", q)
                q -= 5
            }
            if (bytes.size / 1024.0 > maxKbLimit) {
                warning = String.format(
                    Locale.US,
                    "Minimum achievable JPEG size at %dx%d px is %.1f KB.",
                    spec.widthPx,
                    spec.heightPx,
                    bytes.size / 1024.0
                )
            }
        }

        val output = writeImageOutput(
            bitmap = result,
            fileName = "${spec.key}.jpg",
            rawBytesOverride = bytes,
            originalSizeBytes = origSize,
            originalPreviewBitmap = origPreview,
            detailPrefix = spec.label.substringBefore(" ("),
            warningMessage = warning
        )
        result.recycle()
        output
    }

    // 2. Passport Photo Maker (with optional on-device studio white backdrop + 1/4/6/8-copy sheets)
    suspend fun processPassport(
        uri: Uri,
        layout: PassportSheetLayout,
        applyWhiteBackdrop: Boolean
    ): ProcessedOutput = withContext(Dispatchers.Default) {
        val origSize = getUriFileSize(uri)
        val raw = decodeBitmapFromUri(uri, maxDimension = 2048)
        val origPreview = createPreviewBitmap(raw)

        val prepared = if (applyWhiteBackdrop) {
            try {
                backgroundRemover.removeHumanBackground(
                    source = raw,
                    backdrop = BgBackdropOption.WHITE,
                    sensitivity = 0.55f,
                    edgeFeather = 0.35f,
                    decontaminateEdges = true
                )
            } catch (e: Exception) {
                origPreview.recycle()
                throw e
            } finally {
                raw.recycle()
            }
        } else {
            raw
        }

        // Center-crop to 35:45 portrait ratio so faces never stretch awkwardly
        val portrait = centerCropToRatio(prepared, 35, 45)
        if (portrait !== prepared) prepared.recycle()

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val result = when (layout) {
            PassportSheetLayout.SINGLE -> {
                Bitmap.createBitmap(413, 531, Bitmap.Config.ARGB_8888).also { bmp ->
                    val canvas = Canvas(bmp)
                    canvas.drawColor(Color.WHITE)
                    canvas.drawBitmap(portrait, null, Rect(0, 0, 413, 531), paint)
                }
            }
            PassportSheetLayout.SHEET_4 -> drawPassportSheet(portrait, cols = 2, rows = 2, cardW = 460, cardH = 591)
            PassportSheetLayout.SHEET_6 -> drawPassportSheet(portrait, cols = 2, rows = 3, cardW = 350, cardH = 450)
            PassportSheetLayout.SHEET_8 -> drawPassportSheet(portrait, cols = 2, rows = 4, cardW = 310, cardH = 398)
        }
        portrait.recycle()

        val fileName = if (layout == PassportSheetLayout.SINGLE) "passport.jpg" else "passport_${layout.name.lowercase(Locale.US)}.jpg"
        val output = writeImageOutput(
            bitmap = result,
            fileName = fileName,
            originalSizeBytes = origSize,
            originalPreviewBitmap = origPreview,
            detailPrefix = layout.label
        )
        result.recycle()
        output
    }

    private fun drawPassportSheet(portrait: Bitmap, cols: Int, rows: Int, cardW: Int, cardH: Int): Bitmap {
        val sheetW = 1200
        val sheetH = 1800
        val bmp = Bitmap.createBitmap(sheetW, sheetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val borderPaint = Paint().apply {
            color = Color.parseColor("#CCCCCC")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }

        val gapX = ((sheetW - cols * cardW) / (cols + 1))
        val gapY = ((sheetH - rows * cardH) / (rows + 1))

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val x = gapX + c * (cardW + gapX)
                val y = gapY + r * (cardH + gapY)
                canvas.drawRect(
                    (x - 1).toFloat(),
                    (y - 1).toFloat(),
                    (x + cardW + 1).toFloat(),
                    (y + cardH + 1).toFloat(),
                    borderPaint
                )
                canvas.drawBitmap(portrait, null, Rect(x, y, x + cardW, y + cardH), paint)
            }
        }
        return bmp
    }

    private fun centerCropToRatio(src: Bitmap, rw: Int, rh: Int): Bitmap {
        var targetW = src.width.toFloat()
        var targetH = (src.width.toFloat() * rh) / rw
        if (targetH > src.height) {
            targetH = src.height.toFloat()
            targetW = (src.height.toFloat() * rw) / rh
        }
        val cropW = targetW.roundToInt().coerceIn(1, src.width)
        val cropH = targetH.roundToInt().coerceIn(1, src.height)
        val left = ((src.width - cropW) / 2).coerceAtLeast(0)
        val top = ((src.height - cropH) / 2).coerceAtLeast(0)
        return Bitmap.createBitmap(src, left, top, cropW, cropH)
    }

    // 3. Merge ID Cards
    suspend fun processMergeIdCards(
        frontUri: Uri,
        backUri: Uri,
        layout: IdMergeLayout
    ): ProcessedOutput = withContext(Dispatchers.Default) {
        val img1 = decodeBitmapFromUri(frontUri)
        val img2 = decodeBitmapFromUri(backUri)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val result = if (layout == IdMergeLayout.VERTICAL) {
            val h1 = ((img1.height.toFloat() / img1.width.toFloat()) * 900f).roundToInt().coerceAtLeast(1)
            val h2 = ((img2.height.toFloat() / img2.width.toFloat()) * 900f).roundToInt().coerceAtLeast(1)
            Bitmap.createBitmap(960, h1 + h2 + 80, Bitmap.Config.ARGB_8888).also { bmp ->
                val canvas = Canvas(bmp)
                canvas.drawColor(Color.WHITE)
                canvas.drawBitmap(img1, null, Rect(30, 30, 930, 30 + h1), paint)
                canvas.drawBitmap(img2, null, Rect(30, h1 + 50, 930, h1 + 50 + h2), paint)
            }
        } else {
            val w1 = ((img1.width.toFloat() / img1.height.toFloat()) * 600f).roundToInt().coerceAtLeast(1)
            val w2 = ((img2.width.toFloat() / img2.height.toFloat()) * 600f).roundToInt().coerceAtLeast(1)
            Bitmap.createBitmap(w1 + w2 + 80, 660, Bitmap.Config.ARGB_8888).also { bmp ->
                val canvas = Canvas(bmp)
                canvas.drawColor(Color.WHITE)
                canvas.drawBitmap(img1, null, Rect(30, 30, 30 + w1, 630), paint)
                canvas.drawBitmap(img2, null, Rect(w1 + 50, 30, w1 + 50 + w2, 630), paint)
            }
        }
        img1.recycle()
        img2.recycle()
        val output = writeImageOutput(result, "merged_id.jpg", quality = 92, detailPrefix = layout.label)
        result.recycle()
        output
    }

    // 4. Photo Date Stamp
    suspend fun processDateStamp(
        uri: Uri,
        applicantName: String,
        dateText: String,
        includeDividerLine: Boolean = true
    ): ProcessedOutput = withContext(Dispatchers.Default) {
        val origSize = getUriFileSize(uri)
        val src = decodeBitmapFromUri(uri)
        val origPreview = createPreviewBitmap(src)
        val cleanName = applicantName.trim().ifEmpty { "APPLICANT NAME" }.uppercase(Locale.US)
        val cleanDate = dateText.trim()

        val result = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(src, 0f, 0f, null)

        val bannerHeight = max(55f, result.height * 0.18f)
        val bannerTop = result.height - bannerHeight
        val bgPaint = Paint().apply { color = Color.WHITE }
        canvas.drawRect(0f, bannerTop, result.width.toFloat(), result.height.toFloat(), bgPaint)

        if (includeDividerLine) {
            val linePaint = Paint().apply {
                color = Color.parseColor("#222222")
                strokeWidth = max(1.5f, result.height * 0.003f)
            }
            canvas.drawLine(0f, bannerTop, result.width.toFloat(), bannerTop, linePaint)
        }

        val maxTextWidth = result.width * 0.90f
        var nameSize = max(14f, bannerHeight * 0.32f)
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = nameSize
        }
        while (namePaint.measureText(cleanName) > maxTextWidth && nameSize > 10f) {
            nameSize -= 1f
            namePaint.textSize = nameSize
        }

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = max(12f, bannerHeight * 0.27f)
        }

        val centerX = result.width / 2f
        canvas.drawText(cleanName, centerX, bannerTop + bannerHeight * 0.45f, namePaint)
        canvas.drawText("DOP: $cleanDate", centerX, bannerTop + bannerHeight * 0.82f, datePaint)

        src.recycle()
        val output = writeImageOutput(
            bitmap = result,
            fileName = "stamped_photo.jpg",
            originalSizeBytes = origSize,
            originalPreviewBitmap = origPreview
        )
        result.recycle()
        output
    }

    // 5. Signature Clean-up
    suspend fun processSignatureClean(
        uri: Uri,
        threshold: Int,
        transparentOutput: Boolean = false
    ): ProcessedOutput = withContext(Dispatchers.Default) {
        val origSize = getUriFileSize(uri)
        val src = decodeBitmapFromUri(uri)
        val origPreview = createPreviewBitmap(src)
        val width = src.width
        val height = src.height
        val flattened = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(flattened)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(src, 0f, 0f, null)
        src.recycle()

        val pixels = IntArray(width * height)
        flattened.getPixels(pixels, 0, width, 0, 0, width, height)
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            val luma = 0.299 * r + 0.587 * g + 0.114 * b
            pixels[i] = if (luma < threshold) {
                Color.BLACK
            } else {
                if (transparentOutput) Color.TRANSPARENT else Color.WHITE
            }
        }
        flattened.setPixels(pixels, 0, width, 0, 0, width, height)

        val output = writeImageOutput(
            bitmap = flattened,
            fileName = if (transparentOutput) "clean_sig.png" else "clean_sig.jpg",
            mimeType = if (transparentOutput) "image/png" else "image/jpeg",
            originalSizeBytes = origSize,
            originalPreviewBitmap = origPreview,
            hasTransparency = transparentOutput,
            detailPrefix = if (transparentOutput) "Transparent PNG" else "Threshold $threshold"
        )
        flattened.recycle()
        output
    }

    // 6. Compress Image (KB)
    suspend fun processCompressKb(uri: Uri, targetKb: Int): ProcessedOutput =
        withContext(Dispatchers.Default) {
            val origSize = getUriFileSize(uri)
            val safeTarget = targetKb.coerceAtLeast(5)
            val original = decodeBitmapFromUri(uri)
            val origPreview = createPreviewBitmap(original)
            var currentWidth = original.width
            var currentHeight = original.height

            fun renderAtSize(w: Int, h: Int): Bitmap {
                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                canvas.drawColor(Color.WHITE)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                canvas.drawBitmap(original, null, Rect(0, 0, w, h), paint)
                return bmp
            }

            var working = renderAtSize(currentWidth, currentHeight)
            var quality = 90
            var bytes = encodeBitmap(working, "image/jpeg", quality)
            var warning: String? = null

            while (bytes.size / 1024.0 > safeTarget) {
                if (quality > 15) {
                    quality = (quality - 10).coerceAtLeast(15)
                } else {
                    val nextW = (currentWidth * 0.85f).toInt()
                    val nextH = (currentHeight * 0.85f).toInt()
                    if (nextW < 100 || nextH < 100) {
                        warning = String.format(
                            Locale.US,
                            "Reached minimum legible size at %.1f KB.",
                            bytes.size / 1024.0
                        )
                        break
                    }
                    currentWidth = nextW
                    currentHeight = nextH
                    working.recycle()
                    working = renderAtSize(currentWidth, currentHeight)
                    quality = 50
                }
                bytes = encodeBitmap(working, "image/jpeg", quality)
            }

            original.recycle()
            val output = writeImageOutput(
                bitmap = working,
                fileName = "compressed_${safeTarget}kb.jpg",
                rawBytesOverride = bytes,
                originalSizeBytes = origSize,
                originalPreviewBitmap = origPreview,
                detailPrefix = "Target ≤ ${safeTarget} KB",
                warningMessage = warning
            )
            working.recycle()
            output
        }

    // 7. Exact Pixel Resize
    suspend fun processExactResize(uri: Uri, targetWidth: Int, targetHeight: Int): ProcessedOutput =
        withContext(Dispatchers.Default) {
            val origSize = getUriFileSize(uri)
            val w = targetWidth.coerceIn(1, 8000)
            val h = targetHeight.coerceIn(1, 8000)
            val src = decodeBitmapFromUri(uri)
            val origPreview = createPreviewBitmap(src)
            val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(result)
            canvas.drawColor(Color.WHITE)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(src, null, Rect(0, 0, w, h), paint)
            src.recycle()
            val output = writeImageOutput(
                bitmap = result,
                fileName = "resized_${w}x${h}.jpg",
                originalSizeBytes = origSize,
                originalPreviewBitmap = origPreview
            )
            result.recycle()
            output
        }

    // 8. Smart Crop
    suspend fun processSmartCrop(uri: Uri, ratio: AspectRatioOption): ProcessedOutput =
        withContext(Dispatchers.Default) {
            val origSize = getUriFileSize(uri)
            val src = decodeBitmapFromUri(uri)
            val origPreview = createPreviewBitmap(src)
            val cropped = centerCropToRatio(src, ratio.rw, ratio.rh)
            if (cropped !== src) src.recycle()

            val result = Bitmap.createBitmap(cropped.width, cropped.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(result)
            canvas.drawColor(Color.WHITE)
            canvas.drawBitmap(cropped, 0f, 0f, null)
            cropped.recycle()

            val output = writeImageOutput(
                bitmap = result,
                fileName = "cropped.jpg",
                originalSizeBytes = origSize,
                originalPreviewBitmap = origPreview,
                detailPrefix = ratio.label
            )
            result.recycle()
            output
        }

    // 9. Rotate & Flip
    suspend fun processRotate(uri: Uri, rotation: RotationOption): ProcessedOutput =
        withContext(Dispatchers.Default) {
            val origSize = getUriFileSize(uri)
            val src = decodeBitmapFromUri(uri)
            val origPreview = createPreviewBitmap(src)
            val matrix = Matrix().apply {
                if (rotation.degrees != 0) postRotate(rotation.degrees.toFloat())
                if (rotation.flipH) postScale(-1f, 1f)
                if (rotation.flipV) postScale(1f, -1f)
            }
            val transformed = Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
            if (transformed !== src) src.recycle()

            val result = Bitmap.createBitmap(transformed.width, transformed.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(result)
            canvas.drawColor(Color.WHITE)
            canvas.drawBitmap(transformed, 0f, 0f, null)
            transformed.recycle()

            val output = writeImageOutput(
                bitmap = result,
                fileName = "rotated.jpg",
                originalSizeBytes = origSize,
                originalPreviewBitmap = origPreview,
                detailPrefix = rotation.label
            )
            result.recycle()
            output
        }

    // 10. Photo Enhancer (with adjustable brightness, contrast, saturation)
    suspend fun processEnhance(
        uri: Uri,
        brightness: Float = 1.10f,
        contrast: Float = 1.15f,
        saturation: Float = 1.10f
    ): ProcessedOutput = withContext(Dispatchers.Default) {
        val origSize = getUriFileSize(uri)
        val src = decodeBitmapFromUri(uri)
        val origPreview = createPreviewBitmap(src)
        val result = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawColor(Color.WHITE)

        val satMatrix = ColorMatrix().apply { setSaturation(saturation) }
        val scale = contrast * brightness
        val translate = 128f * (1f - contrast)
        val toneMatrix = ColorMatrix(
            floatArrayOf(
                scale, 0f, 0f, 0f, translate,
                0f, scale, 0f, 0f, translate,
                0f, 0f, scale, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        satMatrix.postConcat(toneMatrix)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(satMatrix)
        }
        canvas.drawBitmap(src, 0f, 0f, paint)
        src.recycle()

        val output = writeImageOutput(
            bitmap = result,
            fileName = "enhanced.jpg",
            originalSizeBytes = origSize,
            originalPreviewBitmap = origPreview,
            detailPrefix = "Tone adjusted"
        )
        result.recycle()
        output
    }

    // 11. Document Scanner (Clean receipts, paper forms, and notes)
    suspend fun processDocScan(
        uri: Uri,
        mode: DocScanMode,
        contrastBoost: Float // 1.0f..2.2f
    ): ProcessedOutput = withContext(Dispatchers.Default) {
        val origSize = getUriFileSize(uri)
        val src = decodeBitmapFromUri(uri, maxDimension = 3000)
        val origPreview = createPreviewBitmap(src)
        val w = src.width
        val h = src.height
        val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawColor(Color.WHITE)

        when (mode) {
            DocScanMode.COLOR_DOC -> {
                val sat = ColorMatrix().apply { setSaturation(1.22f) }
                val c = contrastBoost
                val t = 128f * (1f - c) + 14f
                val tone = ColorMatrix(
                    floatArrayOf(
                        c, 0f, 0f, 0f, t,
                        0f, c, 0f, 0f, t,
                        0f, 0f, c, 0f, t,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                sat.postConcat(tone)
                canvas.drawBitmap(src, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    colorFilter = ColorMatrixColorFilter(sat)
                })
            }
            DocScanMode.GRAYSCALE -> {
                val gray = ColorMatrix().apply { setSaturation(0f) }
                val c = contrastBoost
                val t = 128f * (1f - c) + 18f
                val tone = ColorMatrix(
                    floatArrayOf(
                        c, 0f, 0f, 0f, t,
                        0f, c, 0f, 0f, t,
                        0f, 0f, c, 0f, t,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                gray.postConcat(tone)
                canvas.drawBitmap(src, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    colorFilter = ColorMatrixColorFilter(gray)
                })
            }
            DocScanMode.CRISP_BW -> {
                canvas.drawBitmap(src, 0f, 0f, null)
                val pixels = IntArray(w * h)
                result.getPixels(pixels, 0, w, 0, 0, w, h)
                // Compute global mean luminance for adaptive paper/ink separation
                var lumaSum = 0L
                val stride = max(1, pixels.size / 10000)
                var samples = 0
                var idx = 0
                while (idx < pixels.size) {
                    val p = pixels[idx]
                    lumaSum += ((0.299 * ((p shr 16) and 0xFF)) + (0.587 * ((p shr 8) and 0xFF)) + (0.114 * (p and 0xFF))).toLong()
                    samples++
                    idx += stride
                }
                val avgLuma = (lumaSum / samples.coerceAtLeast(1)).toFloat()
                val paperThreshold = (avgLuma - 18f + (contrastBoost - 1.4f) * 35f).coerceIn(70f, 210f)
                val inkThreshold = (paperThreshold - 55f).coerceAtLeast(25f)
                val range = max(1f, paperThreshold - inkThreshold)

                for (i in pixels.indices) {
                    val p = pixels[i]
                    val luma = 0.299f * ((p shr 16) and 0xFF) + 0.587f * ((p shr 8) and 0xFF) + 0.114f * (p and 0xFF)
                    val v = when {
                        luma >= paperThreshold -> 255
                        luma <= inkThreshold -> 12
                        else -> (((luma - inkThreshold) / range) * 243f + 12f).toInt().coerceIn(0, 255)
                    }
                    pixels[i] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
                }
                result.setPixels(pixels, 0, w, 0, 0, w, h)
            }
        }
        src.recycle()

        val output = writeImageOutput(
            bitmap = result,
            fileName = "scanned_document.jpg",
            originalSizeBytes = origSize,
            originalPreviewBitmap = origPreview,
            detailPrefix = mode.label
        )
        result.recycle()
        output
    }

    // 12. Watermark Studio
    suspend fun processWatermark(
        uri: Uri,
        text: String,
        opacityPercent: Int,
        placement: WatermarkPlacement,
        colorOption: WatermarkColorOption
    ): ProcessedOutput = withContext(Dispatchers.Default) {
        val origSize = getUriFileSize(uri)
        val src = decodeBitmapFromUri(uri)
        val origPreview = createPreviewBitmap(src)
        val label = text.trim().ifEmpty { "CONFIDENTIAL" }

        val result = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(src, 0f, 0f, null)
        src.recycle()

        val alpha = ((opacityPercent.coerceIn(10, 90) / 100f) * 255f).roundToInt()
        val baseDim = min(result.width, result.height).toFloat()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorOption.colorInt
            this.alpha = alpha
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            textSize = max(24f, baseDim * 0.075f)
        }

        when (placement) {
            WatermarkPlacement.CENTER -> {
                val maxW = result.width * 0.82f
                while (paint.measureText(label) > maxW && paint.textSize > 14f) {
                    paint.textSize -= 2f
                }
                canvas.save()
                canvas.rotate(-28f, result.width / 2f, result.height / 2f)
                canvas.drawText(label, result.width / 2f, result.height / 2f + paint.textSize * 0.35f, paint)
                canvas.restore()
            }
            WatermarkPlacement.BOTTOM_RIGHT -> {
                paint.textAlign = Paint.Align.RIGHT
                paint.textSize = max(18f, baseDim * 0.048f)
                val pad = max(20f, baseDim * 0.04f)
                canvas.drawText(label, result.width - pad, result.height - pad, paint)
            }
            WatermarkPlacement.DIAGONAL_TILE -> {
                paint.textSize = max(20f, baseDim * 0.055f)
                val textW = paint.measureText(label)
                val stepX = max(textW + baseDim * 0.18f, baseDim * 0.42f)
                val stepY = max(paint.textSize * 3.8f, baseDim * 0.28f)
                canvas.save()
                canvas.rotate(-32f, result.width / 2f, result.height / 2f)
                val diag = max(result.width, result.height).toFloat()
                var y = -diag * 0.6f
                var row = 0
                while (y < diag * 1.6f) {
                    var x = -diag * 0.6f + (if (row % 2 == 1) stepX * 0.5f else 0f)
                    while (x < diag * 1.6f) {
                        canvas.drawText(label, x, y, paint)
                        x += stepX
                    }
                    y += stepY
                    row++
                }
                canvas.restore()
            }
        }

        val output = writeImageOutput(
            bitmap = result,
            fileName = "watermarked.jpg",
            originalSizeBytes = origSize,
            originalPreviewBitmap = origPreview,
            detailPrefix = placement.label
        )
        result.recycle()
        output
    }

    // 13. Format Converter
    suspend fun processFormatConvert(uri: Uri, targetFormat: ImageFormatOption): ProcessedOutput =
        withContext(Dispatchers.Default) {
            val origSize = getUriFileSize(uri)
            val src = decodeBitmapFromUri(uri)
            val origPreview = createPreviewBitmap(src)
            val outputBitmap = if (targetFormat == ImageFormatOption.JPG) {
                Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888).also { bmp ->
                    val canvas = Canvas(bmp)
                    canvas.drawColor(Color.WHITE)
                    canvas.drawBitmap(src, 0f, 0f, null)
                    src.recycle()
                }
            } else {
                src
            }
            val output = writeImageOutput(
                bitmap = outputBitmap,
                fileName = "converted.${targetFormat.extension}",
                mimeType = targetFormat.mimeType,
                quality = 95,
                originalSizeBytes = origSize,
                originalPreviewBitmap = origPreview,
                hasTransparency = targetFormat != ImageFormatOption.JPG,
                detailPrefix = targetFormat.label
            )
            outputBitmap.recycle()
            output
        }

    // 14. DPI Modifier
    suspend fun processDpiModify(uri: Uri, dpiOption: DpiOption): ProcessedOutput =
        withContext(Dispatchers.Default) {
            val origSize = getUriFileSize(uri)
            val src = decodeBitmapFromUri(uri)
            val origPreview = createPreviewBitmap(src)
            val flattened = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(flattened)
            canvas.drawColor(Color.WHITE)
            canvas.drawBitmap(src, 0f, 0f, null)
            src.recycle()

            val jpegBytes = encodeBitmap(flattened, "image/jpeg", 95)
            val patchedBytes = patchJpegDpi(jpegBytes, dpiOption.dpi)

            val output = writeImageOutput(
                bitmap = flattened,
                fileName = "image_${dpiOption.dpi}dpi.jpg",
                mimeType = "image/jpeg",
                rawBytesOverride = patchedBytes,
                originalSizeBytes = origSize,
                originalPreviewBitmap = origPreview,
                detailPrefix = "${dpiOption.dpi} DPI"
            )
            flattened.recycle()
            output
        }

    private fun patchJpegDpi(jpeg: ByteArray, dpi: Int): ByteArray {
        if (jpeg.size < 20 || jpeg[0] != 0xFF.toByte() || jpeg[1] != 0xD8.toByte()) {
            return jpeg
        }
        val dpiHi = ((dpi shr 8) and 0xFF).toByte()
        val dpiLo = (dpi and 0xFF).toByte()

        if (jpeg[2] == 0xFF.toByte() && jpeg[3] == 0xE0.toByte() &&
            jpeg[6] == 'J'.code.toByte() && jpeg[7] == 'F'.code.toByte() &&
            jpeg[8] == 'I'.code.toByte() && jpeg[9] == 'F'.code.toByte() &&
            jpeg[10] == 0x00.toByte()
        ) {
            val copy = jpeg.copyOf()
            copy[13] = 0x01
            copy[14] = dpiHi
            copy[15] = dpiLo
            copy[16] = dpiHi
            copy[17] = dpiLo
            return copy
        }

        val jfifHeader = byteArrayOf(
            0xFF.toByte(), 0xE0.toByte(),
            0x00, 0x10,
            'J'.code.toByte(), 'F'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), 0x00,
            0x01, 0x01,
            0x01,
            dpiHi, dpiLo,
            dpiHi, dpiLo,
            0x00, 0x00
        )
        val out = ByteArrayOutputStream(jpeg.size + jfifHeader.size)
        out.write(jpeg, 0, 2)
        out.write(jfifHeader)
        out.write(jpeg, 2, jpeg.size - 2)
        return out.toByteArray()
    }

    companion object {
        fun formatBytes(bytes: Long): String {
            return when {
                bytes < 1024L -> "$bytes B"
                bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
                else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
            }
        }
    }
}
