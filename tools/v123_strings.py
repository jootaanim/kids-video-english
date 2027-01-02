#!/usr/bin/env python3
"""v1.2.3 키즈영어친구: 설정 아이 정보 카드 드롭다운·차이 설명 문자열을 10개 언어에 반영한다."""
import re, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "app/src/main/res"

NEW = {
    "values": {
        "settings_profile_diff_title": "What changes with your choice",
        "level_diff_starter": "Basic & AI mode · Very easy words, 3–6-word sentences, one question at a time, lots of praise · very short corrections",
        "level_diff_beginner": "Basic & AI mode · Everyday English in 1–2 sentences (up to 12 words each), light questions",
        "level_diff_intermediate": "Basic & AI mode · Asks about reasons, feelings and ideas (\\\"Why?\\\", \\\"How did you feel?\\\") with richer words and corrections",
        "age_diff_note": "In AI mode (with an API key), vocabulary, sentence length and tone follow this age. Basic mode scripts change by level only.",
    },
    "values-ko": {
        "settings_profile_diff_title": "선택에 따라 이렇게 달라져요",
        "level_diff_starter": "기본·AI 모드 모두 · 아주 쉬운 단어, 3~6단어 짧은 문장, 질문 1개씩, 칭찬 듬뿍 · 교정도 아주 짧게",
        "level_diff_beginner": "기본·AI 모드 모두 · 일상 영어 1~2문장(문장당 12단어 이내), 가벼운 질문",
        "level_diff_intermediate": "기본·AI 모드 모두 · \\\"Why?\\\", \\\"How did you feel?\\\"처럼 이유·감정·생각을 묻고, 어휘와 교정 표현을 더 풍부하게",
        "age_diff_note": "AI 모드(API 키 연결)에서 이 나이에 맞는 어휘·문장 길이·말투로 바뀌어요. 기본 대화 모드 대본은 레벨에 따라 달라져요.",
    },
    "values-ja": {
        "settings_profile_diff_title": "選んだ内容でこう変わります",
        "level_diff_starter": "基本・AIモード共通 · とても簡単な単語、3〜6語の短い文、質問は1つずつ、ほめる言葉たっぷり · 添削もごく短く",
        "level_diff_beginner": "基本・AIモード共通 · 日常英語の1〜2文（1文12語以内）、やさしい質問",
        "level_diff_intermediate": "基本・AIモード共通 · \\\"Why?\\\"\\\"How did you feel?\\\"のように理由・気持ち・考えを聞き、語彙と添削をもう少し豊かに",
        "age_diff_note": "AIモード（APIキー接続時）で、この年齢に合った語彙・文の長さ・話し方に変わります。基本モードの台本はレベルだけで変わります。",
    },
    "values-zh-rTW": {
        "settings_profile_diff_title": "選擇後會這樣改變",
        "level_diff_starter": "基本・AI 模式皆適用 · 用非常簡單的單字、3〜6 個字的短句，一次只問一個問題，多多稱讚 · 訂正也非常簡短",
        "level_diff_beginner": "基本・AI 模式皆適用 · 日常英語 1〜2 句（每句 12 個字以內），輕鬆的提問",
        "level_diff_intermediate": "基本・AI 模式皆適用 · 會問原因、感受和想法（「Why?」「How did you feel?」），用字與訂正更豐富",
        "age_diff_note": "AI 模式（連接 API 金鑰時）會配合這個年齡調整用字、句子長度和語氣。基本模式的腳本只依程度改變。",
    },
    "values-es": {
        "settings_profile_diff_title": "Qué cambia según tu elección",
        "level_diff_starter": "Modo básico y AI · Palabras muy fáciles, frases de 3–6 palabras, una pregunta cada vez, muchos elogios · correcciones muy cortas",
        "level_diff_beginner": "Modo básico y AI · Inglés cotidiano en 1–2 frases (hasta 12 palabras cada una), preguntas sencillas",
        "level_diff_intermediate": "Modo básico y AI · Pregunta por motivos, sentimientos y opiniones (\\\"Why?\\\", \\\"How did you feel?\\\") con vocabulario y correcciones más ricos",
        "age_diff_note": "En modo AI (con clave API), el vocabulario, la longitud de las frases y el tono se adaptan a esta edad. En modo básico, el guion cambia solo según el nivel.",
    },
    "values-pt-rBR": {
        "settings_profile_diff_title": "O que muda com a sua escolha",
        "level_diff_starter": "Modo básico e AI · Palavras muito fáceis, frases de 3–6 palavras, uma pergunta por vez, muitos elogios · correções bem curtas",
        "level_diff_beginner": "Modo básico e AI · Inglês do dia a dia em 1–2 frases (até 12 palavras cada), perguntas leves",
        "level_diff_intermediate": "Modo básico e AI · Pergunta motivos, sentimentos e opiniões (\\\"Why?\\\", \\\"How did you feel?\\\") com vocabulário e correções mais ricos",
        "age_diff_note": "No modo AI (com chave de API), o vocabulário, o tamanho das frases e o tom seguem esta idade. No modo básico, o roteiro muda só pelo nível.",
    },
    "values-de": {
        "settings_profile_diff_title": "Was sich mit Ihrer Auswahl ändert",
        "level_diff_starter": "Basis- & KI-Modus · Sehr leichte Wörter, Sätze mit 3–6 Wörtern, eine Frage nach der anderen, viel Lob · sehr kurze Korrekturen",
        "level_diff_beginner": "Basis- & KI-Modus · Alltagsenglisch in 1–2 Sätzen (je max. 12 Wörter), leichte Fragen",
        "level_diff_intermediate": "Basis- & KI-Modus · Fragt nach Gründen, Gefühlen und Meinungen (\\\"Why?\\\", \\\"How did you feel?\\\") mit reicherem Wortschatz und Korrekturen",
        "age_diff_note": "Im KI-Modus (mit API-Schlüssel) richten sich Wortschatz, Satzlänge und Ton nach diesem Alter. Im Basis-Modus ändert sich das Skript nur nach Niveau.",
    },
    "values-fr": {
        "settings_profile_diff_title": "Ce qui change selon votre choix",
        "level_diff_starter": "Modes basique et IA · Mots très faciles, phrases de 3–6 mots, une question à la fois, beaucoup d\\'encouragements · corrections très courtes",
        "level_diff_beginner": "Modes basique et IA · Anglais du quotidien en 1–2 phrases (12 mots max chacune), questions simples",
        "level_diff_intermediate": "Modes basique et IA · Demande les raisons, les sentiments et les idées (« Why? », « How did you feel? ») avec un vocabulaire et des corrections plus riches",
        "age_diff_note": "En mode IA (avec une clé API), le vocabulaire, la longueur des phrases et le ton s\\'adaptent à cet âge. En mode basique, le script change seulement selon le niveau.",
    },
    "values-in": {
        "settings_profile_diff_title": "Yang berubah sesuai pilihan",
        "level_diff_starter": "Mode dasar & AI · Kata-kata sangat mudah, kalimat 3–6 kata, satu pertanyaan sekali jalan, banyak pujian · koreksi sangat singkat",
        "level_diff_beginner": "Mode dasar & AI · Bahasa Inggris sehari-hari 1–2 kalimat (maks. 12 kata per kalimat), pertanyaan ringan",
        "level_diff_intermediate": "Mode dasar & AI · Menanyakan alasan, perasaan, dan pendapat (\\\"Why?\\\", \\\"How did you feel?\\\") dengan kosakata dan koreksi lebih kaya",
        "age_diff_note": "Di mode AI (dengan kunci API), kosakata, panjang kalimat, dan nada mengikuti usia ini. Di mode dasar, naskah hanya berubah menurut level.",
    },
    "values-vi": {
        "settings_profile_diff_title": "Điều thay đổi theo lựa chọn của bạn",
        "level_diff_starter": "Chế độ cơ bản & AI · Từ rất dễ, câu 3–6 từ, mỗi lần một câu hỏi, khen nhiều · sửa rất ngắn gọn",
        "level_diff_beginner": "Chế độ cơ bản & AI · Tiếng Anh hằng ngày 1–2 câu (tối đa 12 từ mỗi câu), câu hỏi nhẹ nhàng",
        "level_diff_intermediate": "Chế độ cơ bản & AI · Hỏi lý do, cảm xúc, suy nghĩ (\\\"Why?\\\", \\\"How did you feel?\\\") với từ vựng và cách sửa phong phú hơn",
        "age_diff_note": "Ở chế độ AI (khi kết nối khóa API), từ vựng, độ dài câu và giọng điệu theo độ tuổi này. Ở chế độ cơ bản, kịch bản chỉ thay đổi theo trình độ.",
    },
}

REMOVE = [
    "home_profile_summary",
    "age_6_7_desc", "age_8_9_desc", "age_10_11_desc", "age_12_13_desc",
    "level_starter_desc", "level_beginner_desc", "level_intermediate_desc",
    "settings_profile_desc",
]


def esc_for_android(value: str) -> str:
    return value.replace("&", "&amp;")


def main():
    for locale, entries in NEW.items():
        path = RES / locale / "strings.xml"
        text = path.read_text(encoding="utf-8")
        lines = text.split("\n")
        out = []
        inserted = False
        for line in lines:
            m = re.match(r'\s*<string name="([^"]+)">', line)
            name = m.group(1) if m else None
            if name in REMOVE:
                continue
            out.append(line)
            if name == "level_intermediate":
                for key in ["level_diff_starter", "level_diff_beginner", "level_diff_intermediate", "age_diff_note", "settings_profile_diff_title"]:
                    out.append(f'    <string name="{key}">{esc_for_android(entries[key])}</string>')
                inserted = True
        if not inserted:
            print("ERROR: level_intermediate not found in", locale); sys.exit(1)
        path.write_text("\n".join(out), encoding="utf-8")
        print("ok", locale, len(entries))


if __name__ == "__main__":
    main()
