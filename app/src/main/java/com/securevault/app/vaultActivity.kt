package com.securevault.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.securevault.app.security.AttemptManager
import com.securevault.app.security.SecureDelete
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.Executor

class VaultActivity : AppCompatActivity() {

    private val PICK_FILE_REQUEST = 1
    private lateinit var recyclerView: RecyclerView
    private lateinit var fileList: ArrayList<File>
    private lateinit var secretKey: javax.crypto.SecretKey

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        setContentView(R.layout.activity_vault)

        try {
            secretKey = EncryptionUtils.getOrCreateKey()
        } catch (e: Exception) {
            Toast.makeText(this, "Encryption key error", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        recyclerView = findViewById(R.id.recyclerView)
        val addFileButton = findViewById<FloatingActionButton>(R.id.addFileButton)

        recyclerView.layoutManager = LinearLayoutManager(this)

        loadEncryptedFiles()

        addFileButton.setOnClickListener {
            val intent = Intent(Intent.ACTION_GET_CONTENT)
            intent.type = "*/*"
            intent.addCategory(Intent.CATEGORY_OPENABLE)
            startActivityForResult(intent, PICK_FILE_REQUEST)
        }
    }

    private fun loadEncryptedFiles() {
        fileList = ArrayList()

        filesDir.listFiles()?.forEach { file ->
            if (file.name.endsWith(".enc")) {
                fileList.add(file)
            }
        }

        recyclerView.adapter = VaultAdapter(fileList) { file ->
            showSecurityOptions(file)
        }
    }

    private fun showSecurityOptions(file: File) {
        val options = arrayOf("Use Fingerprint", "Enter PIN")

        AlertDialog.Builder(this)
            .setTitle("Unlock File 🔐")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> authenticateWithBiometric(file)
                    1 -> askPinAndDecrypt(file)
                }
            }
            .show()
    }

    private fun authenticateWithBiometric(file: File) {

        val biometricManager = BiometricManager.from(this)

        if (biometricManager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG
            ) != BiometricManager.BIOMETRIC_SUCCESS
        ) {
            Toast.makeText(this, "Biometric not available", Toast.LENGTH_SHORT).show()
            return
        }

        val executor: Executor = ContextCompat.getMainExecutor(this)

        val biometricPrompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {

                override fun onAuthenticationSucceeded(
                    result: BiometricPrompt.AuthenticationResult
                ) {
                    AttemptManager.resetAttempts(this@VaultActivity)
                    openFile(file)
                }

                override fun onAuthenticationFailed() {
                    handleWrongAttempt(file)
                }

                override fun onAuthenticationError(
                    errorCode: Int,
                    errString: CharSequence
                ) {
                    // User cancelled -> do nothing
                }
            })

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("SecureVault Authentication")
            .setSubtitle("Authenticate to unlock file")
            .setNegativeButtonText("Cancel")
            .build()

        biometricPrompt.authenticate(promptInfo)
    }

    private fun askPinAndDecrypt(file: File) {
        val input = EditText(this)
        input.hint = "Enter Vault PIN"

        AlertDialog.Builder(this)
            .setTitle("Enter PIN 🔐")
            .setView(input)
            .setPositiveButton("Unlock") { _, _ ->

                val enteredPin = input.text.toString().trim()
                val prefs = getSharedPreferences("SecureVaultPrefs", MODE_PRIVATE)
                val savedPin = prefs.getString("USER_PIN", null)

                if (hashPin(enteredPin) == savedPin) {
                    AttemptManager.resetAttempts(this)
                    openFile(file)
                } else {
                    handleWrongAttempt(file)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun handleWrongAttempt(file: File) {
        val attempts = AttemptManager.incrementAttempt(this)

        if (AttemptManager.isMaxReached(this)) {

            SecureDelete.secureDelete(file)
            AttemptManager.resetAttempts(this)

            Toast.makeText(
                this,
                "File destroyed after 3 wrong attempts ❌",
                Toast.LENGTH_LONG
            ).show()

            loadEncryptedFiles()
        } else {
            Toast.makeText(
                this,
                "Wrong attempt ($attempts/3)",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun openFile(file: File) {
        try {
            val encryptedBytes = file.readBytes()
            val decryptedBytes = EncryptionUtils.decrypt(encryptedBytes, secretKey)

            val extension = file.name
                .removeSuffix(".enc")
                .substringAfterLast(".", "dat")

            val tempFile = File(cacheDir, "temp.$extension")
            tempFile.writeBytes(decryptedBytes)

            val uri = FileProvider.getUriForFile(
                this,
                "${packageName}.provider",
                tempFile
            )

            val intent = Intent(Intent.ACTION_VIEW)
            intent.setDataAndType(uri, "*/*")
            intent.flags = Intent.FLAG_GRANT_READ_URI_PERMISSION

            startActivity(intent)

        } catch (e: Exception) {
            Toast.makeText(this, "Decryption failed", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == PICK_FILE_REQUEST && resultCode == RESULT_OK) {
            data?.data?.let { saveFile(it) }
        }
    }

    private fun saveFile(uri: Uri) {
        try {
            val input = contentResolver.openInputStream(uri) ?: return
            val bytes = input.readBytes()
            input.close()

            val encrypted = EncryptionUtils.encrypt(bytes, secretKey)

            val file = File(
                filesDir,
                "vault_${System.currentTimeMillis()}.enc"
            )

            file.writeBytes(encrypted)

            Toast.makeText(this, "File Encrypted 🔐", Toast.LENGTH_SHORT).show()
            loadEncryptedFiles()

        } catch (e: Exception) {
            Toast.makeText(this, "Encryption failed", Toast.LENGTH_SHORT).show()
        }
    }

    private fun hashPin(pin: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(pin.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}