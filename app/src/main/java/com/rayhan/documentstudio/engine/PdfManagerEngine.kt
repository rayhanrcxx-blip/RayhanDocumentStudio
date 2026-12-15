package com.rayhan.documentstudio.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.multipdf.Splitter
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume

object PdfManagerEngine {

    fun init(context: Context) {
        PDFBoxResourceLoader.init(context.applicationContext)
    }

    /**
     * Converts multiple Bitmaps into a single PDF file at standard 72-pt A4 (or custom size).
     */
    fun imagesToPdf(
        images: List<Bitmap>,
        outputFile: File,
        pageWidthPt: Int = 595,
        pageHeightPt: Int = 842
    ): File {
        val doc = PdfDocument()
        images.forEachIndexed { index, bmp ->
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidthPt, pageHeightPt, index + 1).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas
            val scale = minOf(
                pageWidthPt.toFloat() / bmp.width,
                pageHeightPt.toFloat() / bmp.height
            )
            val drawW = bmp.width * scale
            val drawH = bmp.height * scale
            val dx = (pageWidthPt - drawW) / 2f
            val dy = (pageHeightPt - drawH) / 2f
            val matrix = Matrix().apply {
                postScale(scale, scale)
                postTranslate(dx, dy)
            }
            canvas.drawBitmap(bmp, matrix, null)
            doc.finishPage(page)
        }
        FileOutputStream(outputFile).use { doc.writeTo(it) }
        doc.close()
        return outputFile
    }

    /**
     * Renders every page of a PDF to Bitmaps using native Android PdfRenderer.
     */
    fun pdfToImages(pdfFile: File, scale: Float = 2f): List<Bitmap> {
        val out = mutableListOf<Bitmap>()
        val pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
        val renderer = PdfRenderer(pfd)
        for (i in 0 until renderer.pageCount) {
            val page = renderer.openPage(i)
            val bmp = Bitmap.createBitmap(
                (page.width * scale).toInt(),
                (page.height * scale).toInt(),
                Bitmap.Config.ARGB_8888
            )
            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            page.close()
            out.add(bmp)
        }
        renderer.close()
        pfd.close()
        return out
    }

    fun mergePdfs(inputFiles: List<File>, outputFile: File): File {
        val merger = PDFMergerUtility()
        merger.destinationFileName = outputFile.absolutePath
        inputFiles.forEach { merger.addSource(it) }
        merger.mergeDocuments(null)
        return outputFile
    }

    fun splitPdf(inputFile: File, outputDir: File): List<File> {
        val doc = PDDocument.load(inputFile)
        val splitter = Splitter()
        val pages = splitter.split(doc)
        val outFiles = mutableListOf<File>()
        pages.forEachIndexed { idx, singleDoc ->
            val out = File(outputDir, "${inputFile.nameWithoutExtension}_page_${idx + 1}.pdf")
            singleDoc.save(out)
            singleDoc.close()
            outFiles.add(out)
        }
        doc.close()
        return outFiles
    }

    fun protectWithPassword(inputFile: File, outputFile: File, userPass: String, ownerPass: String): File {
        val doc = PDDocument.load(inputFile)
        val ap = AccessPermission()
        val policy = StandardProtectionPolicy(ownerPass, userPass, ap).apply {
            encryptionKeyLength = 128
        }
        doc.protect(policy)
        doc.save(outputFile)
        doc.close()
        return outputFile
    }

    fun rotateAndDeletePages(
        inputFile: File,
        outputFile: File,
        rotations: Map<Int, Int>,
        deleteIndices: Set<Int>
    ): File {
        val doc = PDDocument.load(inputFile)
        rotations.forEach { (idx, deg) ->
            if (idx in 0 until doc.numberOfPages) {
                val page = doc.getPage(idx)
                page.rotation = (page.rotation + deg) % 360
            }
        }
        deleteIndices.sortedDescending().forEach { idx ->
            if (idx in 0 until doc.numberOfPages) doc.removePage(idx)
        }
        doc.save(outputFile)
        doc.close()
        return outputFile
    }

    fun addWatermark(inputFile: File, outputFile: File, watermarkText: String): File {
        val doc = PDDocument.load(inputFile)
        for (i in 0 until doc.numberOfPages) {
            val page: PDPage = doc.getPage(i)
            val cs = PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true)
            cs.beginText()
            cs.setFont(PDType1Font.HELVETICA_BOLD, 36f)
            cs.setNonStrokingColor(180, 180, 180)
            cs.newLineAtOffset(120f, 400f)
            cs.showText(watermarkText)
            cs.endText()
            cs.close()
        }
        doc.save(outputFile)
        doc.close()
        return outputFile
    }

    suspend fun extractOcrTextOffline(bitmap: Bitmap): String = suspendCancellableCoroutine { cont ->
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val image = InputImage.fromBitmap(bitmap, 0)
        recognizer.process(image)
            .addOnSuccessListener { visionText -> cont.resume(visionText.text) }
            .addOnFailureListener { cont.resume("") }
    }
}
