package com.example.qrnavigationapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

sealed class AppScreen {
    data object Main : AppScreen()
    data object Search : AppScreen()
    data class Pdf(val title: String) : AppScreen()
    data object Scanner : AppScreen()
    data class AiChat(val fromTitle: String? = null) : AppScreen()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var currentScreen by remember { mutableStateOf<AppScreen>(AppScreen.Main) }
            var isLoggedIn by remember { mutableStateOf(true) }

            BackHandler(enabled = currentScreen !is AppScreen.Main) {
                currentScreen = AppScreen.Main
            }

            val userName = if (isLoggedIn) "Иванов Сергей" else "Гость"

            when (val screen = currentScreen) {
                is AppScreen.Main -> {
                    MainScreen(
                        userFullName = userName,
                        onLogoutClick = { isLoggedIn = !isLoggedIn },
                        onSearchClick = { currentScreen = AppScreen.Search },
                        onScanQrClick = { currentScreen = AppScreen.Scanner },
                        onOpenMaterial = { material ->
                            currentScreen = AppScreen.Pdf(material.title)
                        },
                        onAiAssistClick = { material ->
                            currentScreen = AppScreen.AiChat(material.title)
                        }
                    )
                }

                is AppScreen.Search -> {
                    SearchScreen(
                        userFullName = userName,
                        onNavigateToMain = { currentScreen = AppScreen.Main },
                        onNavigateToAi = { currentScreen = AppScreen.AiChat() },
                        onLogoutClick = { isLoggedIn = !isLoggedIn },
                        onScanQrClick = { currentScreen = AppScreen.Scanner },
                        onOpenMaterial = { material ->
                            currentScreen = AppScreen.Pdf(material.title)
                        },
                        onAiAssistClick = { material ->
                            currentScreen = AppScreen.AiChat(material.title)
                        }
                    )
                }

                is AppScreen.Pdf -> {
                    PdfScreen(
                        title = screen.title,
                        userName = if (isLoggedIn) "Сергей" else "Гость",
                        onBackClick = { currentScreen = AppScreen.Main },
                        onAiAssistClick = {
                            currentScreen = AppScreen.AiChat(screen.title)
                        }
                    )
                }

                is AppScreen.Scanner -> {
                    ScannerScreen(
                        onBackClick = { currentScreen = AppScreen.Main },
                        onQrCaptured = {
                            currentScreen = AppScreen.Pdf("Программирование микроконтроллеров на As...")
                        }
                    )
                }

                is AppScreen.AiChat -> {
                    AiAssistantScreen(
                        userFullName = userName,
                        onNavigateToMain = { currentScreen = AppScreen.Main },
                        onNavigateToSearch = { currentScreen = AppScreen.Search },
                        onLogoutClick = { isLoggedIn = !isLoggedIn }
                    )
                }
            }
        }
    }
}