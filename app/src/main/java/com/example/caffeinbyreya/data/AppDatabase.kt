package com.example.caffeinbyreya.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        User::class,
        Menu::class,
        OrderEntity::class,
        OrderItemEntity::class,
        CartItemEntity::class
    ],
    version = 6,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE orders ADD COLUMN userEmail TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_orders_userEmail ON orders(userEmail)")

                db.execSQL("ALTER TABLE cart_items ADD COLUMN userEmail TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_cart_items_userEmail ON cart_items(userEmail)")

                db.execSQL(
                    """
                    UPDATE orders
                    SET userEmail = COALESCE(
                        (SELECT email FROM users ORDER BY id ASC LIMIT 1),
                        ''
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    UPDATE cart_items
                    SET userEmail = COALESCE(
                        (SELECT email FROM users ORDER BY id ASC LIMIT 1),
                        ''
                    )
                    """.trimIndent()
                )
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "caffein_by_reya_db"
                )
                    .addMigrations(MIGRATION_5_6)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}