package com.narrai.app.data.repository

import android.content.Context
import com.narrai.app.presentation.editor.model.CanvasWork
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class TrashedWork(
    val originalWork: CanvasWork,
    val deletedAt: Long
)

@Singleton
class WorkRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        isLenient = true
    }

    private val worksDir   = File(context.filesDir, "canvas_works").also { it.mkdirs() }
    private val trashDir   = File(context.filesDir, "trash").also { it.mkdirs() }
    // Thumbnails are NEVER deleted when trashing — only on permanent delete
    private val thumbsDir  = File(context.filesDir, "thumbnails").also { it.mkdirs() }

    private val _works = MutableStateFlow<List<CanvasWork>>(emptyList())
    val works = _works.asStateFlow()

    private val _trashedWorks = MutableStateFlow<List<TrashedWork>>(emptyList())
    val trashedWorks = _trashedWorks.asStateFlow()

    // ── Load ──────────────────────────────────────────────────────────────
    suspend fun loadAll() = withContext(Dispatchers.IO) {
        val loaded = worksDir
            .listFiles { file -> file.extension == "json" }
            ?.mapNotNull { file ->
                runCatching {
                    json.decodeFromString<CanvasWork>(migrateJson(file.readText()))
                }.onFailure { e ->
                    println("Failed to parse ${file.name}: ${e.message}")
                }.getOrNull()
            }
            ?.sortedByDescending { it.updatedAt }
            ?: emptyList()
        _works.value = loaded
        loadTrashedWorks()
    }

    private suspend fun loadTrashedWorks() = withContext(Dispatchers.IO) {
        val loaded = trashDir
            .listFiles { file -> file.extension == "json" }
            ?.mapNotNull { file ->
                runCatching {
                    val content  = file.readText()
                    // filename format: {workId}_{deletedAtMillis}.json
                    val deletedAt = file.nameWithoutExtension
                        .split("_").lastOrNull()?.toLongOrNull() ?: 0L
                    val work = json.decodeFromString<CanvasWork>(migrateJson(content))
                    // Re-attach the live thumbnail path so it still resolves on disk
                    val liveThumbnail = thumbnailFile(work.id)
                    val resolvedWork = if (liveThumbnail.exists()) {
                        work.copy(thumbnailPath = liveThumbnail.absolutePath)
                    } else {
                        work
                    }
                    TrashedWork(resolvedWork, deletedAt)
                }.onFailure { e ->
                    println("Failed to parse trashed ${file.name}: ${e.message}")
                }.getOrNull()
            }
            ?.sortedByDescending { it.deletedAt }
            ?: emptyList()
        _trashedWorks.value = loaded
    }

    // ── Save (create or update) ───────────────────────────────────────────
    suspend fun save(work: CanvasWork) = withContext(Dispatchers.IO) {
        File(worksDir, "${work.id}.json").writeText(json.encodeToString(work))
        loadAll()
    }

    // ── Move to trash (thumbnail kept on disk) ────────────────────────────
    suspend fun moveToTrash(id: String) = withContext(Dispatchers.IO) {
        val workFile = File(worksDir, "$id.json")
        if (workFile.exists()) {
            val work = get(id) ?: return@withContext
            val deletedAt   = System.currentTimeMillis()
            val trashedFile = File(trashDir, "${id}_$deletedAt.json")
            // Store the canonical thumbnail path so restore can find it
            val thumbFile = thumbnailFile(id)
            val workToStore = if (thumbFile.exists()) {
                work.copy(thumbnailPath = thumbFile.absolutePath)
            } else {
                work
            }
            trashedFile.writeText(json.encodeToString(workToStore))
            workFile.delete()
            // Thumbnail is intentionally NOT deleted here so it survives restore
            loadAll()
        }
    }

    // ── Restore from trash ────────────────────────────────────────────────
    suspend fun restoreFromTrash(id: String) = withContext(Dispatchers.IO) {
        val trashedFile = trashDir.listFiles()
            ?.find { it.name.startsWith(id) && it.extension == "json" }
            ?: return@withContext

        val restoredWork = runCatching {
            val raw  = json.decodeFromString<CanvasWork>(migrateJson(trashedFile.readText()))
            // Re-point thumbnailPath to the live file (thumbnail was never deleted)
            val thumb = thumbnailFile(raw.id)
            if (thumb.exists()) raw.copy(thumbnailPath = thumb.absolutePath) else raw
        }.getOrNull() ?: return@withContext

        // Write back to active works dir
        File(worksDir, "${restoredWork.id}.json").writeText(json.encodeToString(restoredWork))
        trashedFile.delete()
        loadAll()
    }

    // ── Permanently delete (thumbnail erased here) ────────────────────────
    suspend fun permanentlyDelete(id: String) = withContext(Dispatchers.IO) {
        // Remove from trash folder
        trashDir.listFiles()
            ?.filter { it.name.startsWith(id) && it.extension == "json" }
            ?.forEach { it.delete() }
        // Now safe to delete the thumbnail
        thumbnailFile(id).let { if (it.exists()) it.delete() }
        loadAll()
    }

    // ── Empty entire trash ────────────────────────────────────────────────
    suspend fun emptyTrash() = withContext(Dispatchers.IO) {
        // Delete thumbnails for all trashed works before wiping the trash dir
        _trashedWorks.value.forEach { trashed ->
            thumbnailFile(trashed.originalWork.id).let { if (it.exists()) it.delete() }
        }
        trashDir.listFiles()?.forEach { it.delete() }
        loadAll()
    }

    // ── Auto-clean items older than 30 days ───────────────────────────────
    suspend fun cleanOldTrash() = withContext(Dispatchers.IO) {
        val thirtyDaysAgo = System.currentTimeMillis() - (30L * 24L * 60L * 60L * 1000L)
        trashDir.listFiles()?.forEach { file ->
            val deletedAt = file.nameWithoutExtension
                .split("_").lastOrNull()?.toLongOrNull() ?: 0L
            if (deletedAt < thirtyDaysAgo) {
                // Erase the thumbnail for permanently-expired items
                val id = file.nameWithoutExtension.substringBeforeLast("_")
                thumbnailFile(id).let { if (it.exists()) it.delete() }
                file.delete()
            }
        }
        loadAll()
    }

    // ── delete() routes to moveToTrash ────────────────────────────────────
    suspend fun delete(id: String) = moveToTrash(id)

    // ── Get single active work ────────────────────────────────────────────
    suspend fun get(id: String): CanvasWork? = withContext(Dispatchers.IO) {
        runCatching {
            json.decodeFromString<CanvasWork>(migrateJson(File(worksDir, "$id.json").readText()))
        }.getOrNull()
    }

    fun thumbnailFile(id: String): File =
        File(thumbsDir, "$id.png")

    // ── JSON migration (old fully-qualified type names → short SerialName) ─
    private fun migrateJson(content: String): String = content
        .replace(
            "com.narrai.app.presentation.editor.model.CanvasElement.TextElement",
            "text"
        )
        .replace(
            "com.narrai.app.presentation.editor.model.CanvasElement.StickerElement",
            "sticker"
        )
        .replace(
            "com.narrai.app.presentation.editor.model.CanvasElement.ImageElement",
            "image"
        )
        .replace(
            "com.narrai.app.presentation.editor.model.CanvasElement.ShapeElement",
            "shape"
        )
}