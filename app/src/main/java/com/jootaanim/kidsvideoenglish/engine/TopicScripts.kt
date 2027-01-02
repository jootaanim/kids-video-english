package com.jootaanim.kidsvideoenglish.engine

/** A multi-turn script for one topic at one English level, used by the offline free engine. */
data class TopicScript(
    val opening: Bilingual,
    val prompts: List<Bilingual>,
    val followUps: List<Bilingual>,
    val aiGuide: String = ""
)

/**
 * Multi-turn offline scripts for all 24 topics and 3 English levels.
 * - STARTER: very short, easy questions with lots of praise.
 * - BEGINNER: everyday conversation questions.
 * - INTERMEDIATE: "Why?", "How did you feel?", opinion and expansion questions.
 */
object TopicScripts {

    private fun b(en: String, ko: String) = Bilingual(en, ko)

    private fun sc(opening: Bilingual, prompts: List<Bilingual>, followUps: List<Bilingual>) =
        TopicScript(opening, prompts, followUps)

    private fun topic(guide: String, starter: TopicScript, beginner: TopicScript, intermediate: TopicScript):
        Map<EnglishLevel, TopicScript> = mapOf(
        EnglishLevel.STARTER to starter.copy(aiGuide = guide),
        EnglishLevel.BEGINNER to beginner.copy(aiGuide = guide),
        EnglishLevel.INTERMEDIATE to intermediate.copy(aiGuide = guide)
    )

    private val scripts: Map<TopicId, Map<EnglishLevel, TopicScript>> = mapOf(
        TopicId.SELF_INTRO to topic(
            "getting to know the child: name, age, town, grade, family, favorite subject",
            sc(
                b("Hi! What is your name?", "안녕! 이름이 뭐야?"),
                listOf(
                    b("How old are you?", "몇 살이야?"),
                    b("Do you like school?", "학교 좋아해?"),
                    b("What color do you like?", "무슨 색깔 좋아해?")
                ),
                listOf(
                    b("Good! Tell me your name again.", "좋아! 이름을 한 번 더 말해 줘."),
                    b("Nice! What do you like?", "멋지다! 뭐를 좋아해?")
                )
            ),
            sc(
                b("Hi! Nice to meet you. What is your name?", "안녕! 만나서 반가워. 이름이 뭐야?"),
                listOf(
                    b("How old are you?", "몇 살이야?"),
                    b("Where do you live?", "어디에 살아?"),
                    b("What grade are you in?", "몇 학년이야?"),
                    b("Who is in your family?", "가족은 누가 있어?"),
                    b("What do you like to do after school?", "학교 끝나고 뭐 하는 걸 좋아해?"),
                    b("What is your favorite subject?", "제일 좋아하는 과목은 뭐야?")
                ),
                listOf(
                    b("Tell me one more thing about yourself!", "너에 대해 한 가지 더 알려 줘!"),
                    b("That's cool! What else should I know about you?", "멋지다! 또 어떤 걸 알려 줄래?"),
                    b("Nice! Can you say it in a longer sentence?", "좋아! 좀 더 긴 문장으로 말해 볼까?")
                )
            ),
            sc(
                b("Hi! Nice to meet you. Can you tell me a little about yourself?", "안녕! 만나서 반가워. 너에 대해 조금 이야기해 줄래?"),
                listOf(
                    b("What is something you are really good at?", "네가 진짜 잘하는 게 뭐야?"),
                    b("What do you like most about your school?", "학교에서 제일 좋아하는 점은 뭐야?"),
                    b("How do you feel on the first day of school? Why?", "개학 첫날 기분이 어때? 왜?"),
                    b("If you could tell a new friend one thing about you, what would it be?", "새 친구에게 너에 대해 한 가지를 말한다면 뭐라고 할래?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Tell me more about it!", "그것에 대해 더 이야기해 줘!"),
                    b("How did that make you feel?", "그때 기분이 어땠어?")
                )
            )
        ),
        TopicId.COLORS_NUMBERS to topic(
            "colors, numbers, counting, and simple favorites",
            sc(
                b("Hi! What color do you like?", "안녕! 무슨 색을 좋아해?"),
                listOf(
                    b("What is your favorite color?", "제일 좋아하는 색은 뭐야?"),
                    b("Can you count to ten in English?", "영어로 하나부터 열까지 셀 수 있어?"),
                    b("How many apples do you see?", "사과가 몇 개 보여?")
                ),
                listOf(
                    b("Great! What color is this?", "잘했어! 이건 무슨 색이야?"),
                    b("Good! Can you say one more number?", "좋아! 숫자 하나만 더 말해 볼까?")
                )
            ),
            sc(
                b("Hi! Let's talk about colors and numbers. What is your favorite color?", "안녕! 색깔과 숫자에 대해 이야기해 보자. 제일 좋아하는 색은 뭐야?"),
                listOf(
                    b("What color is your backpack?", "네 가방은 무슨 색이야?"),
                    b("What is your lucky number? Why?", "네 행운의 숫자는 뭐야? 왜?"),
                    b("How many people are in your family?", "우리 가족은 모두 몇 명이야?"),
                    b("What color do you like to wear?", "무슨 색 옷 입는 걸 좋아해?")
                ),
                listOf(
                    b("Why do you like that color?", "왜 그 색을 좋아해?"),
                    b("Tell me more about it!", "그것에 대해 더 이야기해 줘!"),
                    b("Can you count something in your room?", "네 방에 있는 걸 세어 볼래?")
                )
            ),
            sc(
                b("Let's talk about colors and numbers. Do colors change how you feel?", "색깔과 숫자에 대해 이야기해 보자. 색깔에 따라 기분이 달라져?"),
                listOf(
                    b("Which color makes you feel happy or calm? Why?", "어떤 색이 너를 행복하거나 차분하게 해? 왜?"),
                    b("Why are numbers important in our life?", "우리 생활에서 숫자는 왜 중요할까?"),
                    b("What is a color that you think is special in Korea?", "한국에서 특별하다고 생각하는 색은 뭐야?"),
                    b("If you made a new color, what would it look like?", "새로운 색을 만든다면 어떤 색일 것 같아?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Can you explain it more?", "조금 더 설명해 줄래?"),
                    b("How did you feel when you saw it?", "그걸 봤을 때 기분이 어땠어?")
                )
            )
        ),
        TopicId.ANIMALS to topic(
            "animals: pets, favorite animals, what animals eat and where they live",
            sc(
                b("Hi! What is your favorite animal?", "안녕! 제일 좋아하는 동물은 뭐야?"),
                listOf(
                    b("Do you have a pet?", "키우는 동물이 있어?"),
                    b("What does a cat say?", "고양이는 뭐라고 울어?"),
                    b("Do you like big animals or small animals?", "큰 동물이 좋아, 작은 동물이 좋아?")
                ),
                listOf(
                    b("Cute! Tell me about it.", "귀엽다! 그것에 대해 말해 줘."),
                    b("Nice! What animal do you want to see?", "좋아! 어떤 동물을 보고 싶어?")
                )
            ),
            sc(
                b("Hello! Let's talk about animals. What is your favorite animal?", "안녕! 동물에 대해 이야기해 보자. 제일 좋아하는 동물은 뭐야?"),
                listOf(
                    b("Do you have a pet? What is its name?", "키우는 동물이 있어? 이름은 뭐야?"),
                    b("Where does a lion live?", "사자는 어디에 살아?"),
                    b("What does a rabbit like to eat?", "토끼는 뭘 먹는 걸 좋아해?"),
                    b("Which animal is the fastest?", "제일 빠른 동물은 뭐야?")
                ),
                listOf(
                    b("Why do you like it?", "왜 그 동물을 좋아해?"),
                    b("Tell me more about it!", "그것에 대해 더 이야기해 줘!"),
                    b("What animal do you want to learn about?", "어떤 동물에 대해 더 알고 싶어?")
                )
            ),
            sc(
                b("Let's talk about animals. Why do you think people love animals so much?", "동물에 대해 이야기해 보자. 사람들은 왜 동물을 그렇게 좋아할까?"),
                listOf(
                    b("What can we learn from animals?", "동물에게서 무엇을 배울 수 있을까?"),
                    b("How can we protect animals and their homes?", "동물과 동물의 집을 어떻게 지킬 수 있을까?"),
                    b("If you could be an animal for a day, which one would you choose? Why?", "하루 동안 동물이 될 수 있다면 어떤 동물을 고를래? 왜?"),
                    b("How do you feel when you see a stray animal?", "길 잃은 동물을 보면 어떤 기분이 들어?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Can you give an example?", "예를 하나 들어 줄래?"),
                    b("What would you do to help?", "돕기 위해 무엇을 하겠어?")
                )
            )
        ),
        TopicId.TOYS_PLAY to topic(
            "toys, games, playground fun, and what the child likes to play",
            sc(
                b("Hi! What is your favorite toy?", "안녕! 제일 좋아하는 장난감은 뭐야?"),
                listOf(
                    b("Do you like cars or dolls?", "자동차 좋아해, 인형 좋아해?"),
                    b("What do you play with your friend?", "친구랑 뭐 하고 놀아?"),
                    b("Is your toy big or small?", "네 장난감은 커, 작아?")
                ),
                listOf(
                    b("Fun! Tell me more.", "재미있겠다! 더 말해 줘."),
                    b("Nice! What toy do you want?", "좋아! 무슨 장난감 갖고 싶어?")
                )
            ),
            sc(
                b("Hello! Let's talk about toys and play. What is your favorite toy?", "안녕! 장난감과 놀이에 대해 이야기해 보자. 제일 좋아하는 장난감은 뭐야?"),
                listOf(
                    b("What is your favorite game to play?", "제일 좋아하는 놀이는 뭐야?"),
                    b("Who do you like to play with?", "누구랑 노는 걸 좋아해?"),
                    b("Where do you play, at home or outside?", "어디서 놀아, 집에서 아니면 밖에서?"),
                    b("What toy do you want to get next?", "다음에 갖고 싶은 장난감은 뭐야?")
                ),
                listOf(
                    b("Why do you like it?", "왜 그걸 좋아해?"),
                    b("Tell me more about it!", "그것에 대해 더 이야기해 줘!"),
                    b("How do you play the game?", "그 놀이는 어떻게 해?")
                )
            ),
            sc(
                b("Let's talk about toys and play. What was your favorite toy when you were little?", "장난감과 놀이에 대해 이야기해 보자. 어릴 때 제일 좋아했던 장난감은 뭐였어?"),
                listOf(
                    b("Why do you think some toys are still fun to play with years later?", "왜 어떤 장난감은 몇 년이 지나도 재미있을까?"),
                    b("What is a game that you made up with your friends?", "친구들과 직접 만든 놀이가 있어?"),
                    b("How do you feel when you lose a game?", "놀이에서 지면 기분이 어때?"),
                    b("What toy would you make for a younger child? Why?", "어린 동생에게 만들어 주고 싶은 장난감은 뭐야? 왜?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Can you explain it more?", "조금 더 설명해 줄래?"),
                    b("What happened next?", "그다음에는 무슨 일이 있었어?")
                )
            )
        ),
        TopicId.WEATHER_SEASONS to topic(
            "weather, seasons, what the child does in each season, and favorite weather",
            sc(
                b("Hi! How is the weather today?", "안녕! 오늘 날씨 어때?"),
                listOf(
                    b("Do you like sunny days?", "맑은 날 좋아해?"),
                    b("What is your favorite season?", "제일 좋아하는 계절은 뭐야?"),
                    b("Is it cold today?", "오늘 추워?")
                ),
                listOf(
                    b("Great! What do you do on rainy days?", "좋아! 비 오는 날엔 뭐 해?"),
                    b("Nice! What do you wear in winter?", "멋지다! 겨울에 뭐 입어?")
                )
            ),
            sc(
                b("Hello! Let's talk about weather and seasons. What is the weather like today?", "안녕! 날씨와 계절에 대해 이야기해 보자. 오늘 날씨는 어때?"),
                listOf(
                    b("What is your favorite season? Why?", "제일 좋아하는 계절은 뭐야? 왜?"),
                    b("What do you do on a rainy day?", "비 오는 날엔 뭐 해?"),
                    b("What do you wear in summer?", "여름에 뭐 입어?"),
                    b("Which season is the best for playing outside?", "밖에서 놀기 제일 좋은 계절은 언제야?")
                ),
                listOf(
                    b("Why do you like that season?", "왜 그 계절을 좋아해?"),
                    b("Tell me more about it!", "그것에 대해 더 이야기해 줘!"),
                    b("What is the weather like in your town now?", "지금 우리 동네 날씨는 어때?")
                )
            ),
            sc(
                b("Let's talk about weather and seasons. How does the weather change your mood?", "날씨와 계절에 대해 이야기해 보자. 날씨가 기분을 어떻게 바꾸는 것 같아?"),
                listOf(
                    b("Why are seasons different around the world?", "왜 세계 여러 곳마다 계절이 다를까?"),
                    b("How does the weather affect what you do on weekends?", "날씨가 주말에 하는 일에 어떤 영향을 줘?"),
                    b("What is your favorite kind of weather? How do you feel on those days?", "제일 좋아하는 날씨는 뭐야? 그런 날 기분이 어때?"),
                    b("What can we do to stay safe in very hot or very cold weather?", "아주 덥거나 추운 날에 안전하려면 어떻게 해야 할까?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Can you give an example?", "예를 하나 들어 줄래?"),
                    b("How did you feel then?", "그때 기분이 어땠어?")
                )
            )
        ),
        TopicId.FEELINGS to topic(
            "feelings and emotions: happy, sad, angry, excited, and what helps the child feel better",
            sc(
                b("Hi! How do you feel today?", "안녕! 오늘 기분이 어때?"),
                listOf(
                    b("Are you happy today?", "오늘 행복해?"),
                    b("What makes you smile?", "뭐가 너를 웃게 해?"),
                    b("Do you feel sleepy at night?", "밤에 졸려?")
                ),
                listOf(
                    b("Okay! What makes you happy?", "그렇구나! 뭐가 너를 행복하게 해?"),
                    b("Good! How do you feel now?", "좋아! 지금 기분이 어때?")
                )
            ),
            sc(
                b("Hello! Let's talk about feelings. How do you feel today?", "안녕! 기분에 대해 이야기해 보자. 오늘 기분이 어때?"),
                listOf(
                    b("What makes you happy?", "뭐가 너를 행복하게 해?"),
                    b("What do you do when you feel sad?", "슬플 때 뭐 해?"),
                    b("When do you feel excited?", "언제 신나?"),
                    b("Who do you talk to when you are angry?", "화날 때 누구에게 이야기해?")
                ),
                listOf(
                    b("Why do you feel that way?", "왜 그런 기분이 들어?"),
                    b("Tell me more about it!", "그것에 대해 더 이야기해 줘!"),
                    b("What helps you feel better?", "기분이 나아지는 데 뭐가 도움이 돼?")
                )
            ),
            sc(
                b("Let's talk about feelings. Why do you think it is important to talk about how we feel?", "기분에 대해 이야기해 보자. 왜 자기 기분을 이야기하는 게 중요하다고 생각해?"),
                listOf(
                    b("What do you do when you feel nervous about something?", "뭔가 긴장될 때 어떻게 해?"),
                    b("How can you tell when a friend is feeling sad?", "친구가 슬퍼하고 있는 걸 어떻게 알 수 있어?"),
                    b("How did you feel after you solved a hard problem?", "어려운 문제를 해결한 후 기분이 어땠어?"),
                    b("Why do people sometimes hide their feelings?", "사람들은 왜 가끔 자기 감정을 숨길까?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Can you explain it more?", "조금 더 설명해 줄래?"),
                    b("What would you say to a friend who feels down?", "기분이 가라앉은 친구에게 뭐라고 말해 줄래?")
                )
            )
        ),
        TopicId.MY_HOME to topic(
            "home: rooms, family routines, the child's room, and what they do at home",
            sc(
                b("Hi! What is in your home?", "안녕! 우리 집에 뭐가 있어?"),
                listOf(
                    b("What is your favorite room?", "제일 좋아하는 방은 뭐야?"),
                    b("Do you have your own room?", "네 방이 따로 있어?"),
                    b("What do you do at home?", "집에서 뭐 해?")
                ),
                listOf(
                    b("Nice! What is in your room?", "좋아! 네 방에 뭐가 있어?"),
                    b("Great! Who is at home with you?", "좋아! 집에 누구랑 같이 있어?")
                )
            ),
            sc(
                b("Hello! Let's talk about your home. What is your favorite place at home?", "안녕! 우리 집에 대해 이야기해 보자. 집에서 제일 좋아하는 곳은 어디야?"),
                listOf(
                    b("What is in your room?", "네 방에는 뭐가 있어?"),
                    b("What do you do with your family at home?", "집에서 가족과 뭐 해?"),
                    b("Which room is the biggest in your home?", "우리 집에서 제일 큰 방은 어디야?"),
                    b("What do you like to do in your bedroom?", "네 방에서 뭐 하는 걸 좋아해?")
                ),
                listOf(
                    b("Why do you like that place?", "왜 그곳을 좋아해?"),
                    b("Tell me more about it!", "그것에 대해 더 이야기해 줘!"),
                    b("What is special about your home?", "우리 집의 특별한 점은 뭐야?")
                )
            ),
            sc(
                b("Let's talk about home. What makes a house feel like home to you?", "우리 집에 대해 이야기해 보자. 어떤 집이 '우리 집'처럼 느껴지는 것 같아?"),
                listOf(
                    b("Which room in your home do you use the most? Why?", "집에서 어느 방을 제일 많이 써? 왜?"),
                    b("How does your home change on weekends?", "주말에는 집 분위기가 어떻게 달라져?"),
                    b("What would you change in your home if you could? Why?", "우리 집에서 바꿀 수 있다면 무엇을 바꿀래? 왜?"),
                    b("How do you feel when you come home after a long day?", "긴 하루를 보내고 집에 오면 기분이 어때?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Can you explain it more?", "조금 더 설명해 줄래?"),
                    b("What would it look like?", "그건 어떻게 생겼을까?")
                )
            )
        ),
        TopicId.FAVORITES to topic(
            "the child's favorite things: colors, animals, games, characters, songs, seasons, books",
            sc(
                b("Hi! What is your favorite color?", "안녕! 제일 좋아하는 색은 뭐야?"),
                listOf(
                    b("What is your favorite animal?", "제일 좋아하는 동물은 뭐야?"),
                    b("What is your favorite food?", "제일 좋아하는 음식은 뭐야?"),
                    b("What is your favorite toy?", "제일 좋아하는 장난감은 뭐야?")
                ),
                listOf(
                    b("Nice! Why do you like it?", "좋아! 왜 그걸 좋아해?"),
                    b("Good! What else do you like?", "좋아! 또 뭐를 좋아해?")
                )
            ),
            sc(
                b("Hi! Let's talk about your favorite things. What is your favorite color?", "안녕! 좋아하는 것들에 대해 이야기해 보자. 제일 좋아하는 색깔은 뭐야?"),
                listOf(
                    b("What is your favorite animal?", "제일 좋아하는 동물은 뭐야?"),
                    b("What is your favorite game?", "제일 좋아하는 게임은 뭐야?"),
                    b("Who is your favorite character?", "제일 좋아하는 캐릭터는 누구야?"),
                    b("What is your favorite song?", "제일 좋아하는 노래는 뭐야?"),
                    b("What is your favorite season? Why?", "제일 좋아하는 계절은 뭐야? 왜?"),
                    b("What is your favorite book?", "제일 좋아하는 책은 뭐야?")
                ),
                listOf(
                    b("Why do you like it?", "왜 그걸 좋아해?"),
                    b("Tell me more about it!", "그것에 대해 더 이야기해 줘!"),
                    b("Do you like it with your friends too?", "친구들도 그걸 좋아해?")
                )
            ),
            sc(
                b("Hi! Let's talk about the things you love. What is something you love that your friends do not know about?", "안녕! 네가 좋아하는 것들에 대해 이야기해 보자. 친구들은 모르는 네가 좋아하는 게 있어?"),
                listOf(
                    b("What is your favorite thing these days, and why?", "요즘 제일 좋아하는 것은 뭐야? 왜?"),
                    b("Why do our favorite things change as we grow up?", "자라면서 왜 좋아하는 것이 바뀌는 걸까?"),
                    b("What is something you used to like but do not like anymore?", "예전엔 좋아했는데 지금은 싫어진 게 있어?"),
                    b("How do you feel when you share your favorite thing with a friend?", "좋아하는 걸 친구와 나누면 기분이 어때?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Can you explain it more?", "조금 더 설명해 줄래?"),
                    b("Tell me more about it!", "그것에 대해 더 이야기해 줘!")
                )
            )
        ),
        TopicId.FAMILY to topic(
            "family members, what the child likes to do with them, and happy moments",
            sc(
                b("Hi! How many people are in your family?", "안녕! 우리 가족은 모두 몇 명이야?"),
                listOf(
                    b("Who is in your family?", "가족은 누가 있어?"),
                    b("Do you have a brother or sister?", "형제나 자매가 있어?"),
                    b("Who makes you laugh?", "누가 너를 웃게 해?")
                ),
                listOf(
                    b("Lovely! Who do you play with?", "사랑스럽다! 누구랑 놀아?"),
                    b("Good! What do you do together?", "좋아! 함께 뭐 해?")
                )
            ),
            sc(
                b("Hello! Let's talk about your family. How many people are in your family?", "안녕! 가족에 대해 이야기해 보자. 우리 가족은 모두 몇 명이야?"),
                listOf(
                    b("Who is in your family?", "가족은 누가 있어?"),
                    b("What does your mom or dad like to do?", "엄마나 아빠는 뭘 좋아하셔?"),
                    b("Do you have a brother or a sister?", "형제나 자매가 있어?"),
                    b("What do you like to do together?", "함께 뭐 하는 걸 좋아해?"),
                    b("Who makes you laugh the most?", "누가 제일 웃기게 해?"),
                    b("What do you do on weekends with your family?", "주말에 가족과 뭐 해?")
                ),
                listOf(
                    b("Tell me something about your family!", "가족에 대해 한 가지 더 알려 줘!"),
                    b("Who do you like to play with?", "누구랑 노는 걸 좋아해?"),
                    b("What is a happy moment with your family?", "가족과의 행복한 순간은 뭐야?")
                )
            ),
            sc(
                b("Let's talk about family. What do you think makes a family special?", "가족에 대해 이야기해 보자. 가족을 특별하게 만드는 건 뭐라고 생각해?"),
                listOf(
                    b("How are you similar to or different from your family members?", "가족과 비슷한 점이나 다른 점은 뭐야?"),
                    b("What is a rule in your family that you think is important? Why?", "우리 집에서 중요한 규칙은 뭐라고 생각해? 왜?"),
                    b("How do you help your family at home?", "집에서 가족을 어떻게 도와?"),
                    b("How did you feel during your favorite family moment?", "가족과의 가장 좋았던 순간에 기분이 어땠어?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Can you give an example?", "예를 하나 들어 줄래?"),
                    b("Tell me more about your family!", "가족에 대해 더 이야기해 줘!")
                )
            )
        ),
        TopicId.BIRTHDAY_PARTY to topic(
            "birthdays and parties: dates, presents, food, games, and fun memories",
            sc(
                b("Hi! When is your birthday?", "안녕! 네 생일은 언제야?"),
                listOf(
                    b("Do you like birthday parties?", "생일 파티 좋아해?"),
                    b("What cake do you like?", "무슨 케이크 좋아해?"),
                    b("Who comes to your party?", "파티에 누가 와?")
                ),
                listOf(
                    b("Wow! What present do you want?", "와! 무슨 선물 갖고 싶어?"),
                    b("Yum! What do you do at the party?", "맛있겠다! 파티에서 뭐 해?")
                )
            ),
            sc(
                b("Hello! Let's talk about birthdays. When is your birthday?", "안녕! 생일에 대해 이야기해 보자. 네 생일은 언제야?"),
                listOf(
                    b("How do you celebrate your birthday?", "생일을 어떻게 보내?"),
                    b("What is your favorite birthday food?", "생일에 제일 좋아하는 음식은 뭐야?"),
                    b("What is the best birthday present you got?", "받은 선물 중에 제일 좋았던 건 뭐야?"),
                    b("What do you want to do on your next birthday?", "다음 생일에는 뭐 하고 싶어?")
                ),
                listOf(
                    b("Why do you like it?", "왜 그걸 좋아해?"),
                    b("Tell me more about it!", "그것에 대해 더 이야기해 줘!"),
                    b("How did you feel that day?", "그날 기분이 어땠어?")
                )
            ),
            sc(
                b("Let's talk about birthdays and parties. Why do you think birthdays are special?", "생일과 파티에 대해 이야기해 보자. 왜 생일이 특별하다고 생각해?"),
                listOf(
                    b("How have your birthday parties changed as you got older?", "자라면서 생일 파티가 어떻게 달라졌어?"),
                    b("What makes a party fun for everyone?", "모두에게 즐거운 파티는 어떻게 만들까?"),
                    b("How do you feel when you give a present instead of getting one?", "선물을 받는 대신 줄 때 기분이 어때?"),
                    b("What would your dream birthday party be like? Why?", "꿈의 생일 파티는 어떤 모습일까? 왜?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Can you explain it more?", "조금 더 설명해 줄래?"),
                    b("What happened next?", "그다음에는 무슨 일이 있었어?")
                )
            )
        ),
        TopicId.SCHOOL to topic(
            "school life: subjects, friends, lunch, ways to get to school, fun and hard things at school",
            sc(
                b("Hi! Do you like school?", "안녕! 학교 좋아해?"),
                listOf(
                    b("What do you do at school?", "학교에서 뭐 해?"),
                    b("Who is your teacher?", "선생님은 누구야?"),
                    b("What is your favorite class?", "제일 좋아하는 수업은 뭐야?")
                ),
                listOf(
                    b("Good! What do you eat for lunch?", "좋아! 점심으로 뭐 먹어?"),
                    b("Nice! Who do you play with at school?", "멋지다! 학교에서 누구랑 놀아?")
                )
            ),
            sc(
                b("Hello! Let's talk about school life. What time does school start?", "안녕! 학교 생활에 대해 이야기해 보자. 학교는 몇 시에 시작해?"),
                listOf(
                    b("What is your favorite subject at school?", "학교에서 제일 좋아하는 과목은 뭐야?"),
                    b("Who is your best friend at school?", "학교에서 제일 친한 친구는 누구야?"),
                    b("What do you do at lunch time?", "점심시간에는 뭐 해?"),
                    b("How do you go to school?", "학교에 어떻게 가?"),
                    b("What is fun at school these days?", "요즘 학교에서 뭐가 재미있어?"),
                    b("Is there anything hard at school?", "학교에서 힘든 건 뭐가 있어?")
                ),
                listOf(
                    b("What did you learn at school today?", "오늘 학교에서 뭐 배웠어?"),
                    b("Which class do you like the most?", "어떤 수업이 제일 좋아?"),
                    b("Tell me more about your school day!", "학교에서의 하루를 더 이야기해 줘!")
                )
            ),
            sc(
                b("Hello! Let's talk about school. What makes a good school day for you?", "안녕! 학교 생활에 대해 이야기해 보자. 어떤 날이 좋은 학교 생활이야?"),
                listOf(
                    b("What is the most interesting thing you learned at school this week?", "이번 주에 학교에서 배운 것 중 가장 흥미로웠던 건 뭐야?"),
                    b("Why do you think some subjects are harder than others?", "왜 어떤 과목은 다른 과목보다 어렵다고 느낄까?"),
                    b("How do you feel when you have to speak in front of the class?", "반 친구들 앞에서 발표할 때 기분이 어때?"),
                    b("If you could change one thing about school, what would it be? Why?", "학교에서 한 가지를 바꿀 수 있다면 뭘 바꿀래? 왜?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Can you give an example?", "예를 하나 들어 줄래?"),
                    b("How did that make you feel?", "그때 기분이 어땠어?")
                )
            )
        ),
        TopicId.FRIENDS to topic(
            "friendship: best friends, what friends do together, sharing, and solving disagreements",
            sc(
                b("Hi! Who is your best friend?", "안녕! 제일 친한 친구는 누구야?"),
                listOf(
                    b("What do you do with your friend?", "친구랑 뭐 해?"),
                    b("Is your friend funny?", "친구가 재미있어?"),
                    b("Do you share toys with your friend?", "친구와 장난감을 나눠?")
                ),
                listOf(
                    b("Great! Tell me about your friend.", "좋아! 친구에 대해 말해 줘."),
                    b("Nice! Who do you like to play with?", "멋지다! 누구랑 놀고 싶어?")
                )
            ),
            sc(
                b("Hello! Let's talk about friends. Who is your best friend?", "안녕! 친구에 대해 이야기해 보자. 제일 친한 친구는 누구야?"),
                listOf(
                    b("What do you like to do together?", "함께 뭐 하는 걸 좋아해?"),
                    b("What makes a good friend?", "좋은 친구는 어떤 친구라고 생각해?"),
                    b("What do you do when you have a fight with a friend?", "친구와 싸웠을 때 어떻게 해?"),
                    b("Who is a new friend you met recently?", "최근에 새로 사귄 친구는 누구야?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Tell me more about it!", "그것에 대해 더 이야기해 줘!"),
                    b("How do you feel when you are with your friend?", "친구와 함께 있을 때 기분이 어때?")
                )
            ),
            sc(
                b("Let's talk about friendship. What qualities do you think are most important in a friend?", "우정에 대해 이야기해 보자. 친구에게 가장 중요한 점은 뭐라고 생각해?"),
                listOf(
                    b("How can friends disagree without hurting each other?", "친구끼리 서로 상처 주지 않고 의견이 다를 수 있을까?"),
                    b("What is a nice thing a friend did for you recently? How did you feel?", "최근에 친구가 해 준 고마운 일은 뭐야? 기분이 어땠어?"),
                    b("Why do some friendships last for a long time?", "왜 어떤 우정은 오래 지속될까?"),
                    b("What would you do if a classmate was being left out?", "반 친구가 따돌림을 받고 있다면 어떻게 하겠어?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Can you give an example?", "예를 하나 들어 줄래?"),
                    b("How would you help?", "어떻게 도와줄 수 있을까?")
                )
            )
        ),
        TopicId.FOOD to topic(
            "food: favorite dishes, meals, cooking, dislikes, and family recipes",
            sc(
                b("Hi! What is your favorite food?", "안녕! 제일 좋아하는 음식은 뭐야?"),
                listOf(
                    b("Do you like pizza?", "피자 좋아해?"),
                    b("What do you eat for lunch?", "점심으로 뭐 먹어?"),
                    b("What fruit do you like?", "무슨 과일 좋아해?")
                ),
                listOf(
                    b("Yummy! Who cooks for you?", "맛있겠다! 누가 만들어 줘?"),
                    b("Great! What do you want to eat now?", "좋아! 지금 뭐 먹고 싶어?")
                )
            ),
            sc(
                b("Hello! Let's talk about food. What is your favorite food?", "안녕! 음식에 대해 이야기해 보자. 제일 좋아하는 음식은 뭐야?"),
                listOf(
                    b("What do you eat for breakfast?", "아침으로 뭐 먹어?"),
                    b("Can you cook anything?", "요리할 수 있는 게 있어?"),
                    b("What food do you not like?", "안 좋아하는 음식은 뭐야?"),
                    b("What is the most delicious food you tried?", "제일 맛있게 먹어 본 음식은 뭐야?"),
                    b("What do you want to eat tonight?", "오늘 저녁으로 뭐 먹고 싶어?"),
                    b("What is a special food in your family?", "우리 집만의 특별한 음식은 뭐야?")
                ),
                listOf(
                    b("Why do you like it?", "왜 그걸 좋아해?"),
                    b("What is in it?", "그 안에 뭐가 들어 있어?"),
                    b("Who cooks it for you?", "누가 만들어 줘?")
                )
            ),
            sc(
                b("Hello! Let's talk about food. What is a dish you really love, and why?", "안녕! 음식에 대해 이야기해 보자. 정말 좋아하는 음식과 그 이유가 뭐야?"),
                listOf(
                    b("How is food different in Korea from other countries?", "한국 음식은 다른 나라 음식과 어떻게 달라?"),
                    b("What is something you would like to learn to cook? Why?", "배워서 요리하고 싶은 음식은 뭐야? 왜?"),
                    b("Why do you think people share food with people they love?", "사람들은 왜 사랑하는 사람과 음식을 나눌까?"),
                    b("How did you feel the first time you tried a new food?", "처음 먹어 본 음식이 어땠어?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Can you explain it more?", "조금 더 설명해 줄래?"),
                    b("What is an example?", "예를 들면 뭐가 있어?")
                )
            )
        ),
        TopicId.HOBBIES to topic(
            "hobbies and free-time activities: sports, arts, playing, practice, and new things the child wants to try",
            sc(
                b("Hi! What do you like to do for fun?", "안녕! 재미있게 하려면 뭘 하고 싶어?"),
                listOf(
                    b("Do you like soccer?", "축구 좋아해?"),
                    b("Can you draw?", "그림 그릴 수 있어?"),
                    b("Do you like to sing?", "노래하는 거 좋아해?")
                ),
                listOf(
                    b("Fun! Tell me more.", "재미있겠다! 더 말해 줘."),
                    b("Cool! What do you do on weekends?", "멋지다! 주말에 뭐 해?")
                )
            ),
            sc(
                b("Hi! Let's talk about hobbies. What do you like to do in your free time?", "안녕! 취미에 대해 이야기해 보자. 시간이 남으면 뭘 하고 싶어?"),
                listOf(
                    b("Do you play any sports?", "하는 운동이 있어?"),
                    b("What do you do on weekends?", "주말에 뭐 해?"),
                    b("Do you like drawing or singing?", "그림 그리거나 노래하는 걸 좋아해?"),
                    b("How often do you practice?", "얼마나 자주 연습해?"),
                    b("Who do you play with?", "누구랑 같이 해?"),
                    b("What is a new hobby you want to try?", "새로 해 보고 싶은 취미는 뭐야?")
                ),
                listOf(
                    b("That sounds fun! Why do you like it?", "재미있겠다! 왜 그걸 좋아해?"),
                    b("Tell me more about your hobby!", "네 취미에 대해 더 이야기해 줘!"),
                    b("How did you start it?", "어떻게 시작하게 됐어?")
                )
            ),
            sc(
                b("Let's talk about hobbies. What hobby do you enjoy the most these days, and why?", "취미에 대해 이야기해 보자. 요즘 제일 즐기는 취미는 뭐야? 왜?"),
                listOf(
                    b("How did you become interested in it?", "어떻게 관심을 갖게 됐어?"),
                    b("What is hard about it, and how do you keep going?", "뭐가 어렵고, 어떻게 계속하려고 노력해?"),
                    b("What skill would you like to learn next? Why?", "다음에 배우고 싶은 기술은 뭐야? 왜?"),
                    b("How do you feel right after you finish your hobby?", "취미 활동을 마치고 나면 기분이 어때?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Can you give an example?", "예를 하나 들어 줄래?"),
                    b("Tell me more about it!", "그것에 대해 더 이야기해 줘!")
                )
            )
        ),
        TopicId.WEEKEND_PLANS to topic(
            "weekend plans: what the child will do, who with, places, and why",
            sc(
                b("Hi! What do you do on weekends?", "안녕! 주말에 뭐 해?"),
                listOf(
                    b("Do you play outside on weekends?", "주말에 밖에서 놀아?"),
                    b("Who do you play with?", "누구랑 놀아?"),
                    b("Do you like Saturdays or Sundays?", "토요일 좋아, 일요일 좋아?")
                ),
                listOf(
                    b("Fun! What do you eat on weekends?", "재미있겠다! 주말에 뭐 먹어?"),
                    b("Great! Where do you go on weekends?", "좋아! 주말에 어디 가?")
                )
            ),
            sc(
                b("Hello! Let's talk about weekends. What do you usually do on weekends?", "안녕! 주말에 대해 이야기해 보자. 주말에 보통 뭐 해?"),
                listOf(
                    b("What are you going to do this weekend?", "이번 주말에 뭐 할 거야?"),
                    b("Who do you spend your weekend with?", "주말을 누구와 함께 보내?"),
                    b("What is a fun place to go near your home?", "집 근처에서 재미있는 곳은 어디야?"),
                    b("What do you want to do next Sunday?", "다음 일요일에 뭐 하고 싶어?")
                ),
                listOf(
                    b("Why do you want to do that?", "왜 그걸 하고 싶어?"),
                    b("Tell me more about your plan!", "네 계획에 대해 더 이야기해 줘!"),
                    b("How do you feel about the weekend?", "주말이 기대돼?")
                )
            ),
            sc(
                b("Let's talk about weekend plans. How do you usually plan your weekend?", "주말 계획에 대해 이야기해 보자. 주말 계획은 보통 어떻게 세워?"),
                listOf(
                    b("What is the best weekend you have had recently? Why was it special?", "최근에 보낸 가장 좋은 주말은 언제였어? 왜 특별했어?"),
                    b("How do you balance study time and fun time on weekends?", "주말에 공부 시간과 노는 시간을 어떻게 나눠?"),
                    b("If you had a free weekend with no limits, what would you do?", "아무 제한 없는 자유로운 주말이 있다면 뭘 하고 싶어?"),
                    b("How do you feel on Sunday evening before school starts?", "학교 가기 전 일요일 저녁 기분이 어때?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Can you explain it more?", "조금 더 설명해 줄래?"),
                    b("What would you do first?", "먼저 뭘 하고 싶어?")
                )
            )
        ),
        TopicId.TRAVEL to topic(
            "travel: places visited, transport, activities, packing, and dream destinations",
            sc(
                b("Hi! Do you like to travel?", "안녕! 여행 좋아해?"),
                listOf(
                    b("Where did you go on vacation?", "방학 때 어디 갔어?"),
                    b("Do you like the beach?", "바다 좋아해?"),
                    b("What do you take on a trip?", "여행 갈 때 뭐 챙겨?")
                ),
                listOf(
                    b("Wow! Who did you go with?", "와! 누구랑 갔어?"),
                    b("Nice! Where do you want to go?", "좋아! 어디에 가고 싶어?")
                )
            ),
            sc(
                b("Hi! Let's talk about travel. Where did you go on holiday?", "안녕! 여행에 대해 이야기해 보자. 방학 때 어디에 갔어?"),
                listOf(
                    b("What is your favorite place?", "제일 좋아하는 장소는 어디야?"),
                    b("How did you get there?", "거기에는 어떻게 갔어?"),
                    b("What did you do there?", "거기서 뭐 했어?"),
                    b("Where do you want to travel next?", "다음에 어디로 여행 가고 싶어?"),
                    b("What do you take on a trip?", "여행 갈 때 뭐 챙겨?"),
                    b("Do you like the sea or the mountains?", "바다랑 산 중에 뭐가 좋아?")
                ),
                listOf(
                    b("Who did you go with?", "누구랑 같이 갔어?"),
                    b("What was the best part?", "제일 좋았던 게 뭐야?"),
                    b("Tell me more about that trip!", "그 여행에 대해 더 이야기해 줘!")
                )
            ),
            sc(
                b("Let's talk about travel. What is the best trip you have ever taken, and why?", "여행에 대해 이야기해 보자. 최고였던 여행은 어디였고 왜였어?"),
                listOf(
                    b("What do you learn about yourself when you travel?", "여행을 하면 자신에 대해 무엇을 배우게 될까?"),
                    b("How is traveling in Korea different from traveling in other countries?", "한국 여행은 다른 나라 여행과 어떻게 달라?"),
                    b("What is important to think about before you travel? Why?", "여행 전에 생각해야 할 중요한 것은 뭐야? 왜?"),
                    b("How did you feel when you saw a new place for the first time?", "새로운 곳을 처음 봤을 때 기분이 어땠어?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Can you give an example?", "예를 하나 들어 줄래?"),
                    b("Tell me more about it!", "그것에 대해 더 이야기해 줘!")
                )
            )
        ),
        TopicId.DREAMS to topic(
            "dreams and future jobs: what the child wants to be and why, and what to do now",
            sc(
                b("Hi! What do you want to be when you grow up?", "안녕! 커서 뭐가 되고 싶어?"),
                listOf(
                    b("Do you want to be a teacher?", "선생님이 되고 싶어?"),
                    b("What do you like to make?", "뭘 만드는 걸 좋아해?"),
                    b("Do you like helping people?", "사람 돕는 거 좋아해?")
                ),
                listOf(
                    b("Cool! Why do you want to be that?", "멋지다! 왜 그게 되고 싶어?"),
                    b("Great! What do you want to learn?", "좋아! 뭘 배우고 싶어?")
                )
            ),
            sc(
                b("Hello! Let's talk about dreams. What do you want to be when you grow up?", "안녕! 꿈에 대해 이야기해 보자. 커서 뭐가 되고 싶어?"),
                listOf(
                    b("Why do you want that job?", "왜 그 직업이 되고 싶어?"),
                    b("What does that person do every day?", "그 사람은 매일 무슨 일을 해?"),
                    b("What do you need to learn for your dream?", "꿈을 위해 무엇을 배워야 해?"),
                    b("Who helps you with your dream?", "누가 네 꿈을 도와줘?")
                ),
                listOf(
                    b("Why is it important to you?", "왜 그것이 너에게 중요해?"),
                    b("Tell me more about your dream!", "네 꿈에 대해 더 이야기해 줘!"),
                    b("What will you do to get ready?", "준비하려면 무엇을 할래?")
                )
            ),
            sc(
                b("Let's talk about dreams and the future. What kind of person do you want to become?", "꿈과 미래에 대해 이야기해 보자. 어떤 사람이 되고 싶어?"),
                listOf(
                    b("What is a job that you think will be important in the future? Why?", "앞으로 중요해질 직업은 뭐라고 생각해? 왜?"),
                    b("How can you start preparing for your dream now?", "지금부터 꿈을 위해 어떻게 준비할 수 있을까?"),
                    b("What would you do if your dream changed later?", "나중에 꿈이 바뀐다면 어떻게 할래?"),
                    b("How do you feel when you imagine your future?", "미래를 상상하면 기분이 어때?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Can you explain it more?", "조금 더 설명해 줄래?"),
                    b("What would that look like?", "그건 어떤 모습일까?")
                )
            )
        ),
        TopicId.BOOKS_MOVIES to topic(
            "books, movies, stories, favorite characters, and opinions about them",
            sc(
                b("Hi! Do you like books or movies?", "안녕! 책 좋아해, 영화 좋아해?"),
                listOf(
                    b("What is your favorite book?", "제일 좋아하는 책은 뭐야?"),
                    b("Do you like funny movies?", "웃긴 영화 좋아해?"),
                    b("Who is your favorite character?", "제일 좋아하는 캐릭터는 누구야?")
                ),
                listOf(
                    b("Nice! Tell me about the story.", "좋아! 그 이야기에 대해 말해 줘."),
                    b("Great! Why do you like it?", "좋아! 왜 그걸 좋아해?")
                )
            ),
            sc(
                b("Hello! Let's talk about books and movies. What is the last story you enjoyed?", "안녕! 책과 영화에 대해 이야기해 보자. 최근에 재미있게 본 이야기는 뭐야?"),
                listOf(
                    b("What is your favorite book or movie? Why?", "제일 좋아하는 책이나 영화는 뭐야? 왜?"),
                    b("Who is the main character?", "주인공은 누구야?"),
                    b("What happened in the story?", "이야기에서 무슨 일이 일어났어?"),
                    b("How did the story make you feel?", "그 이야기를 보고 기분이 어땠어?")
                ),
                listOf(
                    b("Why do you like that character?", "왜 그 캐릭터를 좋아해?"),
                    b("Tell me more about it!", "그것에 대해 더 이야기해 줘!"),
                    b("Would you recommend it to a friend? Why?", "친구에게 추천하고 싶어? 왜?")
                )
            ),
            sc(
                b("Let's talk about books and movies. What makes a story really unforgettable?", "책과 영화에 대해 이야기해 보자. 이야기를 정말 잊지 못하게 만드는 건 뭐라고 생각해?"),
                listOf(
                    b("What is the best book or movie you have ever read or seen? Why was it so good?", "지금까지 본 책이나 영화 중 최고는 뭐야? 왜 그렇게 좋았어?"),
                    b("How was the ending different from what you expected?", "결말이 예상과 어떻게 달랐어?"),
                    b("What do you think the writer wanted to say?", "작가가 하고 싶었던 말은 뭐라고 생각해?"),
                    b("If you could change one part of the story, what would you change?", "이야기에서 한 부분을 바꿀 수 있다면 어디를 바꿀래?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Can you give an example from the story?", "이야기에서 예를 들어 줄래?"),
                    b("How did you feel at that moment?", "그 순간 기분이 어땠어?")
                )
            )
        ),
        TopicId.GAMES_CODING to topic(
            "games and coding: favorite games, how games work, coding, and screen time",
            sc(
                b("Hi! Do you like computer games?", "안녕! 컴퓨터 게임 좋아해?"),
                listOf(
                    b("What is your favorite game?", "제일 좋아하는 게임은 뭐야?"),
                    b("Do you play games with friends?", "친구와 게임을 같이 해?"),
                    b("What game do you want to make?", "어떤 게임을 만들고 싶어?")
                ),
                listOf(
                    b("Fun! How do you play it?", "재미있겠다! 그 게임은 어떻게 해?"),
                    b("Cool! Who do you play with?", "멋지다! 누구랑 같이 해?")
                )
            ),
            sc(
                b("Hello! Let's talk about games and coding. What is your favorite game?", "안녕! 게임과 코딩에 대해 이야기해 보자. 제일 좋아하는 게임은 뭐야?"),
                listOf(
                    b("Why do you like that game?", "왜 그 게임을 좋아해?"),
                    b("Have you ever tried coding?", "코딩을 해 본 적 있어?"),
                    b("What would you like to make with code?", "코드로 뭘 만들고 싶어?"),
                    b("How much time do you play games a day?", "하루에 게임을 얼마나 해?")
                ),
                listOf(
                    b("Tell me more about it!", "그것에 대해 더 이야기해 줘!"),
                    b("What is fun about it?", "뭐가 재미있어?"),
                    b("What is hard about it?", "뭐가 어려워?")
                )
            ),
            sc(
                b("Let's talk about games and coding. Why do you think games are so popular?", "게임과 코딩에 대해 이야기해 보자. 왜 게임은 그렇게 인기 있을까?"),
                listOf(
                    b("What do you think it takes to make a good game?", "좋은 게임을 만들려면 뭐가 필요한 것 같아?"),
                    b("Have you ever used code or blocks to make something? What did you learn?", "코드나 블록으로 무언가를 만들어 본 적 있어? 뭘 배웠어?"),
                    b("How can games help people learn?", "게임은 사람들의 학습에 어떻게 도움이 될 수 있을까?"),
                    b("How do you feel after playing games for a long time?", "게임을 오래 하고 나면 기분이 어때?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Can you give an example?", "예를 하나 들어 줄래?"),
                    b("What would you change?", "어떻게 바꾸고 싶어?")
                )
            )
        ),
        TopicId.ENVIRONMENT to topic(
            "environment: protecting nature, recycling, saving energy, and small actions at home",
            sc(
                b("Hi! Do you like nature?", "안녕! 자연 좋아해?"),
                listOf(
                    b("Do you plant flowers?", "꽃을 심어?"),
                    b("Do you turn off the lights?", "불 끄는 거 해?"),
                    b("Where do you put trash?", "쓰레기는 어디에 버려?")
                ),
                listOf(
                    b("Good! What can we do for the earth?", "좋아! 지구를 위해 뭘 할 수 있을까?"),
                    b("Great! Do you like walking?", "좋아! 걷는 거 좋아해?")
                )
            ),
            sc(
                b("Hello! Let's talk about the environment. What do you do to help the earth?", "안녕! 환경에 대해 이야기해 보자. 지구를 돕기 위해 뭐 해?"),
                listOf(
                    b("What can we recycle at home?", "집에서 재활용할 수 있는 건 뭐야?"),
                    b("How can we save water?", "물을 아끼려면 어떻게 해?"),
                    b("Why are trees important?", "나무는 왜 중요해?"),
                    b("What do you do with old toys or clothes?", "오래된 장난감이나 옷은 어떻게 해?")
                ),
                listOf(
                    b("Why do you think that helps?", "왜 그게 도움이 된다고 생각해?"),
                    b("Tell me more about it!", "그것에 대해 더 이야기해 줘!"),
                    b("What is one more thing you want to try?", "한 가지 더 해 보고 싶은 건 뭐야?")
                )
            ),
            sc(
                b("Let's talk about the environment. What is the biggest environmental problem today?", "환경에 대해 이야기해 보자. 오늘날 가장 큰 환경 문제는 뭐라고 생각해?"),
                listOf(
                    b("Why do you think protecting the environment is important?", "왜 환경을 지키는 게 중요하다고 생각해?"),
                    b("What can kids do at home to reduce waste?", "아이들이 집에서 쓰레기를 줄이려면 어떻게 할 수 있을까?"),
                    b("How do you feel when you see litter on the street?", "길에 쓰레기가 있는 걸 보면 기분이 어때?"),
                    b("If you could make one rule for your town, what would it be? Why?", "우리 동네에 규칙을 하나 만들 수 있다면 뭘로 할래? 왜?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Can you give an example?", "예를 하나 들어 줄래?"),
                    b("What would you do first?", "먼저 뭘 하겠어?")
                )
            )
        ),
        TopicId.WORLD_CULTURE to topic(
            "world cultures: greetings, food, holidays, languages, and respecting differences",
            sc(
                b("Hi! Do you want to travel to other countries?", "안녕! 다른 나라에 가 보고 싶어?"),
                listOf(
                    b("Can you say hello in English?", "영어로 인사할 수 있어?"),
                    b("What food do you want to try?", "어떤 음식 먹어 보고 싶어?"),
                    b("Do you like other countries?", "다른 나라 좋아해?")
                ),
                listOf(
                    b("Cool! What country do you like?", "멋지다! 어느 나라 좋아해?"),
                    b("Nice! What do you want to learn?", "좋아! 뭘 배우고 싶어?")
                )
            ),
            sc(
                b("Hello! Let's talk about world cultures. What country do you want to visit? Why?", "안녕! 세계 문화에 대해 이야기해 보자. 어느 나라에 가 보고 싶어? 왜?"),
                listOf(
                    b("What food from other countries do you like?", "다른 나라 음식 중에 좋아하는 건 뭐야?"),
                    b("How do people greet each other in different countries?", "나라마다 사람들은 어떻게 인사해?"),
                    b("What is special about Korean culture?", "한국 문화의 특별한 점은 뭐야?"),
                    b("What do you want to learn from other cultures?", "다른 문화에서 무엇을 배우고 싶어?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Tell me more about it!", "그것에 대해 더 이야기해 줘!"),
                    b("How would you feel if you lived there?", "그곳에 산다면 기분이 어때?")
                )
            ),
            sc(
                b("Let's talk about world cultures. Why is it important to learn about different cultures?", "세계 문화에 대해 이야기해 보자. 왜 다른 문화를 배우는 게 중요할까?"),
                listOf(
                    b("What is a cultural difference that surprised you? How did you feel?", "놀랍게 느껴진 문화 차이가 있어? 기분이 어땠어?"),
                    b("How can we show respect for people from other cultures?", "다른 문화권 사람들을 어떻게 존중해 줄 수 있어?"),
                    b("What part of Korean culture do you want to share with the world? Why?", "한국 문화 중 세계에 알리고 싶은 것은 뭐야? 왜?"),
                    b("How does language change the way people think?", "언어는 사람들의 생각을 어떻게 바꿀까?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Can you give an example?", "예를 하나 들어 줄래?"),
                    b("What would you like to know more about?", "무엇에 대해 더 알고 싶어?")
                )
            )
        ),
        TopicId.SPACE_SCIENCE to topic(
            "space and science: planets, stars, experiments, and curiosity about how things work",
            sc(
                b("Hi! Do you like space?", "안녕! 우주 좋아해?"),
                listOf(
                    b("Do you want to be an astronaut?", "우주비행사가 되고 싶어?"),
                    b("What is your favorite planet?", "제일 좋아하는 행성은 뭐야?"),
                    b("Is the sun big?", "태양은 커?")
                ),
                listOf(
                    b("Wow! What do you want to know about space?", "와! 우주에 대해 뭘 알고 싶어?"),
                    b("Cool! Do you like science?", "멋지다! 과학 좋아해?")
                )
            ),
            sc(
                b("Hello! Let's talk about space and science. What do you want to know about space?", "안녕! 우주와 과학에 대해 이야기해 보자. 우주에 대해 무엇이 궁금해?"),
                listOf(
                    b("What is your favorite planet? Why?", "제일 좋아하는 행성은 뭐야? 왜?"),
                    b("What do scientists do?", "과학자들은 뭘 해?"),
                    b("What is a fun science experiment you know?", "재미있는 과학 실험을 알아?"),
                    b("Would you like to travel to space? Why?", "우주여행 가 보고 싶어? 왜?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Tell me more about it!", "그것에 대해 더 이야기해 줘!"),
                    b("What else do you want to know?", "또 무엇이 궁금해?")
                )
            ),
            sc(
                b("Let's talk about space and science. What is a question about the universe that you really want an answer to?", "우주와 과학에 대해 이야기해 보자. 우주에 대해 정말 답이 궁금한 질문이 있어?"),
                listOf(
                    b("Why do you think space exploration is important?", "우주 탐험은 왜 중요하다고 생각해?"),
                    b("What invention do you think changed the world the most? Why?", "세상을 가장 많이 바꾼 발명품은 뭐라고 생각해? 왜?"),
                    b("How do scientists find answers to hard questions?", "과학자들은 어려운 질문의 답을 어떻게 찾을까?"),
                    b("If you could discover something new, what would it be? How would you feel?", "새로운 것을 발견할 수 있다면 무엇을 발견하고 싶어? 기분은 어떨 것 같아?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Can you explain it more?", "조금 더 설명해 줄래?"),
                    b("What would happen next?", "그다음에는 어떻게 될까?")
                )
            )
        ),
        TopicId.MINI_DEBATE to topic(
            "mini debate: simple opinions, reasons, examples, and respecting other views",
            sc(
                b("Hi! Do you like cats or dogs?", "안녕! 고양이 좋아, 강아지 좋아?"),
                listOf(
                    b("Do you like summer or winter?", "여름 좋아, 겨울 좋아?"),
                    b("Which is better, books or movies?", "책이 좋아, 영화가 좋아?"),
                    b("Do you like morning or night?", "아침 좋아, 밤 좋아?")
                ),
                listOf(
                    b("Why? Tell me!", "왜? 말해 줘!"),
                    b("Okay! Can you say one more reason?", "좋아! 이유 하나만 더 말해 줄래?")
                )
            ),
            sc(
                b("Hello! Let's have a mini debate. Is it better to read books or watch movies? What do you think?", "안녕! 짧은 토론을 해 보자. 책 읽기와 영화 보기 중 뭐가 더 좋아? 어떻게 생각해?"),
                listOf(
                    b("What is better, playing outside or playing inside? Why?", "밖에서 노는 것과 집에서 노는 것 중 뭐가 더 좋아? 왜?"),
                    b("Should kids have homework? What do you think?", "아이들은 숙제가 있어야 할까? 어떻게 생각해?"),
                    b("Is it better to have many friends or one best friend? Why?", "친구가 많은 게 좋아, 제일 친한 친구 한 명이 좋아? 왜?"),
                    b("What is the best season? Give one reason.", "제일 좋은 계절은 언제야? 이유를 하나 말해 줘.")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Can you give an example?", "예를 하나 들어 줄래?"),
                    b("What would someone with a different idea say?", "다른 생각을 가진 사람은 뭐라고 말할까?")
                )
            ),
            sc(
                b("Let's have a mini debate. Do you think students should have smartphones? Why or why not?", "짧은 토론을 해 보자. 학생들이 스마트폰을 가져야 한다고 생각해? 왜?"),
                listOf(
                    b("What is one thing you think is better now than in the past? Why?", "예전보다 지금이 더 좋아진 것은 뭐라고 생각해? 왜?"),
                    b("Should kids do chores at home? Give your opinion and a reason.", "아이들도 집에서 집안일을 해야 할까? 의견과 이유를 말해 줘."),
                    b("Is it better to learn online or in a classroom? Why?", "온라인 학습과 교실 수업 중 뭐가 더 좋아? 왜?"),
                    b("What is a rule at school you would keep or change? Why?", "학교 규칙 중 지키고 싶은 것과 바꾸고 싶은 것은 뭐야? 왜?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Can you give an example?", "예를 하나 들어 줄래?"),
                    b("How would you answer if someone disagreed with you?", "누군가 네 의견에 반대한다면 뭐라고 할래?")
                )
            )
        ),
        // ------------------------------------------------------------------
        // v1.2.2: eleven more everyday basic topics kids ask for
        // ------------------------------------------------------------------
        TopicId.WINTER_PLAY to topic(
            "winter fun: sledding, snowmen, snowball fights, and cold-weather play",
            sc(
                b("Hi! Do you like snow?", "안녕! 눈 좋아해?"),
                listOf(
                    b("Do you like sledding?", "눈썰매 타는 거 좋아해?"),
                    b("What do you make with snow?", "눈으로 뭘 만들어?"),
                    b("Do you wear gloves in winter?", "겨울에 장갑을 써?")
                ),
                listOf(
                    b("Fun! What else do you do in winter?", "재미있겠다! 겨울에 또 뭐 해?"),
                    b("Nice! Do you like snowy days?", "좋아! 눈 오는 날 좋아해?")
                )
            ),
            sc(
                b("Hello! Let's talk about winter fun. What do you like to do in winter?", "안녕! 겨울 놀이에 대해 이야기해 보자. 겨울에 뭐 하는 걸 좋아해?"),
                listOf(
                    b("Have you ever been sledding? How was it?", "눈썰매 타 본 적 있어? 어땠어?"),
                    b("Do you like making a snowman or having a snowball fight?", "눈사람 만들기와 눈싸움 중 뭐가 좋아?"),
                    b("What do you wear to stay warm in winter?", "겨울에 따뜻하게 입으려면 뭘 입어?"),
                    b("Which is more fun, winter or summer? Why?", "겨울과 여름 중 뭐가 더 재미있어? 왜?")
                ),
                listOf(
                    b("Tell me more about your winter!", "네 겨울 이야기를 더 해 줘!"),
                    b("What do you want to do in the snow next time?", "다음에 눈 오면 뭐 하고 싶어?")
                )
            ),
            sc(
                b("Let's talk about winter fun. What is the best thing about winter? Why?", "겨울 놀이에 대해 이야기해 보자. 겨울의 제일 좋은 점은 뭐야? 왜?"),
                listOf(
                    b("Why do many children love sledding?", "왜 많은 아이들이 눈썰매를 좋아할까?"),
                    b("How do you feel when you see the first snow of the year?", "한 해의 첫눈을 보면 기분이 어때?"),
                    b("What is a winter day you will never forget?", "잊을 수 없는 겨울날이 있어?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("How can we stay safe and warm when it is very cold?", "날씨가 아주 추울 때 어떻게 안전하고 따뜻하게 지낼까?")
                )
            )
        ),
        TopicId.SUMMER_BEACH to topic(
            "summer vacation: the beach, swimming, ice cream, and sunny days",
            sc(
                b("Hi! Do you like the beach?", "안녕! 바다 좋아해?"),
                listOf(
                    b("Can you swim?", "수영할 수 있어?"),
                    b("What do you play at the beach?", "바다에서 뭐 하고 놀아?"),
                    b("Do you like ice cream in summer?", "여름에 아이스크림 좋아해?")
                ),
                listOf(
                    b("Fun! What do you do in summer?", "재미있겠다! 여름에 뭐 해?"),
                    b("Nice! Do you like the sun?", "좋아! 햇볕 좋아해?")
                )
            ),
            sc(
                b("Hello! Let's talk about summer vacation. What do you do in summer?", "안녕! 여름방학에 대해 이야기해 보자. 여름에 뭐 해?"),
                listOf(
                    b("Do you like going to the beach or the pool? Why?", "바다와 수영장 중 어디 가는 걸 좋아해? 왜?"),
                    b("What do you take with you to the beach?", "바다에 갈 때 뭘 가져가?"),
                    b("What do you eat on a hot summer day?", "더운 여름날 뭐 먹어?"),
                    b("How do you feel when summer vacation starts?", "여름방학이 시작되면 기분이 어때?")
                ),
                listOf(
                    b("Tell me more about your summer!", "네 여름 이야기를 더 해 줘!"),
                    b("What do you want to do this summer vacation?", "이번 여름방학에 뭐 하고 싶어?")
                )
            ),
            sc(
                b("Let's talk about summer vacation. What is your favorite thing about summer? Why?", "여름방학에 대해 이야기해 보자. 여름에서 제일 좋아하는 것은 뭐야? 왜?"),
                listOf(
                    b("How do you spend a very hot day?", "아주 더운 날은 어떻게 보내?"),
                    b("What is a summer memory you really like? Why?", "정말 좋아하는 여름 기억은 뭐야? 왜?"),
                    b("Why do people like to go to the beach in summer?", "사람들은 왜 여름에 바다에 갈까?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("What do you want to do before summer vacation ends?", "여름방학이 끝나기 전에 뭐 하고 싶어?")
                )
            )
        ),
        TopicId.DINOSAURS to topic(
            "dinosaurs: favorite dinosaurs, what they ate, and why they disappeared",
            sc(
                b("Hi! Do you like dinosaurs?", "안녕! 공룡 좋아해?"),
                listOf(
                    b("What is your favorite dinosaur?", "제일 좋아하는 공룡은 뭐야?"),
                    b("Are dinosaurs big or small?", "공룡은 커, 작아?"),
                    b("What did dinosaurs eat?", "공룡은 뭘 먹었어?")
                ),
                listOf(
                    b("Cool! Tell me more.", "멋지다! 더 말해 줘."),
                    b("Nice! Do you want to see a dinosaur?", "좋아! 공룡을 보고 싶어?")
                )
            ),
            sc(
                b("Hello! Let's talk about dinosaurs. What is your favorite dinosaur?", "안녕! 공룡에 대해 이야기해 보자. 제일 좋아하는 공룡은 뭐야?"),
                listOf(
                    b("What does a T-Rex eat?", "티라노사우루스는 뭘 먹어?"),
                    b("Which dinosaur is the longest?", "제일 긴 공룡은 뭐야?"),
                    b("Why are there no dinosaurs now?", "왜 지금은 공룡이 없어?")
                ),
                listOf(
                    b("Why do you like that dinosaur?", "왜 그 공룡을 좋아해?"),
                    b("Tell me more about dinosaurs!", "공룡에 대해 더 말해 줘!")
                )
            ),
            sc(
                b("Let's talk about dinosaurs. Why do you think people are so curious about them?", "공룡에 대해 이야기해 보자. 사람들은 왜 공룡이 그렇게 궁금할까?"),
                listOf(
                    b("How do we learn about dinosaurs if they are gone?", "공룡은 사라졌는데 우리는 어떻게 공룡을 알게 됐을까? 왜?"),
                    b("How would you feel if you saw a real dinosaur?", "진짜 공룡을 본다면 기분이 어떨 것 같아?"),
                    b("If dinosaurs still lived, how would our life be different? Why?", "공룡이 아직 살아 있다면 우리 생활은 어떻게 달라질까? 왜?"),
                    b("What is a fun fact you know about dinosaurs?", "공룡에 대해 알고 있는 재미있는 사실이 있어?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Why did dinosaurs disappear? What do you think?", "공룡은 왜 사라졌을까? 어떻게 생각해?")
                )
            )
        ),
        TopicId.MUSIC_DANCE to topic(
            "music and dance: favorite songs, instruments, and dancing",
            sc(
                b("Hi! Do you like music?", "안녕! 음악 좋아해?"),
                listOf(
                    b("What song do you like?", "무슨 노래를 좋아해?"),
                    b("Can you dance?", "춤출 수 있어?"),
                    b("What is your favorite instrument?", "제일 좋아하는 악기는 뭐야?")
                ),
                listOf(
                    b("Fun! Tell me more.", "재미있겠다! 더 말해 줘."),
                    b("Nice! Do you like to sing?", "좋아! 노래 부르는 거 좋아해?")
                )
            ),
            sc(
                b("Hello! Let's talk about music and dance. What kind of music do you like?", "안녕! 음악과 춤에 대해 이야기해 보자. 어떤 음악을 좋아해?"),
                listOf(
                    b("What is your favorite song right now?", "요즘 제일 좋아하는 노래는 뭐야?"),
                    b("Can you play an instrument?", "악기 하나 연주할 수 있어?"),
                    b("Do you like singing or dancing more? Why?", "노래와 춤 중 뭐가 더 좋아? 왜?"),
                    b("When do you listen to music?", "언제 음악을 들어?")
                ),
                listOf(
                    b("Why do you like that song?", "왜 그 노래를 좋아해?"),
                    b("Tell me more about it!", "그것에 대해 더 이야기해 줘!")
                )
            ),
            sc(
                b("Let's talk about music and dance. How does music change your mood? Why?", "음악과 춤에 대해 이야기해 보자. 음악은 기분을 어떻게 바꿔 줘? 왜?"),
                listOf(
                    b("Why is music important to people?", "음악은 왜 사람들에게 중요할까?"),
                    b("How do you feel when you listen to your favorite song?", "좋아하는 노래를 들으면 기분이 어때?"),
                    b("If you could learn any instrument, which one would you choose? Why?", "악기를 하나 배울 수 있다면 뭘 고를래? 왜?"),
                    b("What dance do you think is fun to watch?", "보면 재미있는 춤은 뭐라고 생각해?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Can you explain it more?", "조금 더 설명해 줄래?")
                )
            )
        ),
        TopicId.SHOPPING to topic(
            "shopping at the mart and stores: buying things, money, and choosing",
            sc(
                b("Hi! Do you go shopping with your family?", "안녕! 가족과 쇼핑 가?"),
                listOf(
                    b("What do you buy at the mart?", "마트에서 뭘 사?"),
                    b("Do you like shopping?", "쇼핑 좋아해?"),
                    b("What snack do you want?", "무슨 간식을 갖고 싶어?")
                ),
                listOf(
                    b("Yummy! Tell me more.", "맛있겠다! 더 말해 줘."),
                    b("Nice! What else do you see at the mart?", "좋아! 마트에서 또 뭐가 보여?")
                )
            ),
            sc(
                b("Hello! Let's talk about shopping. What do you like to buy at the mart?", "안녕! 쇼핑에 대해 이야기해 보자. 마트에서 뭐 사는 걸 좋아해?"),
                listOf(
                    b("Who do you go shopping with?", "누구와 쇼핑 가?"),
                    b("What do you want to buy today?", "오늘은 뭘 사고 싶어?"),
                    b("How do you choose a snack?", "간식은 어떻게 골라?"),
                    b("What is the best thing you bought recently?", "요즘 산 것 중에 제일 좋은 건 뭐야?")
                ),
                listOf(
                    b("Why do you want it?", "왜 그게 갖고 싶어?"),
                    b("Tell me more about your shopping!", "쇼핑 이야기를 더 해 줘!")
                )
            ),
            sc(
                b("Let's talk about shopping. How do you decide what to buy? Why?", "쇼핑에 대해 이야기해 보자. 무엇을 살지 어떻게 정해? 왜?"),
                listOf(
                    b("Do you think it is better to buy things online or in a store? Why?", "물건은 온라인과 가게 중 어디서 사는 게 더 좋다고 생각해? 왜?"),
                    b("Why do we need money?", "우리는 왜 돈이 필요할까?"),
                    b("How do you feel when you buy something you really want?", "정말 갖고 싶은 걸 사면 기분이 어때?"),
                    b("If you had 10,000 won, how would you spend it? Why?", "만 원이 있다면 어떻게 쓸 거야? 왜?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("What is something you saved your money for?", "돈을 모아서 사고 싶은 게 있어?")
                )
            )
        ),
        TopicId.HEALTH_BODY to topic(
            "hospital and health: staying healthy, doctors, and taking care of your body",
            sc(
                b("Hi! How do you stay healthy?", "안녕! 어떻게 건강하게 지내?"),
                listOf(
                    b("Do you like vegetables?", "채소 좋아해?"),
                    b("What do you do when you have a cold?", "감기에 걸리면 뭐 해?"),
                    b("Do you sleep early at night?", "밤에 일찍 자?")
                ),
                listOf(
                    b("Good! What else is healthy?", "좋아! 또 뭐가 건강에 좋아?"),
                    b("Nice! How do you feel today?", "좋아! 오늘 기분이 어때?")
                )
            ),
            sc(
                b("Hello! Let's talk about health. What do you do to stay healthy?", "안녕! 건강에 대해 이야기해 보자. 건강하게 지내려면 뭘 해?"),
                listOf(
                    b("What happens at the hospital?", "병원에서는 무슨 일이 있어?"),
                    b("What do you eat to be healthy?", "건강해지려면 뭘 먹어야 해?"),
                    b("How do you feel when you catch a cold?", "감기에 걸리면 기분이 어때?"),
                    b("What do you do after school to stay strong?", "튼튼해지려고 방과 후에 뭐 해?")
                ),
                listOf(
                    b("Why is that good for you?", "왜 그게 몸에 좋아?"),
                    b("Tell me more about it!", "그것에 대해 더 이야기해 줘!")
                )
            ),
            sc(
                b("Let's talk about health. Why is it important to take care of our bodies?", "건강에 대해 이야기해 보자. 왜 몸을 잘 돌보는 게 중요할까?"),
                listOf(
                    b("What is the best way for kids to stay healthy? Why?", "아이들이 건강하게 지내는 가장 좋은 방법은 뭐야? 왜?"),
                    b("How do you feel when you do not sleep enough?", "잠을 충분히 못 자면 기분이 어때? 왜?"),
                    b("What do you do when you are worried or stressed?", "걱정되거나 스트레스를 받을 때 뭐 해?"),
                    b("How can we help a friend who is sick?", "아픈 친구를 어떻게 도와줄 수 있을까?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Can you give an example?", "예를 하나 들어 줄래?")
                )
            )
        ),
        TopicId.TRANSPORT to topic(
            "ways to get around: cars, buses, trains, planes, and bikes",
            sc(
                b("Hi! Do you like cars?", "안녕! 자동차 좋아해?"),
                listOf(
                    b("How do you go to school?", "학교에 어떻게 가?"),
                    b("Do you like buses or trains?", "버스 좋아, 기차 좋아?"),
                    b("What color is your car?", "우리 집 차는 무슨 색이야?")
                ),
                listOf(
                    b("Fun! Where do you want to go?", "재미있겠다! 어디에 가고 싶어?"),
                    b("Nice! How do you go there?", "좋아! 거기에는 어떻게 가?")
                )
            ),
            sc(
                b("Hello! Let's talk about ways to get around. How do you go to school?", "안녕! 교통수단에 대해 이야기해 보자. 학교에 어떻게 가?"),
                listOf(
                    b("What is your favorite way to travel? Why?", "제일 좋아하는 이동 수단은 뭐야? 왜?"),
                    b("How long does it take to get to school?", "학교까지 얼마나 걸려?"),
                    b("Have you ever ridden a train or a plane?", "기차나 비행기를 타 본 적 있어?"),
                    b("What can you see on the bus?", "버스에서 뭘 볼 수 있어?")
                ),
                listOf(
                    b("Tell me more about your trip!", "네 여행 이야기를 더 해 줘!"),
                    b("What do you like about it?", "그게 뭐가 좋아?")
                )
            ),
            sc(
                b("Let's talk about getting around. What is the best way to travel in a big city? Why?", "교통수단에 대해 이야기해 보자. 큰 도시에서는 어떻게 이동하는 게 제일 좋을까? 왜?"),
                listOf(
                    b("How do cars and bikes change our life?", "자동차와 자전거는 우리 생활을 어떻게 바꿀까?"),
                    b("Why do people use buses and subways in big cities?", "사람들은 왜 큰 도시에서 버스와 지하철을 탈까?"),
                    b("How do you feel when you ride a train or a plane?", "기차나 비행기를 타면 기분이 어때?")
                ),
                listOf(
                    b("What is a fun trip you made in a car or a train?", "자동차나 기차로 한 재미있는 여행이 있어?"),
                    b("If you could ride any vehicle, what would you choose? Why?", "아무 탈것이나 탈 수 있다면 뭘 고를래? 왜?")
                )
            )
        ),
        TopicId.COOKING_BAKING to topic(
            "cooking and baking: making food, cakes, cookies, and helping in the kitchen",
            sc(
                b("Hi! Do you like cooking?", "안녕! 요리 좋아해?"),
                listOf(
                    b("Do you like cookies or cake?", "쿠키 좋아, 케이크 좋아?"),
                    b("What do you help make in the kitchen?", "부엌에서 뭘 만드는 걸 도와?"),
                    b("What is your favorite food to cook?", "제일 좋아하는 요리는 뭐야?")
                ),
                listOf(
                    b("Yummy! Tell me more.", "맛있겠다! 더 말해 줘."),
                    b("Nice! What do you want to make?", "좋아! 뭘 만들고 싶어?")
                )
            ),
            sc(
                b("Hello! Let's talk about cooking and baking. What do you like to make in the kitchen?", "안녕! 요리와 베이킹에 대해 이야기해 보자. 부엌에서 뭘 만드는 걸 좋아해?"),
                listOf(
                    b("Who cooks at your home?", "집에서 누가 요리해?"),
                    b("What do you need to make cookies?", "쿠키를 만들려면 뭐가 필요해?"),
                    b("Do you like baking cakes? Why?", "케이크 굽는 거 좋아해? 왜?"),
                    b("What is the most delicious food you made?", "네가 만든 것 중 제일 맛있는 음식은 뭐야?")
                ),
                listOf(
                    b("Tell me how it is made!", "어떻게 만드는지 말해 줘!"),
                    b("What do you want to make next?", "다음에는 뭘 만들고 싶어?")
                )
            ),
            sc(
                b("Let's talk about cooking and baking. Why do you think cooking together is fun?", "요리와 베이킹에 대해 이야기해 보자. 왜 함께 요리하는 게 재미있을까?"),
                listOf(
                    b("What is the hardest thing to cook? Why?", "제일 만들기 어려운 음식은 뭐야? 왜?"),
                    b("How do you make a simple dish? Tell me the steps.", "간단한 요리는 어떻게 만들어? 순서대로 말해 줘."),
                    b("Why is baking cakes more difficult than cooking soup?", "왜 케이크 굽기가 수프 끓이기보다 어려울까?"),
                    b("How do you feel when you cook for your family?", "가족을 위해 요리하면 기분이 어때?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("What would you like to cook for your family?", "가족에게 어떤 요리를 해 주고 싶어?")
                )
            )
        ),
        TopicId.ROBOTS_SCIENCE to topic(
            "robots and science: inventions, experiments, and how things work",
            sc(
                b("Hi! Do you like robots?", "안녕! 로봇 좋아해?"),
                listOf(
                    b("What can a robot do?", "로봇은 뭘 할 수 있어?"),
                    b("Do you like science?", "과학 좋아해?"),
                    b("What do you want to make?", "뭘 만들고 싶어?")
                ),
                listOf(
                    b("Cool! Tell me more.", "멋지다! 더 말해 줘."),
                    b("Nice! What is your favorite experiment?", "좋아! 제일 좋아하는 실험은 뭐야?")
                )
            ),
            sc(
                b("Hello! Let's talk about robots and science. What do you think robots can do?", "안녕! 로봇과 과학에 대해 이야기해 보자. 로봇은 뭘 할 수 있다고 생각해?"),
                listOf(
                    b("Do you want a robot at home? What for?", "집에 로봇이 있고 싶어? 무슨 일을 하라고?"),
                    b("What is a fun science experiment you tried?", "해 본 재미있는 과학 실험이 있어?"),
                    b("How does a robot move?", "로봇은 어떻게 움직여?"),
                    b("What do you like most about science?", "과학에서 제일 좋아하는 것은 뭐야?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Tell me more about it!", "그것에 대해 더 이야기해 줘!")
                )
            ),
            sc(
                b("Let's talk about robots and science. How do you think robots will change our life?", "로봇과 과학에 대해 이야기해 보자. 로봇은 우리 생활을 어떻게 바꿀까?"),
                listOf(
                    b("What is a good job for a robot? Why?", "로봇에게 좋은 일은 뭐야? 왜?"),
                    b("Why are experiments important in science?", "과학에서 실험은 왜 중요할까?"),
                    b("How do you feel when an experiment works?", "실험이 성공하면 기분이 어때?"),
                    b("What invention would you like to make?", "어떤 발명품을 만들고 싶어?")
                ),
                listOf(
                    b("What is a scientific question you would like to answer? Why?", "답을 찾고 싶은 과학 질문이 있어? 왜?"),
                    b("Can you explain it more?", "조금 더 설명해 줄래?")
                )
            )
        ),
        TopicId.ART_CRAFT to topic(
            "drawing and making things: art, paper craft, and creative ideas",
            sc(
                b("Hi! Do you like drawing?", "안녕! 그림 그리기 좋아해?"),
                listOf(
                    b("What do you like to draw?", "뭘 그리는 걸 좋아해?"),
                    b("What color do you use?", "무슨 색을 써?"),
                    b("Do you like making things?", "뭔가 만드는 거 좋아해?")
                ),
                listOf(
                    b("Cool! Tell me more.", "멋지다! 더 말해 줘."),
                    b("Nice! What do you want to make?", "좋아! 뭘 만들고 싶어?")
                )
            ),
            sc(
                b("Hello! Let's talk about drawing and making things. What do you like to draw?", "안녕! 그림과 만들기에 대해 이야기해 보자. 뭘 그리는 걸 좋아해?"),
                listOf(
                    b("What do you need to make a paper craft?", "종이 공예를 만들려면 뭐가 필요해?"),
                    b("Who do you draw with?", "누구와 그림을 그려?"),
                    b("What is your favorite thing you made?", "네가 만든 것 중 제일 좋아하는 건 뭐야?"),
                    b("What do you want to make next time?", "다음에 뭘 만들고 싶어?")
                ),
                listOf(
                    b("What do you like about it?", "그게 뭐가 좋아?"),
                    b("Tell me more about it!", "그것에 대해 더 이야기해 줘!")
                )
            ),
            sc(
                b("Let's talk about art and making things. Why do you think art is important for kids?", "그림과 만들기에 대해 이야기해 보자. 왜 아이들에게 미술이 중요할까?"),
                listOf(
                    b("How do you get ideas when you draw?", "그림을 그릴 때 어떻게 아이디어를 떠올려?"),
                    b("Why do people like making things by hand?", "사람들은 왜 손으로 뭔가 만드는 걸 좋아할까?"),
                    b("How did you feel when you finished your favorite artwork?", "제일 좋아하는 작품을 완성했을 때 기분이 어땠어?"),
                    b("What is the most fun art project you have done? Why?", "해 본 미술 활동 중 제일 재미있었던 것은 뭐야? 왜?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("If you could make anything, what would you make?", "뭐든 만들 수 있다면 뭘 만들래?")
                )
            )
        ),
        TopicId.NATURE_INSECTS to topic(
            "nature and bugs: parks, insects, flowers, and the outdoors",
            sc(
                b("Hi! Do you like bugs?", "안녕! 곤충 좋아해?"),
                listOf(
                    b("What bug do you like?", "어떤 곤충을 좋아해?"),
                    b("Do you like flowers?", "꽃 좋아해?"),
                    b("Where do you see bugs?", "곤충을 어디서 봐?")
                ),
                listOf(
                    b("Cool! Tell me more.", "멋지다! 더 말해 줘."),
                    b("Nice! What do you see in the park?", "좋아! 공원에서 뭘 봐?")
                )
            ),
            sc(
                b("Hello! Let's talk about nature and bugs. What bugs do you see in the park?", "안녕! 자연과 곤충에 대해 이야기해 보자. 공원에서 어떤 곤충을 봐?"),
                listOf(
                    b("What is your favorite flower or tree?", "제일 좋아하는 꽃이나 나무는 뭐야?"),
                    b("Do you like ants or butterflies? Why?", "개미와 나비 중 뭐가 좋아? 왜?"),
                    b("What do you do outside on a nice day?", "날씨가 좋은 날 밖에서 뭐 해?"),
                    b("Why are bees important?", "벌은 왜 중요해?")
                ),
                listOf(
                    b("Tell me more about nature!", "자연에 대해 더 말해 줘!"),
                    b("What is your favorite place outside?", "밖에서 제일 좋아하는 곳은 어디야?")
                )
            ),
            sc(
                b("Let's talk about nature and insects. Why are insects important for the world?", "자연과 곤충에 대해 이야기해 보자. 곤충은 왜 세상에 중요할까?"),
                listOf(
                    b("How do plants and insects help each other?", "식물과 곤충은 어떻게 서로 도와?"),
                    b("What can we do to protect nature near our home?", "우리 집 근처 자연을 지키려면 뭘 할 수 있을까?"),
                    b("How do you feel when you are in the forest or a park?", "숲이나 공원에 있으면 기분이 어때?"),
                    b("What is the most interesting bug you know? Why?", "알고 있는 곤충 중 제일 신기한 것은 뭐야? 왜?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Can you give an example?", "예를 하나 들어 줄래?")
                )
            )
        ),
        TopicId.FREE_TALK to topic(
            "free conversation about the child's day, feelings, dreams, and fun topics",
            sc(
                b("Hi! What do you want to talk about today?", "안녕! 오늘은 무슨 이야기를 하고 싶어?"),
                listOf(
                    b("How are you today?", "오늘 기분이 어때?"),
                    b("What did you do today?", "오늘 뭐 했어?"),
                    b("What is your favorite thing?", "제일 좋아하는 것은 뭐야?")
                ),
                listOf(
                    b("Fun! Tell me more.", "재미있겠다! 더 말해 줘."),
                    b("Great! What do you want to do now?", "좋아! 지금 뭐 하고 싶어?")
                )
            ),
            sc(
                b("Hi! It's free talk time. What do you want to talk about today?", "안녕! 오늘은 자유 대화 시간이야. 오늘은 무슨 이야기를 하고 싶어?"),
                listOf(
                    b("How was your day today?", "오늘 하루 어땠어?"),
                    b("What was the best thing today?", "오늘 제일 좋았던 일은 뭐야?"),
                    b("What made you laugh recently?", "요즘 뭐가 제일 웃겼어?"),
                    b("What do you want to be when you grow up?", "커서 뭐가 되고 싶어?"),
                    b("What are you excited about these days?", "요즘 뭐가 기대돼?"),
                    b("If you had a superpower, what would it be?", "초능력이 생긴다면 어떤 능력을 갖고 싶어?")
                ),
                listOf(
                    b("Tell me more!", "더 이야기해 줘!"),
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("That's interesting! What happened next?", "재미있네! 그다음에는 무슨 일이 있었어?")
                )
            ),
            sc(
                b("Hi! It's free talk time. What has been on your mind lately?", "안녕! 자유 대화 시간이야. 요즘 무슨 생각을 많이 해?"),
                listOf(
                    b("What was the best thing that happened to you this week? Why?", "이번 주에 제일 좋았던 일은 뭐야? 왜?"),
                    b("What is something you want to change in your daily life? Why?", "일상에서 바꾸고 싶은 게 있어? 왜?"),
                    b("How do you feel about this new year?", "새해를 맞아 기분이 어때?"),
                    b("If you could have any superpower, how would you use it to help others?", "초능력이 생긴다면 다른 사람을 돕기 위해 어떻게 쓸래?")
                ),
                listOf(
                    b("Why do you think so?", "왜 그렇게 생각해?"),
                    b("Can you explain it more?", "조금 더 설명해 줄래?"),
                    b("What happened next?", "그다음에는 무슨 일이 있었어?")
                )
            )
        )
    )

    /** Short reactions when the child mentions something specific, so replies feel attentive. */
    val keywordReplies: List<Pair<List<String>, Bilingual>> = listOf(
        listOf("soccer", "football") to b("Soccer is so fun! Who do you play soccer with?", "축구는 정말 재미있지! 누구랑 축구를 해?"),
        listOf("basketball") to b("Basketball is exciting! How tall are you?", "농구는 신나지! 키가 얼마나 돼?"),
        listOf("pizza") to b("Pizza is delicious! What is your favorite topping?", "피자는 맛있지! 제일 좋아하는 토핑은 뭐야?"),
        listOf("chicken") to b("Fried chicken is yummy! Do you like it crispy?", "후라이드 치킨은 맛있지! 바삭한 거 좋아해?"),
        listOf("ice cream", "icecream") to b("Ice cream is the best! What flavor do you like?", "아이스크림은 최고지! 무슨 맛을 좋아해?"),
        listOf("dog", "puppy") to b("I love dogs! What is your dog's name?", "나도 강아지를 좋아해! 강아지 이름은 뭐야?"),
        listOf("cat", "kitten") to b("Cats are so cute! What does your cat like to do?", "고양이는 정말 귀엽지! 고양이는 뭘 좋아해?"),
        listOf("minecraft", "roblox", "game") to b("Games are fun! What is your favorite game?", "게임은 재미있지! 제일 좋아하는 게임은 뭐야?"),
        listOf("book", "read", "reading") to b("Reading is great! What book do you like?", "독서는 좋아! 무슨 책을 좋아해?"),
        listOf("swim", "swimming", "pool") to b("Swimming is awesome! Where do you swim?", "수영은 멋지지! 어디에서 수영해?"),
        listOf("taekwondo") to b("Taekwondo is cool! Are you good at it?", "태권도는 멋지지! 태권도 잘해?"),
        listOf("draw", "drawing", "picture") to b("Drawing is fun! What do you like to draw?", "그림 그리기는 재미있지! 뭘 그리는 걸 좋아해?"),
        listOf("sing", "singing", "song") to b("Singing is wonderful! What song do you like?", "노래는 멋지지! 무슨 노래를 좋아해?"),
        listOf("bus", "subway", "train", "car", "walk") to b("That's a good way to go! How long does it take?", "좋은 방법이네! 얼마나 걸려?"),
        listOf("rain", "rainy", "umbrella") to b("Rainy days are fun too! What do you do on rainy days?", "비 오는 날도 재미있지! 비 오는 날엔 뭐 해?"),
        listOf("snow", "snowy", "winter") to b("Snow is exciting! Do you like making snowmen?", "눈은 신나지! 눈사람 만드는 거 좋아해?")
    )

    val all: Map<TopicId, Map<EnglishLevel, TopicScript>> get() = scripts

    fun script(topic: TopicId, level: EnglishLevel = EnglishLevel.DEFAULT): TopicScript =
        scripts.getValue(topic).getValue(level)
}
