package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ClassifiedSmsEntity::class],
    version = 2,
    exportSchema = false
)
abstract class PayamYarDatabase : RoomDatabase() {
    abstract fun smsDao(): SmsDao

    companion object {
        @Volatile
        private var INSTANCE: PayamYarDatabase? = null

        @Suppress("DEPRECATION")
        fun getInstance(context: Context): PayamYarDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PayamYarDatabase::class.java,
                    "payamyar_sms.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
