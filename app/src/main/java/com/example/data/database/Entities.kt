package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.GratitudeCategory
import com.example.domain.model.GratitudeSpecies
import com.example.domain.model.MemoryOrbTheme
import com.example.domain.model.PeaceFlowerVariety

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val dateMillis: Long,
    val orbTheme: String = MemoryOrbTheme.LIGHT_ORB.name,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "gratitude_flowers")
data class GratitudeFlowerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val note: String,
    val species: String = GratitudeSpecies.LAVENDER_SPRIG.name,
    val colorHex: Long = 0xFFA995C9,
    val category: String = GratitudeCategory.APPRECIATION.name,
    val posX: Float = 0.5f,
    val posY: Float = 0.65f,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "letters")
data class LetterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val isDraft: Boolean = true,
    val useHandwriting: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reflections")
data class ReflectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val questionIndex: Int,
    val questionText: String,
    val answer: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "peace_flowers")
data class PeaceFlowerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val variety: String = PeaceFlowerVariety.LAVENDER_FLOWER.name,
    val message: String,
    val isFloatingStar: Boolean = false,
    val posX: Float = 0.5f,
    val posY: Float = 0.72f,
    val createdAt: Long = System.currentTimeMillis(),
    val releasedAt: Long? = null
)
