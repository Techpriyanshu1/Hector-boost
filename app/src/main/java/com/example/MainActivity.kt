package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.hector.devicemanager.HectorApplication
import com.hector.devicemanager.ui.HectorAppShell

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as HectorApplication).container
        setContent {
            HectorAppShell(container = container)
        }
    }
}
