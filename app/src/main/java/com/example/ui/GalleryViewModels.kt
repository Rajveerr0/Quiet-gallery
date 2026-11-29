package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.CompanionAction
import com.example.ai.QuietCompanionService
import com.example.ai.QuietCompanionState
import com.example.data.database.GratitudeFlowerEntity
import com.example.data.database.LetterEntity
import com.example.data.database.MemoryEntity
import com.example.data.database.PeaceFlowerEntity
import com.example.data.database.ReflectionEntity
import com.example.data.preferences.GardenPreferencesRepository
import com.example.data.preferences.GardenSettings
import com.example.data.repository.GalleryRepository
import com.example.domain.model.GardenAtmosphere
import com.example.domain.model.GratitudeCategory
import com.example.domain.model.GratitudeSpecies
import com.example.domain.model.MemoryOrbTheme
import com.example.domain.model.MoonStyle
import com.example.domain.model.ParticleQuality
import com.example.domain.model.PeaceFlowerVariety
import com.example.domain.model.ReflectionPrompts
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SanctuaryCounts(
    val memories: Int = 0,
    val gratitude: Int = 0,
    val letters: Int = 0,
    val reflections: Int = 0,
    val peaceBlooms: Int = 0,
    val peaceStars: Int = 0
)

class MainGardenViewModel(
    private val repository: GalleryRepository,
    private val preferences: GardenPreferencesRepository
) : ViewModel() {

    val settings: StateFlow<GardenSettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GardenSettings())

    val counts: StateFlow<SanctuaryCounts> = combine(
        repository.memories,
        repository.gratitudeFlowers,
        repository.letters,
        repository.reflections,
        repository.peaceFlowers
    ) { mem, grat, let, ref, peace ->
        SanctuaryCounts(
            memories = mem.size,
            gratitude = grat.size,
            letters = let.size,
            reflections = ref.size,
            peaceBlooms = peace.count { !it.isFloatingStar },
            peaceStars = peace.count { it.isFloatingStar }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SanctuaryCounts())

    fun setAtmosphere(atmosphere: GardenAtmosphere) = viewModelScope.launch {
        preferences.setAtmosphere(atmosphere)
    }

    fun setMoonStyle(moonStyle: MoonStyle) = viewModelScope.launch {
        preferences.setMoonStyle(moonStyle)
    }

    fun setLightingIntensity(value: Float) = viewModelScope.launch {
        preferences.setLightingIntensity(value)
    }

    fun setParticleDensity(value: Float) = viewModelScope.launch {
        preferences.setParticleDensity(value)
    }

    fun setParticleQuality(quality: ParticleQuality) = viewModelScope.launch {
        preferences.setParticleQuality(quality)
    }

    fun setPreferredFlowerVariety(variety: PeaceFlowerVariety) = viewModelScope.launch {
        preferences.setPreferredFlowerVariety(variety)
    }

    fun setFirefliesEnabled(enabled: Boolean) = viewModelScope.launch {
        preferences.setFirefliesEnabled(enabled)
    }

    fun setFallingPetalsEnabled(enabled: Boolean) = viewModelScope.launch {
        preferences.setFallingPetalsEnabled(enabled)
    }

    fun setWaterIntensity(value: Float) = viewModelScope.launch {
        preferences.setWaterIntensity(value)
    }

    fun setReduceMotion(reduce: Boolean) = viewModelScope.launch {
        preferences.setReduceMotion(reduce)
    }

    fun setAmbientSoundEnabled(enabled: Boolean) = viewModelScope.launch {
        preferences.setAmbientSoundEnabled(enabled)
    }

    fun setMusicVolume(volume: Float) = viewModelScope.launch {
        preferences.setMusicVolume(volume)
    }

    suspend fun buildExportText(): String = repository.exportJournalAsText()

    fun clearAllData(onComplete: () -> Unit) = viewModelScope.launch {
        repository.clearAllData()
        preferences.resetPreferences()
        onComplete()
    }
}

class MemoryTreeViewModel(private val repository: GalleryRepository) : ViewModel() {
    val memories: StateFlow<List<MemoryEntity>> = repository.memories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveMemory(
        id: Long = 0L,
        title: String,
        description: String,
        dateMillis: Long,
        orbTheme: MemoryOrbTheme
    ) = viewModelScope.launch {
        if (title.isBlank() && description.isBlank()) return@launch
        repository.saveMemory(
            MemoryEntity(
                id = id,
                title = title.trim().ifBlank { "Untitled Memory" },
                description = description.trim(),
                dateMillis = dateMillis,
                orbTheme = orbTheme.name
            )
        )
    }

    fun deleteMemory(id: Long) = viewModelScope.launch {
        repository.deleteMemory(id)
    }
}

class GratitudeGardenViewModel(private val repository: GalleryRepository) : ViewModel() {
    val flowers: StateFlow<List<GratitudeFlowerEntity>> = repository.gratitudeFlowers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _newlyPlantedId = MutableStateFlow<Long?>(null)
    val newlyPlantedId: StateFlow<Long?> = _newlyPlantedId.asStateFlow()

    fun plantFlower(
        note: String,
        species: GratitudeSpecies,
        colorHex: Long,
        category: GratitudeCategory,
        customPosX: Float? = null,
        customPosY: Float? = null
    ) = viewModelScope.launch {
        if (note.isBlank()) return@launch
        val existingCount = flowers.value.size
        // Distribute blooms naturally across clearing or place at user's tapped spot
        val col = existingCount % 4
        val row = (existingCount / 4) % 3
        val defaultX = (0.16f + col * 0.22f + ((existingCount * 7) % 10) * 0.006f).coerceIn(0.12f, 0.88f)
        val defaultY = (0.46f + row * 0.12f + ((existingCount * 3) % 7) * 0.008f).coerceIn(0.44f, 0.74f)
        val posX = (customPosX ?: defaultX).coerceIn(0.12f, 0.88f)
        val posY = (customPosY ?: defaultY).coerceIn(0.44f, 0.74f)
        val id = repository.plantGratitudeFlower(
            GratitudeFlowerEntity(
                note = note.trim(),
                species = species.name,
                colorHex = colorHex,
                category = category.name,
                posX = posX,
                posY = posY
            )
        )
        _newlyPlantedId.value = id
        delay(3200L)
        if (_newlyPlantedId.value == id) _newlyPlantedId.value = null
    }

    fun updateFlower(flower: GratitudeFlowerEntity) = viewModelScope.launch {
        repository.plantGratitudeFlower(flower)
    }

    fun deleteFlower(id: Long) = viewModelScope.launch {
        repository.deleteGratitudeFlower(id)
    }
}

class LetterPavilionViewModel(
    private val repository: GalleryRepository,
    private val companionService: QuietCompanionService
) : ViewModel() {

    val letters: StateFlow<List<LetterEntity>> = repository.letters
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _companionState = MutableStateFlow<QuietCompanionState>(QuietCompanionState.Idle)
    val companionState: StateFlow<QuietCompanionState> = _companionState.asStateFlow()

    private var companionJob: Job? = null

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun saveLetter(
        id: Long = 0L,
        title: String,
        body: String,
        isDraft: Boolean,
        useHandwriting: Boolean
    ) = viewModelScope.launch {
        if (title.isBlank() && body.isBlank()) return@launch
        repository.saveLetter(
            LetterEntity(
                id = id,
                title = title.trim().ifBlank { "Unsent Letter" },
                body = body.trim(),
                isDraft = isDraft,
                useHandwriting = useHandwriting
            )
        )
    }

    fun deleteLetter(id: Long) = viewModelScope.launch {
        repository.deleteLetter(id)
    }

    fun askQuietCompanion(text: String, action: CompanionAction?) {
        companionJob?.cancel()
        companionJob = viewModelScope.launch {
            companionService.streamAssistance(
                userText = text,
                action = action,
                contextHint = "Private unsent letter inside The Letter Pavilion."
            ).collect { state ->
                _companionState.value = state
            }
        }
    }

    fun resetCompanion() {
        companionJob?.cancel()
        _companionState.value = QuietCompanionState.Idle
    }
}

class ReflectionPondViewModel(
    private val repository: GalleryRepository,
    private val companionService: QuietCompanionService
) : ViewModel() {

    val reflections: StateFlow<List<ReflectionEntity>> = repository.reflections
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _companionState = MutableStateFlow<QuietCompanionState>(QuietCompanionState.Idle)
    val companionState: StateFlow<QuietCompanionState> = _companionState.asStateFlow()

    private var companionJob: Job? = null

    fun saveReflection(id: Long = 0L, questionIndex: Int, answer: String) = viewModelScope.launch {
        if (answer.isBlank()) return@launch
        val prompt = ReflectionPrompts.questions.getOrNull(questionIndex)?.prompt
            ?: ReflectionPrompts.questions.first().prompt
        repository.saveReflection(
            ReflectionEntity(
                id = id,
                questionIndex = questionIndex,
                questionText = prompt,
                answer = answer.trim()
            )
        )
    }

    fun deleteReflection(id: Long) = viewModelScope.launch {
        repository.deleteReflection(id)
    }

    fun askQuietCompanion(text: String, action: CompanionAction?, questionPrompt: String) {
        companionJob?.cancel()
        companionJob = viewModelScope.launch {
            companionService.streamAssistance(
                userText = text,
                action = action,
                contextHint = "Self-reflection prompt at The Reflection Pond: \"$questionPrompt\""
            ).collect { state ->
                _companionState.value = state
            }
        }
    }

    fun resetCompanion() {
        companionJob?.cancel()
        _companionState.value = QuietCompanionState.Idle
    }
}

class PeaceGardenViewModel(private val repository: GalleryRepository) : ViewModel() {
    val peaceFlowers: StateFlow<List<PeaceFlowerEntity>> = repository.peaceFlowers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _newlyPlantedId = MutableStateFlow<Long?>(null)
    val newlyPlantedId: StateFlow<Long?> = _newlyPlantedId.asStateFlow()

    private val _floatingFlowerId = MutableStateFlow<Long?>(null)
    val floatingFlowerId: StateFlow<Long?> = _floatingFlowerId.asStateFlow()

    fun plantFlower(
        variety: PeaceFlowerVariety,
        message: String,
        customPosX: Float? = null,
        customPosY: Float? = null
    ) = viewModelScope.launch {
        val bloomingCount = peaceFlowers.value.count { !it.isFloatingStar }
        val col = bloomingCount % 4
        val row = (bloomingCount / 4) % 2
        val defaultX = (0.16f + col * 0.22f + ((bloomingCount * 5) % 9) * 0.008f).coerceIn(0.14f, 0.86f)
        val defaultY = (0.54f + row * 0.14f).coerceIn(0.50f, 0.74f)
        val posX = (customPosX ?: defaultX).coerceIn(0.14f, 0.86f)
        val posY = (customPosY ?: defaultY).coerceIn(0.50f, 0.74f)
        val id = repository.plantPeaceFlower(
            PeaceFlowerEntity(
                variety = variety.name,
                message = message.trim(),
                isFloatingStar = false,
                posX = posX,
                posY = posY
            )
        )
        _newlyPlantedId.value = id
        delay(3200L)
        if (_newlyPlantedId.value == id) _newlyPlantedId.value = null
    }

    fun letItFloat(flower: PeaceFlowerEntity, reduceMotion: Boolean) = viewModelScope.launch {
        _floatingFlowerId.value = flower.id
        delay(if (reduceMotion) 650L else 3750L)
        // Symbolic release: marks flower as a star in the sky while preserving the private note
        repository.releasePeaceFlowerToSky(flower)
        if (_floatingFlowerId.value == flower.id) _floatingFlowerId.value = null
    }

    fun deleteFlower(id: Long) = viewModelScope.launch {
        repository.deletePeaceFlower(id)
    }
}

class QuietGalleryViewModelFactory(
    private val repository: GalleryRepository,
    private val preferences: GardenPreferencesRepository,
    private val companionService: QuietCompanionService
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(MainGardenViewModel::class.java) ->
                MainGardenViewModel(repository, preferences) as T
            modelClass.isAssignableFrom(MemoryTreeViewModel::class.java) ->
                MemoryTreeViewModel(repository) as T
            modelClass.isAssignableFrom(GratitudeGardenViewModel::class.java) ->
                GratitudeGardenViewModel(repository) as T
            modelClass.isAssignableFrom(LetterPavilionViewModel::class.java) ->
                LetterPavilionViewModel(repository, companionService) as T
            modelClass.isAssignableFrom(ReflectionPondViewModel::class.java) ->
                ReflectionPondViewModel(repository, companionService) as T
            modelClass.isAssignableFrom(PeaceGardenViewModel::class.java) ->
                PeaceGardenViewModel(repository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
