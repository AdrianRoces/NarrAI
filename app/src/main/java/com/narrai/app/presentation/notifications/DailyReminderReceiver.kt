package com.narrai.app.presentation.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.narrai.app.MainActivity
import com.narrai.app.R
import com.narrai.app.data.local.prefs.ReminderManager
import java.util.Calendar

class DailyReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val hour   = intent.getIntExtra(EXTRA_HOUR,   8)
        val minute = intent.getIntExtra(EXTRA_MINUTE, 0)

        // Re-schedule for the same time tomorrow so it repeats daily
        ReminderScheduler.scheduleDailyReminder(context, hour, minute)

        showNotification(context)
    }

    private fun showNotification(context: Context) {
        ensureChannelExists(context)

        // Check notification permission on Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) return
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingTap = PendingIntent.getActivity(
            context, 0, tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Read cached streak info (written by DashboardViewModel whenever app is open)
        val reminderManager = ReminderManager(context)
        val streak       = reminderManager.getCurrentStreakSync()
        val totalEntries = reminderManager.getTotalEntriesSync()

        // Pick a contextual message pool based on streak and day-of-week seed
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val (title, body) = buildMessage(streak, totalEntries, dayOfYear)

        // Use the app launcher icon as the large icon if available
        val largeIcon = runCatching {
            BitmapFactory.decodeResource(context.resources, R.mipmap.ic_launcher)
        }.getOrNull()

        // Small icon: use custom ic_notification if it exists, otherwise fall back to system icon
        val smallIconRes = runCatching {
            context.resources.getIdentifier("ic_notification", "drawable", context.packageName)
                .takeIf { it != 0 } ?: android.R.drawable.ic_popup_reminder
        }.getOrDefault(android.R.drawable.ic_popup_reminder)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(smallIconRes)
            .apply { if (largeIcon != null) setLargeIcon(largeIcon) }
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingTap)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    /**
     * Builds a contextual (title, body) pair.
     *
     * Priority:
     *  1. Streak at risk (streak >= 2, today has no entry yet) → urgent streak message
     *  2. Streak milestone (3, 7, 14, 30 days) → celebration
     *  3. New user (< 3 total entries) → encouraging onboarding tone
     *  4. General daily reminder → rotated pool
     *
     * [dayOfYear] seeds the rotation so messages change daily.
     */
    private fun buildMessage(
        streak: Int,
        totalEntries: Int,
        dayOfYear: Int
    ): Pair<String, String> {

        // ── Streak milestone celebration ──────────────────────────────
        if (streak > 0 && isMilestone(streak)) {
            val milestoneMessages = listOf(
                "🔥 $streak-day streak!" to "You've been journaling for $streak days straight! Keep the momentum going.",
                "✨ $streak days in a row!" to "That's incredible consistency. Open NarrAI and keep your streak alive today.",
                "🌟 $streak-day writing streak!" to "Your dedication is showing. Write today's entry to make it ${ streak + 1 }.",
            )
            return milestoneMessages[dayOfYear % milestoneMessages.size]
        }

        // ── Active streak at risk (streak ≥ 2 and no entry today yet) ─
        if (streak >= 2) {
            val streakMessages = listOf(
                "🔥 Keep your $streak-day streak alive!" to
                        "You've written for $streak days in a row. Don't break the chain — open NarrAI now.",
                "⚡ Your $streak-day streak is on the line!" to
                        "Just one entry keeps it going. Tap to write today's journal.",
                "📖 Day ${streak + 1} awaits!" to
                        "You're on a $streak-day roll. Write today to keep your streak growing.",
                "🌿 $streak days of reflection!" to
                        "Your journaling habit is building. Add today's entry to stay on track.",
            )
            return streakMessages[dayOfYear % streakMessages.size]
        }

        // ── New user / first few entries ──────────────────────────────
        if (totalEntries < 3) {
            val newUserMessages = listOf(
                "👋 Welcome to NarrAI!" to
                        "Writing just a few lines a day can change how you see the world. Start today.",
                "📝 Your journal is ready" to
                        "Even a single sentence counts. Open NarrAI and write your first thought.",
                "🌱 Build your journaling habit" to
                        "The best time to write is now. Open NarrAI and get started.",
            )
            return newUserMessages[dayOfYear % newUserMessages.size]
        }

        // ── General daily reminder (default pool) ──────────────────────
        val generalMessages = listOf(
            "NarrAI — Daily Reminder" to
                    "How are you feeling today? Capture your thoughts in your journal.",
            "NarrAI — Time to Write" to
                    "Your journal is waiting. Take a moment to write today's entry.",
            "NarrAI — Today's Entry" to
                    "A new day, a new page. What's on your mind right now?",
            "NarrAI — Reflect & Write" to
                    "Don't let today go unwritten. Open your journal and capture the moment.",
            "NarrAI — Journal Time" to
                    "A few minutes of journaling can clear your mind. Open NarrAI now.",
            "NarrAI — Check In" to
                    "It's time to check in with yourself. Write today's entry in NarrAI.",
            "NarrAI — Your Story" to
                    "Every day is worth writing about. What happened today that's worth remembering?",
        )
        return generalMessages[dayOfYear % generalMessages.size]
    }

    private fun isMilestone(streak: Int): Boolean =
        streak in listOf(3, 7, 14, 21, 30, 60, 90, 100, 365)

    private fun ensureChannelExists(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Daily Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Daily journal reminders from NarrAI"
            }
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID      = "narrai_daily_reminder"
        const val NOTIFICATION_ID = 1001
        const val EXTRA_HOUR      = "extra_hour"
        const val EXTRA_MINUTE    = "extra_minute"
    }
}