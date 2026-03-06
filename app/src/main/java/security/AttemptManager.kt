package com.securevault.app.security

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

object AttemptManager {

    private const val PREF_NAME = "secure_attempt_prefs"
    private const val KEY_ATTEMPTS = "wrong_attempts"
    private const val MAX_ATTEMPTS = 3

    private fun getPrefs(context: Context) =
        EncryptedSharedPreferences.create(
            context,
            PREF_NAME,
            MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build(),
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )

    fun incrementAttempt(context: Context): Int {
        val prefs = getPrefs(context)
        val current = prefs.getInt(KEY_ATTEMPTS, 0) + 1
        prefs.edit().putInt(KEY_ATTEMPTS, current).apply()
        return current
    }

    fun resetAttempts(context: Context) {
        val prefs = getPrefs(context)
        prefs.edit().putInt(KEY_ATTEMPTS, 0).apply()
    }

    fun isMaxReached(context: Context): Boolean {
        val prefs = getPrefs(context)
        return prefs.getInt(KEY_ATTEMPTS, 0) >= MAX_ATTEMPTS
    }
}