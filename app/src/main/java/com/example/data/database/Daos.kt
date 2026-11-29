package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memories ORDER BY dateMillis DESC, createdAt DESC")
    fun observeAll(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories ORDER BY dateMillis DESC")
    suspend fun getAllSnapshot(): List<MemoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(memory: MemoryEntity): Long

    @Update
    suspend fun update(memory: MemoryEntity)

    @Query("DELETE FROM memories WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface GratitudeDao {
    @Query("SELECT * FROM gratitude_flowers ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<GratitudeFlowerEntity>>

    @Query("SELECT * FROM gratitude_flowers ORDER BY createdAt DESC")
    suspend fun getAllSnapshot(): List<GratitudeFlowerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(flower: GratitudeFlowerEntity): Long

    @Update
    suspend fun update(flower: GratitudeFlowerEntity)

    @Query("DELETE FROM gratitude_flowers WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface LetterDao {
    @Query("SELECT * FROM letters ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<LetterEntity>>

    @Query("SELECT * FROM letters ORDER BY updatedAt DESC")
    suspend fun getAllSnapshot(): List<LetterEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(letter: LetterEntity): Long

    @Update
    suspend fun update(letter: LetterEntity)

    @Query("DELETE FROM letters WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ReflectionDao {
    @Query("SELECT * FROM reflections ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ReflectionEntity>>

    @Query("SELECT * FROM reflections ORDER BY updatedAt DESC")
    suspend fun getAllSnapshot(): List<ReflectionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(reflection: ReflectionEntity): Long

    @Update
    suspend fun update(reflection: ReflectionEntity)

    @Query("DELETE FROM reflections WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface PeaceFlowerDao {
    @Query("SELECT * FROM peace_flowers ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<PeaceFlowerEntity>>

    @Query("SELECT * FROM peace_flowers ORDER BY createdAt DESC")
    suspend fun getAllSnapshot(): List<PeaceFlowerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(flower: PeaceFlowerEntity): Long

    @Update
    suspend fun update(flower: PeaceFlowerEntity)

    @Query("DELETE FROM peace_flowers WHERE id = :id")
    suspend fun deleteById(id: Long)
}
