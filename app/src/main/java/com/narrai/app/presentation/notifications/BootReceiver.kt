package com.narrai.app.presentation.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.narrai.app.data.local.prefs.ReminderManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Re-schedules the daily reminder after device reboot.
 * AlarmManager alarms don't survive reboots, so this receiver restores them.
 *
 * Add to AndroidManifest.xml inside <application>:
 *
 *   <receiver android:name=".presentation.notifications.BootReceiver"
 *             android:exported="true">
 *     <intent-filter>
 *       <action android:name="android.intent.action.BOOT_COMPLETED"/>
 *     </intent-filter>
 *   </receiver>
 *
 * Add to AndroidManifest.xml top-level permissions:
 *   <uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED"/>
 *   <uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM"/>
 *   <uses-permission android:name="android.permission.POST_NOTIFICATIONS"/>  (API 33+)
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val manager = ReminderManager(context)
        CoroutineScope(Dispatchers.IO).launch {
            val enabled = manager.isDailyReminderEnabled.first()
            if (enabled) {
                val hour   = manager.dailyReminderHour.first()
                val minute = manager.dailyReminderMinute.first()
                ReminderScheduler.scheduleDailyReminder(context, hour, minute)
            }
        }
    }
}