package com.example.bathroommode

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme

class MainActivity : ComponentActivity() {

    private lateinit var controller: BathroomModeController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        controller = BathroomModeController(applicationContext)

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                BathroomModeApp(controller = controller)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::controller.isInitialized) {
            controller.deactivate()
        }
    }
}
