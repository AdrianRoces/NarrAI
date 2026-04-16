package com.narrai.app.presentation.settings

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import com.narrai.app.data.local.prefs.MoodStyle
import com.narrai.app.data.local.prefs.MoodStyleManager
import com.narrai.app.data.local.prefs.NarraiSecurityManager
import com.narrai.app.data.local.prefs.ReminderManager
import androidx.compose.runtime.collectAsState
import androidx.navigation.NavController
import androidx.hilt.navigation.compose.hiltViewModel
import com.narrai.app.Screen
import com.narrai.app.presentation.home.DashboardViewModel
import com.narrai.app.ui.theme.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class SettingItem(
    val icon: ImageVector,
    val label: String,
    val subtitle: String = "",
    val onClick: () -> Unit = {}
)

@Composable
fun SettingsScreen(navController: NavController) {
    val context = LocalContext.current
    val moodStyleManager = remember { MoodStyleManager(context) }
    val currentMoodStyle by moodStyleManager.currentStyle.collectAsState()
    val securityManager = remember { NarraiSecurityManager(context) }
    val reminderManager = remember { ReminderManager(context) }

    val viewModel: DashboardViewModel = hiltViewModel()
    val trashedWorks by viewModel.trashedWorks.collectAsState()
    val trashCount = trashedWorks.size

    // Observe reminder state so subtitle stays live
    val isDailyEnabled by reminderManager.isDailyReminderEnabled.collectAsState(initial = false)
    val reminderHour   by reminderManager.dailyReminderHour.collectAsState(initial = 8)
    val reminderMinute by reminderManager.dailyReminderMinute.collectAsState(initial = 0)

    val reminderSubtitle = if (isDailyEnabled) {
        val h    = if (reminderHour == 0) 12 else if (reminderHour > 12) reminderHour - 12 else reminderHour
        val m    = reminderMinute.toString().padStart(2, '0')
        val amPm = if (reminderHour < 12) "AM" else "PM"
        "Daily at $h:$m $amPm"
    } else {
        "Off"
    }

    var selectedMoodStyle by remember { mutableStateOf(currentMoodStyle) }
    var showMoodStyleDialog by remember { mutableStateOf(false) }

    val dateFormats = listOf("MM/dd/yyyy", "dd/MM/yyyy", "yyyy/MM/dd", "dd MMM yyyy", "MMM dd, yyyy")
    val timeFormats = listOf("12-Hour (AM/PM)", "24-Hour")

    var selectedDateFormat by remember { mutableStateOf("dd MMM yyyy") }
    var selectedTimeFormat by remember {
        mutableStateOf(
            if (DateFormat.is24HourFormat(context)) "24-Hour" else "12-Hour (AM/PM)"
        )
    }

    var showDateFormatDialog by remember { mutableStateOf(false) }
    var showTimeFormatDialog by remember { mutableStateOf(false) }

    val formattedDate = remember(selectedDateFormat) {
        try {
            LocalDate.now().format(DateTimeFormatter.ofPattern(selectedDateFormat))
        } catch (e: Exception) {
            LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
        }
    }

    val generalItems = listOf(
        SettingItem(
            icon     = Icons.Outlined.Mood,
            label    = "Mood Style",
            subtitle = currentMoodStyle.displayName,
            onClick  = { showMoodStyleDialog = true }
        ),
        SettingItem(Icons.Outlined.EmojiEmotions, "Stickers"),
        SettingItem(Icons.Outlined.Palette, "Theme"),
        SettingItem(
            icon     = Icons.Outlined.Lock,
            label    = "Security",
            subtitle = if (securityManager.isAppLockEnabled()) "App lock is on" else "App lock is off",
            onClick  = { navController.navigate(Screen.Security.route) }
        ),
        SettingItem(
            icon     = Icons.Outlined.Delete,
            label    = "Trash",
            subtitle = if (trashCount > 0) "$trashCount items" else "Empty",
            onClick  = { navController.navigate(Screen.Trash.route) }
        ),
        SettingItem(Icons.Outlined.CloudSync, "Backup & Restore"),
        SettingItem(Icons.Outlined.FileUpload, "Export & Import"),
        // ── Notifications now navigates to RemindersScreen ──
        SettingItem(
            icon     = Icons.Outlined.Notifications,
            label    = "Reminders",
            subtitle = reminderSubtitle,
            onClick  = { navController.navigate(Screen.Reminders.route) }
        ),
        SettingItem(Icons.Outlined.Language, "Language"),
    )

    // ── Mood Style Dialog ─────────────────────────────────────────────
    if (showMoodStyleDialog) {
        AlertDialog(
            onDismissRequest = { showMoodStyleDialog = false },
            title = {
                Text("Mood Style", fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextDark)
            },
            text = {
                Column {
                    val moodStyles = listOf(
                        MoodStyle.NORMAL   to "😊",
                        MoodStyle.PRO_CAT  to "🐱",
                        MoodStyle.PRO_CHICK to "🐥",
                        MoodStyle.PRO_SOUL to "✨"
                    )
                    moodStyles.forEach { (style, emoji) ->
                        val isSelected = selectedMoodStyle == style
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedMoodStyle = style
                                    moodStyleManager.setMoodStyle(style)
                                    showMoodStyleDialog = false
                                }
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            verticalAlignment     = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment     = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(emoji, fontSize = 24.sp)
                                Text(
                                    style.displayName,
                                    fontFamily = Inter,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    fontSize   = 15.sp,
                                    color      = TextDark
                                )
                            }
                            if (isSelected) {
                                Icon(Icons.Outlined.CheckCircle, "Selected", tint = PrimaryBlue, modifier = Modifier.size(20.dp))
                            }
                        }
                        if (style != moodStyles.last().first) HorizontalDivider(color = Color(0xFFEEEEEE))
                    }
                }
            },
            confirmButton  = {},
            dismissButton  = {
                TextButton(onClick = { showMoodStyleDialog = false }) {
                    Text("Cancel", fontFamily = Inter, color = PrimaryBlue)
                }
            },
            containerColor = Color.White,
            shape          = MaterialTheme.shapes.large
        )
    }

    // ── Date Format Dialog ─────────────────────────────────────────────
    if (showDateFormatDialog) {
        AlertDialog(
            onDismissRequest = { showDateFormatDialog = false },
            title = {
                Text("Date Format", fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextDark)
            },
            text = {
                Column {
                    dateFormats.forEach { format ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedDateFormat = format; showDateFormatDialog = false }
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            verticalAlignment     = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(format, fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 15.sp, color = TextDark)
                                Text(
                                    try { LocalDate.now().format(DateTimeFormatter.ofPattern(format)) } catch (e: Exception) { "" },
                                    fontFamily = Inter, fontSize = 13.sp, color = TextGray
                                )
                            }
                            if (selectedDateFormat == format) {
                                Icon(Icons.Outlined.CheckCircle, "Selected", tint = PrimaryBlue, modifier = Modifier.size(20.dp))
                            }
                        }
                        if (format != dateFormats.last()) HorizontalDivider(color = Color(0xFFEEEEEE))
                    }
                }
            },
            confirmButton  = {},
            dismissButton  = {
                TextButton(onClick = { showDateFormatDialog = false }) {
                    Text("Cancel", fontFamily = Inter, color = PrimaryBlue)
                }
            },
            containerColor = Color.White,
            shape          = MaterialTheme.shapes.large
        )
    }

    // ── Time Format Dialog ─────────────────────────────────────────────
    if (showTimeFormatDialog) {
        AlertDialog(
            onDismissRequest = { showTimeFormatDialog = false },
            title = {
                Text("Time Format", fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextDark)
            },
            text = {
                Column {
                    timeFormats.forEach { format ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedTimeFormat = format; showTimeFormatDialog = false }
                                .padding(vertical = 14.dp, horizontal = 8.dp),
                            verticalAlignment     = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(format, fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 15.sp, color = TextDark)
                            if (selectedTimeFormat == format) {
                                Icon(Icons.Outlined.CheckCircle, "Selected", tint = PrimaryBlue, modifier = Modifier.size(20.dp))
                            }
                        }
                        if (format != timeFormats.last()) HorizontalDivider(color = Color(0xFFEEEEEE))
                    }
                }
            },
            confirmButton  = {},
            dismissButton  = {
                TextButton(onClick = { showTimeFormatDialog = false }) {
                    Text("Cancel", fontFamily = Inter, color = PrimaryBlue)
                }
            },
            containerColor = Color.White,
            shape          = MaterialTheme.shapes.large
        )
    }

    // ── Main Content ───────────────────────────────────────────────────
    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
    ) {
        Box(
            modifier         = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter            = painterResource(id = com.narrai.app.R.drawable.narraiword),
                contentDescription = "NarrAI Word Logo",
                modifier           = Modifier.width(75.dp).height(27.dp),
                contentScale       = ContentScale.Fit
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier          = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.Outlined.ArrowBackIosNew, "Back", tint = TextDark, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text("Settings", fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = TextDark)
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            "General",
            fontFamily = Inter,
            fontWeight = FontWeight.SemiBold,
            fontSize   = 15.sp,
            color      = PrimaryBlue,
            modifier   = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
        )

        generalItems.forEach { item -> SettingsRow(item = item) }

        HorizontalDivider(
            modifier  = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            color     = Color(0xFFE0E0E0),
            thickness = 1.dp
        )

        Text(
            "Time Options",
            fontFamily = Inter,
            fontWeight = FontWeight.SemiBold,
            fontSize   = 15.sp,
            color      = PrimaryBlue,
            modifier   = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
        )

        SettingsRow(
            item = SettingItem(
                icon     = Icons.Outlined.CalendarMonth,
                label    = "Date Format",
                subtitle = formattedDate,
                onClick  = { showDateFormatDialog = true }
            )
        )

        SettingsRow(
            item = SettingItem(
                icon     = Icons.Outlined.Schedule,
                label    = "Time Format",
                subtitle = selectedTimeFormat,
                onClick  = { showTimeFormatDialog = true }
            )
        )

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun SettingsRow(item: SettingItem) {
    Row(
        modifier          = Modifier
            .fillMaxWidth()
            .clickable { item.onClick() }
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(item.icon, item.label, tint = TextDark, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(20.dp))
        Column {
            Text(item.label, fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 16.sp, color = TextDark)
            if (item.subtitle.isNotEmpty()) {
                Text(item.subtitle, fontFamily = Inter, fontSize = 13.sp, color = TextGray)
            }
        }
    }
}