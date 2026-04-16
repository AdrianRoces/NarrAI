package com.narrai.app.data.local.prefs

import android.content.Context
import android.util.Log
import androidx.core.content.edit

class NavigationPrefs(private val context: Context) {

    private val prefs = context.getSharedPreferences("navigation_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_LAST_ROUTE = "last_route"
        private const val KEY_WORK_ID = "last_work_id"
        private const val KEY_SELECTED_DATE = "last_selected_date"
    }

    // Save any valid route, while preserving specific arguments for the Editor
    fun saveLastRoute(route: String, workId: String = "", selectedDate: Long = 0L) {
        Log.d("NavigationPrefs", "Saving route - route: $route, workId: $workId, date: $selectedDate")
        prefs.edit {
            putString(KEY_LAST_ROUTE, route)

            if (route.contains("editor")) {
                putString(KEY_WORK_ID, workId)
                putLong(KEY_SELECTED_DATE, selectedDate)
            }
        }
    }

    fun getLastRoute(): String = prefs.getString(KEY_LAST_ROUTE, "") ?: ""
    fun getLastWorkId(): String = prefs.getString(KEY_WORK_ID, "") ?: ""
    fun getLastSelectedDate(): Long = prefs.getLong(KEY_SELECTED_DATE, 0L)

    fun clear() = prefs.edit { clear() }
}