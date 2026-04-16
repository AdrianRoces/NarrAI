package com.narrai.app.presentation.ai

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.narrai.app.data.local.prefs.MoodStyleManager
import com.narrai.app.ui.theme.Inter
import com.narrai.app.ui.theme.TextDark
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@Composable
fun shimmerBrush(): Brush {
    val shimmerColors = listOf(
        Color(0xFFE8E0DA),
        Color(0xFFF5F0EC),
        Color(0xFFE8E0DA),
    )
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_translate"
    )
    return Brush.linearGradient(
        colors = shimmerColors,
        start = Offset(translateAnim - 300f, 0f),
        end = Offset(translateAnim, 0f)
    )
}

@Composable
fun ChatSkeletonLoading() {
    val brush = shimmerBrush()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        repeat(4) { index ->
            val isAi = index % 2 == 0
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = if (isAi) Arrangement.Start else Arrangement.End
            ) {
                if (isAi) {
                    Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(brush))
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Column(
                    horizontalAlignment = if (isAi) Alignment.Start else Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(if (isAi) (200 + index * 15).dp else (160 + index * 10).dp)
                            .height(if (isAi) 80.dp else 40.dp)
                            .clip(
                                if (isAi) RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
                                else RoundedCornerShape(topStart = 16.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
                            )
                            .background(brush)
                    )
                }
            }
        }
    }
}

object UriSerializer : KSerializer<Uri?> {
    override val descriptor = PrimitiveSerialDescriptor("Uri", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: Uri?) {
        encoder.encodeString(value?.toString() ?: "")
    }
    override fun deserialize(decoder: Decoder): Uri? {
        val string = decoder.decodeString()
        return if (string.isEmpty()) null else Uri.parse(string)
    }
}

@Serializable
data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val type: MessageType,
    val text: String = "",
    @Serializable(with = UriSerializer::class)
    val imageUri: Uri? = null,
    val fileName: String = "",
    val fileSize: String = ""
)

@Serializable
enum class MessageType { USER_IMAGE, USER_TEXT, AI_TEXT }

private val BubbleGreen = Color(0xFFD8E5E3)

@Composable
fun AiScreen(
    navController: NavController,
    workId: String = "",
    viewModel: AiViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val moodStyleManager = remember { MoodStyleManager(context) }
    val currentMoodStyle by moodStyleManager.currentStyle.collectAsState()

    LaunchedEffect(Unit) { viewModel.initialize(context) }

    var isLoadingHistory by remember { mutableStateOf(workId.isNotEmpty()) }

    LaunchedEffect(workId) {
        if (workId.isNotEmpty()) {
            isLoadingHistory = true
            viewModel.loadChatHistoryForWork(workId)
            isLoadingHistory = false
        }
    }

    val isGenerating by viewModel.isGenerating.collectAsState()
    val detectedMood  by viewModel.detectedMood.collectAsState()
    val messages      by viewModel.messages.collectAsState()

    var selectedMood      by remember { mutableStateOf<Mood?>(null) }
    var showMoodPicker    by remember { mutableStateOf(false) }
    var inputText         by remember { mutableStateOf("") }
    var pendingImageUri   by remember { mutableStateOf<Uri?>(null) }
    var pendingImageBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var pendingFileName   by remember { mutableStateOf("") }
    var pendingFileSize   by remember { mutableStateOf("") }

    var editingMessageId by remember { mutableStateOf<String?>(null) }
    var editingText      by remember { mutableStateOf("") }
    var showEditWarningFor by remember { mutableStateOf<String?>(null) }
    var pendingEditText  by remember { mutableStateOf("") }

    var showImageDialog  by remember { mutableStateOf(false) }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }

    val listState = rememberLazyListState()
    val showStepGuide = messages.isEmpty() && !isGenerating && !isLoadingHistory

    // Combined detection logic: Debounced to avoid stuttering while typing
    LaunchedEffect(inputText, pendingImageUri, selectedMood) {
        if (selectedMood == null && !isGenerating && (inputText.isNotBlank() || pendingImageBitmap != null)) {
            delay(600) // Debounce typing to prevent excessive processing
            viewModel.detectCombinedMood(inputText, pendingImageBitmap)
        }
    }

    LaunchedEffect(detectedMood) {
        if (detectedMood != null && selectedMood == null) {
            val matchingMood = moods.find { it.label == detectedMood }
            if (matchingMood != null) {
                selectedMood = matchingMood
                android.widget.Toast.makeText(context, "Detected mood: $detectedMood", android.widget.Toast.LENGTH_SHORT).show()
            }
            viewModel.clearDetectedMood()
        }
    }

    LaunchedEffect(messages.size, isGenerating) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    val imageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val cursor = context.contentResolver.query(uri, null, null, null, null)
            var name = "image.jpg"; var size = ""
            cursor?.use {
                if (it.moveToFirst()) {
                    val ni = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    val si = it.getColumnIndex(android.provider.OpenableColumns.SIZE)
                    if (ni >= 0) name = it.getString(ni) ?: name
                    if (si >= 0) {
                        val b = it.getLong(si)
                        size = when {
                            b >= 1_048_576 -> "%.1f MB".format(b / 1_048_576.0)
                            b >= 1_024     -> "%.1f KB".format(b / 1_024.0)
                            else           -> "$b B"
                        }
                    }
                }
            }
            val ext = name.substringAfterLast(".", "").uppercase()
            pendingImageUri    = uri
            pendingImageBitmap = BitmapFactory.decodeStream(context.contentResolver.openInputStream(uri))
            pendingFileName    = name
            pendingFileSize    = "$ext  $size"
        }
    }

    if (showEditWarningFor != null) {
        AlertDialog(
            onDismissRequest = { showEditWarningFor = null },
            title = { Text("Update Message?", fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
            text = {
                Text(
                    "Updating an older message will permanently delete all the messages below it to restart the conversation from this point. Do you want to proceed?",
                    fontFamily = Inter,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.editAndRegenerate(showEditWarningFor!!, pendingEditText, selectedMood?.label, context)
                        editingMessageId = null
                        showEditWarningFor = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Update & Regenerate", fontFamily = Inter, color = Color.White, fontSize = 14.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditWarningFor = null }) {
                    Text("Cancel", fontFamily = Inter, color = TextDark, fontSize = 14.sp)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(16.dp)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8F6F3))
            .systemBarsPadding()
            .imePadding()
    ) {

        // ── Top bar ───────────────────────────────────────────────────────────
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color.White,
            shadowElevation = 6.dp
        ) {
            var showClearDialog by remember { mutableStateOf(false) }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(Icons.Outlined.ArrowBackIosNew, "Back", tint = TextDark, modifier = Modifier.size(20.dp))
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Narra", fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextDark)
                    Text("Your personal journal companion", fontFamily = Inter, fontSize = 11.sp, color = TextDark.copy(alpha = 0.45f))
                }

                Row {
                    IconButton(onClick = { showClearDialog = true }) {
                        Icon(Icons.Outlined.Delete, "Clear chat", tint = TextDark.copy(alpha = 0.6f), modifier = Modifier.size(20.dp))
                    }
                    MoodButton(selectedMood = selectedMood, currentMoodStyle = currentMoodStyle) { showMoodPicker = true }
                }
            }

            if (showClearDialog) {
                AlertDialog(
                    onDismissRequest = { showClearDialog = false },
                    title = { Text("Clear entire chat?", fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                    text = { Text("This will permanently delete all conversation history for this entry.", fontFamily = Inter, fontSize = 14.sp) },
                    confirmButton = {
                        Button(
                            onClick = {
                                viewModel.clearChat()
                                selectedMood = null; inputText = ""; pendingImageUri = null
                                showClearDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935)),
                            shape = RoundedCornerShape(8.dp)
                        ) { Text("Yes, clear everything", fontFamily = Inter, color = Color.White, fontSize = 14.sp) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showClearDialog = false }) { Text("Cancel", fontFamily = Inter, color = TextDark, fontSize = 14.sp) }
                    },
                    containerColor = Color.White,
                    shape = RoundedCornerShape(16.dp)
                )
            }
        }

        if (isLoadingHistory) {
            ChatSkeletonLoading()
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                if (showStepGuide) { item { StepGuideSection() } }

                items(messages, key = { it.id }) { message ->
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn(tween(300)) + slideInVertically(tween(300)) { it / 4 }
                    ) {
                        when (message.type) {
                            MessageType.USER_IMAGE, MessageType.USER_TEXT -> {
                                if (editingMessageId == message.id) {
                                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                                        OutlinedTextField(
                                            value = editingText,
                                            onValueChange = { editingText = it },
                                            modifier = Modifier.fillMaxWidth(0.85f),
                                            shape = RoundedCornerShape(16.dp),
                                            textStyle = TextStyle(fontFamily = Inter, fontSize = 14.sp, color = TextDark),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = Color(0xFF384A47),
                                                unfocusedBorderColor = TextDark.copy(alpha = 0.2f),
                                                focusedContainerColor = BubbleGreen, unfocusedContainerColor = BubbleGreen
                                            ),
                                            maxLines = 6
                                        )
                                        Row(modifier = Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            TextButton(onClick = { editingMessageId = null }) {
                                                Text("Cancel", fontFamily = Inter, fontSize = 12.sp, color = TextDark.copy(alpha = 0.5f))
                                            }
                                            Button(
                                                onClick = {
                                                    if (editingText.isNotBlank()) {
                                                        val isLastUserMsg = messages.lastOrNull { it.type != MessageType.AI_TEXT }?.id == message.id
                                                        if (isLastUserMsg || messages.last().id == message.id) {
                                                            viewModel.editAndRegenerate(message.id, editingText, selectedMood?.label, context)
                                                            editingMessageId = null
                                                        } else {
                                                            showEditWarningFor = message.id
                                                            pendingEditText = editingText
                                                        }
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF384A47)),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                            ) { Text("Save & Regenerate", fontFamily = Inter, fontSize = 12.sp, color = Color.White) }
                                        }
                                    }
                                } else {
                                    LocalUserTextBubble(
                                        message = message,
                                        onCopy = { clipboardManager.setText(AnnotatedString(message.text)) },
                                        onEdit = { editingMessageId = message.id; editingText = message.text },
                                        onImageClick = { selectedImageUri = message.imageUri; showImageDialog = true }
                                    )
                                }
                            }

                            MessageType.AI_TEXT -> {
                                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
                                    LocalAiTextBubble(
                                        text = message.text,
                                        onCopy = { clipboardManager.setText(AnnotatedString(message.text)) }
                                    )
                                    Button(
                                        onClick = {
                                            navController.previousBackStackEntry?.savedStateHandle?.set("generated_text", message.text)
                                            navController.popBackStack()
                                        },
                                        modifier = Modifier.padding(top = 6.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF384A47)),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Icon(Icons.Outlined.Edit, null, modifier = Modifier.size(14.dp), tint = Color.White)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Add to Canvas", fontFamily = Inter, fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }
                    }
                }

                if (isGenerating) {
                    item {
                        Row(modifier = Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(30.dp).clip(CircleShape).background(Color(0xFF384A47)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(15.dp))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Narra is writing...", fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = TextDark)
                                LinearProgressIndicator(modifier = Modifier.width(130.dp).padding(top = 4.dp).clip(RoundedCornerShape(4.dp)), color = Color(0xFF384A47), trackColor = BubbleGreen)
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = pendingImageUri != null) {
            Row(
                modifier = Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).background(BubbleGreen).clickable {
                    selectedImageUri = pendingImageUri
                    showImageDialog = true
                }) {
                    AsyncImage(model = pendingImageUri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(pendingFileName, fontFamily = Inter, fontSize = 12.sp, color = TextDark, maxLines = 1)
                    Text(pendingFileSize, fontFamily = Inter, fontSize = 10.sp, color = TextDark.copy(alpha = 0.5f))
                }
                IconButton(onClick = { pendingImageUri = null; pendingImageBitmap = null; viewModel.clearDetectedMood() }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Outlined.Close, null, tint = TextDark, modifier = Modifier.size(16.dp))
                }
            }
        }

        LocalChatInputBar(
            text = inputText,
            onTextChange = { inputText = it },
            onAttachClick = { imageLauncher.launch("image/*") },
            onSend = {
                // Intercept sending if absolutely no input is given
                if (inputText.isBlank() && pendingImageUri == null && selectedMood == null) {
                    android.widget.Toast.makeText(context, "Please share a thought, a photo, or pick a mood first! 😊", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    viewModel.generateNarrative(selectedMood?.label, inputText, pendingImageBitmap, pendingImageUri, pendingFileName)
                    inputText = ""; pendingImageUri = null; pendingImageBitmap = null
                }
            }
        )
    }

    if (showMoodPicker) {
        MoodPicker(
            selectedMood = selectedMood,
            onMoodSelected = { selectedMood = it; showMoodPicker = false },
            onDismiss = { showMoodPicker = false },
            moodStyle = currentMoodStyle
        )
    }

    if (showImageDialog && selectedImageUri != null) {
        Dialog(onDismissRequest = { showImageDialog = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.92f)).clickable { showImageDialog = false }) {
                AsyncImage(model = selectedImageUri, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(24.dp))
                IconButton(onClick = { showImageDialog = false }, modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)) {
                    Icon(Icons.Outlined.Close, "Close", tint = Color.White, modifier = Modifier.size(28.dp))
                }
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────────────────────
// ISOLATED LOCAL COMPONENTS
// ──────────────────────────────────────────────────────────────────────────────

@Composable
private fun LocalUserTextBubble(
    message: ChatMessage,
    modifier: Modifier = Modifier,
    onCopy: () -> Unit = {},
    onEdit: () -> Unit = {},
    onImageClick: () -> Unit = {}
) {
    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
        if (message.type == MessageType.USER_IMAGE && message.imageUri != null) {
            Box(
                modifier = Modifier
                    .size(150.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFE8F0EF))
                    .clickable { onImageClick() }
            ) {
                AsyncImage(model = message.imageUri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            Spacer(modifier = Modifier.height(6.dp))
        }

        if (message.text.isNotBlank()) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp, 4.dp, 16.dp, 16.dp))
                    .background(BubbleGreen)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .widthIn(max = 280.dp)
            ) {
                Text(message.text, fontFamily = Inter, fontSize = 14.sp, color = TextDark, lineHeight = 20.sp)
            }

            Row(
                modifier = Modifier.padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { onEdit() }.padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(Icons.Outlined.Edit, "Edit", tint = TextDark.copy(alpha = 0.4f), modifier = Modifier.size(12.dp))
                    Text("Edit", fontFamily = Inter, fontSize = 11.sp, color = TextDark.copy(alpha = 0.4f))
                }
                Row(
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { onCopy() }.padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(Icons.Outlined.ContentCopy, "Copy", tint = TextDark.copy(alpha = 0.4f), modifier = Modifier.size(12.dp))
                    Text("Copy", fontFamily = Inter, fontSize = 11.sp, color = TextDark.copy(alpha = 0.4f))
                }
            }
        }
    }
}

@Composable
private fun LocalAiTextBubble(
    text: String,
    modifier: Modifier = Modifier,
    onCopy: () -> Unit = {}
) {
    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(bottom = 4.dp)) {
            Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(Color(0xFF384A47)), contentAlignment = Alignment.Center) {
                Text("✦", fontSize = 8.sp, color = Color.White)
            }
            Text("Narra", fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = Color(0xFF384A47).copy(alpha = 0.7f))
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp, 16.dp, 16.dp, 16.dp))
                .background(Color.White)
                .border(1.dp, Color(0xFFE8E4DE), RoundedCornerShape(4.dp, 16.dp, 16.dp, 16.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .widthIn(max = 300.dp)
        ) {
            Text(text, fontFamily = Inter, fontSize = 14.sp, color = TextDark, lineHeight = 22.sp)
        }

        Row(
            modifier = Modifier.padding(top = 4.dp).clip(RoundedCornerShape(6.dp)).clickable { onCopy() }.padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(Icons.Outlined.ContentCopy, "Copy", tint = TextDark.copy(alpha = 0.4f), modifier = Modifier.size(12.dp))
            Text("Copy", fontFamily = Inter, fontSize = 11.sp, color = TextDark.copy(alpha = 0.4f))
        }
    }
}

@Composable
private fun LocalChatInputBar(
    text: String,
    onTextChange: (String) -> Unit,
    onAttachClick: () -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color(0xFFD8E5E3),
        shadowElevation = 8.dp,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Icon restored to left side, and changed back to Image icon
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.7f))
                    .clickable { onAttachClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Image, "Attach", tint = Color(0xFF384A47), modifier = Modifier.size(20.dp))
            }

            OutlinedTextField(
                value = text,
                onValueChange = onTextChange,
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text("Tell me more about this moment...", fontSize = 13.sp, fontFamily = Inter, color = TextDark.copy(alpha = 0.4f))
                },
                textStyle = TextStyle(fontFamily = Inter, fontSize = 14.sp, color = TextDark),
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF384A47),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.6f),
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                ),
                singleLine = false,
                maxLines = 5,
                minLines = 1
            )

            FloatingActionButton(
                onClick = onSend,
                modifier = Modifier.size(46.dp),
                containerColor = Color(0xFF384A47),
                shape = CircleShape,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 2.dp)
            ) {
                Icon(Icons.Outlined.Send, "Send", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
}

// ── Step guide ────────────────────────────────────────────────────────────────
@Composable
private fun StepGuideSection() {
    Column(
        modifier            = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            "How Narra works",
            fontFamily = Inter,
            fontWeight = FontWeight.Bold,
            fontSize   = 13.sp,
            color      = TextDark.copy(alpha = 0.5f),
            modifier   = Modifier.padding(bottom = 2.dp)
        )

        StepGuideItem(
            step  = "1",
            title = "Pick your mood",
            desc  = "Tap the emoji top-right to set your mood — or upload a photo and Narra will detect it automatically.",
            color = Color(0xFFDDE7FC)
        )

        StepGuideItem(
            step  = "2",
            title = "Add a photo (optional)",
            desc  = "Photos help Narra write richer entries. For best results, use a photo that captures the actual moment. Narra only writes from what's visible.",
            color = Color(0xFFD8E5E3)
        )

        StepGuideItem(
            step  = "3",
            title = "Add context or just send",
            desc  = "Type any extra details, or send with just a photo. The more context you share, the better the entry.",
            color = Color(0xFFF0EDE8)
        )

        StepGuideItem(
            step  = "4",
            title = "Refine your entry",
            desc  = "Ask Narra to adjust length, change tone, translate to another language, or add more emotion. Narra remembers your full conversation.",
            color = Color(0xFFEDE7F0)
        )

        StepGuideItem(
            step  = "5",
            title = "Add to your canvas",
            desc  = "Happy with the entry? Tap 'Add to Canvas' to drop it right into your editor.",
            color = Color(0xFFE8F0EF)
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            shape  = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0))
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    "💡 Tip:",
                    fontFamily = Inter,
                    fontWeight = FontWeight.Bold,
                    fontSize   = 12.sp,
                    color      = Color(0xFFE65100)
                )
                Text(
                    "Narra writes only from what you share — your photo and your words. The more you give, the more personal and accurate your entry will be.",
                    fontFamily  = Inter,
                    fontSize    = 11.sp,
                    color       = Color(0xFFE65100).copy(alpha = 0.8f),
                    lineHeight  = 16.sp
                )
            }
        }
    }
}

@Composable
fun StepGuideItem(step: String, title: String, desc: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.6f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment     = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier         = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(Color(0xFF384A47)),
            contentAlignment = Alignment.Center
        ) {
            Text(step, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
        }
        Column {
            Text(title, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = TextDark)
            Text(desc, fontFamily = Inter, fontSize = 12.sp, color = TextDark.copy(alpha = 0.6f), lineHeight = 17.sp)
        }
    }
}