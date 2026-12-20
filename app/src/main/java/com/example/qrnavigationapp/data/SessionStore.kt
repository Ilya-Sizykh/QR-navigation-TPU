package com.example.qrnavigationapp.data

import android.content.Context
import android.content.SharedPreferences
import java.security.MessageDigest

/**
 * Локальная авторизация: регистрация/вход на устройстве и хранение сессии.
 */
class SessionStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("qr_session", Context.MODE_PRIVATE)

    val isLoggedIn: Boolean get() = prefs.getBoolean(KEY_LOGGED_IN, false)
    val hasAccount: Boolean get() = prefs.contains(KEY_LOGIN)
    val userName: String get() = prefs.getString(KEY_NAME, "") ?: ""
    val login: String get() = prefs.getString(KEY_LOGIN, "") ?: ""

    /** null — успех, иначе текст ошибки для пользователя. */
    fun register(name: String, login: String, password: String): String? {
        if (name.isBlank() || login.isBlank() || password.isBlank()) return "Заполните все поля"
        if (prefs.contains(KEY_LOGIN)) return "Аккаунт уже создан — войдите"
        prefs.edit()
            .putString(KEY_LOGIN, login.trim())
            .putString(KEY_NAME, name.trim())
            .putString(KEY_PASS, hash(password))
            .putBoolean(KEY_LOGGED_IN, true)
            .apply()
        return null
    }

    /** null — успех, иначе текст ошибки для пользователя. */
    fun signIn(login: String, password: String): String? {
        if (login.isBlank() || password.isBlank()) return "Заполните все поля"
        val stored = prefs.getString(KEY_LOGIN, null) ?: return "Сначала зарегистрируйтесь"
        if (stored != login.trim()) return "Неверный логин или пароль"
        val storedPass = prefs.getString(KEY_PASS, "") ?: ""
        if (storedPass != hash(password)) return "Неверный логин или пароль"
        prefs.edit().putBoolean(KEY_LOGGED_IN, true).apply()
        return null
    }

    fun logout() {
        prefs.edit().putBoolean(KEY_LOGGED_IN, false).apply()
    }

    private fun hash(password: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest((SALT + password).toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val KEY_LOGGED_IN = "logged_in"
        private const val KEY_LOGIN = "login"
        private const val KEY_NAME = "name"
        private const val KEY_PASS = "pass_hash"
        private const val SALT = "qrtpu-salt-v1"
    }
}
