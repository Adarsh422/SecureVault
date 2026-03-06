package com.securevault.app

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import com.securevault.app.security.SessionManager
import java.security.MessageDigest
import java.util.concurrent.Executor

class PinActivity1 : AppCompatActivity() {

    private var attemptCount = 0
    private var isTemporarilyLocked = false
    private var savedPin: String? = null
    private var lockTimer: CountDownTimer? = null
    private var biometricPrompt: BiometricPrompt? = null
    private var biometricShown = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        setContentView(R.layout.activity_pin1)

        val pinEditText = findViewById<EditText>(R.id.etPin)
        val button = findViewById<Button>(R.id.btnSetPin)
        val titleText = findViewById<TextView>(R.id.titleText)

        val prefs = getSharedPreferences("SecureVaultPrefs", MODE_PRIVATE)
        savedPin = prefs.getString("USER_PIN", null)

        if (savedPin != null) {
            titleText.text = "Enter Your PIN 🔐"
            button.text = "Unlock"
        }

        button.setOnClickListener {

            if (isTemporarilyLocked) {
                Toast.makeText(this, "Locked. Try later.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val enteredPin = pinEditText.text.toString().trim()

            if (enteredPin.length != 4) {
                Toast.makeText(this, "Enter 4 digits", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (savedPin == null) {
                val hashed = hashPin(enteredPin)
                prefs.edit().putString("USER_PIN", hashed).apply()
                savedPin = hashed
                openVault()
            } else {
                if (hashPin(enteredPin) == savedPin) {
                    attemptCount = 0
                    openVault()
                } else {
                    attemptCount++
                    Toast.makeText(
                        this,
                        "Wrong PIN ($attemptCount/3)",
                        Toast.LENGTH_SHORT
                    ).show()

                    if (attemptCount >= 3) {
                        lockUser(button)
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()

        // Show biometric only once per activity instance
        if (!biometricShown && savedPin != null && isBiometricAvailable()) {
            biometricShown = true
            showBiometric()
        }
    }

    private fun openVault() {

        // Prevent multiple vault launches
        biometricPrompt?.cancelAuthentication()

        SessionManager.unlock(this)

        val intent = Intent(this, VaultActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)

        finish()
    }

    private fun isBiometricAvailable(): Boolean {
        val manager = BiometricManager.from(this)
        return manager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }

    private fun showBiometric() {

        val executor: Executor = ContextCompat.getMainExecutor(this)

        biometricPrompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {

                override fun onAuthenticationSucceeded(
                    result: BiometricPrompt.AuthenticationResult
                ) {
                    openVault()
                }

                override fun onAuthenticationError(
                    errorCode: Int,
                    errString: CharSequence
                ) {
                    // User cancelled → allow PIN
                }

                override fun onAuthenticationFailed() {
                    // Fingerprint not recognized → do nothing
                }
            })

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock SecureVault")
            .setSubtitle("Authenticate using fingerprint")
            .setNegativeButtonText("Use PIN")
            .build()

        biometricPrompt?.authenticate(promptInfo)
    }

    private fun lockUser(button: Button) {
        isTemporarilyLocked = true
        button.isEnabled = false

        lockTimer = object : CountDownTimer(30000, 1000) {
            override fun onTick(millisUntilFinished: Long) {}
            override fun onFinish() {
                isTemporarilyLocked = false
                attemptCount = 0
                button.isEnabled = true
            }
        }.start()
    }

    private fun hashPin(pin: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(pin.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    override fun onDestroy() {
        super.onDestroy()
        lockTimer?.cancel()
        biometricPrompt?.cancelAuthentication()
    }
}