"""Dessine les couches 64x64 de Hearthborn (style vanilla), de zéro.

    python tools/gen_layers.py

Écrit dans src/main/resources/assets/hearthborn/textures/hearthborn/<sorte>/<nom>.png. Les couches suivent la
disposition 64x64 du skin vanilla, bras larges (4 px) : Hearthborn les rétrécit pour les bras fins.

Conventions de couleur (voir SkinCompositor) :
- base (peau), cheveux, pilosité : niveaux de gris multipliés par la teinte (peau ou cheveux) ;
- visage : gris = ombre de la peau ; marqueurs exacts : #00FF00 blanc de l'oeil, #FF00FF iris droit,
  #00FFFF iris gauche, #FFFF00 sourcil (couleur des cheveux, assombrie) ;
- tenue : couleurs telles quelles.
"""
import os
import random
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "hearthborn",
                    "textures", "hearthborn")

# (u, v, largeur, hauteur, profondeur) de chaque cube du skin vanilla.
HEAD = (0, 0, 8, 8, 8)
HAT = (32, 0, 8, 8, 8)
BODY = (16, 16, 8, 12, 4)
JACKET = (16, 32, 8, 12, 4)
R_ARM = (40, 16, 4, 12, 4)
R_SLEEVE = (40, 32, 4, 12, 4)
L_ARM = (32, 48, 4, 12, 4)
L_SLEEVE = (48, 48, 4, 12, 4)
R_LEG = (0, 16, 4, 12, 4)
R_PANTS = (0, 32, 4, 12, 4)
L_LEG = (16, 48, 4, 12, 4)
L_PANTS = (0, 48, 4, 12, 4)


def faces(cube):
    u, v, w, h, d = cube
    return {
        "top": (u + d, v, w, d),
        "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h),
        "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h),
        "back": (u + d + w + d, v + d, w, h),
    }


def paint(img, cube, fn):
    """fn(face, x, y, largeur, hauteur) -> couleur (r, g, b[, a]) ou None ; x, y relatifs à la face."""
    for name, (fx, fy, fw, fh) in faces(cube).items():
        for y in range(fh):
            for x in range(fw):
                c = fn(name, x, y, fw, fh)
                if c is not None:
                    if len(c) == 3:
                        c = (*c, 255)
                    img.putpixel((fx + x, fy + y), c)


def grey(v):
    v = max(0, min(255, int(v)))
    return (v, v, v)


def new():
    return Image.new("RGBA", (64, 64), (0, 0, 0, 0))


def save(img, kind, name):
    os.makedirs(os.path.join(ROOT, kind), exist_ok=True)
    img.save(os.path.join(ROOT, kind, name + ".png"))


def shade(face, y, h):
    """Éclairage vanilla : dessus clair, dessous sombre, léger dégradé vertical."""
    base = {"top": 250, "bottom": 200, "front": 238, "back": 222, "right": 228, "left": 228}[face]
    return base - (y / max(1, h - 1)) * 10


# ---- Peau ------------------------------------------------------------------------------------------------------

def skin():
    img = new()
    rnd = random.Random(1)
    for cube in (HEAD, BODY, R_ARM, L_ARM, R_LEG, L_LEG):
        def fn(face, x, y, w, h):
            return grey(shade(face, y, h) + rnd.randint(-3, 3))
        paint(img, cube, fn)
    save(img, "base", "skin")


# ---- Visages ---------------------------------------------------------------------------------------------------

WHITE, IRIS_R, IRIS_L, BROW = (0, 255, 0), (255, 0, 255), (0, 255, 255), (255, 255, 0)


def face(index, eye_row, wide_eyes, brow_row, mouth, nose):
    img = new()

    def fn(f, x, y, w, h):
        if f != "front":
            return None
        # Yeux : l'œil droit du personnage est à gauche de l'image. Blanc à l'extérieur, iris à l'intérieur,
        # la peau entre les deux yeux (colonnes 3 et 4). Les grands yeux font deux pixels de haut.
        if y == eye_row or (wide_eyes and y == eye_row + 1):
            if x in (1, 6):
                return WHITE
            if x == 2:
                return IRIS_R
            if x == 5:
                return IRIS_L
        if brow_row is not None and y == brow_row and x in (1, 2, 5, 6):
            return BROW
        if nose and y == eye_row + 1 and x in (3, 4):
            return grey(205)
        if (y, x) in mouth:
            return grey(mouth[(y, x)])
        return None

    paint(img, HEAD, fn)
    save(img, "face", "face_%d" % index)


def mouth_line(row, xs, value):
    return {(row, x): value for x in xs}


def faces_all():
    face(0, 4, False, 3, mouth_line(6, (3, 4), 150), True)
    face(1, 4, True, 3, mouth_line(6, (2, 3, 4, 5), 170), False)
    face(2, 5, False, 4, {**mouth_line(7, (3, 4), 140), (6, 2): 200, (6, 5): 200}, True)
    face(3, 4, False, None, mouth_line(6, (3, 4, 5), 160), True)


# ---- Cheveux et pilosité (gris, teintés par la couleur des cheveux) ---------------------------------------

def strands(rnd):
    return lambda x: 215 + ((x * 7) % 3) * 12 + rnd.randint(-8, 8)


def hair_short():
    img = new()
    rnd = random.Random(2)
    s = strands(rnd)

    def head(f, x, y, w, h):
        if f == "top":
            return grey(s(x))
        if f == "front" and y < 2:
            return grey(s(x) - 10 * y)
        if f in ("left", "right") and (y < 3 or (y < 5 and ((f == "right" and x > 4) or (f == "left" and x < 3)))):
            return grey(s(x) - 15)
        if f == "back" and y < 5:
            return grey(s(x) - 20)
        return None

    paint(img, HEAD, head)
    save(img, "hair", "short")


def hair_long():
    img = new()
    rnd = random.Random(3)
    s = strands(rnd)

    def head(f, x, y, w, h):
        if f == "top":
            return grey(s(x))
        if f == "front" and (y < 2 or (y < 7 and x in (0, 7))):
            return grey(s(x) - 10)
        if f in ("left", "right") and (y < 8 and not (2 <= y <= 5 and 2 <= x <= 5)):
            return grey(s(x) - 15)
        if f == "back":
            return grey(s(x) - 20)
        return None

    paint(img, HEAD, head)
    paint(img, HAT, lambda f, x, y, w, h: grey(s(x) - 25) if f in ("back", "left", "right") and y >= 5 else None)
    # Les cheveux tombent dans le dos.
    paint(img, JACKET, lambda f, x, y, w, h: grey(s(x) - 30 - y * 4) if f == "back" and y < 6 + (x % 2) else None)
    save(img, "hair", "long")


def hair_ponytail():
    img = new()
    rnd = random.Random(4)
    s = strands(rnd)

    def head(f, x, y, w, h):
        if f == "top":
            return grey(s(x))
        if f == "front" and y < 2:
            return grey(s(x) - 10)
        if f in ("left", "right") and y < 3:
            return grey(s(x) - 15)
        if f == "back":
            if 3 <= x <= 4 and y in (3, 4):
                return grey(120)  # le lien
            return grey(s(x) - 20)
        return None

    paint(img, HEAD, head)
    paint(img, JACKET, lambda f, x, y, w, h: grey(s(x) - 30 - y * 3) if f == "back" and 3 <= x <= 4 and y < 7 else None)
    save(img, "hair", "ponytail")


def hair_buzz():
    img = new()
    rnd = random.Random(5)

    def head(f, x, y, w, h):
        v = 200 + rnd.randint(-15, 15)
        if f == "top":
            return grey(v)
        if f == "front" and y == 0:
            return grey(v - 10)
        if f in ("left", "right") and y < 2:
            return grey(v - 15)
        if f == "back" and y < 3:
            return grey(v - 20)
        return None

    paint(img, HEAD, head)
    save(img, "hair", "buzz")


def beard():
    img = new()
    rnd = random.Random(6)

    def fn(f, x, y, w, h):
        if f == "front" and y >= 6 and not (y == 6 and 3 <= x <= 4):
            return grey(200 + rnd.randint(-15, 10))
        if f == "front" and y == 5 and x in (1, 2, 5, 6):
            return grey(190)
        if f in ("left", "right") and y >= 5 and ((f == "right" and x >= 5) or (f == "left" and x <= 2)):
            return grey(190 + rnd.randint(-10, 10))
        if f == "bottom":
            return grey(180)
        return None

    paint(img, HEAD, fn)
    save(img, "facial_hair", "beard")


def mustache():
    img = new()
    paint(img, HEAD, lambda f, x, y, w, h: grey(190) if f == "front" and y == 5 and 2 <= x <= 5 else None)
    save(img, "facial_hair", "mustache")


# ---- Tenues (couleurs) -----------------------------------------------------------------------------------------

def darken(c, k):
    return tuple(max(0, int(v * k)) for v in c)


def cloth(color, rnd, face, y, h):
    k = shade(face, y, h) / 238 + rnd.uniform(-0.03, 0.03)
    return darken(color, k)


def outfit(name, shirt, trousers, shoes, sleeves, belt=None, dress=False):
    img = new()
    rnd = random.Random(hash(name) & 0xFFFF)

    def body(f, x, y, w, h):
        if f == "top" or f == "bottom":
            return cloth(shirt, rnd, f, 0, 1)
        if belt and y == 8:
            return cloth(belt, rnd, f, y, h)
        if f == "front" and y == 0 and 3 <= x <= 4 and not dress:
            return None  # col : la peau se voit
        return cloth(shirt, rnd, f, y, h)

    def arm(f, x, y, w, h):
        if y < sleeves or f == "top":
            return cloth(shirt, rnd, f, y, h)
        return None

    def leg(f, x, y, w, h):
        if f == "bottom" or y >= 10:
            return cloth(shoes, rnd, f, y, h)
        if dress and y < 6:
            return cloth(shirt, rnd, f, y, h)
        if f == "top":
            return cloth(trousers, rnd, f, 0, 1)
        return cloth(trousers, rnd, f, y, h)

    paint(img, BODY, body)
    paint(img, R_ARM, arm)
    paint(img, L_ARM, arm)
    paint(img, R_LEG, leg)
    paint(img, L_LEG, leg)
    if dress:
        # La jupe flotte un peu autour des jambes (calque de pantalon).
        skirt = lambda f, x, y, w, h: darken(shirt, 0.92) if y < 6 and f not in ("top", "bottom") else None
        paint(img, R_PANTS, skirt)
        paint(img, L_PANTS, skirt)
    save(img, "outfit", name)


def outfits():
    outfit("tunic", (70, 110, 60), (110, 80, 50), (60, 40, 30), sleeves=5, belt=(50, 35, 25))
    outfit("dress", (150, 60, 80), (150, 60, 80), (70, 45, 35), sleeves=4, belt=(230, 200, 150), dress=True)
    outfit("worker", (90, 120, 170), (60, 70, 110), (50, 40, 30), sleeves=12)
    outfit("noble", (120, 40, 50), (40, 40, 55), (30, 25, 25), sleeves=12, belt=(200, 170, 60))


def mirror_icon():
    """L'icône 16x16 du miroir : un cadre de bois ovale, une glace bleutée avec un reflet."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    cx, cy, rx, ry = 7.5, 6.5, 5.2, 6.2
    for y in range(16):
        for x in range(16):
            d = ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2
            if d <= 0.62:
                glass = (150, 190, 215) if (x - y) not in (1, 2) else (225, 240, 250)
                img.putpixel((x, y), (*darken(glass, 1 - 0.15 * (y / 15)), 255))
            elif d <= 1.0:
                img.putpixel((x, y), (*darken((150, 100, 55), 1 - 0.25 * (y / 15)), 255))
    for y in range(12, 16):
        for x in (7, 8):
            img.putpixel((x, y), (*darken((120, 80, 45), 1 - 0.1 * (y - 12)), 255))
    path = os.path.join(ROOT, "..", "item")
    os.makedirs(path, exist_ok=True)
    img.save(os.path.join(path, "mirror.png"))


def icon(name, pixels):
    """Une icône 16x16 à partir d'une grille de caractères et d'une palette."""
    rows, palette = pixels
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in palette:
                img.putpixel((x, y), (*palette[ch], 255))
    path = os.path.join(ROOT, "..", "item")
    os.makedirs(path, exist_ok=True)
    img.save(os.path.join(path, name + ".png"))


def family_icons():
    icon("bouquet", ([
        "................",
        "....rr..pp......",
        "...rRRr.pPPp....",
        "...rRRryyPPp.rr.",
        "....rrryYyppRRr.",
        "..pp..gyyg..rr..",
        ".pPPp.g..g.g....",
        ".pPPpg.gg.g.....",
        "..ppg..gg.......",
        "....gggggg......",
        ".....wwwww......",
        "......wWw.......",
        "......wWw.......",
        ".......w........",
        "................",
        "................"], {"r": (200, 40, 60), "R": (240, 90, 110), "p": (210, 120, 200), "P": (245, 175, 235),
                              "y": (230, 200, 60), "Y": (255, 240, 140), "g": (60, 140, 50), "w": (235, 225, 200),
                              "W": (200, 185, 150)}))
    ring = [
        "................",
        "................",
        "......dd........",
        ".....dDDd.......",
        "......dd........",
        ".....oooo.......",
        "....o....o......",
        "...o......o.....",
        "...o......o.....",
        "...o......o.....",
        "....o....o......",
        ".....oooo.......",
        "................",
        "................",
        "................",
        "................"]
    icon("engagement_ring", (ring, {"d": (120, 200, 230), "D": (230, 250, 255), "o": (220, 180, 60)}))
    icon("wedding_ring", ([r.replace("d", ".").replace("D", ".") for r in ring[:5]] + ring[5:],
                          {"o": (240, 200, 70)}))
    paper = [
        "................",
        "...pppppppp.....",
        "...pPPPPPPp.....",
        "...pPllllPp.....",
        "...pPPPPPPp.....",
        "...pPllllPp.....",
        "...pPPPPPPp.....",
        "...pPlllPPp.....",
        "...pPPPPPPp.....",
        "...pPPPPsPp.....",
        "...pPPPsssp.....",
        "...ppppppsp.....",
        "................",
        "................",
        "................",
        "................"]
    icon("divorce_papers", (paper, {"p": (170, 160, 140), "P": (240, 235, 220), "l": (90, 90, 100), "s": (190, 40, 40)}))
    icon("adoption_papers", (paper, {"p": (170, 160, 140), "P": (240, 235, 220), "l": (90, 90, 100), "s": (60, 150, 70)}))
    icon("family_book", ([
        "................",
        "..bbbbbbbbbb....",
        "..bBBBBBBBBbp...",
        "..bBBBgBBBBbp...",
        "..bBBgggBBBbp...",
        "..bBBBgBBBBbp...",
        "..bBgBgBgBBbp...",
        "..bBgggggBBbp...",
        "..bBBBBBBBBbp...",
        "..bBBBBBBBBbp...",
        "..bBBBBBBBBbp...",
        "..bbbbbbbbbbp...",
        "...pppppppppp...",
        "................",
        "................",
        "................"], {"b": (90, 50, 30), "B": (140, 80, 45), "g": (220, 190, 90), "p": (235, 225, 200)}))
    icon("baby", ([
        "................",
        "......ssss......",
        ".....sSSSSs.....",
        ".....SeSSeS.....",
        ".....sSSSSs.....",
        "....wwssssww....",
        "...wWWWWWWWWw...",
        "...wWWWWWWWWw...",
        "...wWWWWWWWWw...",
        "...wWWWWWWWWw...",
        "....wWWWWWWw....",
        ".....wwwwww.....",
        "................",
        "................",
        "................",
        "................"], {"s": (215, 170, 130), "S": (235, 195, 160), "e": (60, 50, 50), "w": (170, 200, 230),
                              "W": (225, 238, 250)}))


if __name__ == "__main__":
    family_icons()
    mirror_icon()
    skin()
    faces_all()
    hair_short()
    hair_long()
    hair_ponytail()
    hair_buzz()
    beard()
    mustache()
    outfits()
    print("ok", ROOT)
