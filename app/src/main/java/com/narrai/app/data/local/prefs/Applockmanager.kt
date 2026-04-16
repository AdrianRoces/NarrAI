package com.narrai.app.data.local.prefs

import android.content.Context
import android.content.SharedPreferences

/**
 * Tracks whether the app should show the PIN screen on next foreground.
 *
 * Flow:
 *  - MainActivity.onStop()  → markBackgrounded()
 *  - MainActivity.onStart() → if isLockedOut() → post lock flag
 *  - NarrAINavHost reads shouldLock state and navigates to Pin
 *  - After successful auth  → clearLock()
 */
class AppLockManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("narrai_applock_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_LOCKED_OUT = "locked_out"
        private const val KEY_BG_TIME    = "backgrounded_at"
        // 2 seconds grace — immediate lock when switching apps
        private const val GRACE_MS       = 2_000L
    }

    fun markBackgrounded() {
        prefs.edit()
            .putBoolean(KEY_LOCKED_OUT, true)
            .putLong(KEY_BG_TIME, System.currentTimeMillis())
            .apply()
    }

    fun isLockedOut(): Boolean {
        if (!prefs.getBoolean(KEY_LOCKED_OUT, false)) return false
        val bgTime = prefs.getLong(KEY_BG_TIME, 0L)
        return (System.currentTimeMillis() - bgTime) >= GRACE_MS
    }

    fun clearLock() {
        prefs.edit()
            .putBoolean(KEY_LOCKED_OUT, false)
            .putLong(KEY_BG_TIME, 0L)
            .apply()
    }
}