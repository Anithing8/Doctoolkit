package com.example.processing

import android.graphics.Bitmap
import android.graphics.Color
import com.example.model.BgBackdropOption
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.max
import kotlin.math.min

/**
 * Lightweight on-device human portrait background remover.
 * Powered by ML Kit's bundled Selfie Segmentation model (~2.5 MB, runs offline on API 24+ CPUs).
 * Includes Gaussian mask smoothing, bilinear upsampling, hair/edge color decontamination,
 * studio solid backdrops, transparent PNG export, and portrait background blur.
 */
class BackgroundRemover {

    private val segmenter by lazy {
        val options = SelfieSegmenterOptions.Builder()
            .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
            .enableRawSizeMask()
            .build()
        Segmentation.getClient(options)
    }

    fun close() {
        runCatching { segmenter.close() }
    }

    suspend fun removeHumanBackground(
        source: Bitmap,
        backdrop: BgBackdropOption,
        sensitivity: Float,       // 0.30f..0.85f (higher = tighter human silhouette)
        edgeFeather: Float,       // 0.0f..1.0f (softness along hair & shoulders)
        decontaminateEdges: Boolean = true
    ): Bitmap = withContext(Dispatchers.Default) {
        // Keep inference fast and memory-safe even on older devices
        val maxModelEdge = 1600
        val working = if (max(source.width, source.height) > maxModelEdge) {
            val scale = maxModelEdge.toFloat() / max(source.width, source.height).toFloat()
            Bitmap.createScaledBitmap(
                source,
                max(1, (source.width * scale).toInt()),
                max(1, (source.height * scale).toInt()),
                true
            )
        } else {
            source
        }

        try {
            val inputImage = InputImage.fromBitmap(working, 0)
            val mask = suspendCancellableCoroutine { cont ->
                segmenter.process(inputImage)
                    .addOnSuccessListener { result ->
                        if (cont.isActive) cont.resume(result)
                    }
                    .addOnFailureListener { error ->
                        if (cont.isActive) cont.resumeWithException(error)
                    }
            }

            val maskW = mask.width
            val maskH = mask.height
            val maskBuffer: ByteBuffer = mask.buffer
            maskBuffer.rewind()

            val rawMask = FloatArray(maskW * maskH)
            var fgHits = 0
            for (i in rawMask.indices) {
                val confidence = maskBuffer.float
                rawMask[i] = confidence
                if (confidence >= 0.45f) fgHits++
            }

            val fgRatio = fgHits.toFloat() / rawMask.size.coerceAtLeast(1)
            if (fgRatio < 0.015f) {
                throw IllegalStateException(
                    "No person was detected in this photo. Please choose a clear portrait or human photo."
                )
            }

            // 3x3 Gaussian-weighted smoothing pass on the float confidence mask to eliminate jagged edges
            val smoothedMask = smoothConfidenceMask(rawMask, maskW, maskH)

            val w = working.width
            val h = working.height
            val srcPixels = IntArray(w * h)
            working.getPixels(srcPixels, 0, w, 0, 0, w, h)

            val blurredBgPixels: IntArray? = if (backdrop.isBlur) {
                val blurred = createFastPortraitBlur(working)
                val arr = IntArray(w * h)
                blurred.getPixels(arr, 0, w, 0, 0, w, h)
                if (blurred !== working) blurred.recycle()
                arr
            } else {
                null
            }

            // Compute full-resolution alpha map via bilinear interpolation + Hermite smoothstep
            val halfBand = (0.03f + edgeFeather * 0.22f).coerceIn(0.02f, 0.28f)
            val lowCut = (sensitivity - halfBand).coerceIn(0.01f, 0.94f)
            val highCut = (sensitivity + halfBand).coerceIn(lowCut + 0.02f, 0.99f)
            val bandInv = 1f / (highCut - lowCut)

            val scaleX = (maskW - 1).toFloat() / max(1, w - 1).toFloat()
            val scaleY = (maskH - 1).toFloat() / max(1, h - 1).toFloat()

            val alphaMap = FloatArray(w * h)
            for (y in 0 until h) {
                val my = y * scaleY
                val y0 = my.toInt().coerceIn(0, maskH - 1)
                val y1 = min(y0 + 1, maskH - 1)
                val fy = my - y0
                val row0 = y0 * maskW
                val row1 = y1 * maskW
                val dstRow = y * w

                for (x in 0 until w) {
                    val mx = x * scaleX
                    val x0 = mx.toInt().coerceIn(0, maskW - 1)
                    val x1 = min(x0 + 1, maskW - 1)
                    val fx = mx - x0

                    val c00 = smoothedMask[row0 + x0]
                    val c10 = smoothedMask[row0 + x1]
                    val c01 = smoothedMask[row1 + x0]
                    val c11 = smoothedMask[row1 + x1]
                    val top = c00 + (c10 - c00) * fx
                    val bottom = c01 + (c11 - c01) * fx
                    val conf = top + (bottom - top) * fy

                    val t = ((conf - lowCut) * bandInv).coerceIn(0f, 1f)
                    alphaMap[dstRow + x] = t * t * (3f - 2f * t)
                }
            }

            val outPixels = IntArray(w * h)
            val solidBgColor = backdrop.colorInt
            val solidR = if (solidBgColor != null) Color.red(solidBgColor) else 0
            val solidG = if (solidBgColor != null) Color.green(solidBgColor) else 0
            val solidB = if (solidBgColor != null) Color.blue(solidBgColor) else 0

            for (y in 0 until h) {
                val rowOffset = y * w
                for (x in 0 until w) {
                    val idx = rowOffset + x
                    val alpha = alphaMap[idx]
                    val px = srcPixels[idx]
                    var r = (px shr 16) and 0xFF
                    var g = (px shr 8) and 0xFF
                    var b = px and 0xFF

                    // Edge color decontamination removes background spill halo along hair and collars
                    if (decontaminateEdges && alpha > 0.04f && alpha < 0.90f) {
                        var fgR = 0
                        var fgG = 0
                        var fgB = 0
                        var fgCount = 0
                        val yMin = max(0, y - 3)
                        val yMax = min(h - 1, y + 3)
                        val xMin = max(0, x - 3)
                        val xMax = min(w - 1, x + 3)
                        for (ny in yMin..yMax) {
                            val nRow = ny * w
                            for (nx in xMin..xMax) {
                                val nIdx = nRow + nx
                                if (alphaMap[nIdx] >= 0.92f) {
                                    val np = srcPixels[nIdx]
                                    fgR += (np shr 16) and 0xFF
                                    fgG += (np shr 8) and 0xFF
                                    fgB += np and 0xFF
                                    fgCount++
                                }
                            }
                        }
                        if (fgCount > 0) {
                            val pureR = fgR / fgCount
                            val pureG = fgG / fgCount
                            val pureB = fgB / fgCount
                            val pull = (1f - alpha) * 0.72f
                            r = (r * (1f - pull) + pureR * pull).toInt().coerceIn(0, 255)
                            g = (g * (1f - pull) + pureG * pull).toInt().coerceIn(0, 255)
                            b = (b * (1f - pull) + pureB * pull).toInt().coerceIn(0, 255)
                        }
                    }

                    outPixels[idx] = when {
                        backdrop.isBlur && blurredBgPixels != null -> {
                            val bp = blurredBgPixels[idx]
                            val br = (bp shr 16) and 0xFF
                            val bg = (bp shr 8) and 0xFF
                            val bb = bp and 0xFF
                            val inv = 1f - alpha
                            val outR = (r * alpha + br * inv).toInt().coerceIn(0, 255)
                            val outG = (g * alpha + bg * inv).toInt().coerceIn(0, 255)
                            val outB = (b * alpha + bb * inv).toInt().coerceIn(0, 255)
                            (0xFF shl 24) or (outR shl 16) or (outG shl 8) or outB
                        }
                        solidBgColor == null -> {
                            val outA = (alpha * 255f).toInt().coerceIn(0, 255)
                            if (outA == 0) 0 else (outA shl 24) or (r shl 16) or (g shl 8) or b
                        }
                        else -> {
                            val inv = 1f - alpha
                            val outR = (r * alpha + solidR * inv).toInt().coerceIn(0, 255)
                            val outG = (g * alpha + solidG * inv).toInt().coerceIn(0, 255)
                            val outB = (b * alpha + solidB * inv).toInt().coerceIn(0, 255)
                            (0xFF shl 24) or (outR shl 16) or (outG shl 8) or outB
                        }
                    }
                }
            }

            val outBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            outBitmap.setPixels(outPixels, 0, w, 0, 0, w, h)
            outBitmap
        } finally {
            if (working !== source && !working.isRecycled) {
                working.recycle()
            }
        }
    }

    private fun smoothConfidenceMask(input: FloatArray, w: Int, h: Int): FloatArray {
        if (w < 3 || h < 3) return input
        val out = FloatArray(input.size)
        for (y in 0 until h) {
            val yUp = max(0, y - 1) * w
            val yMid = y * w
            val yDn = min(h - 1, y + 1) * w
            for (x in 0 until w) {
                val xL = max(0, x - 1)
                val xR = min(w - 1, x + 1)
                val sum =
                    input[yUp + xL] * 1f + input[yUp + x] * 2f + input[yUp + xR] * 1f +
                    input[yMid + xL] * 2f + input[yMid + x] * 4f + input[yMid + xR] * 2f +
                    input[yDn + xL] * 1f + input[yDn + x] * 2f + input[yDn + xR] * 1f
                out[yMid + x] = sum / 16f
            }
        }
        return out
    }

    private fun createFastPortraitBlur(source: Bitmap): Bitmap {
        val smallW = max(16, source.width / 8)
        val smallH = max(16, source.height / 8)
        val scaled = Bitmap.createScaledBitmap(source, smallW, smallH, true)
        val small = if (scaled === source || !scaled.isMutable) {
            val copy = scaled.copy(Bitmap.Config.ARGB_8888, true)
            if (scaled !== source) scaled.recycle()
            copy
        } else {
            scaled
        }

        val pixels = IntArray(smallW * smallH)
        val temp = IntArray(smallW * smallH)
        small.getPixels(pixels, 0, smallW, 0, 0, smallW, smallH)

        // Two fast separable 5-tap blur passes on downscaled image for creamy portrait bokeh
        repeat(2) {
            for (y in 0 until smallH) {
                val row = y * smallW
                for (x in 0 until smallW) {
                    var r = 0; var g = 0; var b = 0
                    for (dx in -2..2) {
                        val p = pixels[row + (x + dx).coerceIn(0, smallW - 1)]
                        r += (p shr 16) and 0xFF
                        g += (p shr 8) and 0xFF
                        b += p and 0xFF
                    }
                    temp[row + x] = (0xFF shl 24) or ((r / 5) shl 16) or ((g / 5) shl 8) or (b / 5)
                }
            }
            for (y in 0 until smallH) {
                for (x in 0 until smallW) {
                    var r = 0; var g = 0; var b = 0
                    for (dy in -2..2) {
                        val p = temp[(y + dy).coerceIn(0, smallH - 1) * smallW + x]
                        r += (p shr 16) and 0xFF
                        g += (p shr 8) and 0xFF
                        b += p and 0xFF
                    }
                    pixels[y * smallW + x] = (0xFF shl 24) or ((r / 5) shl 16) or ((g / 5) shl 8) or (b / 5)
                }
            }
        }
        small.setPixels(pixels, 0, smallW, 0, 0, smallW, smallH)
        val upscaled = Bitmap.createScaledBitmap(small, source.width, source.height, true)
        if (upscaled !== small) small.recycle()
        return upscaled
    }
}
