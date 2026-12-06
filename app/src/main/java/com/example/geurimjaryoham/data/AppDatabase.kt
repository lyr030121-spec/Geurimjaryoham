package com.example.geurimjaryoham.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [Reference::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun referenceDao(): ReferenceDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null
        fun get(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "references.db"
                ).build().also { INSTANCE = it }
            }
    }
}
