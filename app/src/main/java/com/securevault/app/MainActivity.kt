package com.securevault.app

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.securevault.app.security.KeyStoreManager
import com.securevault.app.security.RootDetector

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 🛑 Root detection
        if (RootDetector.isDeviceRooted()) {
            Toast.makeText(
                this,
                "Rooted device detected! App cannot run.",
                Toast.LENGTH_LONG
            ).show()
            finish()
            return
        }

        // 🔐 Create Keystore Master Key
        KeyStoreManager.createMasterKey()

        startActivity(Intent(this, PinActivity1::class.java))
        finish()
    }
}

