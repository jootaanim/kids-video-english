package com.jootaanim.kidsvideoenglish.engine

/**
 * Offline Korean meanings for common sentences a child says in the first lessons.
 * Used by the free engine so the review note can always show "뜻" when it is known.
 */
object Phrasebook {

    private val pairs: List<Pair<String, String>> = listOf(
        "My name is Joon." to "내 이름은 준입니다.",
        "My name is Mina." to "내 이름은 미나입니다.",
        "I am ten years old." to "나는 10살입니다.",
        "I am 10 years old." to "나는 10살입니다.",
        "I am eleven years old." to "나는 11살입니다.",
        "I am nine years old." to "나는 9살입니다.",
        "I am eight years old." to "나는 8살입니다.",
        "I live in Seoul." to "나는 서울에 살아요.",
        "I live in Oksu-dong." to "나는 옥수동에 살아요.",
        "I am in the fourth grade." to "나는 4학년이에요.",
        "I am in the 4th grade." to "나는 4학년이에요.",
        "I am in the second grade." to "나는 2학년이에요.",
        "I have a sister and a brother." to "나는 여동생과 남동생이 있어요.",
        "I have two sisters." to "나는 여동생이 둘 있어요.",
        "I have one brother." to "나는 남동생이 하나 있어요.",
        "My family has four people." to "우리 가족은 네 명이에요.",
        "There are four people in my family." to "우리 가족은 네 명이에요.",
        "My mom is kind." to "우리 엄마는 다정해요.",
        "My dad is funny." to "우리 아빠는 재미있어요.",
        "I go to school by bus." to "나는 버스를 타고 학교에 가요.",
        "I go to school on foot." to "나는 걸어서 학교에 가요.",
        "I walk to school." to "나는 걸어서 학교에 가요.",
        "School starts at nine." to "학교는 9시에 시작해요.",
        "My favorite subject is math." to "내가 제일 좋아하는 과목은 수학이에요.",
        "My favorite subject is English." to "내가 제일 좋아하는 과목은 영어예요.",
        "My favorite subject is music." to "내가 제일 좋아하는 과목은 음악이에요.",
        "My favorite subject is P.E." to "내가 제일 좋아하는 과목은 체육이에요.",
        "My favorite subject is art." to "내가 제일 좋아하는 과목은 미술이에요.",
        "My best friend is Jisoo." to "내 가장 친한 친구는 지수예요.",
        "I eat lunch at school." to "나는 학교에서 점심을 먹어요.",
        "I played with my friend." to "나는 친구랑 놀았어요.",
        "I like soccer." to "나는 축구를 좋아해요.",
        "I like basketball." to "나는 농구를 좋아해요.",
        "I like to read books." to "나는 책 읽는 걸 좋아해요.",
        "I like to draw pictures." to "나는 그림 그리는 걸 좋아해요.",
        "I like to play games." to "나는 게임하는 걸 좋아해요.",
        "I like listening to music." to "나는 음악 듣는 걸 좋아해요.",
        "I like pizza." to "나는 피자를 좋아해요.",
        "I like fried chicken." to "나는 후라이드 치킨을 좋아해요.",
        "I like ice cream." to "나는 아이스크림을 좋아해요.",
        "I like apples." to "나는 사과를 좋아해요.",
        "I like kimchi stew." to "나는 김치찌개를 좋아해요.",
        "I like tteokbokki." to "나는 떡볶이를 좋아해요.",
        "My favorite food is pizza." to "내가 제일 좋아하는 음식은 피자예요.",
        "I went to Busan." to "나는 부산에 갔어요.",
        "I went to Jeju Island." to "나는 제주도에 갔어요.",
        "I went to the beach." to "나는 바다에 갔어요.",
        "I went to the park yesterday." to "나는 어제 공원에 갔어요.",
        "I went to school yesterday." to "나는 어제 학교에 갔어요.",
        "I played soccer yesterday." to "나는 어제 축구를 했어요.",
        "I ate pizza yesterday." to "나는 어제 피자를 먹었어요.",
        "I watched a movie yesterday." to "나는 어제 영화를 봤어요.",
        "I swam in the pool." to "나는 수영장에서 수영했어요.",
        "I am happy." to "나는 행복해요.",
        "I am excited." to "나는 신나요.",
        "I am bored." to "나는 지루해요.",
        "It is fun." to "그건 재미있어요.",
        "It is delicious." to "그건 맛있어요.",
        "I have a dog." to "나는 강아지가 있어요.",
        "I have a cat." to "나는 고양이가 있어요.",
        "Its name is Coco." to "그 이름은 코코예요.",
        "I want to go to the zoo." to "나는 동물원에 가고 싶어요.",
        "I want to play soccer." to "나는 축구를 하고 싶어요.",
        "I play soccer with my dad." to "나는 아빠와 축구를 해요.",
        "I study English every day." to "나는 매일 영어를 공부해요.",
        "I am good at drawing." to "나는 그림을 잘 그려요.",
        "I can swim well." to "나는 수영을 잘해요.",
        "Yes, I do." to "네, 그래요.",
        "No, I don't." to "아니요, 안 그래요.",
        "Thank you." to "고마워요.",
        "Nice to meet you." to "만나서 반가워요."
    )

    val meaningMap: Map<String, String> = pairs.associate {
        CorrectionEngine.normalizeKey(it.first) to it.second
    }

    fun meaning(sentence: String): String =
        meaningMap[CorrectionEngine.normalizeKey(sentence)] ?: ""
}
