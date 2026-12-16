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
import kotlin.math.roundToInt

/**
 * High-precision on-device human portrait background remover.
 * Pipeline:
 * 1. Full-frame offline ML Kit Selfie Segmentation (bundled, runs on API 24+ CPUs).
 * 2. Adaptive portrait zoom-in second pass when the subject occupies < 72% of the frame,
 *    doubling effective mask resolution on faces, hair, ears, and collars.
 * 3. Connected-component cleanup to eliminate stray background false-positive islands.
 * 4. Separable O(N) edge-aware Guided Filter (He et al.) guided by the full-resolution photo
 *    so the alpha matte snaps cleanly to actual hair and clothing pixel boundaries.
 * 5. Foreground color-spill decontamination + halo-free portrait bokeh blur.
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

    private data class RawMaskData(
        val values: FloatArray,
        val width: Int,
        val height: Int
    )

    private suspend fun runSegmenter(bitmap: Bitmap): RawMaskData {
        val inputImage = InputImage.fromBitmap(bitmap, 0)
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
        val buffer: ByteBuffer = mask.buffer
        buffer.rewind()
        val values = FloatArray(maskW * maskH)
        for (i in values.indices) {
            values[i] = buffer.float.coerceIn(0f, 1f)
        }
        return RawMaskData(values, maskW, maskH)
    }

    suspend fun removeHumanBackground(
        source: Bitmap,
        backdrop: BgBackdropOption,
        sensitivity: Float,       // 0.30f..0.85f (higher = tighter human silhouette)
        edgeFeather: Float,       // 0.0f..1.0f (softness along hair & shoulders)
        decontaminateEdges: Boolean = true
    ): Bitmap = withContext(Dispatchers.Default) {
        val maxModelEdge = 1440
        val working = if (max(source.width, source.height) > maxModelEdge) {
            val scale = maxModelEdge.toFloat() / max(source.width, source.height).toFloat()
            Bitmap.createScaledBitmap(
                source,
                max(1, (source.width * scale).roundToInt()),
                max(1, (source.height * scale).roundToInt()),
                true
            )
        } else {
            source
        }

        try {
            val w = working.width
            val h = working.height

            // Pass 1: Full-frame human segmentation
            val pass1 = runSegmenter(working)
            var fgHits = 0
            var minMx = pass1.width
            var maxMx = -1
            var minMy = pass1.height
            var maxMy = -1
            for (my in 0 until pass1.height) {
                val row = my * pass1.width
                for (mx in 0 until pass1.width) {
                    if (pass1.values[row + mx] >= 0.42f) {
                        fgHits++
                        if (mx < minMx) minMx = mx
                        if (mx > maxMx) maxMx = mx
                        if (my < minMy) minMy = my
                        if (my > maxMy) maxMy = my
                    }
                }
            }

            val fgRatio = fgHits.toFloat() / pass1.values.size.coerceAtLeast(1)
            if (fgRatio < 0.012f || maxMx <= minMx || maxMy <= minMy) {
                throw IllegalStateException(
                    "No person was detected in this photo. Please choose a clear portrait or human photo."
                )
            }

            // Clean tiny disconnected background artifacts on the coarse mask
            val cleanedCoarse = suppressSmallBackgroundIslands(pass1.values, pass1.width, pass1.height)

            // Upsample Pass 1 to full working resolution
            val fullProb = upsampleBilinear(cleanedCoarse, pass1.width, pass1.height, w, h)

            // Pass 2: Adaptive tight-crop re-inference when person occupies < 72% of the frame
            val bboxAreaRatio = ((maxMx - minMx + 1).toFloat() * (maxMy - minMy + 1).toFloat()) /
                (pass1.width * pass1.height).coerceAtLeast(1).toFloat()

            if (bboxAreaRatio < 0.72f && w >= 240 && h >= 240) {
                val scaleXToImg = w.toFloat() / pass1.width.toFloat()
                val scaleYToImg = h.toFloat() / pass1.height.toFloat()
                val rawLeft = (minMx * scaleXToImg).toInt()
                val rawRight = ((maxMx + 1) * scaleXToImg).toInt()
                val rawTop = (minMy * scaleYToImg).toInt()
                val rawBottom = ((maxMy + 1) * scaleYToImg).toInt()

                val boxW = max(1, rawRight - rawLeft)
                val boxH = max(1, rawBottom - rawTop)
                val padX = (boxW * 0.18f).toInt().coerceAtLeast(24)
                val padY = (boxH * 0.18f).toInt().coerceAtLeast(24)

                val cropLeft = (rawLeft - padX).coerceIn(0, w - 1)
                val cropTop = (rawTop - padY).coerceIn(0, h - 1)
                val cropRight = (rawRight + padX).coerceIn(cropLeft + 1, w)
                val cropBottom = (rawBottom + padY).coerceIn(cropTop + 1, h)
                val cropW = cropRight - cropLeft
                val cropH = cropBottom - cropTop

                if (cropW >= 96 && cropH >= 96 && (cropW < w - 16 || cropH < h - 16)) {
                    val roiBitmap = Bitmap.createBitmap(working, cropLeft, cropTop, cropW, cropH)
                    try {
                        val pass2 = runSegmenter(roiBitmap)
                        val cleaned2 = suppressSmallBackgroundIslands(pass2.values, pass2.width, pass2.height)
                        val roiProb = upsampleBilinear(cleaned2, pass2.width, pass2.height, cropW, cropH)

                        // Blend higher-resolution Pass 2 seamlessly into fullProb with soft border feather
                        val borderFade = max(8, min(cropW, cropH) / 14).toFloat()
                        for (ry in 0 until cropH) {
                            val wy = cropTop + ry
                            val wyRow = wy * w
                            val ryRow = ry * cropW
                            val fadeY = min(
                                if (cropTop == 0) 1f else (ry / borderFade).coerceIn(0f, 1f),
                                if (cropBottom == h) 1f else ((cropH - 1 - ry) / borderFade).coerceIn(0f, 1f)
                            )
                            for (rx in 0 until cropW) {
                                val fadeX = min(
                                    if (cropLeft == 0) 1f else (rx / borderFade).coerceIn(0f, 1f),
                                    if (cropRight == w) 1f else ((cropW - 1 - rx) / borderFade).coerceIn(0f, 1f)
                                )
                                val blend = (fadeX * fadeY) * 0.85f
                                val fullIdx = wyRow + cropLeft + rx
                                fullProb[fullIdx] = fullProb[fullIdx] * (1f - blend) + roiProb[ryRow + rx] * blend
                            }
                        }
                    } finally {
                        if (roiBitmap !== working && !roiBitmap.isRecycled) {
                            roiBitmap.recycle()
                        }
                    }
                }
            }

            // Read full-resolution RGB pixels
            val srcPixels = IntArray(w * h)
            working.getPixels(srcPixels, 0, w, 0, 0, w, h)

            // Pass 3: Edge-aware O(N) Guided Filter using image luminance so mask snaps to hair & clothing edges
            val guideLuma = FloatArray(w * h)
            for (i in srcPixels.indices) {
                val p = srcPixels[i]
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                guideLuma[i] = (0.299f * r + 0.587f * g + 0.114f * b) * (1f / 255f)
            }
            val filterRadius = (max(w, h) / 110).coerceIn(4, 13)
            val guidedProb = applyGuidedFilter(
                guide = guideLuma,
                input = fullProb,
                w = w,
                h = h,
                radius = filterRadius,
                eps = 0.0045f
            )

            // Compute final crisp alpha matte via Hermite smoothstep
            val halfBand = (0.025f + edgeFeather * 0.19f).coerceIn(0.02f, 0.24f)
            val lowCut = (sensitivity - halfBand).coerceIn(0.02f, 0.93f)
            val highCut = (sensitivity + halfBand).coerceIn(lowCut + 0.025f, 0.985f)
            val bandInv = 1f / (highCut - lowCut)

            val alphaMap = FloatArray(w * h)
            for (i in alphaMap.indices) {
                // Blend guided edge-snapped probability with interior confidence stability
                val combined = guidedProb[i] * 0.86f + fullProb[i] * 0.14f
                val t = ((combined - lowCut) * bandInv).coerceIn(0f, 1f)
                val smooth = t * t * (3f - 2f * t)
                alphaMap[i] = when {
                    smooth < 0.025f -> 0f
                    smooth > 0.975f -> 1f
                    else -> smooth
                }
            }

            // Build halo-free blurred backdrop when PORTRAIT_BLUR is selected
            val blurredBgPixels: IntArray? = if (backdrop.isBlur) {
                createHaloFreePortraitBlur(srcPixels, alphaMap, w, h)
            } else {
                null
            }

            val outPixels = IntArray(w * h)
            val solidBgColor = backdrop.colorInt
            val solidR = if (solidBgColor != null) Color.red(solidBgColor) else 0
            val solidG = if (solidBgColor != null) Color.green(solidBgColor) else 0
            val solidB = if (solidBgColor != null) Color.blue(solidBgColor) else 0

            // Pass 4: Composite + multi-ring foreground color-spill decontamination
            for (y in 0 until h) {
                val rowOffset = y * w
                for (x in 0 until w) {
                    val idx = rowOffset + x
                    val alpha = alphaMap[idx]

                    if (alpha == 0f) {
                        outPixels[idx] = when {
                            backdrop.isBlur && blurredBgPixels != null -> blurredBgPixels[idx]
                            solidBgColor == null -> 0
                            else -> (0xFF shl 24) or (solidR shl 16) or (solidG shl 8) or solidB
                        }
                        continue
                    }

                    val px = srcPixels[idx]
                    var r = (px shr 16) and 0xFF
                    var g = (px shr 8) and 0xFF
                    var b = px and 0xFF

                    if (alpha == 1f) {
                        outPixels[idx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                        continue
                    }

                    // Decontaminate semi-transparent hair & collar fringe pixels using nearby pure foreground color
                    if (decontaminateEdges && alpha > 0.02f && alpha < 0.94f) {
                        var fgR = 0f
                        var fgG = 0f
                        var fgB = 0f
                        var weightSum = 0f
                        val rad = 5
                        val yMin = max(0, y - rad)
                        val yMax = min(h - 1, y + rad)
                        val xMin = max(0, x - rad)
                        val xMax = min(w - 1, x + rad)
                        for (ny in yMin..yMax step 2) {
                            val nRow = ny * w
                            val dy = ny - y
                            for (nx in xMin..xMax step 2) {
                                val nIdx = nRow + nx
                                if (alphaMap[nIdx] >= 0.94f) {
                                    val dx = nx - x
                                    val wt = 1f / (1f + dx * dx + dy * dy)
                                    val np = srcPixels[nIdx]
                                    fgR += ((np shr 16) and 0xFF) * wt
                                    fgG += ((np shr 8) and 0xFF) * wt
                                    fgB += (np and 0xFF) * wt
                                    weightSum += wt
                                }
                            }
                        }
                        if (weightSum > 0f) {
                            val pureR = fgR / weightSum
                            val pureG = fgG / weightSum
                            val pureB = fgB / weightSum
                            val pull = ((1f - alpha) * 0.85f).coerceIn(0f, 0.85f)
                            r = (r * (1f - pull) + pureR * pull).roundToInt().coerceIn(0, 255)
                            g = (g * (1f - pull) + pureG * pull).roundToInt().coerceIn(0, 255)
                            b = (b * (1f - pull) + pureB * pull).roundToInt().coerceIn(0, 255)
                        }
                    }

                    outPixels[idx] = when {
                        backdrop.isBlur && blurredBgPixels != null -> {
                            val bp = blurredBgPixels[idx]
                            val br = (bp shr 16) and 0xFF
                            val bg = (bp shr 8) and 0xFF
                            val bb = bp and 0xFF
                            val inv = 1f - alpha
                            val outR = (r * alpha + br * inv).roundToInt().coerceIn(0, 255)
                            val outG = (g * alpha + bg * inv).roundToInt().coerceIn(0, 255)
                            val outB = (b * alpha + bb * inv).roundToInt().coerceIn(0, 255)
                            (0xFF shl 24) or (outR shl 16) or (outG shl 8) or outB
                        }
                        solidBgColor == null -> {
                            val outA = (alpha * 255f).roundToInt().coerceIn(0, 255)
                            if (outA == 0) 0 else (outA shl 24) or (r shl 16) or (g shl 8) or b
                        }
                        else -> {
                            val inv = 1f - alpha
                            val outR = (r * alpha + solidR * inv).roundToInt().coerceIn(0, 255)
                            val outG = (g * alpha + solidG * inv).roundToInt().coerceIn(0, 255)
                            val outB = (b * alpha + solidB * inv).roundToInt().coerceIn(0, 255)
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

    /**
     * Keeps the primary person component and any substantial secondary people (>= 12% of largest),
     * suppressing small stray background false positives cleanly.
     */
    private fun suppressSmallBackgroundIslands(mask: FloatArray, w: Int, h: Int): FloatArray {
        val total = w * h
        val labels = IntArray(total)
        val queue = IntArray(total)
        val compSizes = ArrayList<Int>()
        compSizes.add(0) // index 0 unused

        var nextLabel = 1
        var maxCompSize = 0
        for (i in 0 until total) {
            if (labels[i] != 0 || mask[i] < 0.40f) continue
            val currentLabel = nextLabel++
            var head = 0
            var tail = 0
            queue[tail++] = i
            labels[i] = currentLabel
            while (head < tail) {
                val cur = queue[head++]
                val cx = cur % w
                val cy = cur / w
                if (cx > 0) {
                    val n = cur - 1
                    if (labels[n] == 0 && mask[n] >= 0.40f) { labels[n] = currentLabel; queue[tail++] = n }
                }
                if (cx < w - 1) {
                    val n = cur + 1
                    if (labels[n] == 0 && mask[n] >= 0.40f) { labels[n] = currentLabel; queue[tail++] = n }
                }
                if (cy > 0) {
                    val n = cur - w
                    if (labels[n] == 0 && mask[n] >= 0.40f) { labels[n] = currentLabel; queue[tail++] = n }
                }
                if (cy < h - 1) {
                    val n = cur + w
                    if (labels[n] == 0 && mask[n] >= 0.40f) { labels[n] = currentLabel; queue[tail++] = n }
                }
            }
            compSizes.add(tail)
            if (tail > maxCompSize) maxCompSize = tail
        }

        val minKeep = max(24, (maxCompSize * 0.12f).toInt())
        val out = mask.copyOf()
        for (i in 0 until total) {
            val lbl = labels[i]
            if (lbl > 0 && compSizes[lbl] < minKeep) {
                out[i] = 0f
            }
        }
        return out
    }

    private fun upsampleBilinear(src: FloatArray, sw: Int, sh: Int, dw: Int, dh: Int): FloatArray {
        val out = FloatArray(dw * dh)
        val scaleX = (sw - 1).toFloat() / max(1, dw - 1).toFloat()
        val scaleY = (sh - 1).toFloat() / max(1, dh - 1).toFloat()
        for (y in 0 until dh) {
            val my = y * scaleY
            val y0 = my.toInt().coerceIn(0, sh - 1)
            val y1 = min(y0 + 1, sh - 1)
            val fy = my - y0
            val r0 = y0 * sw
            val r1 = y1 * sw
            val dRow = y * dw
            for (x in 0 until dw) {
                val mx = x * scaleX
                val x0 = mx.toInt().coerceIn(0, sw - 1)
                val x1 = min(x0 + 1, sw - 1)
                val fx = mx - x0
                val top = src[r0 + x0] + (src[r0 + x1] - src[r0 + x0]) * fx
                val bot = src[r1 + x0] + (src[r1 + x1] - src[r1 + x0]) * fx
                out[dRow + x] = top + (bot - top) * fy
            }
        }
        return out
    }

    /**
     * O(N) Guided Image Filter (He et al.) using numerically stable separable running-sum box filters.
     */
    private fun applyGuidedFilter(
        guide: FloatArray,
        input: FloatArray,
        w: Int,
        h: Int,
        radius: Int,
        eps: Float
    ): FloatArray {
        val n = w * h
        val tmp = FloatArray(n)
        val meanI = FloatArray(n)
        val meanP = FloatArray(n)
        val prod = FloatArray(n)
        val corrI = FloatArray(n)
        val corrIP = FloatArray(n)

        boxMean(guide, meanI, tmp, w, h, radius)
        boxMean(input, meanP, tmp, w, h, radius)

        for (i in 0 until n) prod[i] = guide[i] * guide[i]
        boxMean(prod, corrI, tmp, w, h, radius)

        for (i in 0 until n) prod[i] = guide[i] * input[i]
        boxMean(prod, corrIP, tmp, w, h, radius)

        val a = corrI
        val b = corrIP
        for (i in 0 until n) {
            val varI = (corrI[i] - meanI[i] * meanI[i]).coerceAtLeast(0f)
            val covIP = corrIP[i] - meanI[i] * meanP[i]
            val ai = covIP / (varI + eps)
            val bi = meanP[i] - ai * meanI[i]
            a[i] = ai
            b[i] = bi
        }

        val meanA = meanI
        val meanB = meanP
        boxMean(a, meanA, tmp, w, h, radius)
        boxMean(b, meanB, tmp, w, h, radius)

        val out = prod
        for (i in 0 until n) {
            out[i] = (meanA[i] * guide[i] + meanB[i]).coerceIn(0f, 1f)
        }
        return out
    }

    private fun boxMean(
        src: FloatArray,
        dst: FloatArray,
        tmp: FloatArray,
        w: Int,
        h: Int,
        radius: Int
    ) {
        // Horizontal sliding window
        for (y in 0 until h) {
            val row = y * w
            var sum = 0f
            var count = 0
            val initEnd = min(w - 1, radius)
            for (x in 0..initEnd) {
                sum += src[row + x]
                count++
            }
            for (x in 0 until w) {
                tmp[row + x] = sum / count
                val removeIdx = x - radius
                if (removeIdx >= 0) {
                    sum -= src[row + removeIdx]
                    count--
                }
                val addIdx = x + radius + 1
                if (addIdx < w) {
                    sum += src[row + addIdx]
                    count++
                }
            }
        }
        // Vertical sliding window
        for (x in 0 until w) {
            var sum = 0f
            var count = 0
            val initEnd = min(h - 1, radius)
            for (y in 0..initEnd) {
                sum += tmp[y * w + x]
                count++
            }
            for (y in 0 until h) {
                dst[y * w + x] = sum / count
                val removeIdx = y - radius
                if (removeIdx >= 0) {
                    sum -= tmp[removeIdx * w + x]
                    count--
                }
                val addIdx = y + radius + 1
                if (addIdx < h) {
                    sum += tmp[addIdx * w + x]
                    count++
                }
            }
        }
    }

    /**
     * Generates a creamy DSLR-style blurred backdrop while preventing the foreground person's
     * pixels from bleeding a glowing halo into the surrounding bokeh.
     */
    private fun createHaloFreePortraitBlur(
        srcPixels: IntArray,
        alphaMap: FloatArray,
        w: Int,
        h: Int
    ): IntArray {
        val sw = max(24, w / 6)
        val sh = max(24, h / 6)
        val n = sw * sh
        val bgR = FloatArray(n)
        val bgG = FloatArray(n)
        val bgB = FloatArray(n)
        val valid = BooleanArray(n)

        // Downsample only background pixels into small buffer
        for (sy in 0 until sh) {
            val y = ((sy + 0.5f) * h / sh).toInt().coerceIn(0, h - 1)
            val row = y * w
            val sRow = sy * sw
            for (sx in 0 until sw) {
                val x = ((sx + 0.5f) * w / sw).toInt().coerceIn(0, w - 1)
                val idx = row + x
                val p = srcPixels[idx]
                bgR[sRow + sx] = ((p shr 16) and 0xFF).toFloat()
                bgG[sRow + sx] = ((p shr 8) and 0xFF).toFloat()
                bgB[sRow + sx] = (p and 0xFF).toFloat()
                valid[sRow + sx] = alphaMap[idx] < 0.30f
            }
        }

        // Dilate valid background colors inward across foreground silhouette (eliminates halo bleed)
        val nextR = bgR.copyOf()
        val nextG = bgG.copyOf()
        val nextB = bgB.copyOf()
        val nextValid = valid.copyOf()
        repeat(8) {
            for (sy in 0 until sh) {
                val sRow = sy * sw
                for (sx in 0 until sw) {
                    val idx = sRow + sx
                    if (valid[idx]) continue
                    var sr = 0f; var sg = 0f; var sb = 0f; var cnt = 0
                    for (dy in -1..1) {
                        val ny = sy + dy
                        if (ny !in 0 until sh) continue
                        val nRow = ny * sw
                        for (dx in -1..1) {
                            val nx = sx + dx
                            if (nx !in 0 until sw) continue
                            val nIdx = nRow + nx
                            if (valid[nIdx]) {
                                sr += bgR[nIdx]; sg += bgG[nIdx]; sb += bgB[nIdx]; cnt++
                            }
                        }
                    }
                    if (cnt > 0) {
                        nextR[idx] = sr / cnt
                        nextG[idx] = sg / cnt
                        nextB[idx] = sb / cnt
                        nextValid[idx] = true
                    }
                }
            }
            System.arraycopy(nextR, 0, bgR, 0, n)
            System.arraycopy(nextG, 0, bgG, 0, n)
            System.arraycopy(nextB, 0, bgB, 0, n)
            System.arraycopy(nextValid, 0, valid, 0, n)
        }

        // Two separable box blur passes on the inpainted background for creamy lens bokeh
        val tmp = FloatArray(n)
        val blurRadius = max(2, min(sw, sh) / 28)
        repeat(2) {
            boxMean(bgR, nextR, tmp, sw, sh, blurRadius)
            boxMean(bgG, nextG, tmp, sw, sh, blurRadius)
            boxMean(bgB, nextB, tmp, sw, sh, blurRadius)
            System.arraycopy(nextR, 0, bgR, 0, n)
            System.arraycopy(nextG, 0, bgG, 0, n)
            System.arraycopy(nextB, 0, bgB, 0, n)
        }

        // Bilinearly upscale blurred background back to full working dimensions
        val out = IntArray(w * h)
        val scaleX = (sw - 1).toFloat() / max(1, w - 1).toFloat()
        val scaleY = (sh - 1).toFloat() / max(1, h - 1).toFloat()
        for (y in 0 until h) {
            val my = y * scaleY
            val y0 = my.toInt().coerceIn(0, sh - 1)
            val y1 = min(y0 + 1, sh - 1)
            val fy = my - y0
            val r0 = y0 * sw
            val r1 = y1 * sw
            val dstRow = y * w
            for (x in 0 until w) {
                val mx = x * scaleX
                val x0 = mx.toInt().coerceIn(0, sw - 1)
                val x1 = min(x0 + 1, sw - 1)
                val fx = mx - x0
                val i00 = r0 + x0; val i10 = r0 + x1; val i01 = r1 + x0; val i11 = r1 + x1
                val cr = ((bgR[i00] + (bgR[i10] - bgR[i00]) * fx) * (1f - fy) +
                    (bgR[i01] + (bgR[i11] - bgR[i01]) * fx) * fy).roundToInt().coerceIn(0, 255)
                val cg = ((bgG[i00] + (bgG[i10] - bgG[i00]) * fx) * (1f - fy) +
                    (bgG[i01] + (bgG[i11] - bgG[i01]) * fx) * fy).roundToInt().coerceIn(0, 255)
                val cb = ((bgB[i00] + (bgB[i10] - bgB[i00]) * fx) * (1f - fy) +
                    (bgB[i01] + (bgB[i11] - bgB[i01]) * fx) * fy).roundToInt().coerceIn(0, 255)
                out[dstRow + x] = (0xFF shl 24) or (cr shl 16) or (cg shl 8) or cb
            }
        }
        return out
    }
}
