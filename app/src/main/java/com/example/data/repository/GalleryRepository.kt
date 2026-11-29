package com.example.data.repository

import com.example.data.database.GratitudeFlowerEntity
import com.example.data.database.LetterEntity
import com.example.data.database.MemoryEntity
import com.example.data.database.PeaceFlowerEntity
import com.example.data.database.QuietGalleryDatabase
import com.example.data.database.ReflectionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GalleryRepository(private val db: QuietGalleryDatabase) {

    private val memoryDao = db.memoryDao()
    private val gratitudeDao = db.gratitudeDao()
    private val letterDao = db.letterDao()
    private val reflectionDao = db.reflectionDao()
    private val peaceFlowerDao = db.peaceFlowerDao()

    val memories: Flow<List<MemoryEntity>> = memoryDao.observeAll()
    val gratitudeFlowers: Flow<List<GratitudeFlowerEntity>> = gratitudeDao.observeAll()
    val letters: Flow<List<LetterEntity>> = letterDao.observeAll()
    val reflections: Flow<List<ReflectionEntity>> = reflectionDao.observeAll()
    val peaceFlowers: Flow<List<PeaceFlowerEntity>> = peaceFlowerDao.observeAll()

    // Memories
    suspend fun saveMemory(memory: MemoryEntity): Long {
        return if (memory.id == 0L) memoryDao.insert(memory)
        else {
            memoryDao.update(memory)
            memory.id
        }
    }

    suspend fun deleteMemory(id: Long) = memoryDao.deleteById(id)

    // Gratitude Flowers
    suspend fun plantGratitudeFlower(flower: GratitudeFlowerEntity): Long {
        return if (flower.id == 0L) gratitudeDao.insert(flower)
        else {
            gratitudeDao.update(flower)
            flower.id
        }
    }

    suspend fun deleteGratitudeFlower(id: Long) = gratitudeDao.deleteById(id)

    // Letters
    suspend fun saveLetter(letter: LetterEntity): Long {
        val now = System.currentTimeMillis()
        return if (letter.id == 0L) {
            letterDao.insert(letter.copy(createdAt = now, updatedAt = now))
        } else {
            letterDao.update(letter.copy(updatedAt = now))
            letter.id
        }
    }

    suspend fun deleteLetter(id: Long) = letterDao.deleteById(id)

    // Reflections
    suspend fun saveReflection(reflection: ReflectionEntity): Long {
        val now = System.currentTimeMillis()
        return if (reflection.id == 0L) {
            reflectionDao.insert(reflection.copy(createdAt = now, updatedAt = now))
        } else {
            reflectionDao.update(reflection.copy(updatedAt = now))
            reflection.id
        }
    }

    suspend fun deleteReflection(id: Long) = reflectionDao.deleteById(id)

    // Peace Garden Flowers
    suspend fun plantPeaceFlower(flower: PeaceFlowerEntity): Long {
        return if (flower.id == 0L) peaceFlowerDao.insert(flower)
        else {
            peaceFlowerDao.update(flower)
            flower.id
        }
    }

    suspend fun releasePeaceFlowerToSky(flower: PeaceFlowerEntity) {
        peaceFlowerDao.update(
            flower.copy(
                isFloatingStar = true,
                releasedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deletePeaceFlower(id: Long) = peaceFlowerDao.deleteById(id)

    suspend fun clearAllData() = withContext(Dispatchers.IO) {
        db.clearAllTables()
    }

    suspend fun exportJournalAsText(): String = withContext(Dispatchers.IO) {
        val fmt = SimpleDateFormat("MMM d, yyyy 'at' h:mm a", Locale.getDefault())
        val dateOnlyFmt = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
        val sb = StringBuilder()
        sb.appendLine("THE QUIET GALLERY — PRIVATE JOURNAL EXPORT")
        sb.appendLine("A little garden for everything words cannot hold.")
        sb.appendLine("Exported on ${fmt.format(Date())}")
        sb.appendLine("============================================================")
        sb.appendLine()

        val memoriesSnap = memoryDao.getAllSnapshot()
        sb.appendLine("1. THE MEMORY TREE (${memoriesSnap.size})")
        if (memoriesSnap.isEmpty()) {
            sb.appendLine("   (No memories recorded yet.)")
        } else {
            memoriesSnap.forEach { m ->
                sb.appendLine("   • ${m.title} [${dateOnlyFmt.format(Date(m.dateMillis))}]")
                sb.appendLine("     ${m.description}")
            }
        }
        sb.appendLine()

        val gratitudeSnap = gratitudeDao.getAllSnapshot()
        sb.appendLine("2. THE GARDEN OF GRATITUDE (${gratitudeSnap.size})")
        if (gratitudeSnap.isEmpty()) {
            sb.appendLine("   (No gratitude flowers planted yet.)")
        } else {
            gratitudeSnap.forEach { g ->
                sb.appendLine("   • [${g.category} • ${g.species}] (${fmt.format(Date(g.createdAt))})")
                sb.appendLine("     ${g.note}")
            }
        }
        sb.appendLine()

        val lettersSnap = letterDao.getAllSnapshot()
        sb.appendLine("3. THE LETTER PAVILION (${lettersSnap.size})")
        if (lettersSnap.isEmpty()) {
            sb.appendLine("   (No unsent letters written yet.)")
        } else {
            lettersSnap.forEach { l ->
                val status = if (l.isDraft) "Draft" else "Saved"
                sb.appendLine("   • ${l.title.ifBlank { "Untitled Letter" }} [$status • ${fmt.format(Date(l.updatedAt))}]")
                sb.appendLine("     ${l.body}")
                sb.appendLine()
            }
        }

        val reflectionsSnap = reflectionDao.getAllSnapshot()
        sb.appendLine("4. THE REFLECTION POND (${reflectionsSnap.size})")
        if (reflectionsSnap.isEmpty()) {
            sb.appendLine("   (No reflections recorded yet.)")
        } else {
            reflectionsSnap.forEach { r ->
                sb.appendLine("   • ${r.questionText} (${fmt.format(Date(r.updatedAt))})")
                sb.appendLine("     ${r.answer}")
            }
        }
        sb.appendLine()

        val peaceSnap = peaceFlowerDao.getAllSnapshot()
        sb.appendLine("5. THE GARDEN OF PEACE (${peaceSnap.size})")
        if (peaceSnap.isEmpty()) {
            sb.appendLine("   (No peace flowers planted yet.)")
        } else {
            peaceSnap.forEach { p ->
                val skyNote = if (p.isFloatingStar) "Released to the stars" else "Blooming in garden"
                sb.appendLine("   • ${p.variety} [$skyNote • ${fmt.format(Date(p.createdAt))}]")
                if (p.message.isNotBlank()) {
                    sb.appendLine("     ${p.message}")
                }
            }
        }
        sb.toString()
    }
}
