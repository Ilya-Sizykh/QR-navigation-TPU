package com.example.qrnavigationapp

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf

/** Ссылка из внешнего мира (камера/сканер), ожидающая открытия в приложении. */
class PendingQr(val raw: String)

class MainActivity : ComponentActivity() {

    private val pendingQr: MutableState<PendingQr?> = mutableStateOf(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingQr.value = pendingFrom(intent)
        enableEdgeToEdge()

        val container = AppContainer(applicationContext)
        setContent {
            QrNavApp(
                container = container,
                pendingQr = pendingQr
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        pendingQr.value = pendingFrom(intent)
    }

    /** qrtpu://lab/{id} либо прямая https-ссылка на .pdf из университетского хранилища. */
    private fun pendingFrom(intent: Intent?): PendingQr? {
        val data = intent?.data ?: return null
        val raw = data.toString()
        return when {
            data.scheme == "qrtpu" && data.host == "lab" -> PendingQr(raw)
            data.scheme == "https" &&
                raw.substringBefore('?').substringBefore('#').endsWith(".pdf", ignoreCase = true) ->
                PendingQr(raw)

            else -> null
        }
    }
}
