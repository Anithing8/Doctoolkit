package com.example.processing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.example.model.ImageFormatOption
import com.example.model.PdfCompressionLevel
import com.example.model.PdfPageSizeOption
import com.example.model.PdfRotationOption
import com.example.model.PdfToImageDpi
import com.example.model.ProcessedOutput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class PdfProcessor(
    private val context: Context,
    private val imageProcessor: ImageProcessor
) {
    private fun outputDir(): File {
        val dir = File(context.cacheDir, "outputs")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun copyUriToTempPdf(uri: Uri): File {
        val temp = File(context.cacheDir, "tmp_${System.nanoTime()}.pdf")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(temp).use { output ->
                input.copyTo(output)
            }
        } ?: throw IllegalStateException("Unable to read selected PDF file.")
        return temp
    }

    suspend fun getPdfPageCount(uri: Uri): Int = withContext(Dispatchers.IO) {
        val temp = copyUriToTempPdf(uri)
        try {
            ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    renderer.pageCount
                }
            }
        } finally {
            temp.delete()
        }
    }

    private fun renderPageToJpeg(
        page: PdfRenderer.Page,
        scale: Float,
        jpegQuality: Int,
        rotationDegrees: Int = 0
    ): PdfJpegPage {
        val baseWidthPt = page.width.toFloat().coerceAtLeast(1f)
        val baseHeightPt = page.height.toFloat().coerceAtLeast(1f)

        val maxRenderPx = 2400f
        val effectiveScale = min(scale, maxRenderPx / max(baseWidthPt, baseHeightPt))
        val renderW = (baseWidthPt * effectiveScale).roundToInt().coerceAtLeast(1)
        val renderH = (baseHeightPt * effectiveScale).roundToInt().coerceAtLeast(1)

        val rendered = Bitmap.createBitmap(renderW, renderH, Bitmap.Config.ARGB_8888)
        rendered.eraseColor(Color.WHITE)
        page.render(rendered, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

        val finalBitmap = if (rotationDegrees % 360 != 0) {
            val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
            val rotated = Bitmap.createBitmap(
                rendered, 0, 0, rendered.width, rendered.height, matrix, true
            )
            if (rotated !== rendered) rendered.recycle()
            rotated
        } else {
            rendered
        }

        val jpegOut = ByteArrayOutputStream()
        finalBitmap.compress(Bitmap.CompressFormat.JPEG, jpegQuality, jpegOut)
        val jpegBytes = jpegOut.toByteArray()
        val pxW = finalBitmap.width
        val pxH = finalBitmap.height
        finalBitmap.recycle()

        val swapDimensions = rotationDegrees == 90 || rotationDegrees == 270
        val outWidthPt = if (swapDimensions) baseHeightPt else baseWidthPt
        val outHeightPt = if (swapDimensions) baseWidthPt else baseHeightPt

        return PdfJpegPage(
            jpegBytes = jpegBytes,
            imagePixelWidth = pxW,
            imagePixelHeight = pxH,
            pageWidthPt = outWidthPt,
            pageHeightPt = outHeightPt
        )
    }

    private fun renderFirstPagePreview(pdfFile: File): Bitmap? {
        return try {
            ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount == 0) return null
                    renderer.openPage(0).use { page ->
                        val maxEdge = 680f
                        val scale = min(2f, maxEdge / max(page.width, page.height).coerceAtLeast(1))
                        val w = (page.width * scale).roundToInt().coerceAtLeast(1)
                        val h = (page.height * scale).roundToInt().coerceAtLeast(1)
                        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { bmp ->
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        }
                    }
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun finalizePdfOutput(
        pages: List<PdfJpegPage>,
        fileName: String,
        originalSizeBytes: Long? = null,
        prefixDetail: String? = null
    ): ProcessedOutput {
        val outFile = File(outputDir(), "${System.currentTimeMillis()}_$fileName")
        PdfWriterUtil.writeJpegPagesToFile(pages, outFile)
        val sizeBytes = outFile.length()
        val preview = renderFirstPagePreview(outFile)
        val pageLabel = if (pages.size == 1) "1 page" else "${pages.size} pages"
        val sizeLabel = ImageProcessor.formatBytes(sizeBytes)
        val summary = if (prefixDetail != null) {
            "$prefixDetail • $pageLabel • $sizeLabel"
        } else {
            "$pageLabel • $sizeLabel"
        }
        return ProcessedOutput(
            file = outFile,
            fileName = fileName,
            mimeType = "application/pdf",
            sizeBytes = sizeBytes,
            originalSizeBytes = originalSizeBytes,
            previewBitmap = preview,
            detailSummary = summary,
            isPdf = true
        )
    }

    // Compress PDF
    suspend fun compressPdf(uri: Uri, level: PdfCompressionLevel): ProcessedOutput =
        withContext(Dispatchers.IO) {
            val origSize = imageProcessor.getUriFileSize(uri)
            val temp = copyUriToTempPdf(uri)
            try {
                val pages = mutableListOf<PdfJpegPage>()
                ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        if (renderer.pageCount == 0) {
                            throw IllegalStateException("Selected PDF has no pages.")
                        }
                        for (i in 0 until renderer.pageCount) {
                            renderer.openPage(i).use { page ->
                                pages.add(renderPageToJpeg(page, level.scale, level.jpegQuality))
                            }
                        }
                    }
                }
                finalizePdfOutput(
                    pages = pages,
                    fileName = "compressed_${level.key}.pdf",
                    originalSizeBytes = origSize,
                    prefixDetail = level.title
                )
            } finally {
                temp.delete()
            }
        }

    // Merge PDFs
    suspend fun mergePdfs(uris: List<Uri>): ProcessedOutput =
        withContext(Dispatchers.IO) {
            if (uris.size < 2) {
                throw IllegalArgumentException("Please select at least 2 PDF files to merge.")
            }
            val pages = mutableListOf<PdfJpegPage>()
            for (uri in uris) {
                val temp = copyUriToTempPdf(uri)
                try {
                    ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                        PdfRenderer(pfd).use { renderer ->
                            for (i in 0 until renderer.pageCount) {
                                renderer.openPage(i).use { page ->
                                    pages.add(renderPageToJpeg(page, scale = 1.8f, jpegQuality = 88))
                                }
                            }
                        }
                    }
                } finally {
                    temp.delete()
                }
            }
            if (pages.isEmpty()) {
                throw IllegalStateException("No readable pages were found in the selected PDFs.")
            }
            finalizePdfOutput(
                pages = pages,
                fileName = "merged.pdf",
                prefixDetail = "${uris.size} files combined"
            )
        }

    // Extract Pages
    suspend fun extractPages(uri: Uri, startPage: Int, endPage: Int): ProcessedOutput =
        withContext(Dispatchers.IO) {
            val temp = copyUriToTempPdf(uri)
            try {
                val pages = mutableListOf<PdfJpegPage>()
                ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        val total = renderer.pageCount
                        if (startPage < 1 || endPage > total || startPage > endPage) {
                            throw IllegalArgumentException(
                                "Invalid range ($startPage–$endPage). Document has $total pages."
                            )
                        }
                        for (pageNum in startPage..endPage) {
                            renderer.openPage(pageNum - 1).use { page ->
                                pages.add(renderPageToJpeg(page, scale = 1.8f, jpegQuality = 90))
                            }
                        }
                    }
                }
                finalizePdfOutput(
                    pages = pages,
                    fileName = "split_${startPage}_to_${endPage}.pdf",
                    prefixDetail = "Pages $startPage–$endPage"
                )
            } finally {
                temp.delete()
            }
        }

    // Images to PDF (A4, US Letter, or Fit Image + optional margin)
    suspend fun imagesToPdf(
        uris: List<Uri>,
        pageSize: PdfPageSizeOption = PdfPageSizeOption.A4,
        withMargins: Boolean = true
    ): ProcessedOutput = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) {
            throw IllegalArgumentException("Please select at least one image.")
        }
        val pages = mutableListOf<PdfJpegPage>()
        for (uri in uris) {
            val src = imageProcessor.decodeBitmapFromUri(uri, maxDimension = 2400)
            val flattened = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(flattened)
            canvas.drawColor(Color.WHITE)
            canvas.drawBitmap(src, 0f, 0f, null)
            src.recycle()

            val jpegOut = ByteArrayOutputStream()
            flattened.compress(Bitmap.CompressFormat.JPEG, 90, jpegOut)
            val pxW = flattened.width
            val pxH = flattened.height
            flattened.recycle()

            if (pageSize == PdfPageSizeOption.FIT_IMAGE) {
                val ptW = pxW * 0.75f
                val ptH = pxH * 0.75f
                pages.add(
                    PdfJpegPage(
                        jpegBytes = jpegOut.toByteArray(),
                        imagePixelWidth = pxW,
                        imagePixelHeight = pxH,
                        pageWidthPt = ptW,
                        pageHeightPt = ptH
                    )
                )
            } else {
                val margin = if (withMargins) 24f else 0f
                val maxContentW = pageSize.widthPt - margin * 2f
                val maxContentH = pageSize.heightPt - margin * 2f
                val scale = min(maxContentW / pxW.toFloat(), maxContentH / pxH.toFloat())
                val drawW = pxW * scale
                val drawH = pxH * scale
                val drawX = margin + (maxContentW - drawW) / 2f
                val drawY = margin + (maxContentH - drawH) / 2f
                pages.add(
                    PdfJpegPage(
                        jpegBytes = jpegOut.toByteArray(),
                        imagePixelWidth = pxW,
                        imagePixelHeight = pxH,
                        pageWidthPt = pageSize.widthPt,
                        pageHeightPt = pageSize.heightPt,
                        drawX = drawX,
                        drawY = drawY,
                        drawWidthPt = drawW,
                        drawHeightPt = drawH
                    )
                )
            }
        }

        finalizePdfOutput(
            pages = pages,
            fileName = "images_to_pdf.pdf",
            prefixDetail = pageSize.label
        )
    }

    // PDF Page to High-DPI Image
    suspend fun pdfPageToImage(
        uri: Uri,
        pageNumber: Int,
        dpi: PdfToImageDpi,
        format: ImageFormatOption
    ): ProcessedOutput = withContext(Dispatchers.IO) {
        val temp = copyUriToTempPdf(uri)
        try {
            ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val total = renderer.pageCount
                    if (pageNumber < 1 || pageNumber > total) {
                        throw IllegalArgumentException(
                            "Invalid page number ($pageNumber). Document has $total pages."
                        )
                    }
                    renderer.openPage(pageNumber - 1).use { page ->
                        val maxRenderPx = 3200f
                        val baseMax = max(page.width, page.height).coerceAtLeast(1).toFloat()
                        val effectiveScale = min(dpi.scale, maxRenderPx / baseMax)
                        val w = (page.width * effectiveScale).roundToInt().coerceAtLeast(1)
                        val h = (page.height * effectiveScale).roundToInt().coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

                        val outBytes = ByteArrayOutputStream()
                        val compressFmt = if (format == ImageFormatOption.PNG) {
                            Bitmap.CompressFormat.PNG
                        } else {
                            Bitmap.CompressFormat.JPEG
                        }
                        bmp.compress(compressFmt, 95, outBytes)
                        val bytes = outBytes.toByteArray()

                        val fileName = "pdf_page_${pageNumber}.${format.extension}"
                        val outFile = File(outputDir(), "${System.currentTimeMillis()}_$fileName")
                        FileOutputStream(outFile).use { it.write(bytes) }

                        val previewScale = min(1f, 900f / max(w, h).toFloat())
                        val preview = if (previewScale >= 1f) {
                            bmp
                        } else {
                            val scaled = Bitmap.createScaledBitmap(
                                bmp,
                                max(1, (w * previewScale).roundToInt()),
                                max(1, (h * previewScale).roundToInt()),
                                true
                            )
                            if (scaled !== bmp) bmp.recycle()
                            scaled
                        }

                        ProcessedOutput(
                            file = outFile,
                            fileName = fileName,
                            mimeType = format.mimeType,
                            sizeBytes = bytes.size.toLong(),
                            previewBitmap = preview,
                            detailSummary = "Page $pageNumber of $total • ${w}×${h} px • ${ImageProcessor.formatBytes(bytes.size.toLong())}",
                            isPdf = false
                        )
                    }
                }
            }
        } finally {
            temp.delete()
        }
    }

    // Rotate Document
    suspend fun rotatePdf(uri: Uri, rotation: PdfRotationOption): ProcessedOutput =
        withContext(Dispatchers.IO) {
            val temp = copyUriToTempPdf(uri)
            try {
                val pages = mutableListOf<PdfJpegPage>()
                ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        if (renderer.pageCount == 0) {
                            throw IllegalStateException("Selected PDF has no pages.")
                        }
                        for (i in 0 until renderer.pageCount) {
                            renderer.openPage(i).use { page ->
                                pages.add(
                                    renderPageToJpeg(
                                        page = page,
                                        scale = 1.8f,
                                        jpegQuality = 90,
                                        rotationDegrees = rotation.degrees
                                    )
                                )
                            }
                        }
                    }
                }
                finalizePdfOutput(
                    pages = pages,
                    fileName = "rotated_${rotation.degrees}.pdf",
                    prefixDetail = "Rotated ${rotation.degrees}°"
                )
            } finally {
                temp.delete()
            }
        }

    // Remove Page
    suspend fun removePage(uri: Uri, pageToRemove: Int): ProcessedOutput =
        withContext(Dispatchers.IO) {
            val temp = copyUriToTempPdf(uri)
            try {
                val pages = mutableListOf<PdfJpegPage>()
                ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        val total = renderer.pageCount
                        if (total <= 1) {
                            throw IllegalArgumentException("Cannot remove the only page of a 1-page PDF.")
                        }
                        if (pageToRemove < 1 || pageToRemove > total) {
                            throw IllegalArgumentException(
                                "Invalid page number. Document has $total pages."
                            )
                        }
                        for (i in 0 until total) {
                            if (i == pageToRemove - 1) continue
                            renderer.openPage(i).use { page ->
                                pages.add(renderPageToJpeg(page, scale = 1.8f, jpegQuality = 90))
                            }
                        }
                    }
                }
                finalizePdfOutput(
                    pages = pages,
                    fileName = "page_removed.pdf",
                    prefixDetail = "Removed page $pageToRemove"
                )
            } finally {
                temp.delete()
            }
        }
}
