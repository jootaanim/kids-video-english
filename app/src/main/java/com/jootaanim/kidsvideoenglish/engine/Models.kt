package com.jootaanim.kidsvideoenglish.engine

/**
 * The eight 3D friends a child can pick. Each has a distinct TTS voice gender, pitch and speech rate.
 *
 * People: Emma (female teacher), Leo (male teacher), Mia (girl), Max (boy).
 * Animals (v1.1.2): Coco, Bori, Ruby and Momo all use the bright female English voice with a
 * higher, young and cute kid/animal pitch (1.24f..1.46f) — Bori is no longer a low male voice,
 * and the four are kept apart by pitch/rate (Ruby highest and bounciest, Bori softest and a little
 * slower). The range stays below chipmunk-distortion so the TTS engine still sounds natural.
 */
enum class TutorId(val key: String, val isMaleVoice: Boolean, val pitch: Float, val speechRate: Float) {
    EMMA("emma", false, 1.05f, 0.98f),
    LEO("leo", true, 0.96f, 0.90f),
    MIA("mia", false, 1.12f, 1.00f),
    MAX("max", true, 1.10f, 1.00f),
    // Cute, cheerful puppy — bright and lively.
    COCO("coco", false, 1.38f, 1.04f),
    // Soft, snug baby bear — the lowest of the four animals, gentle and a touch slower.
    BORI("bori", false, 1.24f, 0.98f),
    // Bouncy baby bunny — the highest and fastest of the four animals.
    RUBY("ruby", false, 1.46f, 1.05f),
    // Sweet, clear baby cat.
    MOMO("momo", false, 1.34f, 1.02f);

    val displayName: String
        get() = name.lowercase().replaceFirstChar { it.uppercase() }

    /** True for the four animal friends (Coco, Bori, Ruby, Momo) that speak with the cute kid voice. */
    val isAnimalFriend: Boolean
        get() = this == COCO || this == BORI || this == RUBY || this == MOMO

    companion object {
        fun fromKey(key: String?): TutorId = entries.firstOrNull { it.key == key } ?: EMMA
    }
}

/**
 * The child's age group. Drives which topics are recommended and how large the vocabulary is.
 * [minAge]/[maxAge] are inclusive years.
 */
enum class AgeGroup(val key: String, val minAge: Int, val maxAge: Int) {
    AGE_6_7("age_6_7", 6, 7),
    AGE_8_9("age_8_9", 8, 9),
    AGE_10_11("age_10_11", 10, 11),
    AGE_12_13("age_12_13", 12, 13);

    /** True when this group's years overlap the topic's recommended age window. */
    fun overlaps(minAge: Int, maxAge: Int): Boolean = minAge <= this.maxAge && maxAge >= this.minAge

    companion object {
        val DEFAULT: AgeGroup = AGE_10_11

        fun fromKey(key: String?): AgeGroup = entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

/** The child's English level. [rank] makes range checks simple. */
enum class EnglishLevel(val key: String, val rank: Int) {
    STARTER("starter", 0),
    BEGINNER("beginner", 1),
    INTERMEDIATE("intermediate", 2);

    companion object {
        val DEFAULT: EnglishLevel = BEGINNER

        fun fromKey(key: String?): EnglishLevel = entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

/** Conversation topics shown on the home screen (35 basic topics, v1.2.2). */
enum class TopicId(val key: String) {
    // Starter / younger learners
    SELF_INTRO("self_intro"),
    COLORS_NUMBERS("colors_numbers"),
    ANIMALS("animals"),
    TOYS_PLAY("toys_play"),
    WEATHER_SEASONS("weather_seasons"),
    FEELINGS("feelings"),
    MY_HOME("my_home"),

    // Lower / middle elementary
    FAVORITES("favorites"),
    FAMILY("family"),
    BIRTHDAY_PARTY("birthday_party"),
    SCHOOL("school"),
    FRIENDS("friends"),
    FOOD("food"),
    HOBBIES("hobbies"),
    WEEKEND_PLANS("weekend_plans"),
    TRAVEL("travel"),
    DREAMS("dreams"),

    // Upper elementary / intermediate
    BOOKS_MOVIES("books_movies"),
    GAMES_CODING("games_coding"),
    ENVIRONMENT("environment"),
    WORLD_CULTURE("world_culture"),
    SPACE_SCIENCE("space_science"),
    MINI_DEBATE("mini_debate"),

    // v1.2.2: more everyday basic topics children ask for
    WINTER_PLAY("winter_play"),
    SUMMER_BEACH("summer_beach"),
    DINOSAURS("dinosaurs"),
    MUSIC_DANCE("music_dance"),
    SHOPPING("shopping"),
    HEALTH_BODY("health_body"),
    TRANSPORT("transport"),
    COOKING_BAKING("cooking_baking"),
    ROBOTS_SCIENCE("robots_science"),
    ART_CRAFT("art_craft"),
    NATURE_INSECTS("nature_insects"),

    FREE_TALK("free_talk");

    companion object {
        fun fromKey(key: String?): TopicId = entries.firstOrNull { it.key == key } ?: FREE_TALK
    }
}

/** An English line paired with its Korean meaning for the review notes. */
data class Bilingual(val en: String, val ko: String)
