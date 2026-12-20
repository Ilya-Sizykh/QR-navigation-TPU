package com.example.qrnavigationapp.ai

/**
 * Ключи GigaChat API.
 *
 * Получить: developers.sber.ru → личный кабинет → проект GigaChat API
 * → Настройки API → «Получить ключ» (Authorization Key, строка Base64).
 * У физлиц действует бесплатный пакет токенов (freemium).
 *
 * ⚠️ Authorization Key — секрет: он содержит Client ID + Client Secret.
 * Если репозиторий публичный и ключ утёк — перевыпусти его в кабинете
 * («Получить новый ключ») и обнови строку ниже.
 */
object Secrets {
    const val GIGACHAT_AUTH_KEY: String =
        "MDFhMjkzY2QtMWRjOS03MzkxLThhNGMtY2M3Nzg2OGQ0ZmEzOjhlYmJmNzY1LWEzODItNDBmYy05OGRiLWU5OTA5ZTc0ZDVjNQ=="
}
