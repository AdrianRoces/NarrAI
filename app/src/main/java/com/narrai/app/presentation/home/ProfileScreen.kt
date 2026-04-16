package com.narrai.app.presentation.home

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.narrai.app.R
import com.narrai.app.data.local.prefs.MoodStyle
import com.narrai.app.data.local.prefs.MoodStyleManager
import com.narrai.app.presentation.editor.components.baseMoods
import com.narrai.app.presentation.editor.components.transformMoodEmoji
import com.narrai.app.presentation.editor.model.CanvasWork
import com.narrai.app.ui.theme.Inter
import com.narrai.app.ui.theme.TextDark
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.max

// Simple local storage for profile — no backend needed
object ProfilePrefs {
    var username = "SampleUsername"
    var bio = "Bio bio biot"
    var email = "User@example.com"
    var photoUri: Uri? = null
}

// Mood sentiment order: worst (0) → best (6)
private val moodSentimentOrder = listOf(
    "😡",  // 0 – Angry (worst)
    "😨",  // 1 – Anxious
    "😢",  // 2 – Sad
    "😴",  // 3 – Tired
    "😌",  // 4 – Calm
    "😊",  // 5 – Happy
    "😍",  // 6 – Love (best)
)

// Date range filter options
enum class MoodStatsRange(val label: String, val days: Int) {
    WEEK("Last 7 days", 7),
    MONTH("Last 30 days", 30),
    QUARTER("Last 90 days", 90),
    ALL_TIME("All time", Int.MAX_VALUE)
}

@Composable
fun ProfileScreen(
    navController: NavController,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val works by viewModel.works.collectAsState()
    val streakInfo by viewModel.streakInfo.collectAsState()
    var username by remember { mutableStateOf(ProfilePrefs.username) }
    var bio by remember { mutableStateOf(ProfilePrefs.bio) }
    var email by remember { mutableStateOf(ProfilePrefs.email) }
    var photoUri by remember { mutableStateOf<Uri?>(ProfilePrefs.photoUri) }
    var showEditScreen by remember { mutableStateOf(false) }

    if (showEditScreen) {
        EditProfileScreen(
            username = username,
            bio = bio,
            email = email,
            photoUri = photoUri,
            onSave = { newUsername, newBio, newEmail, newPhoto ->
                username = newUsername
                bio = newBio
                email = newEmail
                photoUri = newPhoto
                ProfilePrefs.username = newUsername
                ProfilePrefs.bio = newBio
                ProfilePrefs.email = newEmail
                ProfilePrefs.photoUri = newPhoto
                showEditScreen = false
            },
            onBack = { showEditScreen = false }
        )
    } else {
        ProfileViewScreen(
            username = username,
            bio = bio,
            photoUri = photoUri,
            works = works,
            streakInfo = streakInfo,
            onEditClick = { showEditScreen = true },
            onBack = { navController.popBackStack() },
            onNavigateToEditor = { dateMillis ->
                navController.navigate("editor?date=$dateMillis")
            }
        )
    }
}

// ── Profile / Journey view ────────────────────────────────────────────────
@Composable
private fun ProfileViewScreen(
    username: String,
    bio: String,
    photoUri: Uri?,
    works: List<CanvasWork>,
    streakInfo: StreakInfo,
    onEditClick: () -> Unit,
    onBack: () -> Unit,
    onNavigateToEditor: (Long) -> Unit
) {
    val context = LocalContext.current
    val streakPrefs = remember { context.getSharedPreferences("streak_milestones", Context.MODE_PRIVATE) }
    var showPopupFor by remember { mutableStateOf<Int?>(null) }

    // Check and trigger celebratory popups for 3, 5, and 7 day streaks
    LaunchedEffect(streakInfo.currentStreak) {
        val current = streakInfo.currentStreak
        val lastCelebrated = streakPrefs.getInt("last_celebrated", 0)

        if (current in listOf(3, 5, 7) && current != lastCelebrated) {
            showPopupFor = current
            streakPrefs.edit().putInt("last_celebrated", current).apply()
            delay(3500) // Auto-dismiss after 3.5 seconds
            showPopupFor = null
        } else if (current < 3) {
            // Reset if they lose the streak so they can earn the celebrations again later
            streakPrefs.edit().putInt("last_celebrated", 0).apply()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .systemBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            // ── Top bar with back button and new "Your Journey" title ──
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.narraiword),
                        contentDescription = "NarrAI Word Logo",
                        modifier = Modifier.width(75.dp).height(27.dp),
                        contentScale = ContentScale.Fit
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ArrowBackIosNew,
                            contentDescription = "Back",
                            tint = TextDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Your Journey",
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = TextDark
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // ── Profile Card (Floating) ──────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .shadow(elevation = 6.dp, shape = RoundedCornerShape(16.dp), spotColor = Color(0x33000000))
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFF5F5F5))
                    .clickable { onEditClick() }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(64.dp).clip(CircleShape).background(Color(0xFFDDE7FC)),
                    contentAlignment = Alignment.Center
                ) {
                    if (photoUri != null) {
                        AsyncImage(
                            model = photoUri,
                            contentDescription = "Profile photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(Icons.Outlined.Person, null, tint = Color(0xFF384A47), modifier = Modifier.size(36.dp))
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = username,
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color(0xFF2196F3)
                    )
                    Text(
                        text = bio,
                        fontFamily = Inter,
                        fontSize = 14.sp,
                        color = TextDark.copy(alpha = 0.6f)
                    )
                }

                Icon(
                    Icons.Outlined.ChevronRight,
                    "Edit",
                    tint = TextDark.copy(alpha = 0.4f),
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(Modifier.height(20.dp))

            // ── Current Streak Widget (Floating) ─────────────────────────
            StreakWidget(
                streakInfo = streakInfo,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .shadow(elevation = 6.dp, shape = RoundedCornerShape(16.dp), spotColor = Color(0x33000000)),
                onDayClick = { dateMillis -> onNavigateToEditor(dateMillis) }
            )

            Spacer(Modifier.height(20.dp))

            // ── Mood Journey Chart (Floating, pixel-perfect alignment) ──
            MoodJourneyChart(
                works = works,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .shadow(elevation = 6.dp, shape = RoundedCornerShape(16.dp), spotColor = Color(0x33000000))
            )

            Spacer(Modifier.height(20.dp))

            // ── Mood Statistics (Floating, pixel-perfect alignment) ─────
            MoodStatsCard(
                works = works,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .shadow(elevation = 6.dp, shape = RoundedCornerShape(16.dp), spotColor = Color(0x33000000))
            )

            Spacer(Modifier.height(32.dp))
        }

        // ── Motivational Streak Popup Overlay ──────────────────────────
        AnimatedVisibility(
            visible = showPopupFor != null,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(tween(300)),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(tween(300)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp)
                .zIndex(10f)
        ) {
            val streakCount = showPopupFor ?: 0
            val msg = when (streakCount) {
                3 -> "🎉 3 Day Streak! You're on fire!"
                5 -> "🔥 5 Days! Amazing consistency!"
                7 -> "🌟 Full Week! You are unstoppable!"
                else -> "🎉 Streak milestone reached!"
            }
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF384A47)),
                elevation = CardDefaults.cardElevation(8.dp),
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                Text(
                    text = msg,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    fontFamily = Inter,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
    }
}

// ── Current Streak Widget ─────────────────────────────────────────────────
@Composable
private fun StreakWidget(
    streakInfo: StreakInfo,
    modifier: Modifier = Modifier,
    onDayClick: (Long) -> Unit
) {
    val today = Calendar.getInstance()
    val weekDays = remember {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
        val days = mutableListOf<Calendar>()
        repeat(7) {
            days.add(cal.clone() as Calendar)
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        days
    }

    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val todayKey = fmt.format(today.time)

    val weekStart = weekDays.first()
    val weekEnd = weekDays.last()
    val weekRangeFormat = SimpleDateFormat("MMM d", Locale.getDefault())
    val weekRangeText = "${weekRangeFormat.format(weekStart.time)} - ${weekRangeFormat.format(weekEnd.time)}"

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFF0F4F8))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Current Streak",
                fontFamily = Inter,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = Color(0xFF2196F3)
            )
            Text(
                weekRangeText,
                fontFamily = Inter,
                fontSize = 12.sp,
                color = TextDark.copy(alpha = 0.5f)
            )
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            weekDays.forEach { dayCal ->
                val dateKey = fmt.format(dayCal.time)
                val isToday = dateKey == todayKey
                val hasEntry = streakInfo.datesWithEntries.contains(dateKey)
                val isFuture = dayCal.after(today) && dateKey != todayKey

                val dayName = SimpleDateFormat("EEE", Locale.getDefault()).format(dayCal.time)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    when {
                        hasEntry -> {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF4CAF7D)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.Check,
                                    contentDescription = "Entry completed",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        isToday -> {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE8F0FE))
                                    .border(2.dp, Color(0xFF2196F3), CircleShape)
                                    .clickable { onDayClick(dayCal.timeInMillis) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.Add,
                                    contentDescription = "Add entry for today",
                                    tint = Color(0xFF2196F3),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        isFuture -> {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE8E8E8)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    SimpleDateFormat("d", Locale.getDefault()).format(dayCal.time),
                                    fontFamily = Inter,
                                    fontSize = 12.sp,
                                    color = TextDark.copy(alpha = 0.3f)
                                )
                            }
                        }
                        else -> {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE8E8E8))
                                    .clickable { onDayClick(dayCal.timeInMillis) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.Add,
                                    contentDescription = "Add entry for this day",
                                    tint = TextDark.copy(alpha = 0.4f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Text(
                        dayName.take(3),
                        fontFamily = Inter,
                        fontSize = 10.sp,
                        color = TextDark.copy(alpha = 0.5f)
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = TextDark.copy(alpha = 0.1f))
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            StreakStatItem(label = "Longest Streak", value = "${streakInfo.longestStreak} days")
            StreakStatItem(label = "Total Days", value = "${streakInfo.totalDays}")
            StreakStatItem(label = "Total Entries", value = "${streakInfo.totalEntries}")
        }
    }
}

@Composable
private fun StreakStatItem(label: String, value: String) {
    Column {
        Text(
            label,
            fontFamily = Inter,
            fontSize = 11.sp,
            color = TextDark.copy(alpha = 0.5f)
        )
        Text(
            value,
            fontFamily = Inter,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = Color(0xFF2196F3)
        )
    }
}

// ── Mood Journey Chart ────────────────────────────────────────────────────
@Composable
private fun MoodJourneyChart(
    works: List<CanvasWork>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val moodStyleManager = remember { MoodStyleManager(context) }
    val currentMoodStyle by moodStyleManager.currentStyle.collectAsState()
    val textMeasurer = rememberTextMeasurer()

    val moodEntries = remember(works) {
        works
            .filter { it.moodEmoji.isNotEmpty() && moodSentimentOrder.contains(it.moodEmoji) }
            .sortedBy { it.createdAt }
            .takeLast(14)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFF0F4F8))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Mood Journey",
                fontFamily = Inter,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = Color(0xFF2196F3)
            )
            Text(
                "Last 14 entries",
                fontFamily = Inter,
                fontSize = 12.sp,
                color = TextDark.copy(alpha = 0.4f)
            )
        }

        Spacer(Modifier.height(8.dp))

        if (moodEntries.size < 2) {
            Box(
                modifier = Modifier.fillMaxWidth().height(140.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (moodEntries.isEmpty()) "📊" else "📈", fontSize = 32.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (moodEntries.isEmpty()) "No mood data yet" else "Add 2+ entries to see trend",
                        fontFamily = Inter,
                        fontSize = 12.sp,
                        color = TextDark.copy(alpha = 0.5f),
                        textAlign = TextAlign.Center
                    )
                    if (moodEntries.size == 1) {
                        Text(
                            "${moodEntries.size}/14 entries",
                            fontFamily = Inter,
                            fontSize = 11.sp,
                            color = TextDark.copy(alpha = 0.4f)
                        )
                    }
                }
            }
        } else {
            val maxScore = (moodSentimentOrder.size - 1).toFloat()
            val lineColor = Color(0xFF2196F3)
            val fillColors = listOf(
                Color(0xFF2196F3).copy(alpha = 0.3f),
                Color(0xFF2196F3).copy(alpha = 0.0f)
            )

            Canvas(
                modifier = Modifier.fillMaxWidth().height(140.dp)
            ) {
                val w = size.width
                val h = size.height
                val padY = 16.dp.toPx()
                val startX = 32.dp.toPx()
                val chartW = w - startX
                val chartH = h - (padY * 2)

                // Perfect pixel alignment for Y-axis emojis directly on the Canvas
                val topY = padY
                val midY = padY + chartH / 2f
                val botY = padY + chartH

                val topMood = moodSentimentOrder.last()
                val midMood = moodSentimentOrder[moodSentimentOrder.size / 2]
                val botMood = moodSentimentOrder.first()

                val emojiStyle = TextStyle(fontSize = 16.sp)
                val topRect = textMeasurer.measure(transformMoodEmoji(topMood, currentMoodStyle), emojiStyle)
                val midRect = textMeasurer.measure(transformMoodEmoji(midMood, currentMoodStyle), emojiStyle)
                val botRect = textMeasurer.measure(transformMoodEmoji(botMood, currentMoodStyle), emojiStyle)

                // Draw text slightly shifted up so the mathematical center aligns with the chart lines
                drawText(textLayoutResult = topRect, topLeft = Offset(0f, topY - topRect.size.height / 2f))
                drawText(textLayoutResult = midRect, topLeft = Offset(0f, midY - midRect.size.height / 2f))
                drawText(textLayoutResult = botRect, topLeft = Offset(0f, botY - botRect.size.height / 2f))

                // Calculate exact points
                val stepX = if (moodEntries.size > 1) chartW / (moodEntries.size - 1).toFloat() else chartW
                val points = moodEntries.mapIndexed { i, entry ->
                    val score = moodSentimentOrder.indexOf(entry.moodEmoji).toFloat()
                    val x = startX + i * stepX
                    val y = padY + chartH * (1f - score / maxScore)
                    Offset(x, y)
                }

                // Draw gradient fill
                val fillPath = Path().apply {
                    moveTo(points.first().x, h)
                    points.forEach { lineTo(it.x, it.y) }
                    lineTo(points.last().x, h)
                    close()
                }
                drawPath(fillPath, brush = Brush.verticalGradient(fillColors, startY = 0f, endY = h))

                // Draw connecting lines
                for (i in 0 until points.size - 1) {
                    drawLine(
                        color = lineColor,
                        start = points[i],
                        end = points[i + 1],
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Draw dots
                points.forEach { pt ->
                    drawCircle(color = Color.White, radius = 5.dp.toPx(), center = pt)
                    drawCircle(
                        color = lineColor,
                        radius = 4.dp.toPx(),
                        center = pt,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }

            val fmt = SimpleDateFormat("MMM d", Locale.getDefault())
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 32.dp, top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(fmt.format(Date(moodEntries.first().createdAt)), fontFamily = Inter, fontSize = 10.sp, color = TextDark.copy(alpha = 0.5f))
                Text(fmt.format(Date(moodEntries.last().createdAt)), fontFamily = Inter, fontSize = 10.sp, color = TextDark.copy(alpha = 0.5f))
            }
        }
    }
}

// ── Mood Stats Card ───────────────────────────────────────────────────────
@Composable
private fun MoodStatsCard(
    works: List<CanvasWork>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val moodStyleManager = remember { MoodStyleManager(context) }
    val currentMoodStyle by moodStyleManager.currentStyle.collectAsState()

    var selectedRange by remember { mutableStateOf(MoodStatsRange.ALL_TIME) }

    val filteredWorks = remember(works, selectedRange) {
        if (selectedRange.days == Int.MAX_VALUE) {
            works
        } else {
            val cutoffDate = System.currentTimeMillis() - (selectedRange.days * 24L * 60L * 60L * 1000L)
            works.filter { it.createdAt >= cutoffDate }
        }
    }

    val moodCounts = baseMoods.map { baseMood ->
        val count = filteredWorks.count { work -> work.moodEmoji == baseMood.emoji }.toFloat()
        baseMood to count
    }
    val maxVal = max(moodCounts.maxOfOrNull { it.second }?.takeIf { it > 0 } ?: 1f, 1f)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFF0F4F8))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Mood Statistics",
                fontFamily = Inter,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = Color(0xFF2196F3)
            )

            var expanded by remember { mutableStateOf(false) }
            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { expanded = true }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        selectedRange.label,
                        fontFamily = Inter,
                        fontSize = 12.sp,
                        color = Color(0xFF2196F3)
                    )
                    Icon(
                        Icons.Outlined.ArrowDropDown,
                        contentDescription = null,
                        tint = Color(0xFF2196F3),
                        modifier = Modifier.size(18.dp)
                    )
                }

                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    MoodStatsRange.values().forEach { range ->
                        DropdownMenuItem(
                            text = { Text(range.label, fontFamily = Inter, fontSize = 13.sp) },
                            onClick = {
                                selectedRange = range
                                expanded = false
                            }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        if (filteredWorks.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().height(120.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("📊", fontSize = 32.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "No data for ${selectedRange.label.lowercase()}",
                        fontFamily = Inter,
                        fontSize = 12.sp,
                        color = TextDark.copy(alpha = 0.5f)
                    )
                }
            }
        } else {
            val barMaxHeightDp = 100.dp

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.Top
            ) {
                // Perfect mathematical alignment for Y-axis labels
                val yMax = maxVal.toInt().coerceAtLeast(1)
                val fractions = listOf(1f, 0.75f, 0.5f, 0.25f, 0f)
                val labels = fractions.map { (yMax * it).toInt() }.distinct().sortedDescending()

                Box(modifier = Modifier.width(28.dp).height(barMaxHeightDp).padding(end = 4.dp)) {
                    labels.forEach { value ->
                        val fraction = value.toFloat() / yMax.toFloat()
                        Text(
                            text = value.toString(),
                            fontFamily = Inter,
                            fontSize = 10.sp,
                            color = TextDark.copy(alpha = 0.5f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                // Shift down by ~7dp (half font height) so text centers exactly on the fraction line
                                .offset(y = -(barMaxHeightDp * fraction) + 7.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(4.dp))

                // Bars chart
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(barMaxHeightDp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        moodCounts.forEach { (baseMood, count) ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier.width(36.dp)
                            ) {
                                val heightFraction = if (maxVal > 0) count / maxVal else 0f

                                if (count > 0) {
                                    Text(
                                        count.toInt().toString(),
                                        fontFamily = Inter,
                                        fontSize = 10.sp,
                                        color = Color(0xFF2196F3),
                                        fontWeight = FontWeight.Medium
                                    )
                                } else {
                                    Spacer(modifier = Modifier.height(12.dp))
                                }

                                Box(
                                    modifier = Modifier
                                        .width(24.dp)
                                        .height((heightFraction * barMaxHeightDp.value).dp.coerceAtLeast(4.dp))
                                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                        .background(Color(0xFF9FA8DA))
                                )
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(start = 20.dp, top = 8.dp), color = TextDark.copy(alpha = 0.2f))

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        moodCounts.forEach { (baseMood, _) ->
                            Text(
                                transformMoodEmoji(baseMood.emoji, currentMoodStyle),
                                fontSize = 20.sp,
                                modifier = Modifier.width(36.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

// ── Edit Details screen ───────────────────────────────────────────────────
@Composable
private fun EditProfileScreen(
    username: String,
    bio: String,
    email: String,
    photoUri: Uri?,
    onSave: (String, String, String, Uri?) -> Unit,
    onBack: () -> Unit
) {
    var editUsername by remember { mutableStateOf(username) }
    var editBio by remember { mutableStateOf(bio) }
    var editEmail by remember { mutableStateOf(email) }
    var editPhotoUri by remember { mutableStateOf(photoUri) }

    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) editPhotoUri = uri
    }

    Box(
        modifier = Modifier.fillMaxSize().background(Color.White).systemBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.narraiword),
                        contentDescription = "NarrAI Word Logo",
                        modifier = Modifier.width(75.dp).height(27.dp),
                        contentScale = ContentScale.Fit
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ArrowBackIosNew,
                            contentDescription = "Back",
                            tint = TextDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Edit Details",
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = TextDark
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Profile photo section
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color(0xFFDDE7FC))
                    .clickable { photoLauncher.launch("image/*") },
                contentAlignment = Alignment.Center
            ) {
                if (editPhotoUri != null) {
                    AsyncImage(model = editPhotoUri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(Icons.Outlined.Person, null, tint = Color(0xFF384A47), modifier = Modifier.size(56.dp))
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFFF0F4F8))
                    .clickable { photoLauncher.launch("image/*") }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text("Change Photo", fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = Color(0xFF2196F3))
                Icon(Icons.Outlined.CameraAlt, null, tint = Color(0xFF2196F3), modifier = Modifier.size(16.dp))
            }

            Spacer(Modifier.height(32.dp))

            // Text fields wrapped in a premium floating card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .shadow(8.dp, RoundedCornerShape(16.dp), spotColor = Color(0x22000000)),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    ProfileEditField(label = "Username", value = editUsername, onValueChange = { editUsername = it })
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), color = Color(0xFFE0E0E0))
                    ProfileEditField(label = "Bio", value = editBio, onValueChange = { editBio = it })
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), color = Color(0xFFE0E0E0))
                    ProfileEditField(label = "Account", value = editEmail, onValueChange = { editEmail = it }, isEmail = true)
                }
            }

            Spacer(Modifier.weight(1f))

            Button(
                onClick = { onSave(editUsername, editBio, editEmail, editPhotoUri) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 24.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF384A47))
            ) {
                Text(
                    "Save Changes",
                    fontFamily = Inter,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp,
                    color = Color.White,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun ProfileEditField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    isEmail: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = label,
            fontFamily = Inter,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = Color(0xFF2196F3),
            modifier = Modifier.width(80.dp)
        )
        Box(modifier = Modifier.weight(1f)) {
            BasicEditField(value = value, onValueChange = onValueChange)
        }
        Icon(
            if (isEmail) Icons.Outlined.MoreVert else Icons.Outlined.Edit,
            null,
            tint = TextDark.copy(alpha = 0.4f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun BasicEditField(value: String, onValueChange: (String) -> Unit) {
    androidx.compose.foundation.text.BasicTextField(
        value = value,
        onValueChange = onValueChange,
        textStyle = androidx.compose.ui.text.TextStyle(
            fontFamily = Inter,
            fontSize = 14.sp,
            color = TextDark
        ),
        modifier = Modifier.fillMaxWidth(),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(TextDark)
    )
}