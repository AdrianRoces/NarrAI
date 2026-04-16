package com.narrai.app.data.local.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.reminderDataStore by preferencesDataStore(name = "narrai_reminders")

class ReminderManager(private val context: Context) {

    companion object {
        private val KEY_DAILY_ENABLED  = booleanPreferencesKey("daily_reminder_enabled")
        private val KEY_DAILY_HOUR     = intPreferencesKey("daily_reminder_hour")
        private val KEY_DAILY_MINUTE   = intPreferencesKey("daily_reminder_minute")
        // Updated by DashboardViewModel so the BroadcastReceiver can read it
        private val KEY_CURRENT_STREAK = intPreferencesKey("current_streak")
        private val KEY_TOTAL_ENTRIES  = intPreferencesKey("total_entries")
    }

    val isDailyReminderEnabled: Flow<Boolean> =
        context.reminderDataStore.data.map { it[KEY_DAILY_ENABLED] ?: false }

    val dailyReminderHour: Flow<Int> =
        context.reminderDataStore.data.map { it[KEY_DAILY_HOUR] ?: 8 }

    val dailyReminderMinute: Flow<Int> =
        context.reminderDataStore.data.map { it[KEY_DAILY_MINUTE] ?: 0 }

    // Synchronous reads for use inside BroadcastReceiver (no coroutine scope available)
    fun getCurrentStreakSync(): Int =
        android.preference.PreferenceManager.getDefaultSharedPreferences(context)
            .getInt("reminder_streak_cache", 0)

    fun getTotalEntriesSync(): Int =
        android.preference.PreferenceManager.getDefaultSharedPreferences(context)
            .getInt("reminder_entries_cache", 0)

    // Called by DashboardViewModel to keep the cache fresh for the receiver
    fun updateStreakCache(currentStreak: Int, totalEntries: Int) {
        android.preference.PreferenceManager.getDefaultSharedPreferences(context)
            .edit()
            .putInt("reminder_streak_cache", currentStreak)
            .putInt("reminder_entries_cache", totalEntries)
            .apply()
    }

    suspend fun setDailyEnabled(enabled: Boolean) {
        context.reminderDataStore.edit { it[KEY_DAILY_ENABLED] = enabled }
    }

    suspend fun setDailyTime(hour: Int, minute: Int) {
        context.reminderDataStore.edit {
            it[KEY_DAILY_HOUR]   = hour
            it[KEY_DAILY_MINUTE] = minute
        }
    }
}