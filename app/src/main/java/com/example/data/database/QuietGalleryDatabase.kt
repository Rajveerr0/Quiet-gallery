package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        MemoryEntity::class,
        GratitudeFlowerEntity::class,
        LetterEntity::class,
        ReflectionEntity::class,
        PeaceFlowerEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class QuietGalleryDatabase : RoomDatabase() {
    abstract fun memoryDao(): MemoryDao
    abstract fun gratitudeDao(): GratitudeDao
    abstract fun letterDao(): LetterDao
    abstract fun reflectionDao(): ReflectionDao
    abstract fun peaceFlowerDao(): PeaceFlowerDao

    companion object {
        @Volatile
        private var INSTANCE: QuietGalleryDatabase? = null

        fun getInstance(context: Context): QuietGalleryDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    QuietGalleryDatabase::class.java,
                    "quiet_gallery.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
