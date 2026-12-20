# -*- coding: utf-8 -*-
"""Генератор C4-диаграммы (уровень контейнеров) для слайда «Архитектура».
Запуск: python3 docs/make_c4.py  →  docs/c4-architecture.png
"""
from PIL import Image, ImageDraw, ImageFont

W, H = 2560, 1440
GREEN = "#2E821D"       # акцент проекта
GREEN_BG = "#EBF5E6"    # заливка границы системы
GRAY_LINE = "#3A3A3A"
SUB_GRAY = "#555555"
BLUE_EDGE = "#2C5F8A"
BLUE_BG = "#E7EFF7"
ACTOR_BG = "#F3F3F3"
ACTOR_EDGE = "#333333"
TITLE_C = "#1A1A1A"

FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
FONT_B = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"

def f(size, bold=False):
    return ImageFont.truetype(FONT_B if bold else FONT, size)

img = Image.new("RGB", (W, H), "#FFFFFF")
d = ImageDraw.Draw(img)

def text_w(font, s):
    return d.textlength(s, font=font)

def wrap(font, s, max_w):
    words, lines, cur = s.split(), [], ""
    for w_ in words:
        t = (cur + " " + w_).strip()
        if text_w(font, t) <= max_w or not cur:
            cur = t
        else:
            lines.append(cur); cur = w_
    if cur: lines.append(cur)
    return lines

def box(x, y, w, h, fill, edge, radius=14, width=3, dash=None):
    if dash:
        # пунктир: рисуем сегментами по периметру
        import math
        pts = []
        per = 2 * (w + h)
        step = 16
        # упрощённо: просто сплошная рамка + overlay штрихов не делаем — рисуем пунктир линиями по сторонам
        for (x1, y1, x2, y2) in [(x, y, x + w, y), (x + w, y, x + w, y + h),
                                  (x + w, y + h, x, y + h), (x, y + h, x, y)]:
            length = math.hypot(x2 - x1, y2 - y1)
            n = max(int(length // (step * 2)), 1)
            for i in range(n):
                t0, t1 = i / n, (i + 0.55) / n
                d.line([(x1 + (x2 - x1) * t0, y1 + (y2 - y1) * t0),
                        (x1 + (x2 - x1) * t1, y1 + (y2 - y1) * t1)], fill=edge, width=width)
        # скругления углов просто оставляем — для пунктира достаточно
    else:
        d.rounded_rectangle([x, y, x + w, y + h], radius=radius, fill=fill, outline=edge, width=width)

def ctext(cx, cy, s, font, fill):
    tw = text_w(font, s)
    d.text((cx - tw / 2, cy), s, font=font, fill=fill, anchor="lm")

def block_text(cx, cy, lines, font, fill, lh):
    """многострочный текст, центр блока в (cx, cy)"""
    total = (len(lines) - 1) * lh
    for i, ln in enumerate(lines):
        ctext(cx, cy - total / 2 + i * lh, ln, font, fill)

def label(cx, cy, lines, font, fill="#1A1A1A", pad=(10, 6)):
    """подпись на стрелке с белым фоном"""
    tw = max(text_w(font, ln) for ln in lines)
    lh = font.size + 5
    th = (len(lines) - 1) * lh + font.size
    x0, y0 = cx - tw / 2 - pad[0], cy - th / 2 - pad[1]
    d.rounded_rectangle([x0, y0, x0 + tw + 2 * pad[0], y0 + th + 2 * pad[1]],
                        radius=6, fill="#FFFFFF")
    block_text(cx, cy, lines, font, fill, lh)

def arrow(p1, p2, color=GRAY_LINE, width=4, head=16, dash=False):
    import math
    x1, y1 = p1; x2, y2 = p2
    ang = math.atan2(y2 - y1, x2 - x1)
    # укорачиваем линию под головку
    bx, by = x2 - head * 0.7 * math.cos(ang), y2 - head * 0.7 * math.sin(ang)
    if dash:
        length = math.hypot(bx - x1, by - y1)
        n = max(int(length // 26), 1)
        for i in range(n):
            t0, t1 = i / n, (i + 0.55) / n
            d.line([(x1 + (bx - x1) * t0, y1 + (by - y1) * t0),
                    (x1 + (bx - x1) * t1, y1 + (by - y1) * t1)], fill=color, width=width)
    else:
        d.line([p1, (bx, by)], fill=color, width=width)
    # треугольная головка
    a1 = ang + math.radians(150)
    a2 = ang - math.radians(150)
    tri = [(x2, y2),
           (x2 + head * math.cos(a1), y2 + head * math.sin(a1)),
           (x2 + head * math.cos(a2), y2 + head * math.sin(a2))]
    d.polygon(tri, fill=color)

def polyline(points, color=GRAY_LINE, width=4, head=16):
    for i in range(len(points) - 2):
        d.line([points[i], points[i + 1]], fill=color, width=width)
    arrow(points[-2], points[-1], color=color, width=width, head=head)

# ─────────────────────────── заголовок документа ───────────────────────────
d.text((60, 44), "C4-диаграмма · уровень контейнеров", font=f(26), fill="#7A7A7A")
d.text((60, 84), "QR-навигация учебных материалов", font=f(44, True), fill=TITLE_C)

# ─────────────────────────── левые акторы ───────────────────────────
def actor(x, y, w, h, name, subs):
    box(x, y, w, h, ACTOR_BG, ACTOR_EDGE, radius=16, width=3)
    # иконка человека
    cx = x + w / 2
    d.ellipse([cx - 16, y + 18, cx + 16, y + 50], outline=ACTOR_EDGE, width=3)
    d.arc([cx - 26, y + 54, cx + 26, y + 104], 180, 360, fill=ACTOR_EDGE, width=3)
    ctext(cx, y + h - 62, name, f(30, True), TITLE_C)
    block_text(cx, y + h - 26, subs, f(21), SUB_GRAY, 26)

actor(60, 240, 330, 190, "Студент", ["сканирует QR, читает", "методичку, спрашивает ИИ"])
actor(60, 640, 330, 190, "Преподаватель", ["готовит QR и методички,", "кладёт PDF на cs.tpu.ru"])

# инструмент преподавателя (пунктир — вне телефона)
box(60, 1040, 330, 210, "#FFFFFF", GREEN, radius=14, width=3, dash=True)
ctext(225, 1082, "Инструмент", f(26, True), GREEN)
ctext(225, 1114, "преподавателя", f(26, True), GREEN)
block_text(225, 1160, ["Kotlin-сервер: ссылка → QR,", "PDF → TXT; QR печатается", "рядом с установкой"],
           f(21), SUB_GRAY, 27)

# ─────────────────────────── граница системы: Android-приложение ─────────
BX, BY, BW, BH = 560, 170, 1150, 1180
box(BX, BY, BW, BH, GREEN_BG, GREEN, radius=22, width=4)
d.text((592, 200), "Android-приложение", font=f(36, True), fill=GREEN)
d.text((592, 244), "Kotlin · Jetpack Compose · API 24+", font=f(23), fill=SUB_GRAY)

def container(x, y, w, h, title, subs):
    box(x, y, w, h, "#FFFFFF", "#6B6B6B", radius=12, width=3)
    ctext(x + w / 2, y + 44, title, f(31, True), TITLE_C)
    block_text(x + w / 2, y + 96, subs, f(23), SUB_GRAY, 31)

CX1, CW = 610, 1050
container(CX1, 280, CW, 190, "Сканер QR",
          ["CameraX + ML Kit · зелёная рамка ·", "распознаёт ссылку на cs.tpu.ru"])
container(CX1, 515, CW, 190, "Каталог и поиск",
          ["скачанные методички · проверка обновлений (HEAD) ·", "поиск по названию"])
container(CX1, 750, CW, 190, "Просмотр PDF",
          ["PdfRenderer: листание, счётчик страниц,", "кнопка «ИИ» внизу экрана"])
container(CX1, 985, CW, 190, "Чат с ИИ-наставником",
          ["GigaChatClient: OAuth-токен, история диалогов,", "правила-подсказки, вложение PDF"])
container(CX1, 1210, CW, 100, "", [])

# локальное хранилище (полоса внизу)
d.text((CX1 + CW / 2, 1240), "Локальное хранилище", font=f(26, True), fill=TITLE_C, anchor="ma")
ctext(CX1 + CW / 2, 1284, "PDF/TXT методичек · история чатов (chats/*.json) · кэш файлов GigaChat", f(22), SUB_GRAY)

# ─────────────────────────── внешние системы ───────────────────────────
def external(x, y, w, h, title, subs):
    box(x, y, w, h, BLUE_BG, BLUE_EDGE, radius=16, width=3)
    ctext(x + w / 2, y + 46, title, f(34, True), BLUE_EDGE)
    block_text(x + w / 2, y + 104, subs, f(23), "#3B4A5A", 32)

external(1900, 500, 600, 210, "cs.tpu.ru",
         ["хранилище методичек (PDF),", "университетское, HTTPS,", "каталог scan-only"])
external(1900, 990, 600, 250, "GigaChat API · Сбер",
         ["чат-модель + Files API", "(чтение приложенного PDF),", "OAuth · freemium, РФ"])

# ─────────────────────────── стрелки ───────────────────────────
G = GREEN
# маршрут демо (зелёные)
arrow((390, 360), (610, 360), color=G, width=5)
label(500, 332, ["сканирует QR"], f(22, True), "#1B5E20")

arrow((1135, 470), (1135, 515), color=G, width=5, head=13)
label(1360, 492, ["ссылка из QR → загрузка PDF"], f(22, True), "#1B5E20")

arrow((1135, 705), (1135, 750), color=G, width=5, head=13)
label(1330, 727, ["открывает методичку"], f(22, True), "#1B5E20")

arrow((1135, 940), (1135, 985), color=G, width=5, head=13)
label(1370, 962, ["вопрос по теме → кнопка «ИИ»"], f(22, True), "#1B5E20")

# внутренняя серая
arrow((1135, 1175), (1135, 1210), color="#777777", width=4, head=12)
label(1330, 1192, ["сохраняет историю и файлы"], f(21), "#555555")

# каталог → cs.tpu.ru
arrow((1660, 610), (1900, 610), color=G, width=5)
label(1805, 568, ["GET PDF · HEAD", "проверка версий"], f(21, True), "#1B5E20")

# чат ↔ GigaChat
arrow((1660, 1050), (1900, 1050), color=G, width=5)
label(1805, 1008, ["вопрос + вложение", "PDF (Files API)"], f(21, True), "#1B5E20")

arrow((1900, 1130), (1660, 1130), color=G, width=5)
label(1805, 1172, ["подсказка-наставник", "(2–4 предложения)"], f(21, True), "#1B5E20")

# преподаватель → инструмент
arrow((225, 830), (225, 1040), color=GRAY_LINE, width=4)
label(420, 935, ["ссылка → QR,", "PDF → TXT"], f(21), "#3A3A3A")

# преподаватель → cs.tpu.ru (обход сверху)
polyline([(60, 735), (32, 735), (32, 140), (2200, 140), (2200, 500)],
         color=GRAY_LINE, width=4)
label(1350, 140, ["кладёт PDF методичек на cs.tpu.ru"], f(23), "#3A3A3A")

# ─────────────────────────── легенда ───────────────────────────
ly = 1398
d.line([(60, ly), (130, ly)], fill=GREEN, width=5)
d.text((145, ly), "маршрут данных из демо: QR → скачивание → чтение → вопрос ИИ → подсказка",
       font=f(23), fill="#1B5E20", anchor="lm")
d.line([(1560, ly), (1630, ly)], fill=GRAY_LINE, width=4)
d.text((1645, ly), "прочие связи", font=f(23), fill="#3A3A3A", anchor="lm")
# пунктирный образец
for i in range(4):
    d.line([(1900 + i * 22, ly), (1900 + i * 22 + 12, ly)], fill=GREEN, width=3)
d.text((2010, ly), "вне телефона", font=f(23), fill=GREEN, anchor="lm")

img.save("docs/c4-architecture.png")
print("saved docs/c4-architecture.png", img.size)
