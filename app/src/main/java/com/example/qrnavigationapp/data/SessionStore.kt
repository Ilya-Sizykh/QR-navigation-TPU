package com.example.qrnavigationapp.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject
import java.security.MessageDigest

class SessionStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("qr_session", Context.MODE_PRIVATE)

    val isLoggedIn: Boolean get() = prefs.getBoolean(KEY_LOGGED_IN, false)
    val hasAccount: Boolean get() = accounts().isNotEmpty()
    val userName: String get() = prefs.getString(KEY_NAME, "") ?: ""
    val login: String get() = prefs.getString(KEY_LOGIN, "") ?: ""

    fun register(name: String, login: String, password: String): String? {
        if (name.isBlank() || login.isBlank() || password.isBlank()) return "Заполните все поля"
        val key = login.trim()
        val all = accounts()
        if (all.containsKey(key)) return "Аккаунт с таким логином уже существует"
        all[key] = Account(name.trim(), hash(password))
        saveAccounts(all)
        prefs.edit()
            .putString(KEY_LOGIN, key)
            .putString(KEY_NAME, name.trim())
            .putBoolean(KEY_LOGGED_IN, true)
            .apply()
        return null
    }

    fun signIn(login: String, password: String): String? {
        if (login.isBlank() || password.isBlank()) return "Заполните все поля"
        val key = login.trim()
        val all = accounts()
        val account = all[key] ?: return "Неверный логин или пароль"
        if (account.pass != hash(password)) return "Неверный логин или пароль"
        prefs.edit()
            .putString(KEY_LOGIN, key)
            .putString(KEY_NAME, account.name)
            .putBoolean(KEY_LOGGED_IN, true)
            .apply()
        return null
    }

    fun changePassword(
        login: String,
        oldPassword: String,
        newPassword: String,
        confirmPassword: String
    ): String? {
        if (login.isBlank() || oldPassword.isBlank() || newPassword.isBlank() || confirmPassword.isBlank()) {
            return "Заполните все поля"
        }
        val key = login.trim()
        val all = accounts()
        val account = all[key] ?: return "Аккаунт не найден"
        if (account.pass != hash(oldPassword)) return "Неверный старый пароль"
        if (newPassword != confirmPassword) return "Пароли не совпадают"
        all[key] = Account(account.name, hash(newPassword))
        saveAccounts(all)
        return null
    }

    fun logout() {
        prefs.edit().putBoolean(KEY_LOGGED_IN, false).apply()
    }

    private fun accounts(): MutableMap<String, Account> {
        val raw = prefs.getString(KEY_ACCOUNTS, null)
        if (raw != null) {
            val json = JSONObject(raw)
            val out = mutableMapOf<String, Account>()
            for (key in json.keys()) {
                val item = json.getJSONObject(key)
                out[key] = Account(item.getString("name"), item.getString("pass"))
            }
            return out
        }
        val legacyLogin = prefs.getString(KEY_LOGIN, null)
        if (legacyLogin != null) {
            val legacy = Account(
                prefs.getString(KEY_NAME, "") ?: "",
                prefs.getString(KEY_PASS, "") ?: ""
            )
            val out = mutableMapOf(legacyLogin to legacy)
            saveAccounts(out)
            return out
        }
        return mutableMapOf()
    }

    private fun saveAccounts(all: Map<String, Account>) {
        val json = JSONObject()
        for ((key, account) in all) {
            json.put(key, JSONObject().put("name", account.name).put("pass", account.pass))
        }
        prefs.edit().putString(KEY_ACCOUNTS, json.toString()).apply()
    }

    private fun hash(password: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest((SALT + password).toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private data class Account(val name: String, val pass: String)

    companion object {
        private const val KEY_LOGGED_IN = "logged_in"
        private const val KEY_LOGIN = "login"
        private const val KEY_NAME = "name"
        private const val KEY_PASS = "pass_hash"
        private const val KEY_ACCOUNTS = "accounts"
        private const val SALT = "qrtpu-salt-v1"
    }
}
