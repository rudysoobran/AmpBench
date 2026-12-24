package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [TransistorEntity::class, SavedDesignEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AmpBenchDatabase : RoomDatabase() {
    abstract fun transistorDao(): TransistorDao
    abstract fun savedDesignDao(): SavedDesignDao

    companion object {
        @Volatile
        private var INSTANCE: AmpBenchDatabase? = null

        fun getInstance(context: Context): AmpBenchDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AmpBenchDatabase::class.java,
                    "ampbench.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
