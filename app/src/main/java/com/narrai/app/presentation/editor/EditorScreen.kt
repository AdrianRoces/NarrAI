package com.narrai.app.presentation.editor

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.narrai.app.Screen
import com.narrai.app.presentation.editor.components.*
import com.narrai.app.presentation.editor.model.CanvasConstants
import com.narrai.app.presentation.editor.model.CanvasElement
import com.narrai.app.ui.theme.Inter
import com.narrai.app.ui.theme.TextDark
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.DisposableEffect

@Composable
fun EditorScreen(
    navController: NavController,
    selectedDate: Long = 0L,
    workId: String = "",
    viewModel: EditorViewModel = hiltViewModel()
) {
    val uiState           by viewModel.uiState.collectAsState()
    val snackbarHostState  = remember { SnackbarHostState() }
    val scope              = rememberCoroutineScope()
    val graphicsLayer      = rememberGraphicsLayer()
    val density            = LocalDensity.current
    val lifecycleOwner     = LocalLifecycleOwner.current

    var availableSize by remember { mutableStateOf(IntSize.Zero) }

    // Tracking exact UI bounds for the onboarding Spotlight highlights
    var aiButtonRect by remember { mutableStateOf(Rect.Zero) }
    var toolbarRect by remember { mutableStateOf(Rect.Zero) }

    val imageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? -> uri?.let { viewModel.addImage(it.toString()) } }

    // ── Load work on open ─────────────────────────────────────────────────
    LaunchedEffect(workId) {
        if (workId.isNotEmpty()) {
            viewModel.loadWorkById(workId)
            // After load, restore any in-process SavedStateHandle state
            // (e.g. the user typed something and backgrounded before saving)
            viewModel.restoreCanvasState()
        }
    }

    LaunchedEffect(selectedDate) {
        if (selectedDate > 0L && workId.isEmpty()) viewModel.setSelectedDate(selectedDate)
    }

    LaunchedEffect(uiState.savedWorkId) {
        val id = uiState.savedWorkId
        if (id != null) {
            viewModel.onSaveNavigated()
            navController.navigate("work_detail/$id") {
                popUpTo("editor") { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    // ── Save canvas state when screen goes to background ──────────────────
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                viewModel.saveCanvasState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        snackbarHost   = { SnackbarHost(snackbarHostState) },
        containerColor = Color(0xFFF0EDE8)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // ── Top Bar ────────────────────────────────────────────────────
            Column(modifier = Modifier.fillMaxWidth().background(Color.White)) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter            = painterResource(id = com.narrai.app.R.drawable.narraiword),
                        contentDescription = "NarrAI",
                        modifier           = Modifier.width(75.dp).height(24.dp),
                        contentScale       = ContentScale.Fit
                    )
                }
                Row(
                    modifier              = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Outlined.ArrowBackIosNew, "Back", tint = TextDark, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (uiState.selectedElementId != null) {
                            IconButton(onClick = { viewModel.deleteSelected() }) {
                                Icon(Icons.Outlined.Delete, "Delete", tint = Color(0xFFE53935), modifier = Modifier.size(20.dp))
                            }
                        }
                        IconButton(onClick = { viewModel.undo() }, enabled = uiState.canUndo) {
                            Icon(Icons.AutoMirrored.Outlined.Undo, "Undo",
                                tint     = if (uiState.canUndo) TextDark else TextDark.copy(alpha = 0.3f),
                                modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { viewModel.redo() }, enabled = uiState.canRedo) {
                            Icon(Icons.AutoMirrored.Outlined.Redo, "Redo",
                                tint     = if (uiState.canRedo) TextDark else TextDark.copy(alpha = 0.3f),
                                modifier = Modifier.size(20.dp))
                        }
                        // Pass current workId so AiScreen can load this work's chat history
                        IconButton(
                            onClick = { navController.navigate("ai_chat?workId=${uiState.workId}") },
                            modifier = Modifier.onGloballyPositioned { coords ->
                                aiButtonRect = coords.boundsInRoot()
                            }
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, "AI", tint = TextDark, modifier = Modifier.size(20.dp))
                        }
                        Button(
                            onClick = {
                                scope.launch {
                                    viewModel.deselectAll()
                                    kotlinx.coroutines.delay(80)
                                    val bitmap = runCatching {
                                        graphicsLayer.toImageBitmap().asAndroidBitmap()
                                    }.getOrNull()
                                    viewModel.showSaveDialogWithBitmap(bitmap)
                                }
                            },
                            colors         = ButtonDefaults.buttonColors(containerColor = Color(0xFFDDE7FC)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            if (uiState.isSaving) {
                                CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = TextDark)
                            } else {
                                Text("Save", fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = TextDark)
                            }
                        }
                    }
                }
            }

            // ── Canvas area ────────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .onSizeChanged { availableSize = it },
                contentAlignment = Alignment.Center
            ) {
                if (availableSize != IntSize.Zero) {
                    val scaleX = availableSize.width  / CanvasConstants.WIDTH
                    val scaleY = availableSize.height / CanvasConstants.HEIGHT
                    val scale  = minOf(scaleX, scaleY)

                    val canvasDpW = with(density) { (CanvasConstants.WIDTH  * scale).toDp() }
                    val canvasDpH = with(density) { (CanvasConstants.HEIGHT * scale).toDp() }

                    Box(
                        modifier = Modifier
                            .size(canvasDpW, canvasDpH)
                            .shadow(4.dp, RoundedCornerShape(8.dp))
                            .clip(RoundedCornerShape(8.dp))
                            .background(uiState.theme.backgroundColor)
                            .drawWithContent {
                                graphicsLayer.record { this@drawWithContent.drawContent() }
                                drawLayer(graphicsLayer)
                            }
                    ) {
                        DrawingCanvas(
                            viewModel         = viewModel,
                            elements          = uiState.elements,
                            selectedElementId = uiState.selectedElementId,
                            selectedTool      = uiState.selectedTool,
                            theme             = uiState.theme,
                            displayScale      = scale,
                            onRequestEditText = { id -> viewModel.requestEditText(id) },
                            onRequestCrop     = { id -> viewModel.requestCrop(id) },
                            modifier          = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            // ── Toolbar ───────────────────────────────────────────────────
            EditorToolBar(
                selectedTool   = uiState.selectedTool,
                onToolSelected = { viewModel.selectTool(it) },
                onImagePick    = { imageLauncher.launch("image/*") },
                onThemePick    = { viewModel.showThemePicker() },
                modifier       = Modifier.onGloballyPositioned { coords ->
                    toolbarRect = coords.boundsInRoot()
                }
            )
        }
    }

    // ── Dialogs ───────────────────────────────────────────────────────────
    if (uiState.showAddTextDialog) {
        TextInputDialog(
            existing  = null,
            onConfirm = { text, fontSize, bold, italic, colorArgbLong, fontName, textAlign ->
                viewModel.addText(text, fontSize, bold, italic, colorArgbLong, fontName, textAlign)
            },
            onDismiss = { viewModel.dismissDialogs() }
        )
    }
    if (uiState.showEditTextDialog) {
        val editingEl = uiState.editingTextId?.let { id ->
            uiState.elements.find { it.id == id } as? CanvasElement.TextElement
        }
        if (editingEl != null) {
            TextInputDialog(
                existing  = editingEl,
                onConfirm = { text, fontSize, bold, italic, colorArgbLong, fontName, textAlign ->
                    viewModel.editText(editingEl.id, text, fontSize, bold, italic, colorArgbLong, fontName, textAlign)
                },
                onDismiss = { viewModel.dismissDialogs() }
            )
        }
    }
    if (uiState.showStickerPicker) {
        StickerPickerSheet(onStickerSelected = { viewModel.addSticker(it) }, onDismiss = { viewModel.dismissDialogs() })
    }
    if (uiState.showShapePicker) {
        ShapePickerSheet(
            selectedColor   = argbLongToComposeColor(uiState.shapeColor),
            onShapeSelected = { shape -> viewModel.addShape(shape) },
            onColorSelected = { colorArgbLong -> viewModel.setShapeColorFromLong(colorArgbLong) },
            onDismiss       = { viewModel.dismissDialogs() }
        )
    }
    if (uiState.showThemePicker) {
        ThemePickerSheet(currentTheme = uiState.theme, onThemeSelected = { viewModel.setTheme(it) }, onDismiss = { viewModel.dismissDialogs() })
    }
    if (uiState.showCropDialog) {
        val imageEl = uiState.croppingImageId?.let { id ->
            uiState.elements.find { it.id == id } as? CanvasElement.ImageElement
        }
        if (imageEl != null) {
            ImageCropDialog(
                imageUri     = imageEl.uri,
                initialLeft  = imageEl.cropLeft,  initialTop    = imageEl.cropTop,
                initialRight = imageEl.cropRight, initialBottom = imageEl.cropBottom,
                onConfirm    = { l, t, r, b -> viewModel.applyCrop(imageEl.id, l, t, r, b) },
                onDismiss    = { viewModel.dismissDialogs() }
            )
        }
    }
    if (uiState.showSaveDialog) {
        SaveEntryDialog(
            currentTitle = uiState.workTitle,
            onConfirm    = { title, mood ->
                viewModel.saveWork(
                    bitmap    = uiState.pendingThumbnail,
                    title     = title,
                    moodEmoji = mood?.emoji ?: "",
                    moodLabel = mood?.label ?: ""
                )
            },
            onDismiss    = { viewModel.dismissSaveDialog() }
        )
    }

    // Draw onboarding hints overlay perfectly above everything
    OnboardingHints(
        aiButtonRect = aiButtonRect,
        toolbarRect  = toolbarRect,
        onDone       = { }
    )
}