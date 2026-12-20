package com.example.qrnavigationapp.data

/**
 * Лабораторная работа (методичка) в локальной библиотеке приложения.
 * [url] — прямая ссылка на PDF в университетском хранилище (откуда был отсканирован QR).
 */
data class Lab(
    val id: String,
    val title: String,
    val url: String?,
    val version: String,
    val hasText: Boolean,
    val textVersion: String?
)

/** Сообщение чата с ИИ-помощником. */
data class ChatMessage(
    val role: String, // "user" | "assistant"
    val text: String,
    val ts: Long = System.currentTimeMillis()
)

/** Состояние синхронизации каталога с сервером. */
sealed interface SyncState {
    data object Idle : SyncState
    data object Running : SyncState
    data class Error(val message: String) : SyncState
    data object Success : SyncState
}

/** Человекочитаемое «сколько назад смотрели». */
fun formatAgo(timestampMs: Long): String {
    val diff = System.currentTimeMillis() - timestampMs
    val minute = 60_000L
    val hour = 60 * minute
    val day = 24 * hour
    return when {
        diff < minute -> "только что"
        diff < hour -> {
            val n = (diff / minute).toInt()
            "$n ${plural(n, "минуту", "минуты", "минут")} назад"
        }
        diff < day -> {
            val n = (diff / hour).toInt()
            "$n ${plural(n, "час", "часа", "часов")} назад"
        }
        diff < 30 * day -> {
            val n = (diff / day).toInt()
            "$n ${plural(n, "день", "дня", "дней")} назад"
        }
        else -> {
            val n = (diff / (30 * day)).toInt()
            "$n ${plural(n, "месяц", "месяца", "месяцев")} назад"
        }
    }
}

private fun plural(n: Int, one: String, few: String, many: String): String {
    val mod10 = n % 10
    val mod100 = n % 100
    return when {
        mod10 == 1 && mod100 != 11 -> one
        mod10 in 2..4 && mod100 !in 12..14 -> few
        else -> many
    }
}
