package com.narrai.app.data.local.prefs

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PinManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs: SharedPreferences by lazy {
        context.getSharedPreferences("narrai_pin_prefs", Context.MODE_PRIVATE)
    }

    fun savePin(pin: String) {
        prefs.edit().putString("user_pin", pin).apply()
    }

    fun getPin(): String? {
        return prefs.getString("user_pin", null)
    }

    fun hasPin(): Boolean {
        return prefs.contains("user_pin")
    }

    fun clearPin() {
        prefs.edit().remove("user_pin").apply()
    }
}