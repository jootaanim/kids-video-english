#!/usr/bin/env python3
"""v1.2.0: adds the pastel home / settings-profile strings to all 10 locale string files and
updates the CTA, topic heading and custom-topic placeholder wording.

Run: python3 tools/add_v120_strings.py
"""
import os
import re
from xml.sax.saxutils import escape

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
    "home_kid_pill_default": [
        "My kid", "우리 아이", "うちの子", "我家寶貝", "Mi hijo/a", "Meu filho/a",
        "Mein Kind", "Mon enfant", "Anakku", "Bé nhà tôi",
    ],
    "home_today_friend": [
        "Today's friend · %1$s", "오늘의 친구 · %1$s", "今日の友だち・%1$s", "今天的朋友 · %1$s",
        "Amigo de hoy · %1$s", "Amigo de hoje · %1$s", "Heutiger Freund · %1$s",
        "Ami du jour · %1$s", "Teman hari ini · %1$s", "Bạn hôm nay · %1$s",
    ],
    "home_hero_subtitle": [
        "Let's chat in English with %1$s!", "%1$s와 함께 신나게 영어로 대화해요!",
        "%1$sと一緒に英語で楽しくおしゃべりしよう！", "和 %1$s 一起用英語開心聊天吧！",
        "¡Charlemos en inglés con %1$s!", "Vamos conversar em inglês com %1$s!",
        "Lass uns mit %1$s auf Englisch plaudern!", "Discutons en anglais avec %1$s !",
        "Ayo ngobrol bahasa Inggris dengan %1$s!", "Cùng trò chuyện tiếng Anh với %1$s nhé!",
    ],
    "home_topic_preview": ["→ %1$s"] * 10,
    "home_topic_preview_fallback": [
        "→ %1$s · Connect AI to translate any topic",
        "→ %1$s · AI를 연결하면 어떤 주제든 자연스럽게 번역해요",
        "→ %1$s・AIにつなぐとどんなテーマも自然に翻訳します",
        "→ %1$s · 連接 AI 就能自然翻譯任何主題",
        "→ %1$s · Conecta la IA para traducir cualquier tema",
        "→ %1$s · Conecte a IA para traduzir qualquer tema",
        "→ %1$s · Mit KI wird jedes Thema übersetzt",
        "→ %1$s · Connecte l'IA pour traduire n'importe quel sujet",
        "→ %1$s · Hubungkan AI untuk menerjemahkan topik apa pun",
        "→ %1$s · Kết nối AI để dịch mọi chủ đề",
    ],
    "settings_profile_section": [
        "My child's info", "아이 정보", "子どもの情報", "孩子的資訊", "Datos de mi hijo/a",
        "Dados do meu filho/a", "Angaben zu meinem Kind", "Infos de mon enfant",
        "Info anakku", "Thông tin của bé",
    ],
    "settings_profile_desc": [
        "Set your child's name, age and English level here.",
        "이름, 나이, 영어 레벨을 여기서 정해요.",
        "名前・年齢・英語レベルはここで設定します。",
        "在這裡設定孩子的名字、年齡與英語程度。",
        "Aquí defines el nombre, la edad y el nivel de inglés.",
        "Defina aqui o nome, a idade e o nível de inglês.",
        "Lege hier Name, Alter und Englischniveau fest.",
        "Définis ici le prénom, l'âge et le niveau d'anglais.",
        "Atur nama, usia, dan level bahasa Inggris di sini.",
        "Đặt tên, tuổi và trình độ tiếng Anh của bé tại đây.",
    ],
}

# Existing keys whose wording changes in v1.2.0
UPDATED = {
    "home_start": [
        "Start talking!", "대화 시작하기!", "おしゃべりを始める！", "開始聊天！",
        "¡Empezar a hablar!", "Começar a conversar!", "Losreden starten!",
        "Commencer à parler !", "Mulai ngobrol!", "Bắt đầu trò chuyện!",
    ],
    "home_topic_section": [
        "What shall we talk about today?", "오늘 어떤 얘기를 할까?", "今日はどんな話をする？",
        "今天想聊什麼呢？", "¿De qué hablamos hoy?", "Sobre o que vamos falar hoje?",
        "Worüber sprechen wir heute?", "De quoi parle-t-on aujourd'hui ?",
        "Mau ngobrol apa hari ini?", "Hôm nay mình nói về gì nhé?",
    ],
    "home_custom_topic_hint": [
        "Type your own topic... (e.g. sledding, dinosaurs)",
        "원하는 주제 쓰기... (예: 눈썰매, 공룡)",
        "好きなテーマを書いてね…（例：そり、恐竜）",
        "輸入想要的主題…（例：滑雪橇、恐龍）",
        "Escribe tu tema… (ej. trineo, dinosaurios)",
        "Escreva seu tema… (ex.: trenó, dinossauros)",
        "Schreib dein Thema… (z. B. Schlitten, Dinosaurier)",
        "Écris ton sujet… (ex. luge, dinosaures)",
        "Tulis topikmu… (mis. kereta salju, dinosaurus)",
        "Viết chủ đề của bé… (vd: trượt tuyết, khủng long)",
    ],
}


def enc(text: str) -> str:
    return escape(text).replace("'", "\\'")


def main():
    for idx, (folder, locale) in enumerate(LOCALES):
        path = os.path.join(RES, folder, "strings.xml")
        with open(path, "r", encoding="utf-8") as f:
            text = f.read()

        for key, values in {**NEW, **UPDATED}.items():
            value = enc(values[idx])
            pattern = re.compile(r'<string name="' + re.escape(key) + r'">.*?</string>', re.S)
            replacement = f'<string name="{key}">{value}</string>'
            if pattern.search(text):
                text = pattern.sub(lambda m: replacement, text, count=1)
            else:
                text = text.replace("</resources>", f"    {replacement}\n</resources>")

        with open(path, "w", encoding="utf-8") as f:
            f.write(text)
        print("updated", path)


if __name__ == "__main__":
    main()
