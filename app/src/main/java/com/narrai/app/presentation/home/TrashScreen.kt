package com.narrai.app.presentation.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.narrai.app.data.local.prefs.MoodStyle
import com.narrai.app.data.local.prefs.MoodStyleManager
import com.narrai.app.data.repository.TrashedWork
import com.narrai.app.presentation.editor.components.transformMoodEmoji
import com.narrai.app.ui.theme.DMSerifDisplay
import com.narrai.app.ui.theme.Inter
import com.narrai.app.ui.theme.TextDark
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.max

@Composable
fun TrashScreen(
    navController: NavController,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val context      = LocalContext.current
    val moodStyleManager = remember { MoodStyleManager(context) }
    val currentMoodStyle by moodStyleManager.currentStyle.collectAsState()

    val trashedWorks by viewModel.trashedWorks.collectAsState()

    var showEmptyTrashDialog by remember { mutableStateOf(false) }
    var workForDelete        by remember { mutableStateOf<TrashedWork?>(null) }
    var workForRestore       by remember { mutableStateOf<TrashedWork?>(null) }

    val dateFmt = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .systemBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // ── Top bar ───────────────────────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Box(Modifier.fillMaxWidth(), Alignment.Center) {
                    Image(
                        painter            = painterResource(id = com.narrai.app.R.drawable.narraiword),
                        contentDescription = "NarrAI Word Logo",
                        modifier           = Modifier.width(75.dp).height(27.dp),
                        contentScale       = ContentScale.Fit
                    )
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier              = Modifier.fillMaxWidth(),
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start
                ) {
                    IconButton(
                        onClick  = { navController.popBackStack() },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            Icons.Outlined.ArrowBackIosNew,
                            "Back",
                            tint     = TextDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Trash",
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize   = 22.sp,
                        color      = TextDark
                    )
                }
            }

            // ── Subtitle note (no background, clean) ─────────────────
            Text(
                text       = "Items are automatically deleted after 30 days.",
                fontFamily = Inter,
                fontSize   = 12.sp,
                color      = TextDark.copy(alpha = 0.45f),
                modifier   = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
            )

            // ── Empty Trash button ─────────────────────────────────────
            if (trashedWorks.isNotEmpty()) {
                Row(
                    modifier              = Modifier.fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = { showEmptyTrashDialog = true },
                        colors  = ButtonDefaults.textButtonColors(contentColor = Color(0xFFE53935))
                    ) {
                        Icon(
                            Icons.Outlined.DeleteSweep,
                            contentDescription = "Empty Trash",
                            modifier           = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "Empty Trash",
                            fontFamily = Inter,
                            fontSize   = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            HorizontalDivider(color = Color(0xFFEEEEEE))

            // ── List / empty state ────────────────────────────────────
            if (trashedWorks.isEmpty()) {
                Box(
                    modifier         = Modifier.fillMaxSize().padding(bottom = 80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint               = TextDark.copy(alpha = 0.25f),
                            modifier           = Modifier.size(64.dp)
                        )
                        Text(
                            "Trash is empty",
                            fontFamily = DMSerifDisplay,
                            fontSize   = 20.sp,
                            color      = TextDark.copy(alpha = 0.5f)
                        )
                        Text(
                            "Deleted entries will appear here",
                            fontFamily = Inter,
                            fontSize   = 13.sp,
                            color      = TextDark.copy(alpha = 0.35f)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier        = Modifier.fillMaxSize(),
                    contentPadding  = PaddingValues(
                        start  = 16.dp,
                        top    = 12.dp,
                        end    = 16.dp,
                        bottom = 100.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(trashedWorks, key = { it.originalWork.id }) { trashed ->
                        TrashItemRow(
                            trashed      = trashed,
                            moodStyle    = currentMoodStyle,
                            dateFmt      = dateFmt,
                            onTap        = {
                                navController.navigate(
                                    "work_detail/${trashed.originalWork.id}?readOnly=true"
                                )
                            },
                            onRestore    = { workForRestore = trashed },
                            onDelete     = { workForDelete  = trashed }
                        )
                    }
                }
            }
        }
    }

    // ── Dialogs ───────────────────────────────────────────────────────────

    if (showEmptyTrashDialog) {
        AlertDialog(
            onDismissRequest = { showEmptyTrashDialog = false },
            title = {
                Text("Empty Trash?", fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextDark)
            },
            text = {
                Text(
                    "All ${trashedWorks.size} items will be permanently deleted. This cannot be undone.",
                    fontFamily = Inter,
                    fontSize   = 14.sp,
                    color      = TextDark.copy(alpha = 0.7f)
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.emptyTrash(); showEmptyTrashDialog = false }) {
                    Text("Empty Trash", color = Color(0xFFE53935), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyTrashDialog = false }) { Text("Cancel") }
            },
            containerColor = Color.White,
            shape          = RoundedCornerShape(16.dp)
        )
    }

    workForRestore?.let { trashed ->
        AlertDialog(
            onDismissRequest = { workForRestore = null },
            title = {
                Text("Restore Entry?", fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextDark)
            },
            text = {
                Text(
                    "\"${trashed.originalWork.title}\" will be restored to your gallery.",
                    fontFamily = Inter,
                    fontSize   = 14.sp,
                    color      = TextDark.copy(alpha = 0.7f)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.restoreWork(trashed.originalWork.id)
                    workForRestore = null
                }) {
                    Text("Restore", color = Color(0xFF4CAF7D), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { workForRestore = null }) { Text("Cancel") }
            },
            containerColor = Color.White,
            shape          = RoundedCornerShape(16.dp)
        )
    }

    workForDelete?.let { trashed ->
        AlertDialog(
            onDismissRequest = { workForDelete = null },
            title = {
                Text("Delete Forever?", fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextDark)
            },
            text = {
                Text(
                    "\"${trashed.originalWork.title}\" will be permanently deleted. This cannot be undone.",
                    fontFamily = Inter,
                    fontSize   = 14.sp,
                    color      = TextDark.copy(alpha = 0.7f)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.permanentlyDeleteWork(trashed.originalWork.id)
                    workForDelete = null
                }) {
                    Text("Delete Forever", color = Color(0xFFE53935), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { workForDelete = null }) { Text("Cancel") }
            },
            containerColor = Color.White,
            shape          = RoundedCornerShape(16.dp)
        )
    }
}

// ── Trash item row (CalendarWorkCard style) ───────────────────────────────
@Composable
private fun TrashItemRow(
    trashed:   TrashedWork,
    moodStyle: MoodStyle,
    dateFmt:   SimpleDateFormat,
    onTap:     () -> Unit,
    onRestore: () -> Unit,
    onDelete:  () -> Unit
) {
    val work            = trashed.originalWork
    val displayMood     = if (work.moodEmoji.isNotEmpty()) transformMoodEmoji(work.moodEmoji, moodStyle) else ""
    val deletedDateStr  = dateFmt.format(Date(trashed.deletedAt))

    // Days remaining before auto-delete
    val daysRemaining   = max(
        0,
        30 - ((System.currentTimeMillis() - trashed.deletedAt) / (1000L * 60 * 60 * 24)).toInt()
    )

    Row(
        modifier              = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFF5F5F5))
            .clickable { onTap() }
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment     = Alignment.CenterVertically
    ) {
        // Thumbnail
        Box(
            modifier         = Modifier
                .size(60.dp, 75.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFE8F0EF)),
            contentAlignment = Alignment.Center
        ) {
            if (work.thumbnailPath.isNotEmpty() && File(work.thumbnailPath).exists()) {
                AsyncImage(
                    model              = File(work.thumbnailPath),
                    contentDescription = null,
                    contentScale       = ContentScale.Crop,
                    modifier           = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    Icons.Outlined.Article,
                    contentDescription = null,
                    tint               = TextDark.copy(alpha = 0.3f),
                    modifier           = Modifier.size(28.dp)
                )
            }
        }

        // Info
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            // Title + mood
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (displayMood.isNotEmpty()) {
                    Text(displayMood, fontSize = 14.sp)
                }
                Text(
                    work.title,
                    fontFamily = DMSerifDisplay,
                    fontSize   = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color      = TextDark,
                    maxLines   = 1,
                    overflow   = TextOverflow.Ellipsis,
                    modifier   = Modifier.weight(1f, fill = false)
                )
            }

            Text(
                "Deleted $deletedDateStr",
                fontFamily = Inter,
                fontSize   = 11.sp,
                color      = TextDark.copy(alpha = 0.45f)
            )

            // Days remaining pill
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        if (daysRemaining <= 5) Color(0xFFFFEBEE)
                        else Color(0xFFE8F0EE)
                    )
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    "$daysRemaining ${if (daysRemaining == 1) "day" else "days"} left",
                    fontFamily = Inter,
                    fontSize   = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color      = if (daysRemaining <= 5) Color(0xFFE53935)
                    else Color(0xFF384A47)
                )
            }
        }

        // Action buttons column
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Restore
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE8F5E9))
                    .clickable { onRestore() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.Restore,
                    contentDescription = "Restore",
                    tint               = Color(0xFF4CAF7D),
                    modifier           = Modifier.size(18.dp)
                )
            }
            // Permanent delete
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFFEBEE))
                    .clickable { onDelete() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.DeleteForever,
                    contentDescription = "Delete Forever",
                    tint               = Color(0xFFE53935),
                    modifier           = Modifier.size(18.dp)
                )
            }
        }
    }
}