package com.narrai.app.presentation.home

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.key
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.narrai.app.data.local.prefs.MoodStyle
import com.narrai.app.data.local.prefs.MoodStyleManager
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.narrai.app.presentation.editor.model.CanvasTheme
import com.narrai.app.presentation.editor.model.CanvasWork
import com.narrai.app.presentation.editor.model.CanvasConstants
import com.narrai.app.ui.theme.DMSerifDisplay
import com.narrai.app.ui.theme.Inter
import com.narrai.app.ui.theme.TextDark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

private val AccentGreen = Color(0xFFD8E5E3)

private fun transformMoodEmoji(originalEmoji: String, style: MoodStyle): String = when (style) {
    MoodStyle.PRO_CAT -> when (originalEmoji) {
        "😊" -> "😺"; "😢" -> "😿"; "😡" -> "😾"; "😌" -> "😸"
        "😍" -> "😻"; "😨" -> "🙀"; "😴" -> "😿"; else -> originalEmoji
    }
    MoodStyle.PRO_CHICK -> when (originalEmoji) {
        "😊" -> "🐤"; "😢" -> "🐥"; "😡" -> "🐔"; else -> originalEmoji
    }
    MoodStyle.PRO_SOUL -> when (originalEmoji) {
        "😊" -> "✨"; "😢" -> "💧"; "😡" -> "⚡"; "😌" -> "🌙"
        "😍" -> "💖"; "😨" -> "🌪️"; "😴" -> "💫"; else -> originalEmoji
    }
    else -> originalEmoji
}

@Composable
fun WorkDetailScreen(
    workId: String,
    navController: NavController,
    readOnly: Boolean = false,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val moodStyleManager = remember { MoodStyleManager(context) }
    val currentMoodStyle by moodStyleManager.currentStyle.collectAsState()
    val works by viewModel.works.collectAsStateWithLifecycle()
    val trashedWorks by viewModel.trashedWorks.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { if (works.isEmpty()) viewModel.refreshWorks() }

    val targetWork: CanvasWork? = remember(workId, works, trashedWorks, readOnly) {
        if (readOnly) trashedWorks.find { it.originalWork.id == workId }?.originalWork
        else works.find { it.id == workId }
    }

    val sortedWorks = remember(works) { works.sortedByDescending { it.createdAt } }

    if (targetWork == null && sortedWorks.isEmpty()) {
        Box(Modifier.fillMaxSize().background(Color(0xFFF0EDE8)), Alignment.Center) {
            CircularProgressIndicator(color = Color(0xFF384A47))
        }
        return
    }

    val scope = rememberCoroutineScope()
    val accentColor = Color(0xFF384A47)
    var showDetails by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }

    // READ-ONLY MODE
    if (readOnly) {
        val work = targetWork ?: return

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF0EDE8))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                EdgeToEdgeTopBar(
                    title = "Preview",
                    onBack = { navController.popBackStack() },
                    trailing = null
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(top = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    key(currentMoodStyle) {
                        ThumbnailPage(work = work, moodStyle = currentMoodStyle)
                    }
                }

                Spacer(modifier = Modifier.height(96.dp))
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 32.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .shadow(6.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color(0xFFF0EDE8))
                        .clickable { showDetails = true }
                ) {
                    Icon(Icons.Outlined.Info, "Details", tint = TextDark, modifier = Modifier.size(26.dp))
                }
            }
        }

        if (showDetails) {
            LightDetailsSheet(work = work, moodStyle = currentMoodStyle, onDismiss = { showDetails = false })
        }
        return
    }

    // NORMAL MODE
    if (sortedWorks.isEmpty()) {
        Box(Modifier.fillMaxSize().background(Color(0xFFF0EDE8)), Alignment.Center) {
            CircularProgressIndicator(color = Color(0xFF384A47))
        }
        return
    }

    val startIndex = sortedWorks.indexOfFirst { it.id == workId }.coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = startIndex, pageCount = { sortedWorks.size })
    val currentWork = sortedWorks.getOrNull(pagerState.currentPage) ?: return

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF0EDE8))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            EdgeToEdgeTopBar(
                title = "Journal",
                onBack = { navController.popBackStack() },
                trailing = {
                    IconButton(onClick = { showDelete = true }) {
                        Icon(Icons.Outlined.MoreVert, "Options", tint = TextDark)
                    }
                }
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(top = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    pageSpacing = 14.dp,
                    beyondViewportPageCount = 1
                ) { pageIndex ->
                    key(currentMoodStyle) {
                        ThumbnailPage(work = sortedWorks[pageIndex], moodStyle = currentMoodStyle)
                    }
                }
            }

            Spacer(modifier = Modifier.height(140.dp))
        }

        // Pager dots - moved higher (increased bottom padding to 145.dp)
        if (sortedWorks.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 145.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PagerDots(total = sortedWorks.size, current = pagerState.currentPage)
            }
        }

        // Bottom action bar with elevation on all buttons
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Info button with shadow
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(52.dp)
                    .shadow(6.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color(0xFFF0EDE8))
                    .clickable { showDetails = true }
            ) {
                Icon(Icons.Outlined.Info, "Details", tint = TextDark, modifier = Modifier.size(26.dp))
            }

            // Download button with shadow
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(64.dp)
                    .shadow(8.dp, CircleShape)
                    .clip(CircleShape)
                    .background(AccentGreen)
                    .clickable {
                        if (!downloading) {
                            scope.launch {
                                downloading = true
                                val ok = saveToGallery(context, currentWork)
                                downloading = false
                                Toast.makeText(
                                    context,
                                    if (ok) "✓ Saved to gallery" else "No preview to download yet",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
            ) {
                if (downloading) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp), color = accentColor, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Outlined.Download, "Download", tint = accentColor, modifier = Modifier.size(28.dp))
                }
            }

            // Edit button with shadow
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(52.dp)
                    .shadow(6.dp, CircleShape)
                    .clip(CircleShape)
                    .background(accentColor)
                    .clickable { navController.navigate("editor?workId=${currentWork.id}") }
            ) {
                Icon(Icons.Outlined.Edit, "Edit", tint = Color.White, modifier = Modifier.size(26.dp))
            }
        }
    }

    if (showDetails) {
        LightDetailsSheet(work = currentWork, moodStyle = currentMoodStyle, onDismiss = { showDetails = false })
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Move to Trash?", fontFamily = Inter, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "\"${currentWork.title}\" will be moved to Trash. You can restore it within 30 days.",
                    fontFamily = Inter
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteWork(currentWork.id)
                    navController.popBackStack()
                    showDelete = false
                }) {
                    Text("Move to Trash", color = Color(0xFFE53935), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun EdgeToEdgeTopBar(
    title: String,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)?
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
    ) {
        Spacer(modifier = Modifier.height(40.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = com.narrai.app.R.drawable.narraiword),
                contentDescription = "NarrAI",
                modifier = Modifier.width(75.dp).height(24.dp),
                contentScale = ContentScale.Fit
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.Outlined.ArrowBackIosNew, "Back",
                        tint = TextDark,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    title,
                    fontFamily = Inter,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = TextDark
                )
            }
            trailing?.invoke() ?: Spacer(Modifier.size(48.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF000000).copy(alpha = 0.15f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

@Composable
private fun PagerDots(total: Int, current: Int) {
    val maxDots = 7
    val startDot = when {
        total <= maxDots -> 0
        current < maxDots / 2 -> 0
        current > total - maxDots / 2 - 1 -> total - maxDots
        else -> current - maxDots / 2
    }
    val endDot = minOf(startDot + maxDots, total)
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        (startDot until endDot).forEach { index ->
            val active = index == current
            Box(
                modifier = Modifier
                    .size(if (active) 8.dp else 5.dp)
                    .clip(CircleShape)
                    .background(
                        if (active) Color(0xFF384A47)
                        else Color(0xFF384A47).copy(alpha = 0.35f)
                    )
            )
        }
    }
}

@Composable
private fun ThumbnailPage(work: CanvasWork, moodStyle: MoodStyle) {
    val theme = runCatching { CanvasTheme.valueOf(work.theme) }.getOrDefault(CanvasTheme.GRID_BEIGE)
    val displayMood = if (work.moodEmoji.isNotEmpty()) transformMoodEmoji(work.moodEmoji, moodStyle) else ""
    val dayStr = SimpleDateFormat("d", Locale.getDefault()).format(Date(work.createdAt))

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .aspectRatio(CanvasConstants.ASPECT_RATIO)
                .shadow(8.dp, RoundedCornerShape(12.dp))
                .clip(RoundedCornerShape(12.dp))
                .background(theme.backgroundColor)
        ) {
            if (work.thumbnailPath.isNotEmpty() && File(work.thumbnailPath).exists()) {
                AsyncImage(
                    model = File(work.thumbnailPath),
                    contentDescription = "Canvas snapshot",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(Modifier.fillMaxSize(), Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (displayMood.isNotEmpty()) displayMood else "📄", fontSize = 56.sp)
                        Spacer(Modifier.height(10.dp))
                        Text("No preview yet", fontFamily = Inter, fontSize = 13.sp, color = TextDark.copy(alpha = 0.4f))
                    }
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center
            ) {
                Text(dayStr, fontFamily = DMSerifDisplay, fontSize = 16.sp, color = Color.White, fontWeight = FontWeight.Bold)
            }

            if (displayMood.isNotEmpty()) {
                Text(displayMood, fontSize = 20.sp, modifier = Modifier.align(Alignment.TopStart).padding(8.dp))
            }

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = work.title,
                    fontFamily = Inter,
                    fontSize = 15.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LightDetailsSheet(work: CanvasWork, moodStyle: MoodStyle, onDismiss: () -> Unit) {
    val dateFmt = SimpleDateFormat("MMMM d, yyyy", Locale.getDefault())
    val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())
    val displayMood = if (work.moodEmoji.isNotEmpty()) transformMoodEmoji(work.moodEmoji, moodStyle) else ""

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 36.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text("Entry Details", fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextDark)
                TextButton(onClick = onDismiss) { Text("Done", fontFamily = Inter, color = Color(0xFF384A47)) }
            }
            Spacer(Modifier.height(16.dp))
            LightDetailRow("Title", work.title)
            if (work.moodEmoji.isNotEmpty()) {
                LightDetailRow("Mood", "$displayMood ${work.moodLabel}".trim())
            }
            LightDetailRow("Created", dateFmt.format(Date(work.createdAt)))
            LightDetailRow("Last Edited", "${dateFmt.format(Date(work.updatedAt))} · ${timeFmt.format(Date(work.updatedAt))}")
        }
    }
}

@Composable
private fun LightDetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), Arrangement.SpaceBetween, Alignment.Top) {
        Text(label, fontFamily = Inter, fontSize = 14.sp, color = TextDark.copy(alpha = 0.5f), modifier = Modifier.width(100.dp))
        Text(value, fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = TextDark, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
    }
    HorizontalDivider(color = Color(0xFFEEEEEE), thickness = 0.5.dp)
}

private suspend fun saveToGallery(context: Context, work: CanvasWork): Boolean =
    withContext(Dispatchers.IO) {
        try {
            val file = File(work.thumbnailPath)
            if (!file.exists()) return@withContext false
            val bitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return@withContext false
            val fileName = "${work.title.replace(" ", "_")}_NarrAI_${System.currentTimeMillis()}.png"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/NarrAI")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext false
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
            } else {
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "NarrAI")
                    .also { it.mkdirs() }
                File(dir, fileName).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
            true
        } catch (e: Exception) { false }
    }