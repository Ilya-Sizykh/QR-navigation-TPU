package com.example.qrnavigationapp

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MainScreen(
                userName = "Сергей",
                onMenuClick = {
                    Toast.makeText(this, "Нажато меню", Toast.LENGTH_SHORT).show()
                },
                onLogoutClick = {
                    Toast.makeText(this, "Нажат выход", Toast.LENGTH_SHORT).show()
                },
                onScanQrClick = {
                    Toast.makeText(this, "Открытие QR-сканера", Toast.LENGTH_SHORT).show()
                },
                onOpenMaterial = { material ->
                    Toast.makeText(this, "Открыть: ${material.title}", Toast.LENGTH_SHORT).show()
                },
                onAiAssistClick = { material ->
                    Toast.makeText(this, "ИИ для: ${material.title}", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
}