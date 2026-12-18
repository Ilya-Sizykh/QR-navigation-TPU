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
                userFullName = "Иванов Сергей",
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
                },
                onSearchClick = {
                    Toast.makeText(this, "Нажат поиск", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
}