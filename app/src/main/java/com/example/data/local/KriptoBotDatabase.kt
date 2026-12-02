package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SignalHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class KriptoBotDatabase : RoomDatabase() {
    abstract fun signalHistoryDao(): SignalHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: KriptoBotDatabase? = null

        fun getInstance(context: Context): KriptoBotDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KriptoBotDatabase::class.java,
                    "kriptobot_database",
                ).build().also { INSTANCE = it }
            }
    }
}
