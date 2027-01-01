package com.jootaanim.kidsvideoenglish.engine

import java.util.Locale

/**
 * v1.2.0: two-tier kid topic selector for the pastel home screen.
 *
 * Tier 1 — [TopicCategory]: eight kid-friendly pastel tabs (놀이, 음식, 운동, 동물, 학교, 여행,
 * 계절·날씨, 상상·게임).
 * Tier 2 — [TopicSituation]: the concrete fun situations shown under the selected tab. Tapping a
 * situation fills the session topic with its natural English phrase ([TopicSituation.english]),
 * which is what the tutor speaks and what the AI prompt receives.
 *
 * Labels are kept in Korean ([labelKo]) and English ([labelEn]); the app shows Korean labels on a
 * Korean device and English labels elsewhere.
 */
data class TopicSituation(
    val id: String,
    val categoryId: String,
    val labelKo: String,
    val labelEn: String,
    /** Natural kid-friendly English topic phrase used for the conversation. */
    val english: String
) {
    val displayEnglish: String
        get() = english.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString()
        }

    fun label(korean: Boolean): String = if (korean) labelKo else labelEn
}

data class TopicCategory(
    val id: String,
    val emoji: String,
    val labelKo: String,
    val labelEn: String,
    val situations: List<TopicSituation>
) {
    fun label(korean: Boolean): String = if (korean) labelKo else labelEn
}

object TopicSituations {

    private fun situation(id: String, categoryId: String, ko: String, en: String, english: String) =
        TopicSituation(id, categoryId, ko, en, english)

    val categories: List<TopicCategory> = listOf(
        TopicCategory(
            id = "play", emoji = "🧸", labelKo = "놀이", labelEn = "Play",
            situations = listOf(
                situation("play_sledding", "play", "눈썰매 타기", "Sledding", "sledding"),
                situation("play_lego", "play", "레고 만들기", "Building Lego", "building Lego"),
                situation("play_boardgame", "play", "보드게임", "Board games", "board games"),
                situation("play_slide", "play", "놀이터 미끄럼틀", "Playground slide", "the playground slide")
            )
        ),
        TopicCategory(
            id = "food", emoji = "🍕", labelKo = "음식", labelEn = "Food",
            situations = listOf(
                situation("food_pizza", "food", "피자·떡볶이", "Pizza & tteokbokki", "pizza & tteokbokki"),
                situation("food_icecream", "food", "아이스크림 고르기", "Picking ice cream", "picking ice cream"),
                situation("food_lunch", "food", "학교 급식", "School lunch", "school lunch"),
                situation("food_cake", "food", "생일 케이크", "Birthday cake", "birthday cake")
            )
        ),
        TopicCategory(
            id = "sports", emoji = "⚽", labelKo = "운동", labelEn = "Sports",
            situations = listOf(
                situation("sports_soccer", "sports", "축구 경기", "Soccer match", "a soccer match"),
                situation("sports_pool", "sports", "수영장 가기", "Swimming pool", "going to the swimming pool"),
                situation("sports_bike", "sports", "자전거 타기", "Riding a bike", "riding a bike"),
                situation("sports_taekwondo", "sports", "줄넘기·태권도", "Jump rope & taekwondo", "jump rope & taekwondo")
            )
        ),
        TopicCategory(
            id = "animals", emoji = "🐶", labelKo = "동물", labelEn = "Animals",
            situations = listOf(
                situation("animals_puppy", "animals", "강아지 산책", "Walking a puppy", "walking a puppy"),
                situation("animals_zoo", "animals", "동물원 나들이", "Visiting the zoo", "visiting the zoo"),
                situation("animals_dinosaurs", "animals", "공룡 박사", "Dinosaur expert", "dinosaurs"),
                situation("animals_cat", "animals", "고양이 키우기", "Caring for a cat", "caring for a cat")
            )
        ),
        TopicCategory(
            id = "school", emoji = "🏫", labelKo = "학교", labelEn = "School",
            situations = listOf(
                situation("school_friend", "school", "단짝 친구", "Best friend", "a best friend"),
                situation("school_class", "school", "좋아하는 수업", "Favorite class", "a favorite class"),
                situation("school_recess", "school", "쉬는 시간", "Recess time", "recess time"),
                situation("school_art", "school", "미술 만들기", "Art class", "art class")
            )
        ),
        TopicCategory(
            id = "travel", emoji = "✈️", labelKo = "여행", labelEn = "Travel",
            situations = listOf(
                situation("travel_jeju", "travel", "제주도 여행", "Trip to Jeju", "a trip to Jeju Island"),
                situation("travel_park", "travel", "놀이공원", "Amusement park", "the amusement park"),
                situation("travel_camping", "travel", "캠핑하기", "Camping trip", "a camping trip"),
                situation("travel_plane", "travel", "비행기 타기", "Riding an airplane", "riding an airplane")
            )
        ),
        TopicCategory(
            id = "season", emoji = "☀️", labelKo = "계절·날씨", labelEn = "Seasons & weather",
            situations = listOf(
                situation("season_snow", "season", "눈 오는 날", "Snowy day", "a snowy day"),
                situation("season_rain", "season", "비 오는 날", "Rainy day", "a rainy day"),
                situation("season_summer", "season", "여름 휴가", "Summer vacation", "summer vacation"),
                situation("season_spring", "season", "벚꽃 피는 봄", "Spring cherry blossoms", "spring cherry blossoms")
            )
        ),
        TopicCategory(
            id = "imagination", emoji = "✨", labelKo = "상상·게임", labelEn = "Imagination & games",
            situations = listOf(
                situation("imagination_magic", "imagination", "마법 학교", "Magic school", "magic school"),
                situation("imagination_space", "imagination", "우주 여행", "Space adventure", "a space adventure"),
                situation("imagination_minecraft", "imagination", "마인크래프트·게임", "Favorite video game", "favorite video game"),
                situation("imagination_hero", "imagination", "슈퍼히어로", "Superhero power", "superhero powers")
            )
        )
    )

    private val situationById: Map<String, TopicSituation> =
        categories.flatMap { it.situations }.associateBy { it.id }

    private val categoryById: Map<String, TopicCategory> = categories.associateBy { it.id }

    /** All 32 situations in category order. */
    val allSituations: List<TopicSituation> get() = categories.flatMap { it.situations }

    fun findSituation(id: String?): TopicSituation? = id?.let { situationById[it] }

    fun findCategory(id: String?): TopicCategory =
        id?.let { categoryById[it] } ?: categories.first()

    /** The category that owns [situationId], or the first category when unknown. */
    fun categoryOfSituation(situationId: String?): TopicCategory? =
        findSituation(situationId)?.let { categoryById[it.categoryId] }

    fun situationsFor(categoryId: String?): List<TopicSituation> =
        findCategory(categoryId).situations
}
