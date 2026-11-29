package com.example.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ai.QuietCompanionService
import com.example.audio.AmbientSoundEngine
import com.example.data.database.QuietGalleryDatabase
import com.example.data.preferences.GardenPreferencesRepository
import com.example.data.repository.GalleryRepository
import com.example.domain.model.GardenDestination
import com.example.ui.components.rememberIsAppForeground
import com.example.ui.garden.LivingGardenScreen
import com.example.ui.gratitude.GratitudeGardenScreen
import com.example.ui.intro.IntroScreen
import com.example.ui.letterpavilion.LetterPavilionScreen
import com.example.ui.memorytree.MemoryTreeScreen
import com.example.ui.peacegarden.PeaceGardenScreen
import com.example.ui.reflectionpond.ReflectionPondScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.theme.QuietGalleryTheme

@Composable
fun QuietGalleryApp(
    startDestination: String = GardenDestination.INTRO.route
) {
    val context = LocalContext.current.applicationContext
    val factory = remember(context) {
        val db = QuietGalleryDatabase.getInstance(context)
        val repo = GalleryRepository(db)
        val prefs = GardenPreferencesRepository(context)
        val companion = QuietCompanionService()
        QuietGalleryViewModelFactory(repo, prefs, companion)
    }

    val mainVm: MainGardenViewModel = viewModel(factory = factory)
    val memoryVm: MemoryTreeViewModel = viewModel(factory = factory)
    val gratitudeVm: GratitudeGardenViewModel = viewModel(factory = factory)
    val letterVm: LetterPavilionViewModel = viewModel(factory = factory)
    val reflectionVm: ReflectionPondViewModel = viewModel(factory = factory)
    val peaceVm: PeaceGardenViewModel = viewModel(factory = factory)

    val settings by mainVm.settings.collectAsStateWithLifecycle()
    val counts by mainVm.counts.collectAsStateWithLifecycle()
    val isForeground = rememberIsAppForeground()

    val soundEngine = remember { AmbientSoundEngine() }
    LaunchedEffect(settings.ambientSoundEnabled, settings.musicVolume, isForeground) {
        soundEngine.updateState(
            enabled = settings.ambientSoundEnabled,
            volume = settings.musicVolume,
            isAppForeground = isForeground
        )
    }
    DisposableEffect(Unit) {
        onDispose { soundEngine.release() }
    }

    val navController = rememberNavController()
    val navigateToGardenRoot: () -> Unit = {
        val popped = navController.popBackStack(GardenDestination.LIVING_GARDEN.route, inclusive = false)
        if (!popped) {
            navController.navigate(GardenDestination.LIVING_GARDEN.route) {
                popUpTo(navController.graph.startDestinationId) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    QuietGalleryTheme(atmosphere = settings.atmosphere) {
        Surface(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = startDestination,
                enterTransition = {
                    fadeIn(animationSpec = tween(420)) + scaleIn(
                        initialScale = 0.96f,
                        animationSpec = tween(420)
                    )
                },
                exitTransition = {
                    fadeOut(animationSpec = tween(320)) + scaleOut(
                        targetScale = 1.03f,
                        animationSpec = tween(320)
                    )
                },
                popEnterTransition = {
                    fadeIn(animationSpec = tween(360))
                },
                popExitTransition = {
                    fadeOut(animationSpec = tween(320))
                }
            ) {
                composable(GardenDestination.INTRO.route) {
                    IntroScreen(
                        settings = settings,
                        onEnterGarden = {
                            navController.navigate(GardenDestination.LIVING_GARDEN.route) {
                                popUpTo(GardenDestination.INTRO.route) { inclusive = true }
                            }
                        }
                    )
                }

                composable(GardenDestination.LIVING_GARDEN.route) {
                    LivingGardenScreen(
                        settings = settings,
                        counts = counts,
                        onNavigateToDestination = { dest ->
                            navController.navigate(dest.route) {
                                launchSingleTop = true
                            }
                        },
                        onOpenSettings = {
                            navController.navigate(GardenDestination.SETTINGS.route) {
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(GardenDestination.MEMORY_TREE.route) {
                    val memories by memoryVm.memories.collectAsStateWithLifecycle()
                    MemoryTreeScreen(
                        settings = settings,
                        memories = memories,
                        onSaveMemory = memoryVm::saveMemory,
                        onDeleteMemory = memoryVm::deleteMemory,
                        onReturnToGarden = navigateToGardenRoot,
                        onOpenSettings = {
                            navController.navigate(GardenDestination.SETTINGS.route) {
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(GardenDestination.GRATITUDE_GARDEN.route) {
                    val flowers by gratitudeVm.flowers.collectAsStateWithLifecycle()
                    val newlyPlantedId by gratitudeVm.newlyPlantedId.collectAsStateWithLifecycle()
                    GratitudeGardenScreen(
                        settings = settings,
                        flowers = flowers,
                        newlyPlantedId = newlyPlantedId,
                        onPlantFlower = { note, species, colorHex, category, posX, posY ->
                            gratitudeVm.plantFlower(note, species, colorHex, category, posX, posY)
                        },
                        onUpdateFlower = gratitudeVm::updateFlower,
                        onDeleteFlower = gratitudeVm::deleteFlower,
                        onReturnToGarden = navigateToGardenRoot,
                        onOpenSettings = {
                            navController.navigate(GardenDestination.SETTINGS.route) {
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(GardenDestination.LETTER_PAVILION.route) {
                    val letters by letterVm.letters.collectAsStateWithLifecycle()
                    val searchQuery by letterVm.searchQuery.collectAsStateWithLifecycle()
                    val companionState by letterVm.companionState.collectAsStateWithLifecycle()
                    LetterPavilionScreen(
                        settings = settings,
                        letters = letters,
                        searchQuery = searchQuery,
                        companionState = companionState,
                        onSearchQueryChange = letterVm::updateSearchQuery,
                        onSaveLetter = letterVm::saveLetter,
                        onDeleteLetter = letterVm::deleteLetter,
                        onAskCompanion = letterVm::askQuietCompanion,
                        onResetCompanion = letterVm::resetCompanion,
                        onReturnToGarden = navigateToGardenRoot,
                        onOpenSettings = {
                            navController.navigate(GardenDestination.SETTINGS.route) {
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(GardenDestination.REFLECTION_POND.route) {
                    val reflections by reflectionVm.reflections.collectAsStateWithLifecycle()
                    val companionState by reflectionVm.companionState.collectAsStateWithLifecycle()
                    ReflectionPondScreen(
                        settings = settings,
                        reflections = reflections,
                        companionState = companionState,
                        onSaveReflection = reflectionVm::saveReflection,
                        onDeleteReflection = reflectionVm::deleteReflection,
                        onAskCompanion = reflectionVm::askQuietCompanion,
                        onResetCompanion = reflectionVm::resetCompanion,
                        onReturnToGarden = navigateToGardenRoot,
                        onOpenSettings = {
                            navController.navigate(GardenDestination.SETTINGS.route) {
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(GardenDestination.PEACE_GARDEN.route) {
                    val peaceFlowers by peaceVm.peaceFlowers.collectAsStateWithLifecycle()
                    val newlyPlantedId by peaceVm.newlyPlantedId.collectAsStateWithLifecycle()
                    val floatingFlowerId by peaceVm.floatingFlowerId.collectAsStateWithLifecycle()
                    PeaceGardenScreen(
                        settings = settings,
                        peaceFlowers = peaceFlowers,
                        newlyPlantedId = newlyPlantedId,
                        floatingFlowerId = floatingFlowerId,
                        onPlantFlower = { variety, message, posX, posY ->
                            peaceVm.plantFlower(variety, message, posX, posY)
                        },
                        onLetItFloat = { flower ->
                            peaceVm.letItFloat(flower, settings.reduceMotion)
                        },
                        onDeleteFlower = peaceVm::deleteFlower,
                        onReturnToGarden = navigateToGardenRoot,
                        onOpenSettings = {
                            navController.navigate(GardenDestination.SETTINGS.route) {
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(GardenDestination.SETTINGS.route) {
                    SettingsScreen(
                        settings = settings,
                        onSetAtmosphere = mainVm::setAtmosphere,
                        onSetMoonStyle = mainVm::setMoonStyle,
                        onSetLightingIntensity = mainVm::setLightingIntensity,
                        onSetParticleDensity = mainVm::setParticleDensity,
                        onSetParticleQuality = mainVm::setParticleQuality,
                        onSetPreferredFlower = mainVm::setPreferredFlowerVariety,
                        onSetFirefliesEnabled = mainVm::setFirefliesEnabled,
                        onSetFallingPetalsEnabled = mainVm::setFallingPetalsEnabled,
                        onSetWaterIntensity = mainVm::setWaterIntensity,
                        onSetReduceMotion = mainVm::setReduceMotion,
                        onSetAmbientSound = mainVm::setAmbientSoundEnabled,
                        onSetMusicVolume = mainVm::setMusicVolume,
                        onBuildExportText = mainVm::buildExportText,
                        onClearAllData = mainVm::clearAllData,
                        onReturnToGarden = navigateToGardenRoot
                    )
                }
            }
        }
    }
}
