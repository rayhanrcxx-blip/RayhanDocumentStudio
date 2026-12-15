package com.rayhan.documentstudio.engine

import android.graphics.*
import com.rayhan.documentstudio.model.AdjustmentParams
import com.rayhan.documentstudio.model.DocumentFilter
import com.rayhan.documentstudio.model.EditorLayer
import com.rayhan.documentstudio.model.MagicFilter
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

object ImageProcessingEngine {

    /**
     * 4-corner Perspective Correction using Android Matrix.setPolyToPoly.
     * Corners are normalized [0f..1f] in order: TopLeft, TopRight, BottomRight, BottomLeft.
     */
    fun warpPerspective(
        source: Bitmap,
        corners: List<PointF>,
        outputWidth: Int = source.width,
        outputHeight: Int = source.height
    ): Bitmap {
        if (corners.size != 4) return source
        val srcPoints = floatArrayOf(
            corners[0].x * source.width, corners[0].y * source.height,
            corners[1].x * source.width, corners[1].y * source.height,
            corners[2].x * source.width, corners[2].y * source.height,
            corners[3].x * source.width, corners[3].y * source.height
        )
        val dstPoints = floatArrayOf(
            0f, 0f,
            outputWidth.toFloat(), 0f,
            outputWidth.toFloat(), outputHeight.toFloat(),
            0f, outputHeight.toFloat()
        )
        val matrix = Matrix()
        matrix.setPolyToPoly(srcPoints, 0, dstPoints, 0, 4)

        val result = Bitmap.createBitmap(outputWidth, outputHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, matrix, paint)
        return result
    }

    /**
     * Applies Document Filter + AdjustmentParams in a single memory-safe pass.
     */
    fun applyDocumentFilterAndAdjustments(
        source: Bitmap,
        filter: DocumentFilter,
        params: AdjustmentParams
    ): Bitmap {
        var working = source.copy(Bitmap.Config.ARGB_8888, true)

        val baseMatrix = ColorMatrix()
        when (filter) {
            DocumentFilter.ORIGINAL -> Unit
            DocumentFilter.AUTO_ENHANCE -> {
                baseMatrix.setScale(1.12f, 1.12f, 1.12f, 1f)
                val sat = ColorMatrix().apply { setSaturation(1.15f) }
                baseMatrix.postConcat(sat)
            }
            DocumentFilter.COLOR -> {
                val sat = ColorMatrix().apply { setSaturation(1.3f) }
                baseMatrix.postConcat(sat)
            }
            DocumentFilter.GRAYSCALE -> {
                baseMatrix.setSaturation(0f)
            }
            DocumentFilter.BLACK_AND_WHITE -> {
                working = applyAdaptiveThresholdBW(working)
            }
            DocumentFilter.DOCUMENT_CLEAN -> {
                val contrast = 1.45f
                val translate = (-0.5f * contrast + 0.5f) * 255f + 22f
                baseMatrix.set(floatArrayOf(
                    contrast, 0f, 0f, 0f, translate,
                    0f, contrast, 0f, 0f, translate,
                    0f, 0f, contrast, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                ))
            }
            DocumentFilter.NATURAL -> {
                val sat = ColorMatrix().apply { setSaturation(1.06f) }
                baseMatrix.postConcat(sat)
            }
            DocumentFilter.HIGH_CONTRAST -> {
                val c = 1.75f
                val t = (-0.5f * c + 0.5f) * 255f
                baseMatrix.set(floatArrayOf(
                    c, 0f, 0f, 0f, t,
                    0f, c, 0f, 0f, t,
                    0f, 0f, c, 0f, t,
                    0f, 0f, 0f, 1f, 0f
                ))
            }
        }

        // Combine user adjustment parameters
        val adjMatrix = buildAdjustmentColorMatrix(params)
        baseMatrix.postConcat(adjMatrix)

        val filtered = Bitmap.createBitmap(working.width, working.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(filtered)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(baseMatrix)
        }
        canvas.drawBitmap(working, 0f, 0f, paint)

        // Apply Levels / Gamma LUT if modified
        val finalOut = if (params.levelsBlack > 0 || params.levelsWhite < 255 || params.levelsMid != 1.0f) {
            applyLevelsLut(filtered, params.levelsBlack, params.levelsMid, params.levelsWhite)
        } else {
            filtered
        }

        // Apply Sharpness / Text Clarity if > 0
        val sharpAmount = max(params.sharpness, params.textClarity)
        return if (sharpAmount > 5f) {
            applySharpen3x3(finalOut, sharpAmount / 100f)
        } else {
            finalOut
        }
    }

    fun applyMagicFilter(source: Bitmap, filter: MagicFilter, intensity: Float = 1f): Bitmap {
        val cm = ColorMatrix()
        when (filter) {
            MagicFilter.NONE -> return source
            MagicFilter.MAGIC_COLOR -> {
                cm.setSaturation(1.35f)
                cm.postConcat(scaleContrastMatrix(1.18f, 10f))
            }
            MagicFilter.AUTO_ENHANCE -> {
                cm.setSaturation(1.18f)
                cm.postConcat(scaleContrastMatrix(1.12f, 6f))
            }
            MagicFilter.NATURAL -> cm.setSaturation(1.05f)
            MagicFilter.PORTRAIT -> {
                cm.setSaturation(0.95f)
                cm.postConcat(ColorMatrix(floatArrayOf(
                    1.04f, 0f, 0f, 0f, 6f,
                    0f, 1.02f, 0f, 0f, 3f,
                    0f, 0f, 0.98f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )))
            }
            MagicFilter.CINEMATIC -> {
                cm.setSaturation(0.88f)
                cm.postConcat(ColorMatrix(floatArrayOf(
                    1.08f, 0f, 0f, 0f, -6f,
                    0f, 1.02f, 0f, 0f, -2f,
                    0f, 0f, 1.12f, 0f, 6f,
                    0f, 0f, 0f, 1f, 0f
                )))
            }
            MagicFilter.VINTAGE -> {
                cm.set(floatArrayOf(
                    0.9f, 0.2f, 0.1f, 0f, 12f,
                    0.1f, 0.85f, 0.1f, 0f, 8f,
                    0.05f, 0.1f, 0.65f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                ))
            }
            MagicFilter.WARM -> cm.setScale(1.08f, 1.02f, 0.90f, 1f)
            MagicFilter.COOL -> cm.setScale(0.90f, 1.02f, 1.10f, 1f)
            MagicFilter.MATTE -> {
                cm.setSaturation(0.85f)
                cm.postConcat(scaleContrastMatrix(0.85f, 18f))
            }
            MagicFilter.HDR_STYLE -> {
                cm.setSaturation(1.4f)
                cm.postConcat(scaleContrastMatrix(1.32f, -10f))
            }
            MagicFilter.BLACK_AND_WHITE -> {
                cm.setSaturation(0f)
                cm.postConcat(scaleContrastMatrix(1.35f, 0f))
            }
            MagicFilter.GRAYSCALE -> cm.setSaturation(0f)
            MagicFilter.DOCUMENT_ENHANCE -> cm.postConcat(scaleContrastMatrix(1.45f, 18f))
            MagicFilter.SKIN_TONE -> cm.setScale(1.06f, 1.01f, 0.96f, 1f)
        }

        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawBitmap(source, 0f, 0f, null)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
            alpha = (intensity.coerceIn(0f, 1f) * 255).roundToInt()
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        return out
    }

    private fun scaleContrastMatrix(contrast: Float, brightness: Float): ColorMatrix {
        val t = (-0.5f * contrast + 0.5f) * 255f + brightness
        return ColorMatrix(floatArrayOf(
            contrast, 0f, 0f, 0f, t,
            0f, contrast, 0f, 0f, t,
            0f, 0f, contrast, 0f, t,
            0f, 0f, 0f, 1f, 0f
        ))
    }

    private fun buildAdjustmentColorMatrix(p: AdjustmentParams): ColorMatrix {
        val exposureGain = 2f.pow(p.exposure)
        val contrast = p.contrast
        val t = (-0.5f * contrast + 0.5f) * 255f + p.brightness * 1.2f

        val rGain = (1f + p.temperature / 250f + p.redBalance / 200f) * exposureGain
        val gGain = (1f + p.tint / 250f + p.greenBalance / 200f) * exposureGain
        val bGain = (1f - p.temperature / 250f + p.blueBalance / 200f) * exposureGain

        val cm = ColorMatrix(floatArrayOf(
            contrast * rGain, 0f, 0f, 0f, t,
            0f, contrast * gGain, 0f, 0f, t,
            0f, 0f, contrast * bGain, 0f, t,
            0f, 0f, 0f, 1f, 0f
        ))
        val sat = ColorMatrix().apply {
            setSaturation((p.saturation + p.vibrance / 200f).coerceIn(0f, 2.5f))
        }
        cm.postConcat(sat)
        return cm
    }

    private fun applyLevelsLut(src: Bitmap, black: Int, gamma: Float, white: Int): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        val range = max(1, white - black).toFloat()
        val invGamma = 1f / gamma.coerceIn(0.1f, 4f)
        val lut = IntArray(256) { i ->
            val norm = ((i - black) / range).coerceIn(0f, 1f)
            (norm.pow(invGamma) * 255f).roundToInt().coerceIn(0, 255)
        }

        for (i in pixels.indices) {
            val px = pixels[i]
            val a = (px ushr 24) and 0xFF
            val r = lut[(px ushr 16) and 0xFF]
            val g = lut[(px ushr 8) and 0xFF]
            val b = lut[px and 0xFF]
            pixels[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun applyAdaptiveThresholdBW(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        for (i in pixels.indices) {
            val px = pixels[i]
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            val luma = (0.299 * r + 0.587 * g + 0.114 * b).toInt()
            val bw = if (luma > 135) 255 else 0
            pixels[i] = (0xFF shl 24) or (bw shl 16) or (bw shl 8) or bw
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun applySharpen3x3(src: Bitmap, amount: Float): Bitmap {
        val w = src.width
        val h = src.height
        val inPx = IntArray(w * h)
        val outPx = IntArray(w * h)
        src.getPixels(inPx, 0, w, 0, 0, w, h)
        val k = amount.coerceIn(0f, 1f) * 0.8f
        val center = 1f + 4f * k
        val edge = -k

        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val idx = y * w + x
                val c = inPx[idx]
                val n = inPx[(y - 1) * w + x]
                val s = inPx[(y + 1) * w + x]
                val e = inPx[y * w + (x + 1)]
                val west = inPx[y * w + (x - 1)]

                val r = (center * ((c ushr 16) and 0xFF) + edge * (((n ushr 16) and 0xFF) + ((s ushr 16) and 0xFF) + ((e ushr 16) and 0xFF) + ((west ushr 16) and 0xFF))).roundToInt().coerceIn(0, 255)
                val g = (center * ((c ushr 8) and 0xFF) + edge * (((n ushr 8) and 0xFF) + ((s ushr 8) and 0xFF) + ((e ushr 8) and 0xFF) + ((west ushr 8) and 0xFF))).roundToInt().coerceIn(0, 255)
                val b = (center * (c and 0xFF) + edge * ((n and 0xFF) + (s and 0xFF) + (e and 0xFF) + (west and 0xFF))).roundToInt().coerceIn(0, 255)
                val a = (c ushr 24) and 0xFF
                outPx[idx] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        return Bitmap.createBitmap(outPx, w, h, Bitmap.Config.ARGB_8888)
    }

    /**
     * Computes 256-bin Luma histogram for the Editor Properties panel.
     */
    fun computeHistogram(src: Bitmap): IntArray {
        val bins = IntArray(256)
        val scaled = Bitmap.createScaledBitmap(src, min(src.width, 256), min(src.height, 256), false)
        val pixels = IntArray(scaled.width * scaled.height)
        scaled.getPixels(pixels, 0, scaled.width, 0, 0, scaled.width, scaled.height)
        for (px in pixels) {
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            val luma = (0.299 * r + 0.587 * g + 0.114 * b).toInt().coerceIn(0, 255)
            bins[luma]++
        }
        return bins
    }

    /**
     * Flattens visible EditorLayers with BlendModes, Opacity, Transforms, and optional Layer Masks.
     */
    fun compositeLayers(layers: List<EditorLayer>, width: Int, height: Int): Bitmap {
        val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        for (layer in layers) {
            if (!layer.visible) continue
            canvas.save()
            canvas.translate(layer.offsetX, layer.offsetY)
            canvas.scale(layer.scale, layer.scale)
            canvas.rotate(layer.rotation)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                alpha = (layer.opacity.coerceIn(0f, 1f) * 255).roundToInt()
                xfermode = PorterDuffXfermode(layer.blendMode.porterDuff)
            }
            canvas.drawBitmap(layer.bitmap, 0f, 0f, paint)
            canvas.restore()
        }
        return result
    }
}
