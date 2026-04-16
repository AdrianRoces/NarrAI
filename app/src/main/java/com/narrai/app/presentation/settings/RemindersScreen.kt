package com.narrai.app.presentation.settings

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.narrai.app.data.local.prefs.ReminderManager
import com.narrai.app.presentation.notifications.ReminderScheduler
import com.narrai.app.ui.theme.Inter
import com.narrai.app.ui.theme.PrimaryBlue
import com.narrai.app.ui.theme.TextDark
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(navController: NavController) {
    val context = LocalContext.current
    val scope   = rememberCoroutineScope()
    val reminderManager = remember { ReminderManager(context) }

    // Observe persisted state
    val isDailyEnabled by reminderManager.isDailyReminderEnabled.collectAsState(initial = false)
    val savedHour      by reminderManager.dailyReminderHour.collectAsState(initial = 8)
    val savedMinute    by reminderManager.dailyReminderMinute.collectAsState(initial = 0)

    // Time picker dialog state
    var showTimePicker by remember { mutableStateOf(false) }
    val timePickerState = rememberTimePickerState(
        initialHour        = savedHour,
        initialMinute      = savedMinute,
        is24Hour           = false
    )

    // Helper: open system notification settings for this app
    fun openNotificationSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        }
        context.startActivity(intent)
    }

    // Helper: check if we can schedule exact alarms (Android 12+)
    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms()
        } else true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8F8F8))
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
    ) {
        // ── Top bar — exact same layout as SettingsScreen ─────────────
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

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier          = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(
                    imageVector        = Icons.Outlined.ArrowBackIosNew,
                    contentDescription = "Back",
                    tint               = TextDark,
                    modifier           = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text       = "Reminders",
                fontFamily = Inter,
                fontWeight = FontWeight.Bold,
                fontSize   = 22.sp,
                color      = TextDark
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // ── Section 1 – Write a diary reminder ────────────────────────
        SectionLabel(text = "Write a diary reminder")

        ReminderCard {
            ReminderRow(
                icon    = Icons.Outlined.NotificationsActive,
                title   = "Notifications",
                subtitle = "Enable or disable app notifications",
                trailing = {
                    // Tapping the row opens device notification settings
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { openNotificationSettings() }
                            .background(Color(0xFFDDE7FC))
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text       = "Open Settings",
                            fontFamily = Inter,
                            fontSize   = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color      = PrimaryBlue
                        )
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ── Section 2 – Daily reminder ────────────────────────────────
        SectionLabel(text = "Daily reminder")

        ReminderCard {
            // Toggle row
            ReminderRow(
                icon     = Icons.Outlined.Schedule,
                title    = "Remind me daily",
                subtitle = if (isDailyEnabled)
                    "You'll get a nudge at ${formatTime(savedHour, savedMinute)}"
                else
                    "Tap to set a daily journaling reminder",
                trailing = {
                    Switch(
                        checked         = isDailyEnabled,
                        onCheckedChange = { enabled ->
                            scope.launch {
                                if (enabled) {
                                    if (!canScheduleExactAlarms()) {
                                        // On Android 12+ without SCHEDULE_EXACT_ALARM,
                                        // open battery/alarm settings so user can grant it
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                            context.startActivity(
                                                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                            )
                                        }
                                        return@launch
                                    }
                                    reminderManager.setDailyEnabled(true)
                                    ReminderScheduler.scheduleDailyReminder(
                                        context, savedHour, savedMinute
                                    )
                                } else {
                                    reminderManager.setDailyEnabled(false)
                                    ReminderScheduler.cancelDailyReminder(context)
                                }
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor  = Color.White,
                            checkedTrackColor  = PrimaryBlue,
                            uncheckedThumbColor = Color(0xFFBDBDBD),
                            uncheckedTrackColor = Color(0xFFE0E0E0)
                        )
                    )
                }
            )

            // Time selector — visible only when enabled
            if (isDailyEnabled) {
                HorizontalDivider(
                    modifier  = Modifier.padding(horizontal = 16.dp),
                    color     = Color(0xFFEEEEEE),
                    thickness = 0.5.dp
                )
                Row(
                    modifier              = Modifier
                        .fillMaxWidth()
                        .clickable { showTimePicker = true }
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text       = "Reminder time",
                            fontFamily = Inter,
                            fontSize   = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color      = TextDark
                        )
                        Text(
                            text       = "Tap to change",
                            fontFamily = Inter,
                            fontSize   = 12.sp,
                            color      = TextDark.copy(alpha = 0.45f)
                        )
                    }
                    Row(
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text       = formatTime(savedHour, savedMinute),
                            fontFamily = Inter,
                            fontWeight = FontWeight.Bold,
                            fontSize   = 18.sp,
                            color      = PrimaryBlue
                        )
                        Icon(
                            Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            tint               = TextDark.copy(alpha = 0.35f),
                            modifier           = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }

    // ── Time picker dialog ────────────────────────────────────────────
    if (showTimePicker) {
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = {
                Text(
                    "Set reminder time",
                    fontFamily = Inter,
                    fontWeight = FontWeight.Bold,
                    fontSize   = 18.sp,
                    color      = TextDark
                )
            },
            text = {
                Box(
                    modifier         = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val h = timePickerState.hour
                        val m = timePickerState.minute
                        scope.launch {
                            reminderManager.setDailyTime(h, m)
                            // Re-schedule with the new time
                            if (isDailyEnabled) {
                                ReminderScheduler.scheduleDailyReminder(context, h, m)
                            }
                        }
                        showTimePicker = false
                    }
                ) {
                    Text(
                        "Set",
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        color      = PrimaryBlue
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel", fontFamily = Inter, color = TextDark.copy(alpha = 0.6f))
                }
            },
            containerColor = Color.White,
            shape          = RoundedCornerShape(20.dp)
        )
    }
}

// ── Section label ─────────────────────────────────────────────────────────
@Composable
private fun SectionLabel(text: String) {
    Text(
        text       = text,
        fontFamily = Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize   = 13.sp,
        color      = PrimaryBlue,
        modifier   = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
    )
}

// ── Card wrapper ──────────────────────────────────────────────────────────
@Composable
private fun ReminderCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White),
        content  = content
    )
}

// ── Single reminder row ───────────────────────────────────────────────────
@Composable
private fun ReminderRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    trailing: @Composable () -> Unit
) {
    Row(
        modifier              = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier              = Modifier.weight(1f)
        ) {
            Box(
                modifier         = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFF0F4F8)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint               = PrimaryBlue,
                    modifier           = Modifier.size(20.dp)
                )
            }
            Column {
                Text(
                    text       = title,
                    fontFamily = Inter,
                    fontWeight = FontWeight.Medium,
                    fontSize   = 15.sp,
                    color      = TextDark
                )
                Text(
                    text       = subtitle,
                    fontFamily = Inter,
                    fontSize   = 12.sp,
                    color      = TextDark.copy(alpha = 0.5f)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        trailing()
    }
}

// ── Format hour/minute to 12-hour string ─────────────────────────────────
private fun formatTime(hour: Int, minute: Int): String {
    val h   = if (hour == 0) 12 else if (hour > 12) hour - 12 else hour
    val m   = minute.toString().padStart(2, '0')
    val amPm = if (hour < 12) "AM" else "PM"
    return "$h:$m $amPm"
}