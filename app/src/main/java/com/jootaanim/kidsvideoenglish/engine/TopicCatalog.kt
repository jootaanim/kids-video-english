package com.jootaanim.kidsvideoenglish.engine

/**
 * Recommendation metadata for every topic. A topic is recommended when its age window overlaps
 * the child's age group and its level range contains the child's English level.
 * v1.2.2: every basic topic also carries a kid-friendly [emoji] shown in the one-screen topic picker.
 */
data class TopicMeta(
    val id: TopicId,
    val minAge: Int,
    val maxAge: Int,
    val minLevel: EnglishLevel,
    val maxLevel: EnglishLevel,
    val emoji: String = ""
) {
    fun matches(ageGroup: AgeGroup, level: EnglishLevel): Boolean =
        ageGroup.overlaps(minAge, maxAge) && level.rank in minLevel.rank..maxLevel.rank
}

object TopicCatalog {

    /** All 35 basic topics with recommended age and level tags. Keep the order of [TopicId.entries]. */
    val all: List<TopicMeta> = listOf(
        TopicMeta(TopicId.SELF_INTRO, 6, 9, EnglishLevel.STARTER, EnglishLevel.BEGINNER, "🙋"),
        TopicMeta(TopicId.COLORS_NUMBERS, 6, 8, EnglishLevel.STARTER, EnglishLevel.BEGINNER, "🌈"),
        TopicMeta(TopicId.ANIMALS, 6, 12, EnglishLevel.STARTER, EnglishLevel.BEGINNER, "🐶"),
        TopicMeta(TopicId.TOYS_PLAY, 6, 9, EnglishLevel.STARTER, EnglishLevel.BEGINNER, "🧸"),
        TopicMeta(TopicId.WEATHER_SEASONS, 6, 12, EnglishLevel.STARTER, EnglishLevel.BEGINNER, "☀️"),
        TopicMeta(TopicId.FEELINGS, 6, 13, EnglishLevel.STARTER, EnglishLevel.INTERMEDIATE, "😊"),
        TopicMeta(TopicId.MY_HOME, 6, 12, EnglishLevel.STARTER, EnglishLevel.BEGINNER, "🏠"),
        TopicMeta(TopicId.FAVORITES, 7, 13, EnglishLevel.STARTER, EnglishLevel.BEGINNER, "⭐"),
        TopicMeta(TopicId.FAMILY, 6, 13, EnglishLevel.STARTER, EnglishLevel.BEGINNER, "👨‍👩‍👧‍👦"),
        TopicMeta(TopicId.BIRTHDAY_PARTY, 7, 12, EnglishLevel.STARTER, EnglishLevel.BEGINNER, "🎂"),
        TopicMeta(TopicId.SCHOOL, 8, 11, EnglishLevel.BEGINNER, EnglishLevel.INTERMEDIATE, "🏫"),
        TopicMeta(TopicId.FRIENDS, 8, 12, EnglishLevel.BEGINNER, EnglishLevel.INTERMEDIATE, "🤝"),
        TopicMeta(TopicId.FOOD, 6, 13, EnglishLevel.STARTER, EnglishLevel.INTERMEDIATE, "🍕"),
        TopicMeta(TopicId.HOBBIES, 8, 13, EnglishLevel.BEGINNER, EnglishLevel.INTERMEDIATE, "🧩"),
        TopicMeta(TopicId.WEEKEND_PLANS, 8, 13, EnglishLevel.BEGINNER, EnglishLevel.INTERMEDIATE, "🗓️"),
        TopicMeta(TopicId.TRAVEL, 8, 13, EnglishLevel.BEGINNER, EnglishLevel.INTERMEDIATE, "✈️"),
        TopicMeta(TopicId.DREAMS, 9, 13, EnglishLevel.BEGINNER, EnglishLevel.INTERMEDIATE, "🌟"),
        TopicMeta(TopicId.BOOKS_MOVIES, 10, 13, EnglishLevel.INTERMEDIATE, EnglishLevel.INTERMEDIATE, "📚"),
        TopicMeta(TopicId.GAMES_CODING, 10, 13, EnglishLevel.INTERMEDIATE, EnglishLevel.INTERMEDIATE, "🎮"),
        TopicMeta(TopicId.ENVIRONMENT, 10, 13, EnglishLevel.INTERMEDIATE, EnglishLevel.INTERMEDIATE, "🌍"),
        TopicMeta(TopicId.WORLD_CULTURE, 10, 13, EnglishLevel.INTERMEDIATE, EnglishLevel.INTERMEDIATE, "🌏"),
        TopicMeta(TopicId.SPACE_SCIENCE, 10, 13, EnglishLevel.INTERMEDIATE, EnglishLevel.INTERMEDIATE, "🚀"),
        TopicMeta(TopicId.MINI_DEBATE, 11, 13, EnglishLevel.INTERMEDIATE, EnglishLevel.INTERMEDIATE, "💬"),
        TopicMeta(TopicId.WINTER_PLAY, 6, 13, EnglishLevel.STARTER, EnglishLevel.INTERMEDIATE, "⛄"),
        TopicMeta(TopicId.SUMMER_BEACH, 6, 13, EnglishLevel.STARTER, EnglishLevel.INTERMEDIATE, "🏖️"),
        TopicMeta(TopicId.DINOSAURS, 6, 12, EnglishLevel.STARTER, EnglishLevel.INTERMEDIATE, "🦕"),
        TopicMeta(TopicId.MUSIC_DANCE, 6, 13, EnglishLevel.STARTER, EnglishLevel.INTERMEDIATE, "🎵"),
        TopicMeta(TopicId.SHOPPING, 6, 13, EnglishLevel.STARTER, EnglishLevel.INTERMEDIATE, "🛒"),
        TopicMeta(TopicId.HEALTH_BODY, 6, 13, EnglishLevel.STARTER, EnglishLevel.INTERMEDIATE, "🏥"),
        TopicMeta(TopicId.TRANSPORT, 6, 13, EnglishLevel.STARTER, EnglishLevel.INTERMEDIATE, "🚌"),
        TopicMeta(TopicId.COOKING_BAKING, 6, 13, EnglishLevel.STARTER, EnglishLevel.INTERMEDIATE, "🧁"),
        TopicMeta(TopicId.ROBOTS_SCIENCE, 6, 13, EnglishLevel.STARTER, EnglishLevel.INTERMEDIATE, "🤖"),
        TopicMeta(TopicId.ART_CRAFT, 6, 13, EnglishLevel.STARTER, EnglishLevel.INTERMEDIATE, "🎨"),
        TopicMeta(TopicId.NATURE_INSECTS, 6, 13, EnglishLevel.STARTER, EnglishLevel.INTERMEDIATE, "🐞"),
        TopicMeta(TopicId.FREE_TALK, 6, 13, EnglishLevel.STARTER, EnglishLevel.INTERMEDIATE, "🗨️")
    )

    private val byId: Map<TopicId, TopicMeta> = all.associateBy { it.id }

    fun meta(topic: TopicId): TopicMeta = byId.getValue(topic)

    fun emoji(topic: TopicId): String = meta(topic).emoji

    fun isRecommended(topic: TopicId, ageGroup: AgeGroup, level: EnglishLevel): Boolean =
        meta(topic).matches(ageGroup, level)

    /** Topics that fit the child's age and level, in catalog order. */
    fun recommended(ageGroup: AgeGroup, level: EnglishLevel): List<TopicMeta> =
        all.filter { it.matches(ageGroup, level) }

    /**
     * Recommended topics first, then the rest. Used when the "all topics" list is expanded so the
     * best matches always stay on top.
     */
    fun orderedFor(ageGroup: AgeGroup, level: EnglishLevel): List<TopicMeta> {
        val (yes, no) = all.partition { it.matches(ageGroup, level) }
        return yes + no
    }

    /** The rest of the topics that are not recommended for this age/level. */
    fun others(ageGroup: AgeGroup, level: EnglishLevel): List<TopicMeta> =
        all.filterNot { it.matches(ageGroup, level) }
}
