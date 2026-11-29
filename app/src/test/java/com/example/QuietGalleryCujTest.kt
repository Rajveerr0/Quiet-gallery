package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.GratitudeFlowerEntity
import com.example.data.database.LetterEntity
import com.example.data.database.MemoryEntity
import com.example.data.database.PeaceFlowerEntity
import com.example.data.database.QuietGalleryDatabase
import com.example.data.database.ReflectionEntity
import com.example.data.preferences.GardenPreferencesRepository
import com.example.data.preferences.GardenSettings
import com.example.data.repository.GalleryRepository
import com.example.domain.model.GardenAtmosphere
import com.example.domain.model.GardenDestination
import com.example.domain.model.GratitudeCategory
import com.example.domain.model.GratitudeSpecies
import com.example.domain.model.MemoryOrbTheme
import com.example.domain.model.PeaceFlowerVariety
import com.example.domain.model.ReflectionPrompts
import com.example.ui.QuietGalleryApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuietGalleryCujTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var inMemoryDb: QuietGalleryDatabase
    private lateinit var appDb: QuietGalleryDatabase
    private lateinit var repository: GalleryRepository
    private lateinit var prefsRepository: GardenPreferencesRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        inMemoryDb = Room.inMemoryDatabaseBuilder(context, QuietGalleryDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = GalleryRepository(inMemoryDb)
        appDb = QuietGalleryDatabase.getInstance(context)
        prefsRepository = GardenPreferencesRepository(context)
        runBlocking(Dispatchers.IO) {
            appDb.clearAllTables()
            prefsRepository.resetPreferences()
        }
    }

    @After
    fun teardown() {
        inMemoryDb.close()
        runBlocking(Dispatchers.IO) {
            appDb.clearAllTables()
        }
    }

    @Test
    fun `default settings keep ambient sound off and use midnight lavender`() {
        val defaults = GardenSettings()
        assertFalse(defaults.ambientSoundEnabled)
        assertEquals(GardenAtmosphere.MIDNIGHT_LAVENDER, defaults.atmosphere)
        assertEquals(5, ReflectionPrompts.questions.size)
    }

    @Test
    fun `room persistence stores edits and exports all five sanctuaries`() = runTest {
        val memId = repository.saveMemory(
            MemoryEntity(
                title = "Rainy walk",
                description = "Shared an umbrella near the river.",
                dateMillis = 1700000000000L,
                orbTheme = MemoryOrbTheme.GLASS_DROPLET.name
            )
        )
        repository.saveMemory(
            MemoryEntity(
                id = memId,
                title = "Rainy walk (revised)",
                description = "Shared an umbrella near the river and laughed.",
                dateMillis = 1700000000000L,
                orbTheme = MemoryOrbTheme.GLOWING_LEAF.name
            )
        )

        repository.plantGratitudeFlower(
            GratitudeFlowerEntity(
                note = "Thankful for honest patience.",
                species = GratitudeSpecies.MOON_LOTUS.name,
                category = GratitudeCategory.FRIENDSHIP.name
            )
        )

        repository.saveLetter(
            LetterEntity(
                title = "For a quiet autumn",
                body = "I hope things feel lighter for you.",
                isDraft = false
            )
        )

        repository.saveReflection(
            ReflectionEntity(
                questionIndex = 0,
                questionText = ReflectionPrompts.questions[0].prompt,
                answer = "I could have paused before speaking."
            )
        )

        val peaceId = repository.plantPeaceFlower(
            PeaceFlowerEntity(
                variety = PeaceFlowerVariety.WHITE_MOONFLOWER.name,
                message = "May peace remain even when paths diverge."
            )
        )
        val plantedPeace = repository.peaceFlowers.first().first { it.id == peaceId }
        repository.releasePeaceFlowerToSky(plantedPeace)

        val afterRelease = repository.peaceFlowers.first().first { it.id == peaceId }
        assertTrue(afterRelease.isFloatingStar)
        assertEquals("May peace remain even when paths diverge.", afterRelease.message)

        val exportText = repository.exportJournalAsText()
        assertTrue(exportText.contains("Rainy walk (revised)"))
        assertTrue(exportText.contains("Thankful for honest patience."))
        assertTrue(exportText.contains("For a quiet autumn"))
        assertTrue(exportText.contains("I could have paused before speaking."))
        assertTrue(exportText.contains("May peace remain even when paths diverge."))
    }

    @Test
    fun `intro skip enters living garden and navigates to all five destinations and settings`() {
        composeRule.setContent {
            QuietGalleryApp(startDestination = GardenDestination.INTRO.route)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("THE QUIET GALLERY").assertIsDisplayed()
        composeRule.onNodeWithTag("skip_intro_button").performClick()
        composeRule.waitForIdle()

        val portalTags = listOf(
            "portal_memory_tree" to "The Memory Tree",
            "portal_gratitude_garden" to "The Garden of Gratitude",
            "portal_letter_pavilion" to "The Letter Pavilion",
            "portal_reflection_pond" to "The Reflection Pond",
            "portal_peace_garden" to "The Garden of Peace"
        )

        portalTags.forEach { (tag, expectedTitle) ->
            composeRule.onNodeWithTag(tag).assertIsDisplayed().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithText(expectedTitle).assertIsDisplayed()
            composeRule.onNodeWithTag("garden_home_button").performClick()
            composeRule.waitForIdle()
        }

        // Open Settings, toggle theme & ambient sound, verify export button, and return home
        composeRule.onNodeWithTag("open_settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme_MOONLIT_FOREST").performScrollTo().performClick()
        composeRule.onNodeWithTag("toggle_ambient_sound").performScrollTo().performClick()
        composeRule.onNodeWithTag("export_journal_button").performScrollTo().assertIsDisplayed()
        composeRule.waitUntil(timeoutMillis = 3000L) {
            ShadowLooper.shadowMainLooper().idle()
            val updated = runBlocking { prefsRepository.settingsFlow.first() }
            updated.atmosphere == GardenAtmosphere.MOONLIT_FOREST && updated.ambientSoundEnabled
        }
        val updatedSettings = runBlocking { prefsRepository.settingsFlow.first() }
        assertEquals(GardenAtmosphere.MOONLIT_FOREST, updatedSettings.atmosphere)
        assertTrue(updatedSettings.ambientSoundEnabled)

        composeRule.onNodeWithTag("garden_home_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("portal_peace_garden").assertIsDisplayed()
    }

    @Test
    fun `memory tree hangs unique orbs reveals edits and deletes saved memories`() {
        composeRule.setContent {
            QuietGalleryApp(startDestination = GardenDestination.MEMORY_TREE.route)
        }
        composeRule.waitForIdle()

        // Add first memory
        composeRule.onNodeWithTag("add_memory_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("memory_title_input").performTextInput("Midnight Pier")
        composeRule.onNodeWithTag("memory_description_input").performTextInput("Lantern light shimmering on quiet water.")
        composeRule.onNodeWithText("Small Star").performScrollTo().performClick()
        composeRule.onNodeWithTag("save_memory_button").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 5000L) {
            ShadowLooper.shadowMainLooper().idle()
            runBlocking(Dispatchers.IO) { appDb.memoryDao().getAllSnapshot().any { it.title == "Midnight Pier" } }
        }
        val firstMemId = runBlocking(Dispatchers.IO) {
            appDb.memoryDao().getAllSnapshot().first { it.title == "Midnight Pier" }.id
        }
        composeRule.waitUntil(timeoutMillis = 3000L) {
            composeRule.onAllNodesWithTag("memory_orb_$firstMemId").fetchSemanticsNodes().isNotEmpty()
        }

        // Add second memory
        composeRule.onNodeWithTag("add_memory_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("memory_title_input").performTextInput("Cedar Breeze")
        composeRule.onNodeWithTag("memory_description_input").performTextInput("Warm wind drifting through tall branches.")
        composeRule.onNodeWithText("Glowing Leaf").performScrollTo().performClick()
        composeRule.onNodeWithTag("save_memory_button").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithText("Browse (2)").fetchSemanticsNodes().isNotEmpty()
        }

        // Tap orb to reveal memory panel and step between orbs
        composeRule.onNodeWithTag("memory_orb_$firstMemId").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("memory_detail_panel").assertIsDisplayed()
        composeRule.onNodeWithText("Lantern light shimmering on quiet water.").assertIsDisplayed()

        composeRule.onNodeWithTag("next_memory_orb_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Warm wind drifting through tall branches.").assertIsDisplayed()

        // Edit memory and verify updated title persists
        composeRule.onNodeWithTag("edit_memory_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("memory_title_input").performTextReplacement("Cedar Breeze Walk")
        composeRule.onNodeWithTag("save_memory_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithText("Cedar Breeze Walk").fetchSemanticsNodes().isNotEmpty()
        }

        // Reopen edited memory and delete it
        val editedMemId = runBlocking(Dispatchers.IO) {
            appDb.memoryDao().getAllSnapshot().first { it.title == "Cedar Breeze Walk" }.id
        }
        composeRule.onNodeWithTag("memory_orb_$editedMemId").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("delete_memory_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithText("Browse (1)").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Browse (1)").assertIsDisplayed()
    }

    @Test
    fun `gratitude garden plants flower replays bloom edits note and deletes flower`() {
        composeRule.setContent {
            QuietGalleryApp(startDestination = GardenDestination.GRATITUDE_GARDEN.route)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("plant_gratitude_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gratitude_note_input").performTextInput("Grateful for gentle stillness.")
        composeRule.onNodeWithTag("confirm_plant_gratitude_button").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 5000L) {
            ShadowLooper.shadowMainLooper().idle()
            runBlocking(Dispatchers.IO) { appDb.gratitudeDao().getAllSnapshot().isNotEmpty() }
        }
        val flowerId = runBlocking(Dispatchers.IO) { appDb.gratitudeDao().getAllSnapshot().first().id }
        composeRule.waitUntil(timeoutMillis = 3000L) {
            composeRule.onAllNodesWithTag("gratitude_flower_$flowerId").fetchSemanticsNodes().isNotEmpty()
        }

        // Open flower overlay, replay bloom, and verify lifecycle pill
        composeRule.onNodeWithTag("gratitude_flower_$flowerId").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gratitude_note_panel").assertIsDisplayed()

        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithTag("replay_gratitude_bloom_button").performClick()
        composeRule.mainClock.advanceTimeBy(350L)
        composeRule.onNodeWithTag("gratitude_lifecycle_pill").assertIsDisplayed()
        composeRule.mainClock.advanceTimeBy(2800L)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        // Edit flower note
        composeRule.onNodeWithTag("gratitude_flower_$flowerId").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("edit_gratitude_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gratitude_note_input").performTextReplacement("Grateful for steady friendship.")
        composeRule.onNodeWithTag("confirm_plant_gratitude_button").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 5000L) {
            runBlocking(Dispatchers.IO) {
                appDb.gratitudeDao().getAllSnapshot().firstOrNull()?.note == "Grateful for steady friendship."
            }
        }

        // Open updated note and delete flower
        composeRule.onNodeWithTag("gratitude_flower_$flowerId").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Grateful for steady friendship.").assertIsDisplayed()
        composeRule.onNodeWithTag("delete_gratitude_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("gratitude_flower_$flowerId").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun `letter pavilion unfolds paper toggles handwriting saves draft filters search and deletes`() {
        composeRule.setContent {
            QuietGalleryApp(startDestination = GardenDestination.LETTER_PAVILION.route)
        }
        composeRule.waitForIdle()

        // Write and save a draft with handwriting enabled
        composeRule.onNodeWithTag("new_letter_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("toggle_handwriting_chip").performClick()
        composeRule.onNodeWithTag("letter_title_input").performTextInput("Autumn Note")
        composeRule.onNodeWithTag("letter_body_input").performTextInput("Thank you for listening without rushing.")
        composeRule.onNodeWithTag("save_draft_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5000L) {
            ShadowLooper.shadowMainLooper().idle()
            runBlocking(Dispatchers.IO) { appDb.letterDao().getAllSnapshot().isNotEmpty() }
        }
        val letterId = runBlocking(Dispatchers.IO) { appDb.letterDao().getAllSnapshot().first().id }
        composeRule.waitUntil(timeoutMillis = 3000L) {
            composeRule.onAllNodesWithTag("letter_card_$letterId").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Draft • Unsent").assertIsDisplayed()

        // Search filter mismatch and match
        composeRule.onNodeWithTag("search_letters_input").performTextInput("nomatch")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("No saved letters match \"nomatch\".").assertIsDisplayed()
        composeRule.onNodeWithTag("search_letters_input").performTextReplacement("Autumn")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("letter_card_$letterId").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Save as non-draft Private • Unsent letter
        composeRule.onNodeWithTag("save_letter_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithText("Private • Unsent").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Private • Unsent").assertIsDisplayed()

        // Reopen and delete letter
        composeRule.onNodeWithTag("letter_card_$letterId").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("delete_letter_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("letter_card_$letterId").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun `reflection pond saves edits and deletes stone reflections`() {
        composeRule.setContent {
            QuietGalleryApp(startDestination = GardenDestination.REFLECTION_POND.route)
        }
        composeRule.waitForIdle()

        // Tap first stone and save reflection
        composeRule.onNodeWithTag("stone_question_0").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reflection_answer_input").performTextInput("I grew quieter when listening.")
        composeRule.onNodeWithTag("save_reflection_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5000L) {
            ShadowLooper.shadowMainLooper().idle()
            composeRule.onAllNodesWithText("1 saved").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("History (1)").assertIsDisplayed()

        // Open History, tap reflection to edit, and update text
        composeRule.onNodeWithTag("reflection_history_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("I grew quieter when listening.").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reflection_answer_input").performTextReplacement("I learned to breathe before replying.")
        composeRule.onNodeWithTag("save_reflection_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5000L) {
            runBlocking(Dispatchers.IO) {
                appDb.reflectionDao().getAllSnapshot().firstOrNull()?.answer == "I learned to breathe before replying."
            }
        }

        // Open History and delete reflection
        composeRule.onNodeWithTag("reflection_history_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("I learned to breathe before replying.").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Delete reflection").performClick()

        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithText("History (0)").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun `peace garden plants seed through lifecycle lets flower float into sky star and removes note`() {
        composeRule.setContent {
            QuietGalleryApp(startDestination = GardenDestination.PEACE_GARDEN.route)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("plant_peace_flower_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("peace_message_input").performTextInput("Wishing you quiet peace.")
        composeRule.onNodeWithTag("confirm_plant_peace_button").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 5000L) {
            ShadowLooper.shadowMainLooper().idle()
            runBlocking(Dispatchers.IO) { appDb.peaceFlowerDao().getAllSnapshot().isNotEmpty() }
        }
        val peaceId = runBlocking(Dispatchers.IO) { appDb.peaceFlowerDao().getAllSnapshot().first().id }
        composeRule.waitUntil(timeoutMillis = 3000L) {
            composeRule.onAllNodesWithTag("peace_flower_$peaceId").fetchSemanticsNodes().isNotEmpty()
        }

        // Open flower detail panel and step through the 6-stage lifecycle via mainClock
        composeRule.onNodeWithTag("peace_flower_$peaceId").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("peace_flower_panel").assertIsDisplayed()

        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithTag("replay_peace_bloom_button").performClick()
        composeRule.mainClock.advanceTimeBy(350L)
        composeRule.onNodeWithTag("flower_lifecycle_pill").assertIsDisplayed()
        composeRule.mainClock.advanceTimeBy(1100L)
        composeRule.onNodeWithText("Growing stem & leaves…").assertIsDisplayed()
        composeRule.mainClock.advanceTimeBy(800L)
        composeRule.onNodeWithText("Revealing petals…").assertIsDisplayed()
        composeRule.mainClock.advanceTimeBy(1000L)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        // Open again and trigger Let It Float
        composeRule.onNodeWithTag("peace_flower_$peaceId").performClick()
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithTag("let_it_float_button").performClick()
        composeRule.mainClock.advanceTimeBy(600L, ignoreFrameDuration = true)
        composeRule.onNodeWithText("Rising softly into the night sky…").assertIsDisplayed()
        composeRule.mainClock.advanceTimeBy(1600L, ignoreFrameDuration = true)
        composeRule.onNodeWithText("Transforming into a glowing star…").assertIsDisplayed()
        composeRule.mainClock.advanceTimeBy(2200L, ignoreFrameDuration = true)
        composeRule.mainClock.autoAdvance = true
        ShadowLooper.shadowMainLooper().idleFor(4500L, TimeUnit.MILLISECONDS)
        composeRule.waitForIdle()

        // Verify flower transforms into Sky Star in persistent storage & sky
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithText("Sky Stars (1)").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("starred_wishes_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Wishing you quiet peace.").assertIsDisplayed()

        // Delete starred wish via confirmation dialog
        composeRule.onNodeWithContentDescription("Delete note").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Delete").performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithText("Sky Stars (0)").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h533dp-mdpi")
    fun `compact 320dp screen renders intro living garden reflection stones and letter editor cleanly`() {
        composeRule.setContent {
            QuietGalleryApp(startDestination = GardenDestination.INTRO.route)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("THE QUIET GALLERY").assertIsDisplayed()
        composeRule.onNodeWithTag("enter_garden_button").assertIsDisplayed()
        composeRule.onNodeWithTag("skip_intro_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("portal_memory_tree").assertIsDisplayed()
        composeRule.onNodeWithTag("portal_reflection_pond").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("stone_question_0").assertIsDisplayed()
        composeRule.onNodeWithTag("stone_question_2").assertIsDisplayed()
        composeRule.onNodeWithTag("reflection_history_button").assertIsDisplayed()
        composeRule.onNodeWithTag("pond_companion_button").assertIsDisplayed()

        composeRule.onNodeWithTag("garden_home_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("portal_letter_pavilion").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("new_letter_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("toggle_handwriting_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("editor_companion_button").assertIsDisplayed()
        composeRule.onNodeWithTag("save_draft_button").assertIsDisplayed()
        composeRule.onNodeWithTag("save_letter_button").assertIsDisplayed()
    }
}
