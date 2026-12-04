package com.example.caffeinbyreya.data

import android.content.Context
import java.util.Locale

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

    private fun getProfilePhotoKey(): String? {
        val normalizedEmail = getUserEmail().trim().lowercase(Locale.ROOT)
        return if (normalizedEmail.isEmpty()) null else "user_photo_$normalizedEmail"
    }

    fun saveProfilePhoto(uri: String) {
        val key = getProfilePhotoKey() ?: return
        prefs.edit()
            .remove("user_photo")
            .putString(key, uri)
            .apply()
    }

    fun getProfilePhoto(): String {
        if (prefs.contains("user_photo")) {
            prefs.edit().remove("user_photo").apply()
        }
        val key = getProfilePhotoKey() ?: return ""
        return prefs.getString(key, "") ?: ""
    }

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