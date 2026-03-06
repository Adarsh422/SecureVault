package com.securevault.app.security

import android.content.Context

object SessionManager {

    private const val PREF_NAME = "SecureVaultSession"
    private const val KEY_LOCKED = "is_locked"

    // 🔒 Check if app is locked
    fun isLocked(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_LOCKED, true) // default = locked
    }

    // 🔐 Lock the app
    fun lock(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_LOCKED, true).apply()
    }

    // 🔓 Unlock the app
    fun unlock(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_LOCKED, false).apply()
    }

    // 🔄 Optional: Reset session completely
    fun clearSession(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
    }
}