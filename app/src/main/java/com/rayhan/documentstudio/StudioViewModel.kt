package com.rayhan.documentstudio

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rayhan.documentstudio.data.ProjectRepository
import com.rayhan.documentstudio.engine.ImageProcessingEngine
import com.rayhan.documentstudio.engine.PdfManagerEngine
import com.rayhan.documentstudio.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    val repository = ProjectRepository(application)

    var darkMode by mutableStateOf(true)
    var language by mutableStateOf(AppLanguage.BENGALI)

    var currentOriginalBitmap by mutableStateOf<Bitmap?>(null)
    var currentPreviewBitmap by mutableStateOf<Bitmap?>(null)

    var currentDocFilter by mutableStateOf(DocumentFilter.ORIGINAL)
    var currentAdjustments by mutableStateOf(AdjustmentParams())
    var currentMagicFilter by mutableStateOf(MagicFilter.NONE)

    val scannedPages = mutableStateListOf<ScannedPage>()
    val layers = mutableStateListOf<EditorLayer>()
    var activeLayerIndex by mutableStateOf(0)
    var activeTool by mutableStateOf(EditorTool.MOVE)

    private val undoStack = mutableListOf<List<EditorLayer>>()
    private val redoStack = mutableListOf<List<EditorLayer>>()

    var paperConfig by mutableStateOf(PaperLayoutConfig())
    var passportPreset by mutableStateOf(PassportPreset.STANDARD_35_45)
    var statusMessage by mutableStateOf<String?>(null)
    val recentProjects = mutableStateListOf<ProjectRecord>()

    init {
        PdfManagerEngine.init(application)
        recentProjects.addAll(repository.loadRecentProjects())
    }

    fun t(en: String, bn: String): String = if (language == AppLanguage.BENGALI) bn else en

    fun loadUriIntoStudio(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val stream = getApplication<Application>().contentResolver.openInputStream(uri)
            val decoded = BitmapFactory.decodeStream(stream)
            stream?.close()
            if (decoded != null) {
                val safeBmp = downscaleIfHuge(decoded, 2400)
                withContext(Dispatchers.Main) {
                    currentOriginalBitmap = safeBmp
                    currentPreviewBitmap = safeBmp
                    layers.clear()
                    layers.add(
                        EditorLayer(
                            id = UUID.randomUUID().toString(),
                            name = t("Background", "ব্যাকগ্রাউন্ড"),
                            bitmap = safeBmp
                        )
                    )
                    activeLayerIndex = 0
                    undoStack.clear()
                    redoStack.clear()
                }
            }
        }
    }

    fun loadBitmapIntoStudio(bitmap: Bitmap) {
        val safeBmp = downscaleIfHuge(bitmap, 2400)
        currentOriginalBitmap = safeBmp
        currentPreviewBitmap = safeBmp
        layers.clear()
        layers.add(EditorLayer(UUID.randomUUID().toString(), t("Background", "ব্যাকগ্রাউন্ড"), safeBmp))
        activeLayerIndex = 0
    }

    fun applyDocFilter(filter: DocumentFilter, params: AdjustmentParams = currentAdjustments) {
        val orig = currentOriginalBitmap ?: return
        currentDocFilter = filter
        currentAdjustments = params
        viewModelScope.launch(Dispatchers.Default) {
            val out = ImageProcessingEngine.applyDocumentFilterAndAdjustments(orig, filter, params)
            withContext(Dispatchers.Main) {
                currentPreviewBitmap = out
            }
        }
    }

    fun applyMagicFilter(filter: MagicFilter, intensity: Float = 1f) {
        val orig = currentOriginalBitmap ?: return
        currentMagicFilter = filter
        viewModelScope.launch(Dispatchers.Default) {
            val out = ImageProcessingEngine.applyMagicFilter(orig, filter, intensity)
            withContext(Dispatchers.Main) {
                currentPreviewBitmap = out
            }
        }
    }

    fun restoreOriginal() {
        currentOriginalBitmap?.let {
            currentPreviewBitmap = it
            currentDocFilter = DocumentFilter.ORIGINAL
            currentMagicFilter = MagicFilter.NONE
            currentAdjustments = AdjustmentParams()
        }
    }

    fun pushUndoSnapshot() {
        undoStack.add(layers.toList())
        if (undoStack.size > 20) undoStack.removeAt(0)
        redoStack.clear()
    }

    fun undo() {
        if (undoStack.isNotEmpty()) {
            redoStack.add(layers.toList())
            val prev = undoStack.removeAt(undoStack.lastIndex)
            layers.clear()
            layers.addAll(prev)
            recompositeLayers()
        }
    }

    fun redo() {
        if (redoStack.isNotEmpty()) {
            undoStack.add(layers.toList())
            val next = redoStack.removeAt(redoStack.lastIndex)
            layers.clear()
            layers.addAll(next)
            recompositeLayers()
        }
    }

    fun duplicateActiveLayer() {
        val layer = layers.getOrNull(activeLayerIndex) ?: return
        pushUndoSnapshot()
        layers.add(
            activeLayerIndex + 1,
            layer.copy(
                id = UUID.randomUUID().toString(),
                name = "${layer.name} Copy"
            )
        )
        activeLayerIndex += 1
        recompositeLayers()
    }

    fun flattenAllLayers() {
        val base = layers.firstOrNull()?.bitmap ?: return
        pushUndoSnapshot()
        val flat = ImageProcessingEngine.compositeLayers(layers, base.width, base.height)
        layers.clear()
        layers.add(EditorLayer(UUID.randomUUID().toString(), t("Flattened", "ফ্ল্যাটেনড"), flat))
        activeLayerIndex = 0
        currentPreviewBitmap = flat
    }

    fun recompositeLayers() {
        val base = layers.firstOrNull()?.bitmap ?: return
        currentPreviewBitmap = ImageProcessingEngine.compositeLayers(layers, base.width, base.height)
    }

    fun saveCurrentProject(name: String, type: String) {
        val orig = currentOriginalBitmap ?: return
        val prev = currentPreviewBitmap ?: orig
        viewModelScope.launch(Dispatchers.IO) {
            val rec = repository.saveOriginalAndPreview(name, type, orig, prev)
            withContext(Dispatchers.Main) {
                recentProjects.add(0, rec)
                statusMessage = t("Project saved: $name", "প্রজেক্ট সংরক্ষিত: $name")
            }
        }
    }

    fun exportCurrent(fileName: String, asPng: Boolean, shareAfter: Boolean = false) {
        val bmp = currentPreviewBitmap ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val file = repository.exportBitmap(bmp, fileName, asPng)
            withContext(Dispatchers.Main) {
                statusMessage = t("Exported: ${file.name}", "এক্সপোর্ট সম্পন্ন: ${file.name}")
                if (shareAfter) {
                    repository.shareFile(file, if (asPng) "image/png" else "image/jpeg")
                }
            }
        }
    }

    private fun downscaleIfHuge(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= maxDim && h <= maxDim) return src
        val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
        return Bitmap.createScaledBitmap(src, (w * ratio).toInt(), (h * ratio).toInt(), true)
    }
}
