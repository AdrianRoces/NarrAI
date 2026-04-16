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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ArrowBackIosNew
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.narrai.app.data.local.prefs.MoodStyleManager
import com.narrai.app.data.local.prefs.MoodStyle
import androidx.compose.runtime.collectAsState
import com.narrai.app.presentation.editor.components.transformMoodEmoji
import com.narrai.app.presentation.editor.model.CanvasWork
import com.narrai.app.ui.theme.DMSerifDisplay
import com.narrai.app.ui.theme.Inter
import com.narrai.app.ui.theme.TextDark
import androidx.compose.runtime.key
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun CalendarScreen(
    navController: NavController,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val moodStyleManager = remember { MoodStyleManager(context) }
    val currentMoodStyle by moodStyleManager.currentStyle.collectAsState()
    val works by viewModel.works.collectAsState()

    val todayCalendar = remember { Calendar.getInstance() }

    var displayedMonth by remember {
        mutableStateOf(Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
        })
    }

    var selectedDate by remember { mutableStateOf(Calendar.getInstance()) }

    val worksByDate = remember(works) {
        works.groupBy { work ->
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                .format(Date(work.createdAt))
        }
    }

    val selectedDateKey = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        .format(selectedDate.time)
    val worksForSelectedDate = worksByDate[selectedDateKey].orEmpty()

    val moodByDate = remember(works, currentMoodStyle) {
        works.groupBy { work ->
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                .format(Date(work.createdAt))
        }.mapValues { (_, dayWorks) ->
            val baseEmoji = dayWorks.firstOrNull()?.moodEmoji?.takeIf { it.isNotEmpty() }
            baseEmoji?.let { emoji -> transformMoodEmoji(emoji, currentMoodStyle) }
        }
    }

    val monthLabel = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(displayedMonth.time)
    val selectedDayLabel = SimpleDateFormat("EEEE, MMM d, yyyy", Locale.getDefault()).format(selectedDate.time)
    val selectedDateMillis = selectedDate.timeInMillis

    // Check if we're viewing the current month
    val isCurrentMonth = displayedMonth.get(Calendar.YEAR) == todayCalendar.get(Calendar.YEAR) &&
            displayedMonth.get(Calendar.MONTH) == todayCalendar.get(Calendar.MONTH)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .systemBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // ── Top bar ────────────────────────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = com.narrai.app.R.drawable.narraiword),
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
                        onClick = { navController.popBackStack() },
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
                        "Calendar",
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = TextDark
                    )
                }
            }

            // ── Calendar section ──────────────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFE8F0EF))
                    .padding(horizontal = 16.dp, vertical = 16.dp)
            ) {
                // Month navigation row with Today button
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left: prev arrow + month label + next arrow
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        IconButton(
                            onClick = {
                                displayedMonth =
                                    (displayedMonth.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Outlined.ChevronLeft, "Previous month", tint = Color(0xFF2196F3))
                        }

                        Text(
                            text = monthLabel,
                            fontFamily = Inter,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = Color(0xFF2196F3)
                        )

                        IconButton(
                            onClick = {
                                displayedMonth =
                                    (displayedMonth.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Outlined.ChevronRight, "Next month", tint = Color(0xFF2196F3))
                        }
                    }

                    // Right: Today button
                    val todayFmt = SimpleDateFormat("d MMM", Locale.getDefault()).format(Date())
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (isCurrentMonth) Color(0xFF2196F3)
                                else Color(0xFF2196F3).copy(alpha = 0.12f)
                            )
                            .clickable {
                                val now = Calendar.getInstance()
                                displayedMonth = now.clone() as Calendar
                                displayedMonth.set(Calendar.DAY_OF_MONTH, 1)
                                selectedDate = now
                            }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Today  $todayFmt",
                            fontFamily = Inter,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isCurrentMonth) Color.White else Color(0xFF2196F3)
                        )
                    }
                }

                CalendarGrid(
                    calendar = displayedMonth,
                    selectedDate = selectedDate,
                    worksByDate = worksByDate,
                    moodByDate = moodByDate,
                    onDateSelected = { day ->
                        selectedDate = Calendar.getInstance().apply {
                            set(
                                displayedMonth.get(Calendar.YEAR),
                                displayedMonth.get(Calendar.MONTH),
                                day
                            )
                        }
                    }
                )
            }

            // ── Selected day header ───────────────────────────────────
            Text(
                text = selectedDayLabel,
                fontFamily = Inter,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = Color(0xFF2196F3),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
            )

            // ── Works for selected day ────────────────────────────────
            if (worksForSelectedDate.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("📝", fontSize = 48.sp)
                        Text(
                            "No entries for this day",
                            fontFamily = Inter,
                            fontSize = 14.sp,
                            color = TextDark.copy(alpha = 0.4f)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 100.dp)
                ) {
                    items(worksForSelectedDate) { work ->
                        key(currentMoodStyle) {
                            CalendarWorkCard(
                                work = work,
                                moodStyle = currentMoodStyle,
                                onClick = {
                                    navController.navigate("work_detail/${work.id}")
                                }
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { navController.navigate("editor?date=$selectedDateMillis") },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp)
                .size(64.dp),
            containerColor = Color(0xFFDDE7FC),
            contentColor = TextDark,
            shape = CircleShape,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp)
        ) {
            Icon(Icons.Outlined.Add, "New Entry for this day", modifier = Modifier.size(32.dp))
        }
    }
}

// ── Calendar grid ─────────────────────────────────────────────────────────
@Composable
private fun CalendarGrid(
    calendar: Calendar,
    selectedDate: Calendar,
    worksByDate: Map<String, List<CanvasWork>>,
    moodByDate: Map<String, String?>,
    onDateSelected: (Int) -> Unit
) {
    val today = Calendar.getInstance()
    val daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOfWeek = calendar.clone() as Calendar
    firstDayOfWeek.set(Calendar.DAY_OF_MONTH, 1)
    val startOffset = firstDayOfWeek.get(Calendar.DAY_OF_WEEK) - 1

    val dayHeaders = listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .padding(8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            dayHeaders.forEach { day ->
                Text(
                    day,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontFamily = Inter,
                    fontSize = 12.sp,
                    color = TextDark.copy(alpha = 0.5f),
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(Modifier.height(4.dp))
        HorizontalDivider(color = Color(0xFFEEEEEE))
        Spacer(Modifier.height(4.dp))

        val totalCells = startOffset + daysInMonth
        val rows = (totalCells + 6) / 7

        for (row in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth().height(52.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (col in 0 until 7) {
                    val cellIndex = row * 7 + col
                    val day = cellIndex - startOffset + 1

                    if (day < 1 || day > daysInMonth) {
                        Spacer(modifier = Modifier.weight(1f))
                    } else {
                        val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(
                            Calendar.getInstance().apply {
                                set(calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), day)
                            }.time
                        )

                        val isToday = today.get(Calendar.YEAR) == calendar.get(Calendar.YEAR) &&
                                today.get(Calendar.MONTH) == calendar.get(Calendar.MONTH) &&
                                today.get(Calendar.DAY_OF_MONTH) == day

                        val isSelected = selectedDate.get(Calendar.YEAR) == calendar.get(Calendar.YEAR) &&
                                selectedDate.get(Calendar.MONTH) == calendar.get(Calendar.MONTH) &&
                                selectedDate.get(Calendar.DAY_OF_MONTH) == day

                        val hasEntries = worksByDate.containsKey(dateKey)
                        val mood = moodByDate[dateKey]

                        CalendarDayCell(
                            day = day,
                            isToday = isToday,
                            isSelected = isSelected,
                            hasEntries = hasEntries,
                            moodEmoji = mood,
                            modifier = Modifier.weight(1f),
                            onClick = { onDateSelected(day) }
                        )
                    }
                }
            }
            if (row < rows - 1) {
                HorizontalDivider(color = Color(0xFFEEEEEE), modifier = Modifier.padding(vertical = 2.dp))
            }
        }
    }
}

// ── Single day cell ───────────────────────────────────────────────────────
@Composable
private fun CalendarDayCell(
    day: Int,
    isToday: Boolean,
    isSelected: Boolean,
    hasEntries: Boolean,
    moodEmoji: String?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier.fillMaxHeight().clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        when {
            moodEmoji != null && hasEntries -> {
                Text(text = moodEmoji, fontSize = 24.sp)
            }
            isToday -> {
                Box(
                    modifier = Modifier.size(32.dp).clip(CircleShape).background(Color.Transparent),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = day.toString(),
                        fontFamily = Inter,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF2196F3),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.clip(CircleShape).background(Color.Transparent).padding(4.dp)
                    )
                    androidx.compose.foundation.Canvas(modifier = Modifier.size(32.dp)) {
                        drawCircle(
                            color = Color(0xFF2196F3),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }
            else -> {
                Text(
                    text = day.toString(),
                    fontFamily = Inter,
                    fontSize = 14.sp,
                    color = if (isSelected) Color(0xFF2196F3) else TextDark.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center,
                    fontWeight = if (hasEntries) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

// ── Work card for selected day ────────────────────────────────────────────
@Composable
private fun CalendarWorkCard(
    work: CanvasWork,
    moodStyle: MoodStyle,
    onClick: () -> Unit
) {
    val transformedMoodEmoji = transformMoodEmoji(work.moodEmoji, moodStyle)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFF5F5F5))
            .clickable { onClick() }
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(60.dp, 75.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFE8F0EF)),
            contentAlignment = Alignment.Center
        ) {
            if (work.thumbnailPath.isNotEmpty() && File(work.thumbnailPath).exists()) {
                AsyncImage(
                    model = File(work.thumbnailPath),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = if (transformedMoodEmoji.isNotEmpty()) transformedMoodEmoji else "📄",
                    fontSize = 24.sp
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = work.title,
                fontFamily = DMSerifDisplay,
                fontSize = 16.sp,
                color = TextDark,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }

        if (transformedMoodEmoji.isNotEmpty()) {
            Text(text = transformedMoodEmoji, fontSize = 28.sp)
        }
    }
}