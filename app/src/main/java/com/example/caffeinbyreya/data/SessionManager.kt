package com.example.caffeinbyreya.data

import android.content.Context

class SessionManager(context: Context) {
    private val prefs = context.getSharedPreferences("caffein_session", Context.MODE_PRIVATE)

    fun saveSession(nama: String, email: String, role: String = UserRole.PELANGGAN) {
        val normalizedRole = if (role.equals(UserRole.ADMIN, ignoreCase = true)) {
            UserRole.ADMIN
        } else {
            UserRole.PELANGGAN
        }
        prefs.edit()
            .putBoolean("is_logged_in", true)
            .putString("user_nama", nama)
            .putString("user_email", email)
            .putString("user_role", normalizedRole)
            .apply()
    }

    fun saveProfilePhoto(uri: String) {
        prefs.edit().putString("user_photo", uri).apply()
    }

    fun getProfilePhoto(): String = prefs.getString("user_photo", "") ?: ""
    fun isLoggedIn(): Boolean = prefs.getBoolean("is_logged_in", false)
    fun getUserName(): String = prefs.getString("user_nama", "") ?: ""
    fun getUserEmail(): String = prefs.getString("user_email", "") ?: ""
    fun getUserRole(): String = prefs.getString("user_role", UserRole.PELANGGAN) ?: UserRole.PELANGGAN
    fun isAdmin(): Boolean = getUserRole().equals(UserRole.ADMIN, ignoreCase = true)

    fun logout() {
        prefs.edit()
            .putBoolean("is_logged_in", false)
            .remove("user_role")
            .apply()
    }
}