package com.rayhan.documentstudio.engine

import android.graphics.*
import com.rayhan.documentstudio.model.PaperLayoutConfig
import com.rayhan.documentstudio.model.PaperPreset
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object A4LayoutEngine {

    fun mmToPixels(mm: Float, dpi: Int): Int = ((mm / 25.4f) * dpi).roundToInt().coerceAtLeast(1)

    fun renderPaperSheet(
        images: List<Bitmap>,
        config: PaperLayoutConfig
    ): Bitmap {
        val baseW = if (config.preset == PaperPreset.CUSTOM) config.customWidthMm else config.preset.widthMm
        val baseH = if (config.preset == PaperPreset.CUSTOM) config.customHeightMm else config.preset.heightMm
        val pageWMm = if (config.landscape) max(baseW, baseH) else min(baseW, baseH)
        val pageHMm = if (config.landscape) min(baseW, baseH) else max(baseW, baseH)

        // Cap preview/render memory safely on mobile while honoring DPI aspect
        val targetW = mmToPixels(pageWMm, config.dpi).coerceAtMost(3600)
        val targetH = mmToPixels(pageHMm, config.dpi).coerceAtMost(4800)
        val scaleFactor = targetW.toFloat() / mmToPixels(pageWMm, config.dpi).toFloat()

        val marginPx = (mmToPixels(config.marginMm, config.dpi) * scaleFactor)
        val paddingPx = (mmToPixels(config.paddingMm, config.dpi) * scaleFactor)

        val sheet = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet)
        canvas.drawColor(Color.WHITE)

        if (images.isEmpty()) return sheet

        val cols = config.multiPhotoColumns.coerceAtLeast(1)
        val rows = config.multiPhotoRows.coerceAtLeast(1)
        val availW = (targetW - 2f * marginPx - (cols - 1) * paddingPx).coerceAtLeast(10f)
        val availH = (targetH - 2f * marginPx - (rows - 1) * paddingPx).coerceAtLeast(10f)
        val cellW = availW / cols
        val cellH = availH / rows

        val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val cutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(140, 100, 116, 139)
            strokeWidth = 2f
            style = Paint.Style.STROKE
            pathEffect = DashPathEffect(floatArrayOf(10f, 8f), 0f)
        }

        var idx = 0
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val bmp = images[idx % images.size]
                idx++
                val left = marginPx + c * (cellW + paddingPx)
                val top = marginPx + r * (cellH + paddingPx)
                val cellRect = RectF(left, top, left + cellW, top + cellH)

                val scaleX = cellW / bmp.width
                val scaleY = cellH / bmp.height
                val scale = if (config.fitModeFill) max(scaleX, scaleY) else min(scaleX, scaleY)
                val drawW = bmp.width * scale
                val drawH = bmp.height * scale
                val dx = left + (cellW - drawW) / 2f
                val dy = top + (cellH - drawH) / 2f

                canvas.save()
                canvas.clipRect(cellRect)
                canvas.drawBitmap(bmp, null, RectF(dx, dy, dx + drawW, dy + drawH), bitmapPaint)
                canvas.restore()

                if (config.showCuttingLines) {
                    canvas.drawRect(cellRect, cutPaint)
                }
            }
        }
        return sheet
    }
}
