package com.example.domain.model

enum class GardenDestination(val route: String, val title: String, val subtitle: String) {
    INTRO("intro", "The Quiet Gallery", "A little garden for everything words cannot hold."),
    LIVING_GARDEN("living_garden", "The Living Garden", "Five sanctuaries beneath the moon"),
    MEMORY_TREE("memory_tree", "The Memory Tree", "Luminous keepsakes on ancient boughs"),
    GRATITUDE_GARDEN("gratitude_garden", "The Garden of Gratitude", "Gratitude can exist without expectations."),
    LETTER_PAVILION("letter_pavilion", "The Letter Pavilion", "Some words are meant to be written, not necessarily sent."),
    REFLECTION_POND("reflection_pond", "The Reflection Pond", "Understanding yourself is also a form of growth."),
    PEACE_GARDEN("peace_garden", "The Garden of Peace", "Not everything meaningful needs to be held onto."),
    SETTINGS("settings", "Sanctuary Settings", "Atmosphere, stillness, and privacy")
}

enum class GardenAtmosphere(val displayName: String, val description: String) {
    MIDNIGHT_LAVENDER("Midnight Lavender", "Deep indigo sky and soft lilac glow"),
    MOONLIT_FOREST("Moonlit Forest", "Emerald canopy and silver mist"),
    GOLDEN_DUSK("Golden Dusk", "Muted gold and warm twilight amber")
}

enum class MoonStyle(val displayName: String) {
    CRESCENT("Crescent Moon"),
    FULL_HALO("Full Moon Halo"),
    PALE_ECLIPSE("Pale Silver Moon")
}

enum class ParticleQuality(val displayName: String, val multiplier: Float) {
    GENTLE("Gentle", 0.5f),
    BALANCED("Balanced", 1.0f),
    ABUNDANT("Abundant", 1.5f)
}

enum class MemoryOrbTheme(val displayName: String) {
    GLOWING_LEAF("Glowing Leaf"),
    TINY_STAR("Small Star"),
    GLASS_DROPLET("Glass Droplet"),
    LIGHT_ORB("Light Orb")
}

enum class GratitudeSpecies(val displayName: String) {
    MOON_LOTUS("Moon Lotus"),
    LAVENDER_SPRIG("Lavender Sprig"),
    NIGHT_JASMINE("Night Jasmine"),
    SILVER_FERN("Silver Fern"),
    STAR_LILY("Star Lily")
}

enum class GratitudeCategory(val displayName: String) {
    FRIENDSHIP("Friendship"),
    KINDNESS("Kindness"),
    GOOD_MEMORIES("Good memories"),
    APPRECIATION("Appreciation"),
    LESSONS_LEARNED("Lessons learned")
}

enum class PeaceFlowerVariety(val displayName: String, val defaultHex: Long) {
    LAVENDER_FLOWER("Lavender flower", 0xFFA995C9),
    WHITE_MOONFLOWER("White moonflower", 0xFFF4F0EA),
    PURPLE_IRIS("Purple iris", 0xFF9C7EE2),
    GOLDEN_WILDFLOWER("Golden wildflower", 0xFFE8D69C),
    BLUEBELL("Bluebell", 0xFF8AB4E8)
}

data class ReflectiveQuestion(
    val index: Int,
    val prompt: String
)

object ReflectionPrompts {
    val questions = listOf(
        ReflectiveQuestion(0, "What could I have handled differently?"),
        ReflectiveQuestion(1, "Did I respect the other person's feelings?"),
        ReflectiveQuestion(2, "What did this experience teach me?"),
        ReflectiveQuestion(3, "How can I become a better friend?"),
        ReflectiveQuestion(4, "Can I accept an outcome without demanding another?")
    )
}
