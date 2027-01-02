# 키즈영어친구 (Kids Video English)

Android app project · package `com.jootaanim.kidsvideoenglish` · v1.2.3 (versionCode 9) · 앱 이름 `키즈영어친구`

> **v1.2.3 업데이트 (설정 아이 정보 드롭다운 · 중복 요약 제거 · 레벨·나이 차이 설명)**: ① **나이·레벨 드롭다운 박스** — 설정 `아이 정보` 카드에서 여러 줄로 늘어서던 칩 두 줄을 없애고, `나이`·`레벨`을 한 줄에 나란히 놓인 둥근 드롭다운 박스(파스텔 테두리 + `▾` 화살표, 흰색 둥근 목록 팝업)로 바꿨습니다. 선택지는 나이 `6~7세`·`8~9세`·`10~11세`·`12~13세`, 레벨 `Starter`·`Beginner`·`Intermediate`이며 저장·복원은 기존 `SettingsRepository` 키를 그대로 씁니다(레벨 칸을 살짝 넓혀 작은 360dp 화면과 10개 언어에서도 `Intermediate`·`10–11 tuổi` 같은 값이 잘리지 않음). ② **중복 요약 줄·회색 부제 제거** — 레벨 아래에 같은 내용을 한 번 더 적던 요약 줄(`10~11세 초등 중학년 · Beginner 기초 일상 회화`)과 카드 제목 아래 회색 부제를 없앴습니다(규칙 16). ③ **`이렇게 달라져요` 설명 박스** — `아이 정보` 카드 안, 드롭다운 아래 연한 하늘색 박스에 선택한 레벨·나이로 실제 무엇이 달라지는지 보여 줍니다. 레벨은 기본·AI 모드 모두에 적용되고(Starter: 아주 쉬운 단어, 3~6단어 짧은 문장, 질문 1개씩·칭찬 듬뿍·교정은 아주 짧게 / Beginner: 일상 영어 1~2문장(문장당 12단어 이내), 가벼운 질문 / Intermediate: "Why?", "How did you feel?"처럼 이유·감정·생각을 묻고 어휘·교정을 더 풍부하게), 나이는 AI 모드(API 키 연결)에서만 어휘·문장 길이·말투에 반영되고 기본 대화 모드 대본은 레벨 기준이라는 점을 정직하게 적었습니다. ④ 10개 언어 문자열을 모두 맞췄고 안 쓰는 요약·설명 키 9개를 정리했습니다.
>
> **v1.2.2 업데이트 (이름 반복 질문 제거 · 작별 인사 2회 제한 · 기본 주제 35개 · 교정 문구 중복 제거 · 하단 버튼 잘림 수정)**: ① **이름을 아는 상태로 대화** — 설정 `아이 정보`에 이름이 있으면 자기소개(첫 대사·모든 후속 질문)와 35개 기본 주제 전체에서 `What's your name?`/`이름이 뭐야?`를 다시 묻지 않고 나이·좋아하는 것·취미·음식·학교·가족 등 다음 질문으로 바로 이어 갑니다(오프라인 엔진 + AI 시스템 프롬프트 양쪽). ② **작별 인사는 최대 2번** — 통화 세션에 작별 카운터(`FarewellPolicy`)를 두어 AI가 `See you next time!`으로 인사를 시작해도 아이가 한 번 더 인사하면 짧은 마지막 인사(`Goodbye, {name}! See you next time!`) 뒤 대화가 자연 종료됩니다. 입력·마이크·보내기가 잠기고 `대화가 끝났어요` 카드의 `새 대화 시작`·`복습 보기` 버튼이 나오며, 세션은 조용히 저장됩니다. ③ **서브 주제 폐지 · 기본 주제 35개** — 8개 카테고리 → 4개 세부 상황(32개) 2단계 구조를 없애고, 주제 팝업에서 35개 기본 주제(자기소개·학교·가족·음식·동물·장난감·날씨·기분·우리 집·좋아하는 것·생일·친구·취미·주말·여행·꿈·책·영화·게임·코딩·환경·세계 문화·우주·과학·의견 말하기 + 새로 11개: 눈썰매·겨울놀이, 바다·여름방학, 공룡, 음악·춤, 쇼핑·마트, 병원·건강, 교통수단, 요리·베이킹, 로봇·과학, 그림·만들기, 자연·곤충, 자유 대화)을 이모지 칩 그리드에서 한 번에 고릅니다(10개 언어 제목 리소스 추가). `직접 입력`과 한글→영어 변환은 그대로입니다. ④ **교정 문구 중복 제거** — 오프라인 교정 응답이 교정 문장을 두 번 인용하던 문제를 고쳐(`RepeatPracticeTracker.correctionLine`) `Good try! …` 다음에 `Repeat after me!`만 붙습니다. ⑤ **통화 화면 하단 버튼 잘림 수정** — `말하기`·`더 말하기`·`직접 입력`·`지우기`·`보내기` 라벨을 한 줄로 줄이고 버튼을 `wrap_content`+`maxLines=1`로 바꿔 큰 글꼴에서도 잘리지 않습니다. ⑥ **최신 가이드 반영** — 설정 탭 제일 상단 첫 카드에 `앱 공유하기`·`개발자의 다른 앱 보기` 배치(규칙 14), 헤더 `i`/문의 버튼 0건(규칙 15), 공유·다른 앱 행의 회색 설명 문구 제거(규칙 16).
>
> **v1.2.1 업데이트 (파스텔 통일 · 친구/주제 한 화면 팝업 · 대화 누적 · 교정 강화)**: ① **홈·복습·설정·통화 네 화면 파스텔 통일** — v1.2.0 첫 페이지의 팔레트(웜 아이보리 `#FAF8F3`, 네이비 `#1F2D4D`, 파스텔 카드, 둥근 카드·알약 버튼)를 모든 화면에 적용하고 라임 `#C4FA0B`·진한 오렌지 `#FF5A16` 잔재(설정·통화 화면의 라임 칩, 복습 요약 카드, 교정 카드 테두리, 스위치 트랙 등)를 전부 제거했습니다. 교정 카드는 연한 피치(`correction_bg`)·테라코타 포인트로, 선택 칩은 파스텔 하늘색 + 앰버 테두리로 바뀌었습니다. ② **오늘의 친구·오늘의 주제 = 한 화면 팝업** — 홈의 가로 스크롤 행을 없애고 `오늘의 친구를 선택해 보세요` / `오늘의 주제를 선택해 보세요` 카드를 눌러 다이얼로그를 엽니다. 친구 팝업은 8명(사람 4 + 동물 4)이 2열×4행 그리드로, 주제 팝업은 8개 카테고리 칩이 여러 줄로 감싸이고 그 아래 선택 카테고리의 4개 상황 칩이 한 화면에 모두 보입니다(가로 스크롤 0개, 선택하면 팝업이 닫히고 홈 카드에 `지금 주제 · 🍕 음식 · 피자·떡볶이`처럼 표시). ③ **문구 정리** — `기본 무료 모드` → **`기본 대화 모드`**(10개 언어 동일), `지금은 기본 대화 모드로 대화해요` 위에 **`대화 엔진`** 제목 추가, 홈의 `최근 복습 노트` 카드 삭제(복습 탭·저장 기능은 유지). ④ **대화 버그 수정(핵심)** — (a) 인식 실패/무음/빈 결과에서 턴이 넘어가던 흐름을 막고 같은 턴에 머물며 `잘 안 들렸어요. 다시 말해 볼래요?` 안내를 대화 기록에 남기고 마이크 버튼을 `다시 말하기`로 바꾸며 마이크를 최대 2회 스스로 다시 켭니다. (b) AI가 `needsCorrection`을 false로 주거나 아예 빠뜨린 경우, 문장이 원문과 다르면 교정으로 인정하고 **오프라인 교정기가 한 번 더 확인**해 명백한 실수(관사·시제·be동사·3인칭·to 누락·대명사 등)를 놓치지 않습니다. `Me happy`, `I no like …`, `I go school yesterday` 같은 대표 오답 규칙을 추가하고 AI 시스템 프롬프트에 "작은 실수도 반드시 교정으로 돌려달라"고 명시했습니다. (c) 엔진이 빈 답을 주면 오프라인 스크립트의 다음 질문으로 대화를 반드시 이어 갑니다. ⑤ **대화 내용 누적** — 통화 화면의 큰 3D 초상화를 상단 46dp 아바타로 줄이고, 아래에 스크롤되는 대화 기록(선생님 말풍선·아이 말풍선·교정 카드·안내)을 시간순으로 계속 쌓습니다. 교정 카드는 따라 말하기가 끝나거나 건너뛰면 기록에 그대로 남고, 새 말풍선이 추가되면 자동으로 맨 아래로 스크롤됩니다.

> **v1.2.0 업데이트 (2안 파스텔 카드 + 두 단계 주제/상황 + 한글 주제 번역)**: ① **홈 화면 파스텔 리디자인(2안)** — 웜 아이보리 배경 `#FAF8F3`, 네이비 제목 `키즈영어친구` + 우상단 작은 아이 이름 알약(은성), 하늘색 파스텔 히어로 카드(`오늘의 친구 · Leo` + 한 줄 소개 + 3D 친구), 8명 3D 친구의 둥근 정사각 파스텔 아바타 카드 가로 스크롤, 따뜻한 노랑-주황 알약 CTA `대화 시작하기!`, 3탭 하단바(홈·복습·설정, 헤더 문의 아이콘 없음). ② **이름·나이·레벨 선택을 설정 탭 맨 위로 이동** — 설정 최상단 `아이 정보` 카드(이름 입력, 나이 4그룹, 레벨 3단, 요약 줄)로 옮기고 홈에서는 제거, 입력한 이름은 홈 우상단 이름 알약에 바로 반영. ③ **두 단계 주제 선택기** — 홈 주제 영역 맨 위에 `직접 입력` 칸(한글 입력 시 아래에 `→ sledding` 같은 영어 변환 미리보기 배지), 그 아래 8개 파스텔 카테고리 탭(놀이·음식·운동·동물·학교·여행·계절·날씨·상상·게임), 탭을 고르면 바로 아래에 4개씩 세부 상황 칩(총 32개: 눈썰매 타기·레고 만들기·피자·떡볶이·축구 경기·강아지 산책·단짝 친구·제주도 여행·눈 오는 날·마법 학교 등)이 갱신되고, 상황을 고르면 통화 주제가 그 상황의 영어 표현으로 채워집니다. 직접 입력과 상황 선택은 서로 깔끔하게 덮어씁니다. ④ **한글 주제 버그 수정(`TopicTranslator`)** — `눈썰매`가 `Let's talk about 눈썰매`로 읽히던 문제를 없애고, 230여 개 초등 주제 한글→영어 오프라인 사전(눈썰매→sledding, 스키장→a ski resort, 제주도→Jeju Island, 포켓몬→Pokémon 등)으로 번역합니다. 사전에 없는 한글은 `something fun`으로 자연스럽게 대체하며, AI 모드에는 프롬프트에서 한글 주제를 자연스러운 영어로 먼저 번역해 영어만 말하라고 지시하고, 모든 선생님 말풍선·TTS 문장은 `ensureEnglishOnly`로 한글 주제가 새지 않도록 보호합니다(아이 이름만 유지).
>
> **v1.1.3 업데이트**: ① **따라 말하기 2회 완료 후 대화 이어 가기** — 교정 문장을 두 번 따라 말해 마치면 선생님이 `Awesome! You said it twice perfectly!` 칭찬과 함께 바로 다음 대화 질문/턴을 이어 말하고, 자동 마이크 ON이면 말이 끝난 뒤 듣기 상태로 돌아갑니다(수동 보내기는 그대로 `보내기`를 눌러야 전송). 오프라인 모드는 주제 스크립트의 다음 질문을, AI 모드(OpenAI/Gemini)는 `repeatContinuationRule`로 AI에게 다음 질문만 요청하고 실패 시 오프라인 질문으로 폴백합니다. 말하는 속도·동물 친구 목소리·영어 지문 토글(교정 안내는 항상 영어, 이어 가는 질문은 일반 토글 적용)을 그대로 따릅니다. ② 상단 헤더의 문의 버튼(홈·복습·설정)을 제거해 제목만 남김 ③ 설정에 **앱 공유하기**(`Intent.ACTION_SEND` `text/plain` 시스템 공유 시트 · 앱 이름·짧은 소개·Play 스토어 링크) · **개발자의 다른 앱 보기**(`Intent.ACTION_VIEW` → `https://jootaanim.github.io/`) · **문의하기 · 앱 정보**(운영자 `psdus`, `psdus0331@gmail.com` 메일/복사, GitHub Pages 문의 페이지·개인정보처리방침 링크, 버전 v1.1.3) 통합 섹션 추가(앱이 없을 때 `ActivityNotFoundException` 안전 처리).
>
> **v1.1.2 업데이트**: ① 동물 친구 4명(Coco·Bori·Ruby·Momo) 목소리를 모두 밝은 여성 보이스 + 어리고 귀여운 아이 톤(피치 1.24~1.46, Ruby 가장 높음·Bori 가장 낮고 포근)으로 조정 ② 설정에 **말하는 속도**(0.8x·0.9x·1.0x·1.1x·1.2x 알약 칩 + 미리 듣기, 모든 TTS 속도에 곱해 적용) ③ 설정에 **통화 중 영어 지문 표시** 스위치(기본 ON, OFF면 일반 대화는 "🔊 귀로 들어 보세요" 안내만, 교정 카드·따라 말하기 교정문은 항상 영어 노출) ④ **API 고정밀 음성인식** 스위치(AI 키 연결 시): 16kHz 모노 AAC 녹음 → OpenAI `whisper-1` multipart 또는 Gemini `inlineData`로 전사, 실패 시 기기 인식기/재시도로 안전 폴백, 임시 녹음 파일 즉시 삭제 ⑤ 기기 음성인식 정확도 개선(후보 5개·en-US 고정·클라우드 우선·무음 대기 2.5초/1.8초/1.5초·LCS/신뢰도 기반 다중 후보 선택기 `RecognitionCandidatePicker`) ⑥ 설정 AI 키 카드에 **Gemini 무료 키 발급** · **OpenAI 키 발급** 안내 버튼/다이얼로그(공식 발급 페이지 열기).
>
> **v1.1.1 디자인 리뉴얼 (Nixtio kids gamified UI)**: 오프화이트 캔버스 `#F2F2F2`, 24dp 라운드 화이트 카드, 비비드 오렌지 `#FF5A16` 헤드라인·교정 카드, 비비드 라임 `#C4FA0B` 히어로·배지·소프트 버튼, 딥 블랙 `#111111` 선택 알약 칩·핵심 버튼. 홈 상단 라임 히어로(`WELCOME BACK!`)·8명 가로 스크롤 캐릭터 카드·오렌지 강조 교정/따라 말하기 카드로 구성했습니다.

아이가 3D 친구 Emma·Leo와 영어로 대화하면, 말한 문장을 바로 더 자연스러운 영어로 고쳐 주고, 화상영어가 끝나면 그날 나눈 문장을 문장 단위 복습 노트로 정리해 다시 들으며 복습하는 어린이 화상영어 앱입니다.

## 핵심 기능

- **8명의 3D 친구 선택(가로 스크롤 카드)**: 여자 선생님 Emma, 남자 선생님 Leo, 여자아이 Mia, 남자아이 Max, 강아지 Coco, 곰돌이 Bori, 토끼 Ruby, 고양이 Momo. 각 친구마다 이름·한 줄 소개·3D 아바타·개성 피치(Emma 1.05, Leo 0.96, Mia 1.12, Max 1.10, v1.1.2 동물 4명은 모두 밝은 여성 보이스 + 어리고 귀여운 아이 톤: Coco 1.38/1.04, Bori 1.24/0.98, Ruby 1.46/1.05, Momo 1.34/1.02)가 있고, 선택은 저장되어 통화 아바타와 목소리에 바로 반영됩니다. v1.1.1부터 `VoiceSelector`가 기기에 설치된 영어 TTS 보이스 중 여성/남성 보이스를 실제로 골라 적용합니다(Google TTS `tpd`·`iom`·`iog`·`gbd`·`rjs`·`aub`·`aud`, Samsung `SMTm`/`SMTf`, `gender=male|female` feature 등). 남성 보이스를 찾지 못하면 Emma와 다른 보이스를 고르고 피치를 낮춰 구분합니다.
- **아이 나이 · 영어 레벨 선택**: 나이 4그룹(6~7세·8~9세·10~11세·12~13세, 기본 10~11세) × 영어 레벨 3단(Starter·Beginner·Intermediate, 기본 Beginner). v1.2.0부터 홈이 아니라 **설정 탭 맨 위 `아이 정보` 카드**에서 고르며(v1.2.3부터는 나이·레벨 모두 드롭다운 박스) SharedPreferences에 자동 저장됩니다.
- **주제 24가지(+ v1.2.1 한 화면 주제 팝업)**: 홈에서는 `직접 입력` 칸과 `오늘의 주제를 선택해 보세요` 팝업(8개 카테고리 + 32개 세부 상황이 한 화면)으로 주제를 고르고(각 상황은 자연스러운 영어 주제 구절로 통화·AI 프롬프트에 전달), 24개 주제 스크립트는 오프라인 대화 스크립트·세션 메타데이터로 그대로 유지됩니다. 자기소개, 색깔·숫자, 동물 친구, 장난감·놀이, 날씨·계절, 기분·감정, 우리 집, 좋아하는 것, 가족, 생일·파티, 학교 생활, 친구 관계, 음식, 취미, 주말 계획, 여행, 꿈·장래희망, 책·영화 이야기, 게임·코딩, 환경·지구, 세계 문화, 우주·과학, 의견 말하기(미니 토론), 자유 대화.
  - 주제마다 `minAge/maxAge`·`minLevel/maxLevel` 추천 태그가 있어 현재 나이·레벨에 맞는 **추천 주제가 상단에 우선 표시**되고, `전체 24개 ▾` 토글로 모든 주제를 고를 수 있습니다.
- **화상영어 화면**: 3D 친구 초상화(호흡/말하기 애니메이션, 링 펄스, 이퀄라이저, 자막 말풍선), Android `SpeechRecognizer`(STT) + `TextToSpeech`(TTS), 직접 입력 대체 경로.
- **수동 `보내기` 전송(v1.1.1)**: 인식 결과(`onResults`)는 자동 전송하지 않고 누적 버퍼에 공백으로 이어 붙이며, 실시간 자막 카드에 `누적 문장 + 현재 partial`을 표시합니다. 아이가 다 말하고 **`보내기`**를 눌렀을 때만(또는 직접 입력 후 `보내기`) 한 번 전송되고 버퍼가 비워집니다. **`지우기`** 버튼, 일시정지 후 **`이어 말하기`**, 무음 타임아웃에도 버퍼 유지.
- **따라 말하기 2회(`RepeatPracticeTracker`)**: 교정이 생기면 교정 카드에 `따라 말하기 0 / 2` 배지·`다시 듣기`(0.90x 느린 재생)·`건너뛰기`가 나타나고, 선생님이 `Almost! Try saying: "{natural}". Repeat after me!`로 안내합니다. `보내기`로 말한 문장을 단어 LCS 유사도 ≥ 65%로 채점해 1회 성공 시 `Great job! One more time: …`, 2회 성공 시 `Awesome! You said it twice perfectly!` 후 일반 대화로 복귀, 미달 시 `Nice try! Listen once more: …`로 같은 회차 유지.
- **한글 해석 기본 숨김(v1.1.1)**: `AppPrefs.showKoreanTranslation` 기본값 `false`라 통화 중에는 선생님 대사·교정 팁의 한글 해석을 숨기고 영어만 보여 줍니다. 설정의 `통화 중 한글 해석 표시` 스위치로 부모님이 켤 수 있으며, 복습 노트의 뜻·요약은 그대로 유지됩니다.
- **마이크 자동 켜기(v1.1.1)**: `AppPrefs.autoMicOnStart` 기본값 `true` — 첫 인사와 매 턴 선생님 TTS(또는 따라 말하기 안내)가 끝나면 자동으로 다시 듣기 상태가 됩니다(통화 화면 이탈·종료·사용자가 직접 마이크를 끈 턴은 제외). 설정에서 끌 수 있고, 그때는 마이크 버튼을 직접 눌러야 합니다. 전송은 여전히 `보내기`만.
- **커스텀 대화 주제 · 우리 아이 이름(v1.1.1 → v1.2.0)**: 아이 이름은 **설정 맨 위 `아이 정보` 카드**에서 입력(예: Eunsung, 은성)하고 홈 우상단 알약에 표시됩니다. 커스텀 주제는 홈 주제 영역 맨 위 `직접 입력` 칸에 쓰며(예: 눈썰매, 공룡, 포켓몬), 한글을 입력하면 `TopicTranslator`가 `→ sledding` 같은 영어 미리보기 배지를 보여 주고 통화 상단·첫 인사·AI 프롬프트에는 항상 영어 주제만 씁니다(오프라인: `Today let's talk about sledding! What do you like most about it?`). 아이 이름은 첫 인사(`Hi, {name}! I'm {tutor}. So happy to see you today!`)와 AI 프롬프트(`The child's name is "{name}". …`)에 쓰입니다.
- **마이크 상태 표시**: 꺼짐(로열 블루 `말하기` + `마이크 꺼짐 · 눌러서 말하기`) / 듣는 중(빨간 `정지` 버튼 + 펄스 링 + `● 마이크 켜짐 · 지금 말하세요!` + `onRmsChanged` 음성 레벨 미터) / 생각 중(앰버, 버튼 비활성) / 선생님 말하는 중(연한 블루). 정지·오류 시 부분 인식 문장을 입력창에 남깁니다.
- **실시간 음성인식 자막**: `EXTRA_PARTIAL_RESULTS = true`로 `onPartialResults`의 영어를 "내가 말하는 중…" 민트 카드에 즉시 표시하고, 빈 부분 결과에도 깜빡이지 않으며, 최종 결과는 "내가 말한 문장"으로 확정 표시 후 교정 흐름으로 전달합니다.
- **즉석 영어 교정 카드**: `내가 한 말` / `더 자연스러운 표현` / 짧은 꿀팁 / `다시 듣기`.
- **듀얼 엔진**:
  - 기본 무료 모드(오프라인): 24개 주제 × 3개 레벨 멀티턴 대화 스크립트(Starter 짧은 문장·격려 / Beginner 기본 회화 / Intermediate Why·How did you feel 확장) + 초등 학습자 빈출 오류 규칙 기반 교정(관사, 시제, 3인칭 단수, 전치사, 어순, 복수형 등 24개 규칙)
  - 선택 AI 모드: 설정에서 OpenAI 또는 Gemini API 키를 입력하면 자유 대화·섬세한 첨삭·AI 복습 요약 사용. 대화·요약 프롬프트에 현재 나이 그룹과 영어 레벨을 명시해 아이 눈높이에 맞춥니다. 실패/오프라인 시 무료 엔진으로 자동 폴백.
- **세션 종료 복습 노트**: 문장별 원문/교정문/뜻/꿀팁/선생님 마지막 말, 다시 듣기, 지난 세션 목록·삭제, 세션별 요약. 세션 메타에 나이·레벨 라벨을 함께 저장·표시하며 v1.0.0 세션 JSON과 하위 호환됩니다.
- **수업 시간 알림**: 설정 탭 카드에서 ON/OFF, 시간 선택(기본 오후 7:00), 요일 칩(기본 월~금)을 고르면 다음 수업 시각을 `AlarmManager`로 예약합니다. Android 13+ `POST_NOTIFICATIONS` 권한 요청(거부 시 안내), 알림 채널·`PendingIntent.FLAG_IMMUTABLE`, 정확 알람 권한이 없으면 `setAndAllowWhileIdle`로 안전 폴백(`USE_EXACT_ALARM` 미사용), 알림 후 다음 요일 자동 재예약, `BootReceiver`로 재부팅 시 재등록.
- **설정**: 맨 위 `아이 정보` 카드(이름·나이·레벨 — v1.2.0), 제공자 선택(기본 대화 모드/OpenAI/Gemini), 모델 한 줄 드롭다운 — Gemini는 `gemini-3.5-flash-lite (추천, 기본값)`·`gemini-3.8-flash`·`gemini-3.6-flash`, OpenAI는 `gpt-4o-mini (추천, 기본값)`·`gpt-4.1-mini`·`gpt-4o` + `직접 입력`(고를 때만 텍스트 입력칸 표시). 이전 `gemini-2.0-flash`는 자동 마이그레이션·안내, API 키(암호화 저장, Gemini 신규 `AQ.` 키 호환), 연결 테스트, 키 삭제, 부모님용 보안 안내, **공유 · 더 알아보기**(앱 공유하기 · 개발자의 다른 앱 보기), **안내**(문의하기 · 앱 정보 다이얼로그: 운영자 psdus, psdus0331@gmail.com 메일 보내기/복사, 문의 페이지·개인정보처리방침 링크, 버전 v1.1.3). 상단 헤더에는 문의 버튼을 두지 않습니다.
- **Gemini 빠른 응답**: `flash-lite`는 기본 MINIMAL thinking을 그대로 쓰고, `gemini-3.8-flash`·`gemini-3.6-flash`는 `generationConfig.thinkingConfig.thinkingLevel = "LOW"`로 응답 지연을 줄입니다(`thinkingBudget`은 함께 보내지 않음, `gemini-2.x` 이하 레거시는 미적용).
- **수익화**: 무료 + Google AdMob 배너 전용. 인앱 결제·유료 앱·광고 제거 상품 없음. **아동 보호 광고 설정**: `MobileAds.initialize` 직전에 `Ads.applyChildSafeAdConfig()`로 전역 `RequestConfiguration`에 아동 대상(`TAG_FOR_CHILD_DIRECTED_TREATMENT_TRUE`), 만 13세 미만 동의(`TAG_FOR_UNDER_AGE_OF_CONSENT_TRUE`), 전체이용가(`MAX_AD_CONTENT_RATING_G`)를 강제해 성인 광고가 나오지 않습니다.
- **다국어 10종**: en(기본), ko, ja, zh-TW, es, pt-BR, de, fr, in, vi.
- **Android 15+ edge-to-edge**: 루트 3단 세로 `LinearLayout`(본문 weight=1 / 배너 슬롯 / 하단 탭바) + `statusBars() | displayCutout()`, `navigationBars()`, `ime()` 안전 패딩 + 밝은 시스템바 아이콘.

## 주요 파일

```
app/src/main/java/com/jootaanim/kidsvideoenglish/
  engine/      CorrectionEngine, Phrasebook, SmartConversationEngine, TopicScripts
  ai/          AiProvider, AiPrompts, AiRequestBuilder, AiResponseParser,
               AiTransport, ConversationAi, ConversationOrchestrator
  data/        SessionModels, SessionJson, SessionStore, ReviewSummaryBuilder
  security/    SecureKeyStore, SettingsRepository
  speech/      SpeechController
  ui/          MainActivity, InsetsHelper, CallAnimator, Ads, SessionListAdapter, SentenceAdapter
  util/        CancellationSafeTask
app/src/main/res/
  layout/ values*(10개 언어) drawable*/ mipmap-*/
  xml/data_extraction_rules.xml, xml/backup_rules.xml
app/src/test/java/com/jootaanim/kidsvideoenglish/  (단위·Robolectric·스크린샷 테스트)
docs/           GitHub Pages: index.html, contact.html, privacy-policy.html, style.css
store_assets/   icon_512.png, screenshots/ 4종, store_listing_ko.md
tools/          generate_strings.py, scan_apk.py
```

## 빌드 & 테스트

요구 환경: JDK 17, Android SDK Platform 35 + Build-tools 35.0.0, Gradle 8.11.1(래퍼 포함)

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/android-sdk
# local.properties 에 sdk.dir=/path/to/android-sdk 또는 ANDROID_HOME 사용

./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
python3 tools/scan_apk.py app/build/outputs/apk/debug/app-debug.apk
```

선택 환경 변수(테스트):
- `ROBOLECTRIC_HOME` — Robolectric 캐시 홈(쓰기 가능한 경로)
- `TEST_TMPDIR` — 테스트 JVM `java.io.tmpdir` (Robolectric 네이티브 라이브러리 추출용, `/tmp`가 작은 환경에서 지정)
- `ROBOLECTRIC_DEPS_DIR` — 오프라인/사내 캐시: `android-all-instrumented-15-robolectric-12650502-i7.jar` 가 들어 있는 폴더. 지정하면 `robolectric.offline=true`로 실행됩니다.

### 테스트 구성 (총 222개)
- `ForbiddenWordsTest` — 프로젝트 전체(코드·10개 언어 리소스·docs·테스트 자신 포함) 금지 브랜드/호출어 0건, 10개 언어 파일 존재 확인
- `CorrectionEngineTest` — 교정 규칙 15종
- `SmartConversationEngineTest` — 무료 엔진 대화 흐름·키워드 반응·선생님 목소리 구분
- `AiRequestBuilderTest` — OpenAI/Gemini 요청 페이로드·헤더·엔드포인트 HTTPS 화이트리스트·모델명 검증
- `AiResponseParserTest` — 정상 JSON, ```json 펜스, 앞뒤 설명 문구, 깨진 JSON(폴백용 null), 요약 JSON
- `ConversationOrchestratorTest` — AI 응답 반영, 파싱 실패/네트워크 오류 시 무료 엔진 폴백, 취소 재전파, 세션 요약 병합
- `SessionSerializationTest` / `SessionStoreTest` — 세션 JSON 왕복, 깨진 데이터 무시, 저장·정렬·중복 교체·삭제
- `CancellationHandlingTest` — 코루틴 취소 시 오류 콜백 미호출, CancellationException 재전파
- `SettingsSecurityTest` — 키 암호화 저장(평문 프리퍼런스 미노출), 제공자별 모델/키 분리, 마스킹·리댁션, 연결 실패 메시지에 키 미노출
- `MainActivityInsetsTest` (Robolectric SDK 35) — 상태바 36dp + 컷아웃 8dp + 내비게이션바 48dp + 배너 50dp + 하단 탭바 비겹침, 큰 컷아웃(44dp) 반영, IME 300dp 시 탭바 유지, 밝은 시스템바 아이콘
- `ScreenshotRenderTest` (Robolectric NATIVE graphics) — 실제 뷰 렌더링 PNG (영문/한국어, 듣는 중 마이크 상태 포함) → `app/build/screenshots/`
- `TopicCatalogTest` — 주제 24개·나이/레벨 태그·추천 필터·모든 주제 × 3레벨 스크립트(≥3턴) 검증
- `LevelEngineTest` — Starter/Beginner/Intermediate 문장 길이·톤·교정 문구 분기 검증
- `AiPromptLevelTest` — AI 대화·요약 프롬프트의 나이/레벨 명시 및 오프라인 엔진 전달 확인
- `MicStateAndCaptionTest` — 마이크 상태 4종 UI(색·라벨·배지·펄스·레벨 미터), 부분 자막 즉시 표시·빈 값 무시·최종 확정·수동 정지 시 버퍼 보존·이어 말하기, `EXTRA_PARTIAL_RESULTS` 확인
- `RepeatPracticeTrackerTest` — 65% 경계(13/20 성공, 12/20 재시도), 1/2→2/2 완료, 오답 재시도, 건너뛰기, 정규화
- `KoreanTranslationVisibilityTest` (Robolectric) — 한글 해석 기본 꺼짐(통화 중 `tvTutorLineKo`·`tvTip` GONE), 설정 스위치로 켰을 때 VISIBLE, 기본값 저장
- `AutoMicAndPersonalizationTest` (Robolectric) — `autoMicOnStart` 기본 true·스위치, 첫 인사/매 턴 후 자동 시작 횟수, 수동 정지·통화 종료 가드, 아이 이름·커스텀 주제 저장·홈 입력·통화 표시·오프라인 인사·AI 프롬프트 반영, 레벨 설명 숨김
- `TutorRosterTest` (Robolectric) — 8명 로스터·성별·피치, 저장·재로드, 8명 카드 클릭 시 통화 아바타·테두리 갱신, 성별 보이스 매칭
- `ReminderScheduleTest` / `ReminderAndroidTest` — 다음 알림 시각 계산(요일/시각/주말 스킵), 저장, AlarmManager 예약·취소, 수신 후 알림·재예약, 부팅 재등록, 권한 거부 안전 처리
- `SettingsProfileTest` — 나이/레벨/주제 저장·기본값·잘못된 값 폴백, `gemini-2.0-flash` → `gemini-3.5-flash-lite` 마이그레이션
- `LocalizationTest` — 10개 언어 동일 키·24개 주제 제목·신규 문구·`AQ.` 키 힌트·새 Gemini 모델 힌트 검증
- `VoiceSelectorTest` — Google/Samsung 남성·여성 보이스 코드, `gender=` feature, 이름 키워드, en-US→en-GB→기타 우선순위, 오프라인 우선·네트워크 폴백, 보이스 1개/미매칭 시 서로 다른 보이스·낮은 피치 폴백
- `ModelPickerTest` (Robolectric) — Gemini·OpenAI 한 줄 드롭다운 항목, `직접 입력` 시에만 입력칸 표시, 선택·저장·재실행 복원, 커스텀 모델 복원
- `ManualSendTest` (Robolectric) — `onResults` 연속 2회 누적(공백 연결)·자동 전송 없음, `보내기` 클릭 시 1회 전송·버퍼 초기화, 무음 타임아웃 버퍼 유지, `지우기`, 직접 입력 전송
- `AdsChildSafetyTest` (Robolectric) — 아동 대상·만 13세 미만 동의·전체이용가(G) `RequestConfiguration` 적용 확인
- `RepeatCompletionContinuationTest` (5, Robolectric) — 따라 말하기 2회 완료 후 오프라인 모드 칭찬+다음 질문·추가 전송 없음, AI 모드에서 다음 턴 1회만 요청(중복 없음)·요청 프롬프트와 아이 문장 확인, AI 실패 시 오프라인 질문 폴백, 자동 마이크 ON/OFF, 영어 지문 토글(교정 중 영어 유지 · 이어 가는 질문은 토글 적용)
- `SettingsShareAboutTest` (6, Robolectric) — 홈·복습·설정 헤더에 문의 버튼 없음, 설정의 앱 공유하기/개발자의 다른 앱 보기/문의하기·앱 정보 섹션과 버전 v1.2.1, 공유 시트(`ACTION_CHOOSER` → `ACTION_SEND` `text/plain`), `ACTION_VIEW`(개발자 페이지·개인정보처리방침), 문의 다이얼로그(운영자·이메일·`mailto:`·클립보드 복사·문의 페이지·개인정보처리방침 링크), 10개 언어 공유 문구 번역
- `ConversationOrchestratorTest`·`AiPromptLevelTest` 추가 — `continueAfterRepeat` 오프라인/AI/실패 폴백/취소 재전파, `repeatContinuationRule` 문구 검증
- `TopicTranslatorTest` (13, 순수 단위) — 한글→영어 사전 120+ 항목, 눈썰매→sledding 등 핵심 주제, 조사/공백이 붙은 구도 번역, 영어 통과, 모르는 한글은 `something fun` 폴백(한글 미노출), 미리보기 배지, `ensureEnglishOnly`(한글 치환·제거, 아이 이름 유지), 32개 상황-영어 일치, AI 프롬프트의 한글 주제 번역 지시와 한글 섞인 AI 응답 살균/오프라인 폴백
- `HomeTopicSelectorTest` (11, Robolectric) — 홈 주제 영역 순서(직접 입력 → 카테고리 탭 → 세부 상황), 8개 카테고리·4개 상황 갱신, 상황 선택 강조·영어 주제로 통화 시작, 한글 `눈썰매` 입력 시 `→ sledding` 배지와 `Today let's talk about sledding!`(한글 미노출), 상황 선택 시 직접 입력 초기화, 모르는 한글도 한글 미노출, 설정 상단 이름·나이·레벨과 홈 이름 알약 연동, 히어로 카드·CTA·3탭
- `AutoMicAndPersonalizationTest`·`SettingsShareAboutTest` — v1.2.0 홈/설정 변경에 맞춰 갱신(이름·나이·레벨은 설정에만 존재, 홈 헤더는 제목 + 이름 알약 2개, 버전 v1.2.1)
- `HomeTopicSelectorTest` (14, Robolectric) — v1.2.1: 홈에 `HorizontalScrollView` 0개(가로 스크롤 없음), 직접 입력 → 주제 선택 카드 순서, 친구 팝업 8명 2열×4행·선택 시 닫힘, 주제 팝업 8개 카테고리(여러 줄 감싸기)·4개 상황 한 화면·상황 선택 후 홈 카드 표시, 한글 미리보기 배지·통화 주제 영어 변환
- `HomeCopyAndPaletteTest` (4, Robolectric) — `대화 엔진` 제목과 `지금은 기본 대화 모드로 대화해요`, 홈·설정에 `무료/유료` 결제 느낌 문구 없음, 홈에 최근 복습 노트 없음, 라임·진한 오렌지 색상값이 리소스에 남아 있지 않음
- `ConversationHistoryAndRetryTest` (6, Robolectric) — v1.2.1: 선생님·아이 말풍선이 순서대로 누적되고 최신 말풍선이 `tvTutorLine`을 가짐, 교정 카드가 대화를 이어 가도 기록에 남음, 무음 인식 시 턴이 넘어가지 않고 `잘 안 들렸어요…` 안내·`다시 말하기` 버튼·마이크 자동 재시작(1회), 대표 오답 6종이 항상 교정 카드+따라 말하기로 이어짐, 올바른 문장은 교정 카드 없음
- `CorrectionEngineTest`(대표 오답 13종·자연스러운 문장 7종 추가)·`ConversationOrchestratorTest`(AI가 교정을 빠뜨리거나 플래그 없이 고친 문장을 줄 때 오프라인 2차 확인)

## 검증 결과 (2027-01-02, v1.2.1)

- 단위·Robolectric·스크린샷 테스트 **264개 전부 통과 (0 failures / 0 errors / 0 skipped)** — 세 배치로 나눠 실행(로컬 300초 실행 제한, `forkEvery=2`·`TEST_MAX_HEAP=768m`)
- `./gradlew :app:assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk` (12,841,052 bytes, versionCode 7 / versionName 1.2.1)
- `python3 tools/scan_apk.py` → debug 1006 엔트리 **PASS: 0 forbidden hits**
- 완성 debug APK 복사본: `/workspace/downloads/kids-video-english-v1.2.1-debug.apk` (12,841,052 bytes, SHA-256 `7d782f76f8bff1a6df7723d30b804371e7f0f9e0a3673f504643f0e4e58da36a`)
- 검증 스크린샷(`app/build/screenshots/`): `v121_01_home.png`(파스텔 홈·친구/주제 선택 카드), `v121_02_home_engine_section.png`(`대화 엔진` 제목), `v121_03_friend_popup.png`(친구 8명 한 화면), `v121_04_topic_popup.png`(카테고리 8 + 상황 4 한 화면), `v121_05_call_history_correction.png`(대화 누적 + 교정 카드), `v121_06_review_detail.png`, `v121_07_review_list.png`, `v121_08_settings.png`(파스텔 설정), `v121_09_home_en.png`, `v121_10_settings_en.png`
- local git 커밋 (푸시 안 함)

## 검증 결과 (2027-01-02, v1.2.0)

- 단위·Robolectric·스크린샷 테스트 **247개 전부 통과 (0 failures / 0 errors / 0 skipped)** — 순수 단위 배치 137개 + Robolectric 배치 110개(작은 컨테이너 메모리 제약으로 클래스별 배치 실행, `TEST_MAX_HEAP=768m`)
- `./gradlew :app:assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk` (12,810,937 bytes, versionCode 6 / versionName 1.2.0)
- `python3 tools/scan_apk.py` → debug 1000 엔트리 **PASS: 0 forbidden hits**
- 완성 debug APK 복사본: `/workspace/downloads/kids-video-english-v1.2.0-debug.apk` (12,810,937 bytes, SHA-256 `9876f3749b28e160d8d6688da77e3ce98a4997eaee5e625e4f388e80ca9fb622`)
- 검증 스크린샷: `/workspace/downloads/kids-video-english-v1.2.0-home-ko.png`(파스텔 홈), `...-home-sledding-ko.png`(`→ sledding` 배지), `...-settings-ko.png`(설정 상단 아이 정보), `...-call-sledding-ko.png`(통화 상단 `Sledding` · `Today let's talk about sledding!`)
- local git 커밋 (푸시 안 함)

## 보안 메모

- `AndroidManifest`: `android:allowBackup="false"`, `dataExtractionRules`/`fullBackupContent`로 모든 sharedpref/file/database 백업 제외
- API 키: `EncryptedSharedPreferences`(Android Keystore AES-256) — keystore 사용 불가 환경(테스트 등)에서는 앱 전용 비공개 프리퍼런스로 폴백
- 키는 로그·화면·오류 메시지에 남지 않음(`Secrets.mask`, `Secrets.redact`). 요청 본문에도 키를 넣지 않고 헤더로만 전송
- 허용 엔드포인트: `https://api.openai.com/...`, `https://generativelanguage.googleapis.com/...` (HTTPS만)
- 키 삭제 버튼(`키 삭제`)으로 언제든 삭제, 앱 삭제 시 함께 제거

## 남은 수동 단계 (배포 전)

1. **실제 AdMob ID 발급** (`psdus0331@gmail.com` 계정, 새 앱 `com.jootaanim.kidsvideoenglish` → `banner_main` 단위):
   - `app/src/main/java/com/jootaanim/kidsvideoenglish/ui/Ads.kt` 의 `BANNER_UNIT_ID` (현재 Google 공식 테스트 ID `ca-app-pub-3940256099942544/6300978111`)
   - `app/build.gradle.kts` 의 `manifestPlaceholders["admobAppId"]` (현재 테스트 앱 ID `ca-app-pub-3940256099942544~3347511713`)
2. **GitHub 저장소 푸시 + Actions CI**: 이 환경에는 GitHub 토큰이 없어 로컬 git 저장소까지만 초기화했습니다. 브라우저 또는 PAT로 `jootaanim/kids-video-english` 생성 후 푸시하고, debug/release 테스트 워크플로를 추가하세요.
3. **GitHub Pages**: Settings → Pages 에서 `/docs` 폴더를 공개하면 `contact.html`, `privacy-policy.html`이 HTTP 200으로 열립니다.
4. **Release 서명 키스토어**: 앱별 고정 release keystore(v1+v2+v3) 생성 후 서명 구성(저장소에 커밋하지 않음).
5. **실기기 검증**: 실제 Android 15 기기에서
   - TTS 음성(Emma=여성 보이스, Leo=남성 보이스 실제 선택·적용)과 `SpeechRecognizer` 한국어 기기에서의 영어 인식
   - AdMob 배너 로드 후 3단 레이아웃 비겹침
   - AI 키 저장 → 연결 테스트 → 대화/요약 확인 (실제 API 키 필요)
6. **Play Console**: 스토어 문구 `store_assets/store_listing_ko.md`, 스크린샷 `store_assets/screenshots/`, 광고 ID 사용설정, 데이터 안전 양식 제출, AAB 업로드.
