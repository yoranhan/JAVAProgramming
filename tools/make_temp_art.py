# 임시 도트 그래픽 생성 스크립트 (Pillow 필요) - 게임 실행에는 필요 없음
# 실행: python make_temp_art.py
#   -> ../src/texture/ 아래 폴더별로 임시 PNG 를 만든다.
#   -> 이미 사용자가 준 그림(drink 폴더, heroine 원본)은 건드리지 않는다.
# 나중에 직접 그린 그림을 "같은 파일 이름"으로 덮어쓰면 게임에 그대로 반영된다.
import os, sys
from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "texture")
T = (0, 0, 0, 0)


def out(folder, name, img, scale=1):
    d = os.path.join(ROOT, folder)
    os.makedirs(d, exist_ok=True)
    if scale != 1:
        img = img.resize((img.width * scale, img.height * scale), Image.NEAREST)
    img.save(os.path.join(d, name))


def rect(p, x0, y0, x1, y1, c):
    for y in range(max(0, y0), y1 + 1):
        for x in range(max(0, x0), x1 + 1):
            try:
                p[x, y] = c
            except IndexError:
                pass


def outline(img, color=(30, 22, 30, 255)):
    w, h = img.size
    src = img.load(); o = img.copy(); op = o.load()
    for y in range(h):
        for x in range(w):
            if src[x, y][3]:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if 0 <= nx < w and 0 <= ny < h and src[nx, ny][3] > 200:
                    op[x, y] = color
                    break
    return o


def shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c[:3]) + (255,)


# ------------------------------------------------------------------ 배경
def backgrounds():
    W, H = 320, 180  # x4 -> 1280x720

    # 바 (주문 화면 벽) : 회색 벽 + 선반 + 술병
    img = Image.new("RGBA", (W, H), (70, 64, 72, 255)); p = img.load()
    for y in range(H):
        for x in range(W):
            c = (74, 66, 76, 255) if (x // 16) % 2 == 0 else (68, 61, 70, 255)
            if x % 16 == 0: c = (54, 48, 58, 255)
            p[x, y] = c
    for sy in (40, 78):                         # 선반 2줄
        rect(p, 0, sy, W - 1, sy + 2, (150, 98, 58, 255))
        rect(p, 0, sy + 3, W - 1, sy + 3, (40, 28, 26, 255))
        cols = [(80, 130, 90), (150, 60, 60), (200, 150, 60), (80, 110, 160), (140, 90, 150), (210, 210, 220)]
        for i, bx in enumerate(range(6, W - 6, 11)):
            if 120 < bx < 200: continue          # 가운데(손님 자리)는 비움
            c = cols[(i * 7 + sy) % 6] + (255,)
            h = 12 + (i * 5 + sy) % 7
            rect(p, bx, sy - h, bx + 5, sy - 1, c)
            rect(p, bx + 1, sy - h - 4, bx + 4, sy - h - 1, shade(c, .8))
            rect(p, bx + 1, sy - h + 2, bx + 1, sy - 3, shade(c, 1.3))
    # 가운데 간판 자리
    rect(p, 130, 14, 190, 30, (40, 30, 30, 255)); rect(p, 132, 16, 188, 28, (120, 70, 40, 255))
    for x in range(W):                           # 위쪽 조명
        for y in range(0, 100):
            k = max(0, 1 - abs(x - 160) / 70) * max(0, 1 - y / 100)
            r, g, b, a = p[x, y]
            p[x, y] = (min(255, int(r + 40 * k)), min(255, int(g + 30 * k)), min(255, int(b + 15 * k)), 255)
    out("background", "bar.png", img, 4)

    # 바 카운터 (손님보다 앞에 그려지는 부분) : 위쪽은 투명
    img = Image.new("RGBA", (W, H), T); p = img.load()
    top = 108                                     # x4 = 432
    rect(p, 0, top, W - 1, top + 3, (196, 136, 76, 255))
    rect(p, 0, top + 4, W - 1, top + 5, (150, 96, 52, 255))
    rect(p, 0, top + 6, W - 1, H - 1, (110, 66, 38, 255))
    for x in range(0, W, 40):
        rect(p, x, top + 6, x, H - 1, (84, 48, 28, 255))
    for i in range(0, W, 9):                      # 나뭇결
        rect(p, i, top + 20 + (i * 7) % 40, i + 5, top + 20 + (i * 7) % 40, (98, 58, 34, 255))
    out("background", "counter.png", img, 4)

    # 제조 화면 : 작업대
    img = Image.new("RGBA", (W, H), (58, 46, 50, 255)); p = img.load()
    for y in range(H):
        for x in range(W):
            if y < 30:
                p[x, y] = (46, 36, 40, 255) if (x // 18) % 2 else (50, 40, 44, 255)
            else:
                p[x, y] = (122, 80, 48, 255) if (y // 6) % 2 == 0 else (116, 76, 45, 255)
                if (x + y * 3) % 47 == 0: p[x, y] = (100, 64, 38, 255)
    rect(p, 0, 28, W - 1, 30, (30, 22, 24, 255))     # 선반 경계
    out("background", "make.png", img, 4)

    # 타이틀
    img = Image.new("RGBA", (W, H), (20, 14, 26, 255)); p = img.load()
    for y in range(H):
        for x in range(W):
            k = y / H
            p[x, y] = (int(20 + 40 * k), int(14 + 16 * k), int(30 + 20 * k), 255)
    import random
    random.seed(3)
    for _ in range(90):
        x, y = random.randrange(W), random.randrange(100)
        p[x, y] = (255, 240, 200, 255)
    for i, bx in enumerate(range(10, W, 22)):     # 도시 실루엣
        h = 30 + (i * 37) % 50
        rect(p, bx, H - h, bx + 18, H - 1, (12, 10, 18, 255))
        for wy in range(H - h + 4, H - 4, 6):
            for wx in range(bx + 3, bx + 16, 5):
                if (wx * wy + i) % 3 == 0: rect(p, wx, wy, wx + 1, wy + 1, (240, 190, 90, 255))
    out("background", "title.png", img, 4)

    # 상점(하루 결산)
    img = Image.new("RGBA", (W, H), (34, 28, 36, 255)); p = img.load()
    for y in range(H):
        for x in range(W):
            if (x // 20 + y // 20) % 2 == 0: p[x, y] = (38, 31, 40, 255)
    out("background", "shop.png", img, 4)

    # 엔딩 A : 돈더미 + 황금빛
    img = Image.new("RGBA", (W, H), (60, 40, 20, 255)); p = img.load()
    for y in range(H):
        for x in range(W):
            k = 1 - abs(x - 160) / 200
            p[x, y] = (int(120 + 100 * k), int(80 + 70 * k), int(20 + 20 * k), 255)
    random.seed(7)
    for _ in range(260):                          # 금화
        x = random.randrange(40, 280); y = random.randrange(100, 175)
        if abs(x - 160) / 120 + (175 - y) / 75 < 1:
            rect(p, x, y, x + 5, y + 2, (255, 214, 70, 255)); rect(p, x, y, x + 5, y, (255, 245, 170, 255))
    for i in range(6):                            # 지폐 다발
        bx = 60 + i * 36
        rect(p, bx, 150, bx + 22, 160, (80, 160, 90, 255)); rect(p, bx + 9, 150, bx + 12, 160, (230, 230, 210, 255))
    out("background", "ending_a.png", img, 4)

    # 엔딩 B : 결혼식장 (꽃 아치)
    img = Image.new("RGBA", (W, H), (236, 220, 230, 255)); p = img.load()
    for y in range(H):
        for x in range(W):
            p[x, y] = (int(240 - y * .2), int(222 - y * .3), int(236 - y * .1), 255)
    rect(p, 0, 140, W - 1, H - 1, (210, 190, 200, 255))
    rect(p, 150, 60, 170, H - 1, (250, 250, 250, 255))   # 버진로드
    for a in range(0, 181, 3):                       # 아치
        import math
        x = int(160 + 90 * math.cos(math.radians(a))); y = int(140 - 110 * math.sin(math.radians(a)))
        rect(p, x - 3, y - 3, x + 3, y + 3, (255, 160, 190, 255) if a % 9 else (255, 255, 255, 255))
    out("background", "ending_b.png", img, 4)

    # 엔딩 C : 파산 (비 오는 회색 거리, 문 닫은 가게)
    img = Image.new("RGBA", (W, H), (60, 64, 72, 255)); p = img.load()
    for y in range(H):
        for x in range(W):
            p[x, y] = (int(50 + y * .1), int(54 + y * .1), int(64 + y * .1), 255)
    rect(p, 90, 50, 230, 150, (40, 36, 40, 255)); rect(p, 120, 80, 200, 150, (25, 22, 26, 255))   # 가게 셔터
    for y in range(82, 150, 4): rect(p, 120, y, 200, y, (55, 50, 56, 255))
    rect(p, 140, 95, 180, 115, (235, 235, 225, 255)); rect(p, 145, 100, 175, 102, (200, 40, 40, 255))  # 임대 종이
    rect(p, 145, 106, 170, 107, (60, 60, 60, 255)); rect(p, 145, 110, 165, 111, (60, 60, 60, 255))
    random.seed(11)
    for _ in range(220):                               # 빗줄기
        x, y = random.randrange(W), random.randrange(H)
        rect(p, x, y, x, y + 4, (150, 160, 180, 255))
    out("background", "ending_c.png", img, 4)


DIGIT = {"1": ["010", "110", "010", "010", "111"], "2": ["111", "001", "111", "100", "111"],
         "3": ["111", "001", "111", "001", "111"], "4": ["101", "101", "111", "001", "001"]}


def prologue():
    """프롤로그 만화 4칸 (임시). 실제 그림은 600 x 250 정도로 그려서 같은 이름으로 덮어쓰면 된다"""
    import random
    scenes = [((40, 40, 70), (240, 190, 90)), ((70, 60, 60), (200, 200, 200)),
              ((50, 70, 60), (250, 220, 120)), ((60, 40, 50), (255, 180, 120))]
    for i, (bg, acc) in enumerate(scenes):
        W, H = 150, 62
        img = Image.new("RGBA", (W, H), bg + (255,)); p = img.load()
        random.seed(i)
        for y in range(H):
            for x in range(W):
                k = y / H
                p[x, y] = tuple(int(c * (0.7 + 0.5 * k)) for c in bg) + (255,)
        for _ in range(12):                               # 대충 건물/물건 실루엣
            x = random.randrange(0, W - 20); h = random.randrange(10, 40); w = random.randrange(8, 22)
            rect(p, x, H - h, x + w, H - 1, tuple(int(c * .5) for c in bg) + (255,))
            for wy in range(H - h + 3, H - 3, 5):
                if random.random() < .6: rect(p, x + 2, wy, x + 3, wy + 1, acc + (255,))
        for yy, row in enumerate(DIGIT[str(i + 1)]):     # 큰 숫자 (몇 번째 칸인지)
            for xx, ch in enumerate(row):
                if ch == "1": rect(p, 66 + xx * 6, 12 + yy * 6, 71 + xx * 6, 17 + yy * 6, (255, 255, 255, 255))
        out("prologue", f"prologue_{i + 1}.png", img, 4)   # 600 x 248


# ------------------------------------------------------------------ 사람
def person(kind, frame):
    """kind: 옷/머리 색 묶음, frame: walk1 / walk2 / front"""
    img = Image.new("RGBA", (32, 64), T); p = img.load()
    skin, hair, top, top2, pants, shoe = kind
    cx = 16
    # 머리
    rect(p, cx - 5, 4, cx + 5, 15, skin)
    rect(p, cx - 6, 2, cx + 6, 6, hair); rect(p, cx - 6, 2, cx - 5, 11, hair); rect(p, cx + 5, 2, cx + 6, 9, hair)
    if frame == "front":
        p[cx - 2, 10] = p[cx + 2, 10] = (30, 30, 40, 255)
        rect(p, cx - 1, 13, cx + 1, 13, (170, 90, 90, 255))
    else:                                            # 옆모습 (오른쪽을 보고 걸음)
        p[cx + 3, 10] = (30, 30, 40, 255); rect(p, cx - 6, 2, cx - 2, 12, hair)
    rect(p, cx - 2, 16, cx + 2, 17, skin)            # 목
    rect(p, cx - 8, 18, cx + 8, 38, top)             # 몸통
    rect(p, cx - 1, 18, cx + 1, 30, top2)
    if frame == "front":
        rect(p, cx - 10, 19, cx - 8, 34, top); rect(p, cx + 8, 19, cx + 10, 34, top)
        rect(p, cx - 10, 35, cx - 8, 37, skin); rect(p, cx + 8, 35, cx + 10, 37, skin)
        rect(p, cx - 6, 39, cx - 1, 56, pants); rect(p, cx + 1, 39, cx + 6, 56, pants)
        rect(p, cx - 7, 57, cx - 1, 60, shoe); rect(p, cx + 1, 57, cx + 7, 60, shoe)
    else:
        sw = 4 if frame == "walk1" else -4
        rect(p, cx - 2 + sw // 2, 20, cx + 1 + sw // 2, 34, shade(top, .8))   # 팔
        rect(p, cx - 2 + sw // 2, 35, cx + 1 + sw // 2, 37, skin)
        rect(p, cx - 5 + sw, 39, cx - 1 + sw, 56, pants); rect(p, cx + 1 - sw, 39, cx + 5 - sw, 56, shade(pants, .8))
        rect(p, cx - 5 + sw, 57, cx + 1 + sw, 60, shoe); rect(p, cx + 1 - sw, 57, cx + 7 - sw, 60, shoe)
    return outline(img)


CUSTOMERS = {
    "office":   ((240, 200, 170, 255), (40, 30, 30, 255), (50, 60, 100, 255), (230, 230, 240, 255), (40, 44, 70, 255), (30, 20, 20, 255)),
    "student":  ((250, 210, 180, 255), (120, 70, 40, 255), (70, 150, 90, 255), (60, 130, 80, 255), (70, 80, 120, 255), (240, 240, 240, 255)),
    "oldman":   ((230, 190, 160, 255), (200, 200, 205, 255), (130, 90, 60, 255), (200, 170, 120, 255), (90, 70, 60, 255), (50, 30, 20, 255)),
    "traveler": ((220, 170, 130, 255), (230, 170, 60, 255), (230, 120, 50, 255), (250, 220, 120, 255), (100, 90, 70, 255), (110, 70, 40, 255)),
    "mystery":  ((200, 180, 170, 255), (60, 30, 80, 255), (70, 40, 100, 255), (40, 20, 60, 255), (40, 30, 50, 255), (20, 10, 20, 255)),
}


def customers():
    for name, kind in CUSTOMERS.items():
        for f in ("walk1", "walk2", "front"):
            img = person(kind, f)
            if name == "mystery":                    # 수상한 손님 : 후드 + 선글라스
                p = img.load()
                rect(p, 9, 1, 23, 7, kind[1]); rect(p, 8, 4, 9, 18, kind[1]); rect(p, 23, 4, 24, 18, kind[1])
                rect(p, 12, 9, 20, 10, (10, 10, 10, 255))
                img = outline(img)
            out("customer", f"{name}_{f}.png", img, 6)   # 32x64 -> 192x384


def hero_portrait():
    """주인공(바텐더) 초상화 : 조끼 + 나비넥타이"""
    img = Image.new("RGBA", (56, 64), T); p = img.load()
    skin, hair = (245, 205, 175, 255), (50, 36, 34, 255)
    rect(p, 18, 8, 38, 34, skin)
    rect(p, 16, 4, 40, 12, hair); rect(p, 16, 4, 19, 22, hair); rect(p, 37, 4, 40, 18, hair); rect(p, 22, 12, 30, 14, hair)
    rect(p, 23, 22, 25, 24, (30, 30, 40, 255)); rect(p, 31, 22, 33, 24, (30, 30, 40, 255))
    p[24, 22] = p[32, 22] = (255, 255, 255, 255)
    rect(p, 26, 30, 30, 30, (180, 90, 80, 255))
    rect(p, 24, 35, 32, 38, skin)
    rect(p, 8, 39, 48, 63, (240, 240, 240, 255))                 # 셔츠
    rect(p, 8, 41, 20, 63, (60, 40, 50, 255)); rect(p, 36, 41, 48, 63, (60, 40, 50, 255))   # 조끼
    rect(p, 23, 39, 33, 43, (170, 40, 50, 255)); rect(p, 27, 40, 29, 42, (120, 20, 30, 255))  # 나비넥타이
    out("hero", "hero_portrait.png", outline(img), 5)


def heroine():
    """사용자가 준 여주인공 그림(300x760, 검은 배경, 1도트=10px)을 투명 배경으로 변환"""
    src = os.environ.get("HEROINE_SRC")
    if not src or not os.path.exists(src):
        print("HEROINE_SRC 가 없어 여주인공 변환은 건너뜀")
        return
    im = Image.open(src).convert("RGBA")
    small = im.resize((im.width // 10, im.height // 10), Image.NEAREST)   # 30 x 76 원본 도트
    # 바깥 검은 배경만 투명하게 (가장자리부터 번지듯이)
    w, h = small.size; px = small.load()
    stack = [(x, y) for x in range(w) for y in (0, h - 1)] + [(x, y) for y in range(h) for x in (0, w - 1)]
    seen = set()
    while stack:
        x, y = stack.pop()
        if (x, y) in seen or not (0 <= x < w and 0 <= y < h): continue
        seen.add((x, y))
        r, g, b, a = px[x, y]
        if r + g + b < 30:
            px[x, y] = T
            stack += [(x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)]
    out("heroine", "heroine_front.png", small, 5)          # 150 x 380
    out("heroine", "heroine_walk1.png", small, 5)          # <- 임시: 걷는 사진 필요
    out("heroine", "heroine_walk2.png", small.transpose(Image.FLIP_LEFT_RIGHT), 5)   # <- 임시
    out("heroine", "heroine_portrait.png", small.crop((0, 0, w, 40)), 7)            # 대화창 초상화 (상반신)


# ------------------------------------------------------------------ 재료
BASES = {"gin": ((200, 230, 240), "G"), "rum": ((170, 100, 50), "R"), "vodka": ((235, 235, 245), "V"),
         "tequila": ((240, 210, 110), "T"), "whisky": ((200, 120, 40), "W")}

MIXERS = {"tonic": (220, 240, 250), "soda": (200, 230, 255), "cola": (70, 40, 30), "lemon": (250, 230, 90),
          "lime": (140, 210, 80), "syrup": (245, 240, 225), "mint": (70, 170, 90), "cranberry": (190, 30, 60),
          "orange": (250, 160, 40), "grenadine": (200, 20, 50), "blue_curacao": (40, 120, 230),
          "coffee": (60, 34, 24), "pineapple": (250, 220, 80), "coconut": (250, 250, 240),
          "amaretto": (170, 90, 40), "red_wine": (120, 20, 40), "aperol": (240, 90, 40)}

LETTER = {  # 3x5 글자 (라벨용)
    "G": ["111", "100", "101", "101", "111"], "R": ["110", "101", "110", "101", "101"],
    "V": ["101", "101", "101", "101", "010"], "T": ["111", "010", "010", "010", "010"],
    "W": ["101", "101", "111", "111", "101"]}


def bottles():
    for name, (col, letter) in BASES.items():
        img = Image.new("RGBA", (18, 40), T); p = img.load()
        c = col + (255,)
        rect(p, 7, 0, 10, 2, (150, 92, 52, 255))           # 마개
        rect(p, 7, 3, 10, 10, shade(c, .85))                # 목
        rect(p, 5, 11, 12, 12, shade(c, .9)); rect(p, 3, 13, 14, 39, c)
        rect(p, 13, 13, 14, 39, shade(c, .75)); rect(p, 4, 14, 4, 36, shade(c, 1.25))
        rect(p, 4, 20, 13, 31, (245, 235, 205, 255))        # 라벨
        for yy, row in enumerate(LETTER[letter]):
            for xx, ch in enumerate(row):
                if ch == "1": rect(p, 7 + xx, 23 + yy, 7 + xx, 23 + yy, (120, 30, 30, 255))
        out("bottle", f"{name}.png", outline(img), 4)       # 72 x 160


def mixers():
    for i, (name, col) in enumerate(MIXERS.items()):
        img = Image.new("RGBA", (14, 20), T); p = img.load()
        c = col + (255,)
        if name in ("mint", "lemon", "lime"):              # 과일/잎은 작은 그릇에 담긴 모양
            rect(p, 1, 12, 12, 19, (230, 230, 235, 255)); rect(p, 2, 13, 11, 18, (200, 200, 210, 255))
            for k in range(5):
                rect(p, 2 + k * 2, 8 + (k % 2) * 2, 4 + k * 2, 11 + (k % 2), c)
        elif name in ("tonic", "soda", "cola"):            # 캔
            rect(p, 3, 3, 10, 19, c); rect(p, 3, 3, 10, 4, (200, 200, 205, 255)); rect(p, 3, 18, 10, 19, (170, 170, 175, 255))
            rect(p, 4, 8, 9, 12, (250, 250, 250, 255) if name != "cola" else (220, 30, 30, 255))
        else:                                               # 작은 병
            rect(p, 6, 0, 7, 4, shade(c, .7)); rect(p, 3, 5, 10, 19, c)
            rect(p, 9, 6, 10, 19, shade(c, .75)); rect(p, 4, 6, 4, 17, shade(c, 1.3))
            rect(p, 4, 10, 9, 14, (240, 232, 210, 255))
        out("mixer", f"{name}.png", outline(img), 4)        # 56 x 80


def glasses():
    """빈 잔 (사용자 술 그림과 같은 100x100 캔버스, 같은 5가지 모양)"""
    ol, gl, hi = (40, 50, 90, 255), (205, 228, 240, 255), (245, 252, 255, 255)
    shapes = {
        "highball": lambda p: [rect(p, 34 + (y - 30) // 12, y, 66 - (y - 30) // 12, y, gl) for y in range(30, 92)],
        "martini": lambda p: ([rect(p, 26 + (y - 50) * 2, y, 74 - (y - 50) * 2, y, gl) for y in range(50, 60)]
                                  + [rect(p, 48, 60, 52, 84, gl), rect(p, 38, 85, 62, 88, gl)]),
        "hurricane": lambda p: ([rect(p, 36 - (3 if 50 < y < 64 else 0) + (4 if y > 66 else 0), y,
                                          64 + (3 if 50 < y < 64 else 0) - (4 if y > 66 else 0), y, gl) for y in range(32, 76)]
                                    + [rect(p, 48, 76, 52, 86, gl), rect(p, 38, 87, 62, 90, gl)]),
        "flute": lambda p: ([rect(p, 41, y, 59, y, gl) for y in range(36, 72)]
                                  + [rect(p, 48, 72, 52, 86, gl), rect(p, 40, 87, 60, 90, gl)]),
        "rocks": lambda p: [rect(p, 28, y, 72, y, gl) for y in range(58, 92)],
    }
    for name, fn in shapes.items():
        img = Image.new("RGBA", (100, 100), T); p = img.load()
        fn(p)
        # 하이라이트 한 줄
        for y in range(100):
            xs = [x for x in range(100) if p[x, y][3]]
            if len(xs) > 8: p[xs[0] + 3, y] = hi
        out("glass", f"{name}.png", outline(img, ol))


def shaker():
    """셰이커 : 열린 것(유리) / 닫힌 것(뚜껑 덮음). 액체는 코드가 유리 안쪽에 그린다"""
    def glass(p):
        for y in range(24, 70):
            sh = (y - 24) // 12
            for x in range(3 + sh, 27 - sh):
                edge = x in (3 + sh, 26 - sh) or y >= 68
                p[x, y] = (140, 180, 200, 255) if edge else (200, 230, 245, 70)
            if y < 64: p[6 + sh, y] = (245, 252, 255, 190)
        rect(p, 2, 24, 27, 24, (140, 180, 200, 255))
    img = Image.new("RGBA", (30, 72), T); glass(img.load())
    out("shaker", "shaker_open.png", outline(img, (60, 80, 96, 255)), 5)       # 150 x 360
    img = Image.new("RGBA", (30, 72), T); p = img.load(); glass(p)
    st, sl, sd = (176, 184, 196, 255), (236, 240, 248, 255), (112, 120, 136, 255)
    for y in range(0, 30):
        half = 8 + min(y, 24) // 4
        for x in range(15 - half, 15 + half):
            p[x, y] = sd if x <= 15 - half + 1 or x >= 15 + half - 2 else (sl if x == 15 - half + 4 else st)
    rect(p, 1, 28, 28, 30, sd)
    out("shaker", "shaker_closed.png", outline(img, (40, 44, 56, 255)), 5)


# ------------------------------------------------------------------ UI
def ui():
    faces = {"good": ((90, 200, 110), "smile"), "normal": ((230, 200, 80), "flat"), "bad": ((220, 70, 60), "angry")}
    for name, (col, f) in faces.items():
        img = Image.new("RGBA", (22, 22), T); p = img.load()
        c = col + (255,)
        for y in range(22):
            for x in range(22):
                if (x - 10.5) ** 2 + (y - 9.5) ** 2 <= 81: p[x, y] = (255, 255, 255, 255)
        rect(p, 6, 17, 9, 20, (255, 255, 255, 255))          # 말풍선 꼬리
        for y in range(22):
            for x in range(22):
                if (x - 10.5) ** 2 + (y - 9.5) ** 2 <= 36: p[x, y] = c
        k = (30, 30, 30, 255)
        p[8, 8] = p[13, 8] = k
        if f == "smile": rect(p, 8, 11, 13, 11, k); p[7, 10] = p[14, 10] = k
        elif f == "flat": rect(p, 8, 12, 13, 12, k)
        else: rect(p, 8, 12, 13, 12, k); p[7, 13] = p[14, 13] = k; p[7, 6] = p[14, 6] = k
        out("ui", f"reaction_{name}.png", outline(img), 4)
    img = Image.new("RGBA", (9, 8), T); p = img.load()       # 하트
    for y, row in enumerate(["011011", "111111", "111111", "011110", "001100"]):
        for x, ch in enumerate(row):
            if ch == "1": p[x + 1, y + 1] = (240, 80, 120, 255)
    out("ui", "heart.png", outline(img), 4)


backgrounds(); prologue(); customers(); hero_portrait(); heroine(); bottles(); mixers(); glasses(); shaker(); ui()
print("done")
