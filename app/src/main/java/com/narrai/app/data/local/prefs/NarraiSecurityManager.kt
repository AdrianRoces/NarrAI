package com.narrai.app.data.local.prefs

import android.content.Context
import android.content.SharedPreferences

class NarraiSecurityManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("narrai_security_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_APP_LOCK_ENABLED = "app_lock_enabled"
        private const val KEY_FINGERPRINT_ENABLED = "fingerprint_enabled"
        private const val KEY_SECURITY_QUESTION = "security_question"
        private const val KEY_SECURITY_ANSWER = "security_answer"
    }

    fun isAppLockEnabled(): Boolean = prefs.getBoolean(KEY_APP_LOCK_ENABLED, false)

    fun setAppLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_APP_LOCK_ENABLED, enabled).apply()
    }

    fun isFingerprintEnabled(): Boolean = prefs.getBoolean(KEY_FINGERPRINT_ENABLED, false)

    fun setFingerprintEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_FINGERPRINT_ENABLED, enabled).apply()
    }

    fun getSecurityQuestion(): String = prefs.getString(KEY_SECURITY_QUESTION, "") ?: ""

    fun getSecurityAnswer(): String = prefs.getString(KEY_SECURITY_ANSWER, "") ?: ""

    fun hasSecurityQuestion(): Boolean =
        getSecurityQuestion().isNotEmpty() && getSecurityAnswer().isNotEmpty()

    fun saveSecurityQuestion(question: String, answer: String) {
        prefs.edit()
            .putString(KEY_SECURITY_QUESTION, question)
            .putString(KEY_SECURITY_ANSWER, answer.trim().lowercase())
            .apply()
    }
}