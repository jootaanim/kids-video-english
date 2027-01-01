package com.jootaanim.kidsvideoenglish.engine

import java.util.Locale

/**
 * v1.2.0: turns a child's Korean topic (for example "눈썰매") into natural kid-friendly English
 * ("sledding") so the tutor's speech bubble and TTS never read raw Hangul inside an English
 * sentence such as "Let's talk about 눈썰매".
 *
 * - English input passes through untouched.
 * - Korean input is matched against a built-in dictionary (exact match first, then the longest
 *   Korean words found inside the phrase, e.g. "눈썰매 타기" → "sledding").
 * - An unknown Korean phrase never leaks Hangul: it falls back to [FALLBACK_ENGLISH]
 *   ("something fun"). When an AI provider is connected the prompt tells the model to translate
 *   the original Korean topic naturally, and [ensureEnglishOnly] guards every tutor line.
 */
object TopicTranslator {

    /** Friendly English fallback used when an offline Korean topic is not in the dictionary. */
    const val FALLBACK_ENGLISH = "something fun"

    /** Placeholder used while protecting a child's Korean name from Hangul stripping. */
    private const val PROTECT_MARK = "\u0000"

    private val HANGUL_RUN = Regex("[\\uAC00-\\uD7A3\\u1100-\\u11FF\\u3130-\\u318F]+")
    private val NORMALIZE_STRIP = Regex("[\\s·~,.!?\"'()\\[\\]{}:;\\-_/]+")
    private val SPACES = Regex("\\s+")
    private val SPACE_BEFORE_PUNCT = Regex("\\s+([,.!?])")

    data class TopicTranslation(
        val english: String,
        val korean: String = "",
        /** True when the input was English or a Korean word matched the dictionary. */
        val matched: Boolean = true,
        val hangulInput: Boolean = false
    ) {
        /** English title for the call header ("sledding" → "Sledding"). */
        val display: String
            get() = english.replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString()
            }
    }

    /**
     * Korean → English kid-topic dictionary. Keys may contain spaces; they are normalised
     * (lowercase, no spaces or punctuation) when the map is built.
     */
    private val RAW_DICTIONARY: Map<String, String> = mapOf(
        // --- Winter & snow ---
        "눈썰매" to "sledding",
        "눈썰매 타기" to "sledding",
        "썰매" to "sledding",
        "눈사람" to "a snowman",
        "눈싸움" to "a snowball fight",
        "스키" to "skiing",
        "스키장" to "a ski resort",
        "스케이트" to "ice skating",
        "스케이트장" to "the ice rink",
        "빙상장" to "the ice rink",
        "눈 오는 날" to "a snowy day",
        "겨울" to "winter",
        "얼음" to "ice",
        "크리스마스" to "Christmas",
        "산타" to "Santa Claus",
        "산타 할아버지" to "Santa Claus",
        "새해" to "New Year",
        "설날" to "Korean New Year",
        "눈" to "snow",

        // --- Food & drinks ---
        "피자" to "pizza",
        "떡볶이" to "tteokbokki",
        "피자 떡볶이" to "pizza & tteokbokki",
        "치킨" to "fried chicken",
        "라면" to "ramen",
        "라볶이" to "rabokki",
        "김치" to "kimchi",
        "김밥" to "gimbap",
        "불고기" to "bulgogi",
        "비빔밥" to "bibimbap",
        "초밥" to "sushi",
        "회전초밥" to "conveyor belt sushi",
        "햄버거" to "hamburgers",
        "감자튀김" to "French fries",
        "아이스크림" to "ice cream",
        "아이스크림 고르기" to "picking ice cream",
        "케이크" to "cake",
        "생일 케이크" to "birthday cake",
        "초콜릿" to "chocolate",
        "사탕" to "candy",
        "과자" to "snacks",
        "과일" to "fruit",
        "사과" to "apples",
        "바나나" to "bananas",
        "딸기" to "strawberries",
        "수박" to "watermelon",
        "포도" to "grapes",
        "귤" to "tangerines",
        "우유" to "milk",
        "주스" to "juice",
        "물" to "water",
        "급식" to "school lunch",
        "학교 급식" to "school lunch",
        "아침" to "breakfast",
        "아침 식사" to "breakfast",
        "점심" to "lunch",
        "저녁" to "dinner",
        "간식" to "snack",
        "빵" to "bread",
        "계란" to "eggs",
        "만두" to "dumplings",
        "돈까스" to "pork cutlet",
        "오므라이스" to "omurice",
        "팝콘" to "popcorn",
        "떡" to "rice cakes",
        "국수" to "noodles",
        "메뉴" to "the menu",
        "음식" to "food",

        // --- Sports & play ---
        "축구" to "soccer",
        "축구 경기" to "a soccer match",
        "축구공" to "a soccer ball",
        "야구" to "baseball",
        "농구" to "basketball",
        "배구" to "volleyball",
        "피구" to "dodgeball",
        "배드민턴" to "badminton",
        "탁구" to "table tennis",
        "볼링" to "bowling",
        "수영" to "swimming",
        "수영장" to "the swimming pool",
        "수영장 가기" to "going to the swimming pool",
        "태권도" to "taekwondo",
        "줄넘기" to "jump rope",
        "줄넘기 태권도" to "jump rope & taekwondo",
        "자전거" to "a bicycle",
        "자전거 타기" to "riding a bike",
        "달리기" to "running",
        "스케이트보드" to "skateboarding",
        "인라인" to "inline skating",
        "체육" to "PE class",
        "체육 시간" to "PE class",
        "운동" to "exercise",
        "운동회" to "sports day",
        "이기다" to "winning",
        "경기" to "a match",

        // --- Animals & nature ---
        "공룡" to "dinosaurs",
        "공룡 박사" to "dinosaurs",
        "강아지" to "puppies",
        "강아지 산책" to "walking a puppy",
        "개" to "dogs",
        "고양이" to "cats",
        "고양이 키우기" to "caring for a cat",
        "토끼" to "rabbits",
        "햄스터" to "hamsters",
        "물고기" to "fish",
        "금붕어" to "goldfish",
        "앵무새" to "parrots",
        "새" to "birds",
        "호랑이" to "tigers",
        "사자" to "lions",
        "코끼리" to "elephants",
        "기린" to "giraffes",
        "원숭이" to "monkeys",
        "판다" to "pandas",
        "펭귄" to "penguins",
        "북극곰" to "polar bears",
        "여우" to "foxes",
        "늑대" to "wolves",
        "말" to "horses",
        "소" to "cows",
        "돼지" to "pigs",
        "양" to "sheep",
        "사슴" to "deer",
        "거북이" to "turtles",
        "뱀" to "snakes",
        "벌" to "bees",
        "나비" to "butterflies",
        "개미" to "ants",
        "동물원" to "the zoo",
        "동물원 나들이" to "visiting the zoo",
        "동물" to "animals",
        "애완동물" to "pets",
        "고래" to "whales",
        "상어" to "sharks",
        "문어" to "octopuses",
        "나무" to "trees",
        "꽃" to "flowers",
        "식물" to "plants",
        "숲" to "the forest",
        "자연" to "nature",

        // --- School & study ---
        "학교" to "school",
        "학교 생활" to "school life",
        "친구" to "friends",
        "단짝 친구" to "a best friend",
        "선생님" to "teacher",
        "교실" to "the classroom",
        "수업" to "class",
        "좋아하는 수업" to "a favorite class",
        "쉬는 시간" to "recess time",
        "미술" to "art class",
        "미술 만들기" to "art class",
        "미술 시간" to "art class",
        "음악" to "music",
        "음악 수업" to "music class",
        "과학" to "science",
        "과학 실험" to "science experiments",
        "수학" to "math",
        "국어" to "Korean class",
        "영어" to "English class",
        "숙제" to "homework",
        "방학" to "vacation",
        "겨울방학" to "winter vacation",
        "여름방학" to "summer vacation",
        "도서관" to "the library",
        "도서관 가기" to "going to the library",
        "학원" to "academy",
        "시험" to "tests",
        "발표" to "a presentation",
        "학용품" to "school supplies",
        "책가방" to "a backpack",
        "책" to "books",
        "그림" to "drawing",
        "그리기" to "drawing",
        "만들기" to "making things",
        "글쓰기" to "writing",
        "일기" to "a diary",
        "받아쓰기" to "a spelling test",

        // --- Travel & places ---
        "여행" to "travel",
        "제주도" to "Jeju Island",
        "제주도 여행" to "a trip to Jeju Island",
        "놀이공원" to "the amusement park",
        "캠핑" to "camping",
        "캠핑하기" to "a camping trip",
        "바다" to "the beach",
        "바다 가기" to "going to the beach",
        "비행기" to "airplanes",
        "비행기 타기" to "riding an airplane",
        "기차" to "trains",
        "자동차" to "cars",
        "배" to "boats",
        "호텔" to "hotels",
        "박물관" to "museums",
        "유럽" to "Europe",
        "미국" to "the United States",
        "일본" to "Japan",
        "할머니 집" to "grandma's house",
        "우주" to "space",
        "우주 여행" to "a space adventure",
        "달" to "the moon",
        "별" to "stars",
        "화성" to "Mars",
        "외계인" to "aliens",
        "로켓" to "rockets",
        "우주비행사" to "an astronaut",

        // --- Seasons & weather ---
        "봄" to "spring",
        "여름" to "summer",
        "가을" to "autumn",
        "날씨" to "the weather",
        "비" to "rain",
        "비 오는 날" to "a rainy day",
        "태풍" to "a typhoon",
        "무지개" to "a rainbow",
        "벚꽃" to "cherry blossoms",
        "벚꽃 피는 봄" to "spring cherry blossoms",
        "여름 휴가" to "summer vacation",
        "더위" to "hot weather",
        "추위" to "cold weather",
        "바람" to "the wind",
        "구름" to "clouds",
        "하늘" to "the sky",
        "계절" to "seasons",

        // --- Imagination, games & toys ---
        "마법" to "magic",
        "마법 학교" to "magic school",
        "해리포터" to "Harry Potter",
        "슈퍼히어로" to "superhero powers",
        "히어로" to "superheroes",
        "공주" to "princesses",
        "왕자" to "princes",
        "용" to "dragons",
        "요정" to "fairies",
        "유니콘" to "unicorns",
        "로봇" to "robots",
        "레고" to "Lego",
        "레고 만들기" to "building Lego",
        "보드게임" to "board games",
        "게임" to "video games",
        "마인크래프트" to "Minecraft",
        "마인크래프트 게임" to "favorite video game",
        "포켓몬" to "Pokémon",
        "닌텐도" to "Nintendo",
        "만화" to "comics",
        "애니메이션" to "cartoons",
        "영화" to "movies",
        "유튜브" to "YouTube",
        "숨바꼭질" to "hide-and-seek",
        "얼음땡" to "freeze tag",
        "딱지" to "ddakji",
        "블록" to "blocks",
        "인형" to "dolls",
        "퍼즐" to "puzzles",
        "놀이터" to "the playground",
        "놀이터 미끄럼틀" to "the playground slide",
        "미끄럼틀" to "the slide",
        "그네" to "the swing",
        "트램폴린" to "a trampoline",
        "물놀이" to "playing in the water",
        "물총" to "water guns",
        "풍선" to "balloons",
        "장난감" to "toys",
        "놀이" to "play",

        // --- Family, home & daily life ---
        "가족" to "family",
        "엄마" to "mom",
        "아빠" to "dad",
        "동생" to "my younger sibling",
        "언니" to "my older sister",
        "오빠" to "my older brother",
        "누나" to "my older sister",
        "형" to "my older brother",
        "할머니" to "grandma",
        "할아버지" to "grandpa",
        "우리 집" to "my home",
        "집" to "home",
        "내 방" to "my room",
        "생일" to "birthday",
        "생일 파티" to "a birthday party",
        "파티" to "a party",
        "선물" to "presents",
        "꿈" to "dreams",
        "장래희망" to "dreams for the future",
        "경찰관" to "a police officer",
        "의사" to "a doctor",
        "소방관" to "a firefighter",
        "요리사" to "a chef",
        "과학자" to "a scientist",
        "가수" to "a singer",
        "축구선수" to "a soccer player",
        "환경" to "the environment",
        "지구" to "the Earth",
        "분리수거" to "recycling",
        "취미" to "hobbies",
        "주말" to "the weekend",
        "주말 계획" to "weekend plans",
        "기분" to "feelings",
        "감정" to "feelings",
        "자기소개" to "introducing myself",
        "내 소개" to "introducing myself",
        "좋아하는 것" to "favorites",
        "좋아하는 것들" to "favorites",
        "세계 문화" to "world cultures",
        "의견" to "opinions",
        "자유 대화" to "free talk"
    )

    private val DICTIONARY: Map<String, String> = LinkedHashMap<String, String>().apply {
        for ((k, v) in RAW_DICTIONARY) put(normalizeKey(k), v)
    }

    private val KEYS_LONGEST_FIRST: List<String> =
        DICTIONARY.keys.sortedByDescending { it.length }

    /** Number of Korean → English entries available offline. */
    val dictionarySize: Int get() = DICTIONARY.size

    fun containsHangul(text: String): Boolean = HANGUL_RUN.containsMatchIn(text)

    private fun normalizeKey(raw: String): String =
        raw.trim().lowercase(Locale.ROOT).replace(NORMALIZE_STRIP, "")

    /**
     * Translates [raw] into an English topic.
     * English input is returned as typed (trimmed, single-spaced). Korean input is looked up in
     * the dictionary; when nothing matches, the English fallback is returned with matched=false.
     */
    fun translate(raw: String): TopicTranslation {
        val text = raw.trim()
        if (text.isEmpty()) {
            return TopicTranslation("", "", matched = false, hangulInput = false)
        }
        if (!containsHangul(text)) {
            return TopicTranslation(text.replace(SPACES, " "), "", matched = true, hangulInput = false)
        }
        val key = normalizeKey(text)
        DICTIONARY[key]?.let { english ->
            return TopicTranslation(english, text, matched = true, hangulInput = true)
        }
        // Phrase containing known Korean words: longest words first, in the order they appear.
        val consumed = BooleanArray(key.length)
        val hits = mutableListOf<Pair<Int, String>>()
        for (k in KEYS_LONGEST_FIRST) {
            if (k.length < 2) continue
            var index = key.indexOf(k)
            while (index >= 0) {
                val range = index until index + k.length
                if (range.none { consumed[it] }) {
                    for (i in range) consumed[i] = true
                    hits += index to DICTIONARY.getValue(k)
                }
                index = key.indexOf(k, index + 1)
            }
        }
        if (hits.isNotEmpty()) {
            val english = hits.sortedBy { it.first }
                .map { it.second }
                .distinct()
                .joinToString(" and ")
            return TopicTranslation(english, text, matched = true, hangulInput = true)
        }
        return TopicTranslation(FALLBACK_ENGLISH, text, matched = false, hangulInput = true)
    }

    /** Always-English topic for prompts and speech. Blank input returns blank. */
    fun toEnglish(raw: String): String = translate(raw).english

    /** English title for the call header. Blank input returns blank. */
    fun displayTitle(raw: String): String = translate(raw).display

    /**
     * Small preview badge for the home screen input, e.g. "→ sledding". Returns null for blank or
     * already-English input (nothing to translate).
     */
    fun badgeText(raw: String): String? {
        val text = raw.trim()
        if (text.isEmpty() || !containsHangul(text)) return null
        val tr = translate(text)
        return "→ " + tr.english
    }

    /**
     * Removes Korean from an English tutor line. Korean runs that match the dictionary are
     * replaced with their English word; any other Hangul run is dropped (never spoken). The
     * child's own name ([keepTokens]) is preserved.
     */
    fun ensureEnglishOnly(line: String, keepTokens: List<String> = emptyList()): String {
        if (line.isBlank()) return ""
        if (!containsHangul(line)) return tidy(line)
        var text = line
        val protected = mutableListOf<String>()
        for (token in keepTokens.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it }.sortedByDescending { it.length }) {
            if (text.contains(token)) {
                val mark = "$PROTECT_MARK${protected.size}$PROTECT_MARK"
                text = text.replace(token, mark)
                protected += token
            }
        }
        val out = StringBuilder()
        var last = 0
        for (match in HANGUL_RUN.findAll(text)) {
            out.append(text, last, match.range.first)
            val run = match.value
            val tr = translate(run)
            if (tr.matched) {
                out.append(tr.english)
            }
            last = match.range.last + 1
        }
        out.append(text, last, text.length)
        var result = out.toString()
        protected.forEachIndexed { index, token ->
            result = result.replace("$PROTECT_MARK$index$PROTECT_MARK", token)
        }
        return tidy(result)
    }

    private fun tidy(text: String): String =
        text.replace(SPACES, " ")
            .replace(SPACE_BEFORE_PUNCT, "$1")
            .trim()

    /** All dictionary keys (normalised) — used by tests to check coverage. */
    fun allKeys(): Set<String> = DICTIONARY.keys
}
