package com.narrai.app.presentation.editor

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.narrai.app.data.repository.WorkRepository
import com.narrai.app.presentation.editor.model.*
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject

sealed class HistoryAction {
    data class AddElement(val element: CanvasElement) : HistoryAction()
    data class DeleteElement(val element: CanvasElement) : HistoryAction()
    data class MoveElement(val id: String, val fromX: Float, val fromY: Float, val toX: Float, val toY: Float) : HistoryAction()
    data class TransformElement(val id: String, val before: CanvasElement, val after: CanvasElement) : HistoryAction()
    data class EditText(val before: CanvasElement.TextElement, val after: CanvasElement.TextElement) : HistoryAction()
    data class CropImage(val before: CanvasElement.ImageElement, val after: CanvasElement.ImageElement) : HistoryAction()
    data class ToggleLock(val id: String, val locked: Boolean) : HistoryAction()
}

data class EditorUiState(
    val workId: String = UUID.randomUUID().toString(),
    val workTitle: String = "Untitled",
    val elements: List<CanvasElement> = emptyList(),
    val selectedTool: EditorTool = EditorTool.NONE,
    val selectedElementId: String? = null,
    val theme: CanvasTheme = CanvasTheme.GRID_BEIGE,
    val canvasWidth: Float = CanvasConstants.WIDTH,
    val canvasHeight: Float = CanvasConstants.HEIGHT,
    val workCreatedAt: Long = 0L,
    val showAddTextDialog: Boolean = false,
    val initialAddText: String = "", // Added to pre-fill AI text
    val showEditTextDialog: Boolean = false,
    val editingTextId: String? = null,
    val showStickerPicker: Boolean = false,
    val showThemePicker: Boolean = false,
    val showShapePicker: Boolean = false,
    val showCropDialog: Boolean = false,
    val croppingImageId: String? = null,
    val shapeColor: Long = 0xFF384A47L,
    val isSaving: Boolean = false,
    val saveSuccess: Boolean = false,
    val pendingThumbnail: Bitmap? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val showSaveDialog: Boolean = false,
    val savedWorkId: String? = null,
)

enum class EditorTool { NONE, SHAPE, TEXT, STICKER, IMAGE }

@HiltViewModel
class EditorViewModel @Inject constructor(
    private val repository: WorkRepository,
    @ApplicationContext private val context: Context,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState

    private val undoStack = ArrayDeque<HistoryAction>()
    private val redoStack = ArrayDeque<HistoryAction>()

    private var dragStartX = 0f
    private var dragStartY = 0f
    private var transformBefore: CanvasElement? = null
    private var customSelectedDate: Long = 0L

    fun setSelectedDate(dateMillis: Long) { customSelectedDate = dateMillis }

    init {
        savedStateHandle.get<String>("workId")
            ?.takeIf { it.isNotEmpty() }
            ?.let { loadWorkById(it) }
    }

    fun loadWorkById(id: String) {
        viewModelScope.launch {
            val work  = repository.get(id) ?: return@launch
            val theme = runCatching { CanvasTheme.valueOf(work.theme) }.getOrDefault(CanvasTheme.GRID_BEIGE)
            _uiState.update {
                it.copy(
                    workId        = work.id,
                    workTitle     = work.title,
                    elements      = work.elements,
                    theme         = theme,
                    workCreatedAt = work.createdAt,
                    canUndo       = false,
                    canRedo       = false
                )
            }
            undoStack.clear()
            redoStack.clear()
        }
    }

    fun requestAddTextWithContent(text: String) {
        _uiState.update {
            it.copy(
                showAddTextDialog = true,
                initialAddText = text,
                selectedTool = EditorTool.TEXT
            )
        }
    }

    @Suppress("unused", "UNUSED_PARAMETER")
    fun setCanvasSize(w: Float, h: Float) { /* fixed via CanvasConstants */ }

    fun selectTool(tool: EditorTool) {
        val cur = _uiState.value.selectedTool
        _uiState.update {
            it.copy(
                selectedTool      = if (cur == tool) EditorTool.NONE else tool,
                showAddTextDialog = tool == EditorTool.TEXT    && cur != EditorTool.TEXT,
                showStickerPicker = tool == EditorTool.STICKER && cur != EditorTool.STICKER,
                showShapePicker   = tool == EditorTool.SHAPE   && cur != EditorTool.SHAPE,
                selectedElementId = null
            )
        }
    }

    fun dismissDialogs() = _uiState.update {
        it.copy(
            showAddTextDialog = false, showEditTextDialog = false, editingTextId = null,
            initialAddText = "", showStickerPicker = false, showThemePicker = false,
            showShapePicker = false, showCropDialog = false, croppingImageId = null,
            selectedTool = EditorTool.NONE
        )
    }

    fun showThemePicker()              = _uiState.update { it.copy(showThemePicker = true) }
    fun setTheme(theme: CanvasTheme)   = _uiState.update { it.copy(theme = theme, showThemePicker = false) }
    fun selectElement(id: String?)     = _uiState.update { it.copy(selectedElementId = id) }
    fun setShapeColorFromLong(l: Long) = _uiState.update { it.copy(shapeColor = l) }
    fun requestEditText(id: String)    = _uiState.update { it.copy(showEditTextDialog = true, editingTextId = id) }
    fun requestCrop(id: String)        = _uiState.update { it.copy(showCropDialog = true, croppingImageId = id) }
    fun deselectAll()                  = _uiState.update { it.copy(selectedElementId = null, selectedTool = EditorTool.NONE) }

    // ── Lock/Unlock ────────────────────────────────────────────────────────
    fun toggleLock(id: String) {
        val el = _uiState.value.elements.find { it.id == id } ?: return
        val currentLock = el.isLocked
        val newLock = !currentLock

        push(HistoryAction.ToggleLock(id, newLock))

        _uiState.update { st ->
            st.copy(elements = st.elements.map {
                if (it.id == id) setLock(it, newLock) else it
            })
        }
        syncHistory()
    }

    private fun setLock(el: CanvasElement, locked: Boolean): CanvasElement = when (el) {
        is CanvasElement.TextElement -> el.copy(isLocked = locked)
        is CanvasElement.StickerElement -> el.copy(isLocked = locked)
        is CanvasElement.ImageElement -> el.copy(isLocked = locked)
        is CanvasElement.ShapeElement -> el.copy(isLocked = locked)
    }

    // ── Text ──────────────────────────────────────────────────────────────
    fun addText(
        text: String, fontSize: Float = 24f, bold: Boolean = false, italic: Boolean = false,
        colorArgbLong: Long = 0xFF333333L, fontName: String = "serif", textAlign: TextAlign = TextAlign.LEFT
    ) {
        if (text.isBlank()) return
        val el = CanvasElement.TextElement(
            id = UUID.randomUUID().toString(), text = text, fontSize = fontSize,
            bold = bold, italic = italic, colorArgbLong = colorArgbLong,
            fontName = fontName, textAlign = textAlign, textWidth = 0f,
            x = (CanvasConstants.WIDTH  / 2f) - (CanvasConstants.WIDTH * 0.55f / 2f),
            y = CanvasConstants.HEIGHT / 3f
        )
        push(HistoryAction.AddElement(el))
        _uiState.update {
            it.copy(elements = it.elements + el, showAddTextDialog = false, initialAddText = "",
                selectedTool = EditorTool.NONE, selectedElementId = el.id)
        }
        syncHistory()
    }

    fun editText(
        id: String, text: String, fontSize: Float, bold: Boolean, italic: Boolean,
        colorArgbLong: Long, fontName: String, textAlign: TextAlign
    ) {
        val before = _uiState.value.elements.find { it.id == id } as? CanvasElement.TextElement ?: return
        val after  = before.copy(text = text, fontSize = fontSize, bold = bold, italic = italic,
            colorArgbLong = colorArgbLong, fontName = fontName, textAlign = textAlign)
        push(HistoryAction.EditText(before, after))
        _uiState.update { st ->
            st.copy(elements = st.elements.map { if (it.id == id) after else it },
                showEditTextDialog = false, editingTextId = null)
        }
        syncHistory()
    }

    fun updateTextWidth(id: String, newWidth: Float) {
        _uiState.update { st ->
            st.copy(elements = st.elements.map { el ->
                if (el is CanvasElement.TextElement && el.id == id) el.copy(textWidth = newWidth) else el
            })
        }
    }

    // ── Sticker ───────────────────────────────────────────────────────────
    fun addSticker(emoji: String) {
        val el = CanvasElement.StickerElement(
            id = UUID.randomUUID().toString(), emoji = emoji,
            x  = CanvasConstants.WIDTH  / 2f - 24f,
            y  = CanvasConstants.HEIGHT / 2f - 24f
        )
        push(HistoryAction.AddElement(el))
        _uiState.update { it.copy(elements = it.elements + el, showStickerPicker = false, selectedTool = EditorTool.NONE) }
        syncHistory()
    }

    // ── Shape ─────────────────────────────────────────────────────────────
    fun addShape(shape: CanvasShape) {
        val el = CanvasElement.ShapeElement(
            id = UUID.randomUUID().toString(), shape = shape,
            x  = CanvasConstants.WIDTH  / 2f - 60f,
            y  = CanvasConstants.HEIGHT / 2f - 60f,
            colorArgbLong = _uiState.value.shapeColor
        )
        push(HistoryAction.AddElement(el))
        _uiState.update {
            it.copy(elements = it.elements + el, showShapePicker = false,
                selectedTool = EditorTool.NONE, selectedElementId = el.id)
        }
        syncHistory()
    }

    // ── Image ─────────────────────────────────────────────────────────────
    fun addImage(uri: String) {
        viewModelScope.launch {
            val localPath = copyImageToInternal(uri) ?: uri
            val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeFile(localPath, opts)

            val maxW = CanvasConstants.WIDTH  * 0.40f
            val maxH = CanvasConstants.HEIGHT * 0.40f
            val imgW: Float
            val imgH: Float
            if (opts.outWidth > 0 && opts.outHeight > 0) {
                val scale = minOf(maxW / opts.outWidth, maxH / opts.outHeight, 1f)
                imgW = opts.outWidth  * scale
                imgH = opts.outHeight * scale
            } else {
                imgW = maxW; imgH = maxH
            }

            val el = CanvasElement.ImageElement(
                id = UUID.randomUUID().toString(), uri = localPath,
                x  = (CanvasConstants.WIDTH  - imgW) / 2f,
                y  = (CanvasConstants.HEIGHT - imgH) / 2f,
                width = imgW, height = imgH
            )
            push(HistoryAction.AddElement(el))
            _uiState.update {
                it.copy(elements = it.elements + el, selectedTool = EditorTool.NONE, selectedElementId = el.id)
            }
            syncHistory()
        }
    }

    // ── Crop ──────────────────────────────────────────────────────────────
    fun applyCrop(id: String, left: Float, top: Float, right: Float, bottom: Float) {
        val before = _uiState.value.elements.find { it.id == id } as? CanvasElement.ImageElement ?: return
        viewModelScope.launch {
            val croppedPath = createActualCroppedImage(before.uri, left, top, right, bottom) ?: return@launch

            val options = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeFile(croppedPath, options)

            val croppedW = options.outWidth.toFloat()
            val croppedH = options.outHeight.toFloat()
            val maxW = CanvasConstants.WIDTH  * 0.8f
            val maxH = CanvasConstants.HEIGHT * 0.8f
            val scale   = minOf(maxW / croppedW, maxH / croppedH, 1f)

            val after = before.copy(
                uri        = croppedPath,
                width      = croppedW * scale,
                height     = croppedH * scale,
                cropLeft   = 0f, cropTop    = 0f,
                cropRight  = 1f, cropBottom = 1f,
                x          = before.x, y = before.y
            )
            push(HistoryAction.CropImage(before, after))
            _uiState.update { st ->
                st.copy(
                    elements        = st.elements.map { if (it.id == id) after else it },
                    showCropDialog  = false,
                    croppingImageId = null
                )
            }
            syncHistory()
        }
    }

    private suspend fun createActualCroppedImage(
        uri: String, left: Float, top: Float, right: Float, bottom: Float
    ): String? = withContext(Dispatchers.IO) {
        try {
            val options = android.graphics.BitmapFactory.Options().apply {
                inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
            }
            val orig = android.graphics.BitmapFactory.decodeFile(uri, options) ?: return@withContext null

            val cropX = (orig.width  * left).toInt().coerceIn(0, orig.width  - 1)
            val cropY = (orig.height * top ).toInt().coerceIn(0, orig.height - 1)
            val cropW = (orig.width  * (right  - left)).toInt().coerceIn(1, orig.width  - cropX)
            val cropH = (orig.height * (bottom - top )).toInt().coerceIn(1, orig.height - cropY)

            val cropped = android.graphics.Bitmap.createBitmap(orig, cropX, cropY, cropW, cropH)
            orig.recycle()

            val dir  = File(context.filesDir, "canvas_images").also { it.mkdirs() }
            val dest = File(dir, "cropped_${UUID.randomUUID()}.jpg")
            FileOutputStream(dest).use { out -> cropped.compress(android.graphics.Bitmap.CompressFormat.JPEG, 95, out) }
            cropped.recycle()
            dest.absolutePath
        } catch (e: Exception) { e.printStackTrace(); null }
    }

    private suspend fun copyImageToInternal(uri: String): String? = withContext(Dispatchers.IO) {
        try {
            val dir  = File(context.filesDir, "canvas_images").also { it.mkdirs() }
            val dest = File(dir, "img_${UUID.randomUUID()}.jpg")
            val stream = when {
                uri.startsWith("content://") -> context.contentResolver.openInputStream(android.net.Uri.parse(uri))
                uri.startsWith("file://")    -> java.io.FileInputStream(File(uri.removePrefix("file://")))
                else                         -> java.io.FileInputStream(File(uri))
            } ?: return@withContext null
            stream.use { it.copyTo(dest.outputStream()) }
            dest.absolutePath
        } catch (e: Exception) { null }
    }

    // ── Move ──────────────────────────────────────────────────────────────
    fun startMove(id: String) {
        val el = _uiState.value.elements.find { it.id == id } ?: return
        dragStartX = el.elX; dragStartY = el.elY
    }

    fun moveElement(id: String, dx: Float, dy: Float) {
        _uiState.update { st ->
            st.copy(elements = st.elements.map { el ->
                when {
                    el is CanvasElement.TextElement    && el.id == id -> el.copy(x = el.x + dx, y = el.y + dy)
                    el is CanvasElement.StickerElement && el.id == id -> el.copy(x = el.x + dx, y = el.y + dy)
                    el is CanvasElement.ImageElement   && el.id == id -> el.copy(x = el.x + dx, y = el.y + dy)
                    el is CanvasElement.ShapeElement   && el.id == id -> el.copy(x = el.x + dx, y = el.y + dy)
                    else -> el
                }
            })
        }
    }

    fun commitMove(id: String) {
        val el = _uiState.value.elements.find { it.id == id } ?: return
        if (el.elX != dragStartX || el.elY != dragStartY) {
            push(HistoryAction.MoveElement(id, dragStartX, dragStartY, el.elX, el.elY))
            syncHistory()
        }
    }

    // ── Transform ─────────────────────────────────────────────────────────
    fun startTransform(id: String) { transformBefore = _uiState.value.elements.find { it.id == id } }

    fun applyTransform(id: String, angleDeg: Float, scaleFactor: Float) {
        val before = transformBefore ?: return
        _uiState.update { st ->
            st.copy(elements = st.elements.map { el ->
                when {
                    el is CanvasElement.TextElement && el.id == id -> {
                        val src = before as CanvasElement.TextElement
                        // Ensure font size and text box width scale uniformly to prevent layout breaking
                        val minScaleFont = 12f / src.fontSize
                        val minScaleWidth = if (src.textWidth > 0f) 80f / src.textWidth else 0f
                        val minScale = maxOf(minScaleFont, minScaleWidth)

                        val maxScaleFont = 400f / src.fontSize
                        val maxScaleWidth = if (src.textWidth > 0f) (CanvasConstants.WIDTH * 2.5f) / src.textWidth else Float.MAX_VALUE
                        val maxScale = minOf(maxScaleFont, maxScaleWidth)

                        val finalScale = scaleFactor.coerceIn(minScale, maxScale)

                        el.copy(
                            rotation = angleDeg,
                            fontSize = src.fontSize * finalScale,
                            textWidth = if (src.textWidth > 0f) src.textWidth * finalScale else 0f
                        )
                    }
                    el is CanvasElement.StickerElement && el.id == id -> {
                        val src = before as CanvasElement.StickerElement
                        val newSize = (src.size * scaleFactor).coerceIn(24f, CanvasConstants.WIDTH * 2f)
                        el.copy(rotation = angleDeg, size = newSize)
                    }
                    el is CanvasElement.ImageElement && el.id == id -> {
                        val src = before as CanvasElement.ImageElement
                        if (src.width > 0f && src.height > 0f) {
                            // Calculate a single scale factor that respects the limits of BOTH width and height.
                            // This completely prevents independent axis coercion that was causing ratio distortion.
                            val minScaleW = 50f / src.width
                            val minScaleH = 50f / src.height
                            val minScale = maxOf(minScaleW, minScaleH) // Restrict minimum scale to keep both >= 50f

                            val maxScaleW = (CanvasConstants.WIDTH * 3f) / src.width
                            val maxScaleH = (CanvasConstants.HEIGHT * 3f) / src.height
                            val maxScale = minOf(maxScaleW, maxScaleH) // Restrict max scale so neither exceeds limits

                            val finalScale = scaleFactor.coerceIn(minScale, maxScale)

                            el.copy(
                                rotation = angleDeg,
                                width = src.width * finalScale,
                                height = src.height * finalScale
                            )
                        } else el
                    }
                    el is CanvasElement.ShapeElement && el.id == id -> {
                        val src = before as CanvasElement.ShapeElement
                        val newSize = (src.size * scaleFactor).coerceIn(50f, CanvasConstants.WIDTH * 3f)
                        el.copy(rotation = angleDeg, size = newSize)
                    }
                    else -> el
                }
            })
        }
    }

    fun commitTransform(id: String) {
        val before = transformBefore ?: return
        val after  = _uiState.value.elements.find { it.id == id } ?: return
        push(HistoryAction.TransformElement(id, before, after))
        syncHistory()
        transformBefore = null
    }

    // ── Delete ────────────────────────────────────────────────────────────
    fun deleteSelected() {
        val id = _uiState.value.selectedElementId ?: return
        val el = _uiState.value.elements.find { it.id == id } ?: return
        push(HistoryAction.DeleteElement(el))
        _uiState.update { it.copy(elements = it.elements.filter { e -> e.id != id }, selectedElementId = null) }
        syncHistory()
    }

    // ── Undo / Redo ───────────────────────────────────────────────────────
    fun undo() { val a = undoStack.removeLastOrNull() ?: return; redoStack.addLast(a); applyInverse(a); syncHistory() }
    fun redo() { val a = redoStack.removeLastOrNull() ?: return; undoStack.addLast(a); applyForward(a); syncHistory() }

    // ── Save ──────────────────────────────────────────────────────────────
    fun showSaveDialogWithBitmap(bitmap: Bitmap?) =
        _uiState.update { it.copy(showSaveDialog = true, pendingThumbnail = bitmap) }

    fun dismissSaveDialog() = _uiState.update { it.copy(showSaveDialog = false) }

    fun saveWork(bitmap: Bitmap?, title: String, moodEmoji: String, moodLabel: String) {
        viewModelScope.launch {
            val s            = _uiState.value
            val actualBitmap = bitmap ?: s.pendingThumbnail
            _uiState.update { it.copy(isSaving = true, showSaveDialog = false) }

            var thumbPath = ""
            if (actualBitmap != null) {
                val file = repository.thumbnailFile(s.workId)
                val scaledBitmap = if (actualBitmap.width > 600) {
                    val scale = 600f / actualBitmap.width
                    android.graphics.Bitmap.createScaledBitmap(
                        actualBitmap,
                        (actualBitmap.width  * scale).toInt(),
                        (actualBitmap.height * scale).toInt(),
                        true
                    )
                } else actualBitmap
                FileOutputStream(file).use { out ->
                    scaledBitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 85, out)
                }
                thumbPath = file.absolutePath
            }

            val createdAt = when {
                s.workCreatedAt > 0L    -> s.workCreatedAt
                customSelectedDate > 0L -> customSelectedDate
                else                    -> System.currentTimeMillis()
            }

            // Preserve existing chat history — don't wipe it on save
            val existingWork  = repository.get(s.workId)
            val chatHistory   = existingWork?.chatHistory ?: emptyList()

            repository.save(CanvasWork(
                id            = s.workId,
                title         = title,
                createdAt     = createdAt,
                updatedAt     = System.currentTimeMillis(),
                theme         = s.theme.name,
                elements      = s.elements,
                thumbnailPath = thumbPath,
                moodEmoji     = moodEmoji,
                moodLabel     = moodLabel,
                chatHistory   = chatHistory   // preserved
            ))
            customSelectedDate = 0L
            _uiState.update {
                it.copy(isSaving = false, saveSuccess = true, workTitle = title,
                    pendingThumbnail = null, savedWorkId = s.workId)
            }
        }
    }

    fun clearSaveSuccess() = _uiState.update { it.copy(saveSuccess = false) }
    fun onSaveNavigated()  = _uiState.update { it.copy(savedWorkId = null) }

    // ── Canvas state persistence (SavedStateHandle) ───────────────────────
    fun saveCanvasState() {
        val s = _uiState.value
        savedStateHandle["ss_work_id"]    = s.workId
        savedStateHandle["ss_work_title"] = s.workTitle
        savedStateHandle["ss_theme"]      = s.theme.name
        savedStateHandle["ss_created_at"] = s.workCreatedAt

        // CRITICAL FIX: Erase any previously stored raw list to prevent Parcel tracking crashes.
        savedStateHandle.remove<Any>("ss_elements")

        try {
            val json = kotlinx.serialization.json.Json {
                ignoreUnknownKeys = true; isLenient = true
            }
            val jsonStr = json.encodeToString(
                kotlinx.serialization.builtins.ListSerializer(CanvasElement.serializer()),
                s.elements
            )
            // Use a heavily typed _json key so Android knows this is strictly just a String
            savedStateHandle["ss_elements_json"] = jsonStr
        } catch (_: Exception) { /* fail silently, NEVER put raw list in handle */ }
    }

    fun restoreCanvasState() {
        val workId = savedStateHandle.get<String>("ss_work_id") ?: return
        if (workId != _uiState.value.workId) return

        savedStateHandle.get<String>("ss_work_title")?.let { title ->
            _uiState.update { it.copy(workTitle = title) }
        }
        savedStateHandle.get<String>("ss_theme")?.let { themeName ->
            runCatching { CanvasTheme.valueOf(themeName) }.getOrNull()?.let { theme ->
                _uiState.update { it.copy(theme = theme) }
            }
        }
        savedStateHandle.get<Long>("ss_created_at")?.let { createdAt ->
            if (createdAt > 0L) _uiState.update { it.copy(workCreatedAt = createdAt) }
        }

        // Restore from the strictly typed JSON string
        savedStateHandle.get<String>("ss_elements_json")?.let { jsonStr ->
            try {
                val parsed = kotlinx.serialization.json.Json {
                    ignoreUnknownKeys = true; isLenient = true
                }.decodeFromString(
                    kotlinx.serialization.builtins.ListSerializer(CanvasElement.serializer()),
                    jsonStr
                )
                _uiState.update { it.copy(elements = parsed) }
            } catch (_: Exception) { /* ignore on parse failure */ }
        }
    }

    // ── History ───────────────────────────────────────────────────────────
    private fun applyInverse(action: HistoryAction) = when (action) {
        is HistoryAction.AddElement       -> _uiState.update { it.copy(elements = it.elements.filter { e -> e.id != action.element.id }) }
        is HistoryAction.DeleteElement    -> _uiState.update { it.copy(elements = it.elements + action.element) }
        is HistoryAction.MoveElement      -> setPositionDirect(action.id, action.fromX, action.fromY)
        is HistoryAction.TransformElement -> _uiState.update { st -> st.copy(elements = st.elements.map { if (it.id == action.id) action.before else it }) }
        is HistoryAction.EditText         -> _uiState.update { st -> st.copy(elements = st.elements.map { if (it.id == action.before.id) action.before else it }) }
        is HistoryAction.CropImage        -> _uiState.update { st -> st.copy(elements = st.elements.map { if (it.id == action.before.id) action.before else it }) }
        is HistoryAction.ToggleLock       -> _uiState.update { st -> st.copy(elements = st.elements.map { if (it.id == action.id) setLock(it, !action.locked) else it }) }
    }

    private fun applyForward(action: HistoryAction) = when (action) {
        is HistoryAction.AddElement       -> _uiState.update { it.copy(elements = it.elements + action.element) }
        is HistoryAction.DeleteElement    -> _uiState.update { it.copy(elements = it.elements.filter { e -> e.id != action.element.id }) }
        is HistoryAction.MoveElement      -> setPositionDirect(action.id, action.toX, action.toY)
        is HistoryAction.TransformElement -> _uiState.update { st -> st.copy(elements = st.elements.map { if (it.id == action.id) action.after else it }) }
        is HistoryAction.EditText         -> _uiState.update { st -> st.copy(elements = st.elements.map { if (it.id == action.after.id) action.after else it }) }
        is HistoryAction.CropImage        -> _uiState.update { st -> st.copy(elements = st.elements.map { if (it.id == action.after.id) action.after else it }) }
        is HistoryAction.ToggleLock       -> _uiState.update { st -> st.copy(elements = st.elements.map { if (it.id == action.id) setLock(it, action.locked) else it }) }
    }

    private fun setPositionDirect(id: String, x: Float, y: Float) {
        _uiState.update { st ->
            st.copy(elements = st.elements.map { el ->
                when {
                    el is CanvasElement.TextElement    && el.id == id -> el.copy(x = x, y = y)
                    el is CanvasElement.StickerElement && el.id == id -> el.copy(x = x, y = y)
                    el is CanvasElement.ImageElement   && el.id == id -> el.copy(x = x, y = y)
                    el is CanvasElement.ShapeElement   && el.id == id -> el.copy(x = x, y = y)
                    else -> el
                }
            })
        }
    }

    private fun push(action: HistoryAction) {
        undoStack.addLast(action); redoStack.clear()
        if (undoStack.size > 50) undoStack.removeFirst()
    }

    private fun syncHistory() = _uiState.update {
        it.copy(canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty())
    }

    private val CanvasElement.elX: Float get() = when (this) {
        is CanvasElement.TextElement    -> x; is CanvasElement.StickerElement -> x
        is CanvasElement.ImageElement   -> x; is CanvasElement.ShapeElement   -> x
    }
    private val CanvasElement.elY: Float get() = when (this) {
        is CanvasElement.TextElement    -> y; is CanvasElement.StickerElement -> y
        is CanvasElement.ImageElement   -> y; is CanvasElement.ShapeElement   -> y
    }
}