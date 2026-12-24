package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TransistorDao {
    @Query("SELECT * FROM transistors ORDER BY partNumber ASC")
    fun getAllTransistors(): Flow<List<TransistorEntity>>

    @Query("SELECT COUNT(*) FROM transistors")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<TransistorEntity>)
}
