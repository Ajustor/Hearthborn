"""Les couches ajoutées après la première version : coupes, pilosités, tenues, accessoires, marques du visage.

    python tools/gen_more_layers.py

Mêmes conventions que gen_layers.py (gris teintés pour les cheveux et la pilosité, couleurs telles quelles pour les
tenues). Accessoires et marques : couleurs telles quelles, les marques souvent translucides pour laisser voir la peau.
Ce script n'écrit que ses propres couches : gen_layers.py reste la source des autres.
"""
import random

from gen_layers import (HEAD, HAT, BODY, JACKET, R_ARM, L_ARM, R_LEG, L_LEG, R_SLEEVE, L_SLEEVE, R_PANTS, L_PANTS,
                        paint, grey, new, save, shade, strands, cloth, darken, outfit)


# ---- Coupes -----------------------------------------------------------------------------------------------------

def hair_braids():
    """Deux tresses qui tombent devant les épaules."""
    img = new()
    s = strands(random.Random(11))

    def head(f, x, y, w, h):
        if f == "top":
            return grey(s(x))
        if f == "front" and y < 2:
            return grey(s(x) - 10)
        if f in ("left", "right") and y < 4:
            return grey(s(x) - 15)
        if f == "back" and y < 7:
            return grey(s(x) - 20)
        return None

    paint(img, HEAD, head)

    # Les tresses : maillons clairs et sombres, devant les épaules (colonnes extérieures du buste).
    def braid(f, x, y, w, h):
        if f == "front" and x in (0, 7) and y < 7:
            return grey(225 - (y % 2) * 45)
        return None

    paint(img, JACKET, braid)
    save(img, "hair", "braids")


def hair_bun():
    """Cheveux tirés en arrière, un chignon sur la nuque."""
    img = new()
    s = strands(random.Random(12))

    def head(f, x, y, w, h):
        if f == "top":
            return grey(s(x))
        if f == "front" and y == 0:
            return grey(s(x) - 10)
        if f in ("left", "right") and y < 2:
            return grey(s(x) - 15)
        if f == "back" and y < 5:
            return grey(s(x) - 20)
        return None

    paint(img, HEAD, head)
    # Le chignon dépasse de la tête : calque du chapeau, au dos et un peu au-dessus.
    paint(img, HAT, lambda f, x, y, w, h: grey(200 - (x + y) % 2 * 25)
          if (f == "back" and 2 <= x <= 5 and 1 <= y <= 4) or (f == "top" and 2 <= x <= 5 and y >= 6) else None)
    save(img, "hair", "bun")


def hair_bob():
    """Carré à la hauteur du menton, avec une frange."""
    img = new()
    s = strands(random.Random(13))

    def head(f, x, y, w, h):
        if f == "top":
            return grey(s(x))
        if f == "front" and (y < 2 or (y < 7 and x in (0, 7))):
            return grey(s(x) - 10)
        if f in ("left", "right") and y < 7:
            return grey(s(x) - 15)
        if f == "back" and y < 7:
            return grey(s(x) - 20)
        return None

    paint(img, HEAD, head)
    paint(img, HAT, lambda f, x, y, w, h: grey(s(x) - 25) if f in ("left", "right", "back") and 4 <= y <= 6 else None)
    save(img, "hair", "bob")


def hair_curly():
    """Boucles : du volume tout autour, un bord irrégulier."""
    img = new()
    rnd = random.Random(14)

    def curl(x, y):
        return grey(205 + ((x + y) % 2) * 30 + rnd.randint(-10, 10))

    def head(f, x, y, w, h):
        if f == "top":
            return curl(x, y)
        if f == "front" and (y < 2 or (y == 2 and x % 2 == 0)):
            return curl(x, y)
        if f in ("left", "right") and y < 6:
            return curl(x, y)
        if f == "back":
            return curl(x, y)
        return None

    paint(img, HEAD, head)
    # Le volume : le calque du chapeau, clairsemé.
    paint(img, HAT, lambda f, x, y, w, h: curl(x, y) if f != "bottom" and f != "front" and (x + y) % 3 != 0 and y < 6
          else (curl(x, y) if f == "front" and y == 0 and x % 2 == 1 else None))
    save(img, "hair", "curly")


def hair_mohawk():
    """Une crête au milieu du crâne, les côtés rasés."""
    img = new()
    rnd = random.Random(15)

    def head(f, x, y, w, h):
        if f == "top" and 3 <= x <= 4:
            return grey(230 + rnd.randint(-10, 10))
        if f == "front" and y == 0 and 3 <= x <= 4:
            return grey(220)
        if f == "back" and 3 <= x <= 4 and y < 6:
            return grey(215)
        if f in ("left", "right", "top", "back") and y < 3:
            return grey(190 + rnd.randint(-10, 10)) + (90,)  # le duvet rasé, translucide
        return None

    paint(img, HEAD, head)
    paint(img, HAT, lambda f, x, y, w, h: grey(235) if f == "top" and 3 <= x <= 4 else None)
    save(img, "hair", "mohawk")


# ---- Pilosité ---------------------------------------------------------------------------------------------------

def goatee():
    img = new()
    paint(img, HEAD, lambda f, x, y, w, h: grey(190) if f == "front" and ((y == 7 and 2 <= x <= 5) or (y == 5 and 3 <= x <= 4))
          else None)
    save(img, "facial_hair", "goatee")


def stubble():
    """Une barbe de trois jours : des points translucides sur le bas du visage."""
    img = new()
    rnd = random.Random(16)

    def fn(f, x, y, w, h):
        lower = (f == "front" and y >= 5 and not (y == 6 and 3 <= x <= 4)) or (
            f in ("left", "right") and y >= 5 and ((f == "right" and x >= 5) or (f == "left" and x <= 2)))
        if lower and rnd.random() < 0.6:
            return grey(170 + rnd.randint(-15, 15)) + (120,)
        return None

    paint(img, HEAD, fn)
    save(img, "facial_hair", "stubble")


def sideburns():
    img = new()
    paint(img, HEAD, lambda f, x, y, w, h: grey(195)
          if 2 <= y <= 5 and ((f == "right" and x >= 6) or (f == "left" and x <= 1)) else None)
    save(img, "facial_hair", "sideburns")


# ---- Tenues -----------------------------------------------------------------------------------------------------

def robe():
    outfit("robe", (50, 70, 130), (50, 70, 130), (40, 35, 40), sleeves=12, belt=(200, 170, 70), dress=True)
    # La robe longue descend jusqu'aux chevilles.
    from PIL import Image
    import os
    from gen_layers import ROOT
    path = os.path.join(ROOT, "outfit", "robe.png")
    img = Image.open(path)
    rnd = random.Random(17)
    long_skirt = lambda f, x, y, w, h: cloth(darken((50, 70, 130), 0.92), rnd, f, y, h) \
        if y < 10 and f not in ("top", "bottom") else None
    paint(img, R_PANTS, long_skirt)
    paint(img, L_PANTS, long_skirt)
    img.save(path)


def apron():
    """Chemise claire, tablier de cuir devant le buste et les jambes."""
    from PIL import Image
    import os
    from gen_layers import ROOT
    outfit("apron", (215, 210, 195), (100, 80, 60), (55, 40, 30), sleeves=6)
    path = os.path.join(ROOT, "outfit", "apron.png")
    img = Image.open(path)
    rnd = random.Random(18)
    leather = (150, 105, 65)
    paint(img, JACKET, lambda f, x, y, w, h: cloth(leather, rnd, f, y, h) if f == "front" and 1 <= x <= 6 and y >= 3 else (
        (90, 60, 40) if f in ("front", "left", "right", "back") and y == 6 else None))
    apron_leg = lambda f, x, y, w, h: cloth(leather, rnd, f, y, h) if f == "front" and y < 7 else None
    paint(img, R_PANTS, apron_leg)
    paint(img, L_PANTS, apron_leg)
    img.save(path)


def cloak():
    """Tenue de voyage : tunique verte, cape brune sur le dos et les épaules."""
    from PIL import Image
    import os
    from gen_layers import ROOT
    outfit("cloak", (80, 100, 70), (90, 75, 55), (50, 38, 28), sleeves=12, belt=(60, 45, 30))
    path = os.path.join(ROOT, "outfit", "cloak.png")
    img = Image.open(path)
    rnd = random.Random(19)
    wool = (95, 65, 45)
    paint(img, JACKET, lambda f, x, y, w, h: cloth(wool, rnd, f, y, h)
          if f in ("back", "left", "right", "top") or (f == "front" and x in (0, 7)) else None)
    paint(img, R_SLEEVE, lambda f, x, y, w, h: cloth(wool, rnd, f, y, h) if y < 4 and f != "bottom" else None)
    paint(img, L_SLEEVE, lambda f, x, y, w, h: cloth(wool, rnd, f, y, h) if y < 4 and f != "bottom" else None)
    # Le fermoir.
    paint(img, JACKET, lambda f, x, y, w, h: (200, 170, 70) if f == "front" and x == 0 and y == 1 else None)
    img.save(path)


# ---- Accessoires ------------------------------------------------------------------------------------------------

FRAME = (40, 38, 45)


def glasses():
    img = new()

    def fn(f, x, y, w, h):
        if f == "front":
            if y in (3, 5) and x in (1, 2, 5, 6):
                return FRAME
            if y == 4 and x in (0, 3, 4, 7):
                return FRAME
        if f == "right" and y == 4 and x >= 4:
            return FRAME
        if f == "left" and y == 4 and x <= 3:
            return FRAME
        return None

    paint(img, HAT, fn)
    save(img, "accessory", "glasses")


def earrings():
    img = new()
    gold = (235, 195, 70)
    paint(img, HEAD, lambda f, x, y, w, h: gold if f in ("left", "right") and y == 6 and 3 <= x <= 4 and (x + (f == "left")) % 2 == 1
          else None)
    save(img, "accessory", "earrings")


def headband():
    img = new()
    red = (175, 45, 45)
    paint(img, HAT, lambda f, x, y, w, h: darken(red, shade(f, 0, 1) / 238) if f in ("front", "left", "right", "back") and y == 1
          else None)
    save(img, "accessory", "headband")


def flower():
    img = new()
    pink, heart, leaf = (235, 120, 160), (250, 220, 80), (80, 150, 60)

    def fn(f, x, y, w, h):
        if f == "right":
            if (x, y) == (6, 1):
                return heart
            if (x, y) in ((5, 1), (7, 1), (6, 0), (6, 2)):
                return pink
            if (x, y) == (5, 2):
                return leaf
        return None

    paint(img, HAT, fn)
    save(img, "accessory", "flower")


def scarf():
    img = new()
    rnd = random.Random(20)
    wool = (70, 110, 170)
    paint(img, JACKET, lambda f, x, y, w, h: cloth(wool, rnd, f, y, h)
          if (f in ("front", "left", "right", "back") and y < 2) or f == "top" or (f == "front" and x in (2, 3) and y < 6)
          else None)
    save(img, "accessory", "scarf")


# ---- Marques du visage ------------------------------------------------------------------------------------------

def freckles():
    img = new()
    brown = (150, 95, 60, 150)
    spots = {(5, 0), (5, 7), (6, 1), (6, 6), (5, 2), (5, 5)}
    paint(img, HEAD, lambda f, x, y, w, h: brown if f == "front" and (y, x) in spots and not (y == 5 and x in (2, 5) and False)
          else None)
    save(img, "marks", "freckles")


def mole():
    img = new()
    paint(img, HEAD, lambda f, x, y, w, h: (70, 40, 30) if f == "front" and (x, y) == (6, 6) else None)
    save(img, "marks", "mole")


def scar():
    img = new()
    paint(img, HEAD, lambda f, x, y, w, h: (205, 140, 130, 210) if f == "front" and (x, y) in ((0, 4), (1, 5), (1, 6))
          else None)
    save(img, "marks", "scar")


def blush():
    img = new()
    paint(img, HEAD, lambda f, x, y, w, h: (235, 115, 125, 110) if f == "front" and y == 5 and x in (0, 1, 6, 7)
          else None)
    save(img, "marks", "blush")




def hair_strands():
    """La texture des coupes en 3D : des mèches grises verticales (teintes par la couleur des cheveux)."""
    import os
    from PIL import Image
    from gen_layers import ROOT
    rnd = random.Random(30)
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    column = [210 + ((x * 7) % 3) * 12 + rnd.randint(-8, 8) for x in range(64)]
    for y in range(64):
        for x in range(64):
            v = column[x] - (12 if (x + y // 5) % 4 == 0 else 0) + rnd.randint(-4, 4)
            img.putpixel((x, y), (*grey(v), 255))
    path = os.path.join(ROOT, "..", "entity")
    os.makedirs(path, exist_ok=True)
    img.save(os.path.join(path, "hair_strands.png"))


if __name__ == "__main__":
    for make in (hair_braids, hair_bun, hair_bob, hair_curly, hair_mohawk, goatee, stubble, sideburns,
                 robe, apron, cloak, glasses, earrings, headband, flower, scarf, freckles, mole, scar, blush):
        make()
    hair_strands()
    print("ok")
