#!/usr/bin/env python3
"""v1.2.1: pastel picker dialogs, "conversation engine" wording (no "free mode" that reads as a
paid upgrade) and the speech-retry strings, for all 10 locale string files.

Run: python3 tools/add_v121_strings.py
"""
import os
import re

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "app", "src", "main", "res")

LOCALES = [
    ("values", "en"),
    ("values-ko", "ko"),
    ("values-ja", "ja"),
    ("values-zh-rTW", "zh-TW"),
    ("values-es", "es"),
    ("values-pt-rBR", "pt-BR"),
    ("values-de", "de"),
    ("values-fr", "fr"),
    ("values-in", "in"),
    ("values-vi", "vi"),
]

# key: [en, ko, ja, zh-TW, es, pt-BR, de, fr, in, vi]
NEW = {
    "home_friend_picker_cta": [
        "Choose today's friend", "오늘의 친구를 선택해 보세요", "今日の友だちを選んでみましょう",
        "選擇今天的朋友", "Elige al amigo de hoy", "Escolha o amigo de hoje",
        "Wähle den heutigen Freund", "Choisis l'ami du jour", "Pilih teman hari ini",
        "Chọn người bạn hôm nay",
    ],
    "home_friend_picker_hint": [
        "Tap and all 8 friends appear on one screen", "누르면 친구 8명이 한 화면에 보여요",
        "押すと8人の友だちが1画面に表示されます", "按下後 8 位朋友會顯示在同一畫面",
        "Al tocar, los 8 amigos aparecen en una sola pantalla",
        "Ao tocar, os 8 amigos aparecem em uma tela só",
        "Tippen zeigt alle 8 Freunde auf einem Bildschirm",
        "Appuie et les 8 amis s'affichent sur un seul écran",
        "Ketuk dan 8 teman muncul di satu layar", "Nhấn để xem 8 người bạn trên một màn hình",
    ],
    "home_friend_picker_value": [
        "Today's friend · %1$s", "지금 친구 · %1$s", "今日の友だち・%1$s", "今天的朋友 · %1$s",
        "Amigo de hoy · %1$s", "Amigo de hoje · %1$s", "Heutiger Freund · %1$s",
        "Ami du jour · %1$s", "Teman hari ini · %1$s", "Bạn hôm nay · %1$s",
    ],
    "home_topic_picker_cta": [
        "Choose today's topic", "오늘의 주제를 선택해 보세요", "今日のテーマを選んでみましょう",
        "選擇今天的主題", "Elige el tema de hoy", "Escolha o tema de hoje",
        "Wähle das heutige Thema", "Choisis le thème du jour", "Pilih topik hari ini",
        "Chọn chủ đề hôm nay",
    ],
    "home_topic_picker_hint": [
        "Tap and every topic appears on one screen", "누르면 주제가 한 화면에 보여요",
        "押すとテーマが1画面に表示されます", "按下後主題會顯示在同一畫面",
        "Al tocar, todos los temas aparecen en una sola pantalla",
        "Ao tocar, todos os temas aparecem em uma tela só",
        "Tippen zeigt alle Themen auf einem Bildschirm",
        "Appuie et tous les thèmes s'affichent sur un seul écran",
        "Ketuk dan semua topik muncul di satu layar", "Nhấn để xem tất cả chủ đề trên một màn hình",
    ],
    "home_topic_picker_value": [
        "Today's topic · %1$s", "지금 주제 · %1$s", "今日のテーマ・%1$s", "今天的主題 · %1$s",
        "Tema de hoy · %1$s", "Tema de hoje · %1$s", "Heutiges Thema · %1$s",
        "Thème du jour · %1$s", "Topik hari ini · %1$s", "Chủ đề hôm nay · %1$s",
    ],
    "home_topic_picker_none": [
        "No topic picked yet", "아직 주제를 고르지 않았어요", "まだテーマを選んでいません",
        "還沒選主題", "Aún no has elegido un tema", "Nenhum tema escolhido ainda",
        "Noch kein Thema gewählt", "Aucun thème choisi", "Belum pilih topik", "Chưa chọn chủ đề",
    ],
    "call_retry_prompt": [
        "I didn't catch that. Can you say it again?", "잘 안 들렸어요. 다시 말해 볼래요?",
        "よく聞こえなかったよ。もう一度言ってみる？", "我沒聽清楚，可以再說一次嗎？",
        "No te entendí. ¿Puedes decirlo otra vez?", "Não entendi. Pode falar de novo?",
        "Das habe ich nicht verstanden. Sagst du es noch einmal?",
        "Je n'ai pas bien compris. Tu peux répéter ?",
        "Aku belum dengar jelas. Bisa ulangi?", "Mình chưa nghe rõ. Bé nói lại nhé?",
    ],
    "call_mic_retry": [
        "Say again", "다시 말하기", "もう一度話す", "再說一次", "Decir otra vez", "Falar de novo",
        "Noch einmal sagen", "Redire", "Ulangi", "Nói lại",
    ],
    "call_child_label": [
        "Me", "나", "わたし", "我", "Yo", "Eu", "Ich", "Moi", "Aku", "Bé",
    ],
    "call_no_answer": [
        "I'm listening. Say anything in English!", "듣고 있어요. 영어로 말해 볼까요?",
        "聞いているよ。英語で話してみよう！", "我在聽，用英文說說看吧！",
        "Te escucho. ¡Dilo en inglés!", "Estou ouvindo. Fale em inglês!",
        "Ich höre zu. Sag etwas auf Englisch!", "Je t'écoute. Dis-le en anglais !",
        "Aku mendengar. Coba bicara bahasa Inggris!", "Mình đang nghe. Bé nói tiếng Anh nhé!",
    ],
    "picker_close": [
        "Close", "닫기", "閉じる", "關閉", "Cerrar", "Fechar", "Schließen", "Fermer", "Tutup", "Đóng",
    ],
}

# Existing keys whose wording changes in v1.2.1 (no "free/무료 mode" wording on the home or in the
# engine setting; only the factual Gemini free-tier explanation keeps the word "free").
UPDATED = {
    "home_engine_builtin": [
        "Talking in the basic talk mode right now", "지금은 기본 대화 모드로 대화해요",
        "今はベーシック会話モードで話しています", "目前使用基本對話模式對話",
        "Ahora hablas en el modo de conversación básico", "Agora conversando no modo de conversa básico",
        "Du sprichst im Basis-Gesprächsmodus", "Mode conversation de base actif",
        "Saat ini memakai mode obrolan dasar", "Đang ở chế độ trò chuyện cơ bản",
    ],
    "settings_engine_desc": [
        "The basic talk mode works right away with no internet or API key. Add an OpenAI or Gemini API key for open-ended talk and finer corrections.",
        "기본 대화 모드는 인터넷 연결이나 API 키 없이 바로 대화해요. AI 엔진(OpenAI·Gemini)을 연결하면 자유로운 대화와 더 섬세한 첨삭을 받아 볼 수 있어요.",
        "ベーシック会話モードはネット接続もAPIキーも不要ですぐ使えます。AIエンジン（OpenAI・Gemini）をつなぐと、自由な会話とより細かな添削ができます。",
        "基本對話模式不需網路或 API 金鑰就能立刻對話。連接 AI 引擎（OpenAI、Gemini）就能自由聊天並獲得更細緻的修正。",
        "El modo de conversación básico funciona sin internet ni clave API. Conecta un motor de IA (OpenAI o Gemini) para conversar libremente y recibir correcciones más finas.",
        "O modo de conversa básico funciona sem internet nem chave de API. Conecte um motor de IA (OpenAI ou Gemini) para conversar livremente e receber correções mais detalhadas.",
        "Der Basis-Gesprächsmodus funktioniert ohne Internet und API-Schlüssel. Mit einer KI (OpenAI oder Gemini) gibt es freie Gespräche und feinere Korrekturen.",
        "Le mode conversation de base fonctionne sans internet ni clé API. Ajoute un moteur IA (OpenAI ou Gemini) pour parler librement et obtenir des corrections plus fines.",
        "Mode obrolan dasar langsung jalan tanpa internet atau kunci API. Hubungkan mesin AI (OpenAI atau Gemini) untuk obrolan bebas dan koreksi lebih rinci.",
        "Chế độ trò chuyện cơ bản dùng ngay không cần mạng hay khóa API. Kết nối AI (OpenAI hoặc Gemini) để trò chuyện tự do và được sửa kỹ hơn.",
    ],
    "settings_provider_builtin": [
        "Basic talk mode", "기본 대화 모드", "ベーシック会話モード", "基本對話模式",
        "Modo de conversación básico", "Modo de conversa básico", "Basis-Gesprächsmodus",
        "Mode conversation de base", "Mode obrolan dasar", "Chế độ trò chuyện cơ bản",
    ],
    "settings_builtin_selected": [
        "The basic talk mode is on", "기본 대화 모드로 대화해요", "ベーシック会話モードを使用中",
        "目前使用基本對話模式", "Modo de conversación básico activo", "Modo de conversa básico ativo",
        "Basis-Gesprächsmodus aktiv", "Mode conversation de base actif",
        "Mode obrolan dasar aktif", "Đang dùng chế độ trò chuyện cơ bản",
    ],
    "call_ai_fallback": [
        "AI could not be reached, continuing in the basic talk mode",
        "AI에 연결하지 못해 기본 대화 모드로 이어 갈게요",
        "AIにつながらないためベーシック会話モードで続けます",
        "無法連線 AI，改用基本對話模式繼續",
        "No se pudo conectar la IA; seguimos en el modo de conversación básico",
        "Não foi possível conectar a IA; seguindo no modo de conversa básico",
        "KI nicht erreichbar, weiter im Basis-Gesprächsmodus",
        "IA indisponible, on continue en mode conversation de base",
        "AI tidak terhubung, lanjut mode obrolan dasar",
        "Không kết nối được AI, tiếp tục chế độ trò chuyện cơ bản",
    ],
    "call_listen_error": [
        "I didn't catch that. Try again or type it.",
        "잘 안 들렸어요. 다시 말하거나 직접 입력해 주세요.",
        "よく聞こえなかったよ。もう一度話すか、入力してみてね。",
        "我沒聽清楚，請再說一次或直接輸入。",
        "No te entendí. Inténtalo otra vez o escríbelo.",
        "Não entendi. Tente de novo ou digite.",
        "Das habe ich nicht verstanden. Noch einmal sprechen oder tippen.",
        "Je n'ai pas compris. Répète ou écris-le.",
        "Aku belum jelas. Coba lagi atau tulis saja.",
        "Mình chưa nghe rõ. Bé nói lại hoặc gõ nhé.",
    ],
}


def escape(value: str) -> str:
    return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")


def update_file(path: str, lang_index: int) -> None:
    with open(path, encoding="utf-8") as fh:
        text = fh.read()

    def replace_existing(key: str, value: str) -> bool:
        pattern = re.compile(r'(<string name="%s">)(.*?)(</string>)' % re.escape(key), re.S)
        if not pattern.search(text):
            return False
        return True

    for key, values in list(UPDATED.items()) + list(NEW.items()):
        value = escape(values[lang_index])
        pattern = re.compile(r'(<string name="%s">)(.*?)(</string>)' % re.escape(key), re.S)
        if pattern.search(text):
            text = pattern.sub(lambda m: m.group(1) + value + m.group(3), text, count=1)
        else:
            text = text.replace("</resources>", '    <string name="%s">%s</string>\n</resources>' % (key, value), 1)
    with open(path, "w", encoding="utf-8") as fh:
        fh.write(text)


def main() -> None:
    for index, (locale, _lang) in enumerate(LOCALES):
        path = os.path.join(RES, locale, "strings.xml")
        update_file(path, index)
        print("updated", path)


if __name__ == "__main__":
    main()
