package com.example.geurimjaryoham.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ReferenceDao {
    @Query("SELECT * FROM `references` ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<Reference>>

    @Query("SELECT * FROM `references` WHERE category = :category ORDER BY addedAt DESC")
    fun observeCategory(category: String): Flow<List<Reference>>

    @Insert
    suspend fun insert(item: Reference): Long

    @Update
    suspend fun update(item: Reference)

    @Delete
    suspend fun delete(item: Reference)
}
