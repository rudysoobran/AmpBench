package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedDesignDao {
    @Query("SELECT * FROM saved_designs ORDER BY savedAtMillis DESC")
    fun getAllDesigns(): Flow<List<SavedDesignEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDesign(design: SavedDesignEntity): Long

    @Query("DELETE FROM saved_designs WHERE id = :id")
    suspend fun deleteById(id: Long)
}
