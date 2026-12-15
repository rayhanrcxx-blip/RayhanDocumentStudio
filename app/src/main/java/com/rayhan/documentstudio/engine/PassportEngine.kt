package com.rayhan.documentstudio.engine

import android.content.Context
import android.graphics.*
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import com.rayhan.documentstudio.model.PaperLayoutConfig
import com.rayhan.documentstudio.model.PaperPreset
import com.rayhan.documentstudio.model.PassportPreset
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.math.roundToInt

object PassportEngine {

    /**
     * Uses ML Kit Subject Segmentation (on-device, offline) to isolate the person
     * WITHOUT altering facial identity, geometry, or features, and replaces the background.
     */
    suspend fun replaceBackgroundOffline(
        source: Bitmap,
        backgroundColor: Int
    ): Bitmap = suspendCancellableCoroutine { cont ->
        val options = SubjectSegmenterOptions.Builder()
            .enableForegroundBitmap()
            .build()
        val segmenter = SubjectSegmentation.getClient(options)
        val inputImage = InputImage.fromBitmap(source, 0)

        segmenter.process(inputImage)
            .addOnSuccessListener { result ->
                val fg = result.foregroundBitmap
                if (fg != null) {
                    val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(out)
                    canvas.drawColor(backgroundColor)
                    canvas.drawBitmap(fg, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                    cont.resume(out)
                } else {
                    cont.resume(source)
                }
            }
            .addOnFailureListener {
                cont.resume(source)
            }
    }

    fun cropToPassportRatio(source: Bitmap, preset: PassportPreset, customW: Float, customH: Float): Bitmap {
        val targetW = if (preset == PassportPreset.CUSTOM) customW else preset.widthMm
        val targetH = if (preset == PassportPreset.CUSTOM) customH else preset.heightMm
        val targetRatio = targetW / targetH.coerceAtLeast(1f)
        val srcRatio = source.width.toFloat() / source.height.toFloat()

        val cropW: Int
        val cropH: Int
        if (srcRatio > targetRatio) {
            cropH = source.height
            cropW = (cropH * targetRatio).roundToInt()
        } else {
            cropW = source.width
            cropH = (cropW / targetRatio).roundToInt()
        }
        val x = ((source.width - cropW) / 2).coerceAtLeast(0)
        val y = ((source.height - cropH) / 2).coerceAtLeast(0)
        return Bitmap.createBitmap(source, x, y, cropW, cropH)
    }

    fun generateA4PassportSheet(
        passportPhoto: Bitmap,
        preset: PassportPreset,
        cols: Int = 4,
        rows: Int = 5
    ): Bitmap {
        val config = PaperLayoutConfig(
            preset = PaperPreset.A4,
            dpi = 300,
            marginMm = 12f,
            paddingMm = 4f,
            fitModeFill = false,
            multiPhotoColumns = cols,
            multiPhotoRows = rows,
            showCuttingLines = true
        )
        return A4LayoutEngine.renderPaperSheet(listOf(passportPhoto), config)
    }
}
