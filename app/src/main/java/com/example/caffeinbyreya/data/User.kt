package com.example.caffeinbyreya.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

object UserRole {
    const val ADMIN = "admin"
    const val PELANGGAN = "pelanggan"
}

@Entity(tableName = "users")
data class User(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nama: String,
    val email: String,
    val password: String,
    @ColumnInfo(defaultValue = "'pelanggan'") val role: String = UserRole.PELANGGAN
)