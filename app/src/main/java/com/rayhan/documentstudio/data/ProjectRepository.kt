package com.rayhan.documentstudio.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.rayhan.documentstudio.model.ProjectRecord
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class ProjectRepository(private val context: Context) {

    private val projectsDir = File(context.filesDir, "projects").apply { mkdirs() }
    private val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
    private val indexFile = File(projectsDir, "projects_index.json")

    fun saveOriginalAndPreview(
        name: String,
        type: String,
        original: Bitmap,
        processed: Bitmap
    ): ProjectRecord {
        val id = UUID.randomUUID().toString()
        val origFile = File(projectsDir, "${id}_orig.png")
        val prevFile = File(projectsDir, "${id}_prev.png")
        FileOutputStream(origFile).use { original.compress(Bitmap.CompressFormat.PNG, 100, it) }
        FileOutputStream(prevFile).use { processed.compress(Bitmap.CompressFormat.PNG, 100, it) }

        val record = ProjectRecord(
            id = id,
            name = name,
            type = type,
            previewPath = prevFile.absolutePath,
            originalPath = origFile.absolutePath,
            updatedAtMillis = System.currentTimeMillis()
        )
        val current = loadRecentProjects().toMutableList()
        current.add(0, record)
        saveIndex(current.take(50))
        return record
    }

    fun loadRecentProjects(): List<ProjectRecord> {
        if (!indexFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(indexFile.readText())
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                ProjectRecord(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    type = obj.getString("type"),
                    previewPath = obj.getString("previewPath"),
                    originalPath = obj.getString("originalPath"),
                    updatedAtMillis = obj.getLong("updatedAtMillis")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveIndex(records: List<ProjectRecord>) {
        val arr = JSONArray()
        records.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id)
                put("name", r.name)
                put("type", r.type)
                put("previewPath", r.previewPath)
                put("originalPath", r.originalPath)
                put("updatedAtMillis", r.updatedAtMillis)
            })
        }
        indexFile.writeText(arr.toString())
    }

    fun exportBitmap(bitmap: Bitmap, fileName: String, asPng: Boolean): File {
        val ext = if (asPng) "png" else "jpg"
        val cleanName = fileName.ifBlank { "RayhanStudio_${System.currentTimeMillis()}" }
        val out = File(exportsDir, "$cleanName.$ext")
        FileOutputStream(out).use {
            bitmap.compress(
                if (asPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG,
                if (asPng) 100 else 95,
                it
            )
        }
        return out
    }

    fun shareFile(file: File, mimeType: String) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share via Rayhan Document Studio"))
    }
}
