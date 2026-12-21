"""Generates all placeholder textures. Run from the repo root:  python3 tools/gen_textures.py"""
import random
from PIL import Image, ImageDraw

random.seed(7)
OUT = "src/main/resources/assets/sovereign/textures/entity/"


def noise(size, base, var, line=None, step=8):
    img = Image.new("RGBA", (size, size))
    px = img.load()
    for y in range(size):
        for x in range(size):
            n = random.randint(-var, var)
            c = tuple(max(0, min(255, b + n)) for b in base)
            if line and (x % step == 0 or y % step == 0):
                c = tuple(line[:3])
            px[x, y] = tuple(c) + (255,)
    return img


def glow(size, rects, outlines=()):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    for x, y, w, h, col in rects:
        d.rectangle([x, y, x + w - 1, y + h - 1], fill=col)
    for x, y, w, h, col in outlines:
        d.rectangle([x, y, x + w - 1, y + h - 1], outline=col)
    return img


GOLD = (255, 215, 100, 255)
PALE = (255, 235, 170, 255)
WHITE = (255, 255, 255, 255)
EYES = [(9, 11, 3, 2, WHITE), (10, 10, 2, 1, WHITE), (13, 11, 3, 2, WHITE), (13, 10, 2, 1, WHITE)]

# ---- Phase 1: obsidian armour with gold trim, glowing white eyes, gold rings and wings
noise(256, (24, 22, 32), 7, (150, 120, 40, 255), 8).save(OUT + "sovereign_p1.png")
p1 = EYES + [(32, 0, 4, 7, GOLD), (40, 0, 12, 2, GOLD), (40, 24, 10, 5, WHITE),
             (96, 0, 70, 40, PALE), (0, 96, 80, 20, PALE)]
p1 += [(8, y, 8, 1, (255, 215, 100, 200)) for y in range(31, 43, 3)]
glow(256, p1).save(OUT + "sovereign_p1_glow.png")

# ---- Phase 2: huge white figure, black rings behind, glowing seals on the arms and glowing edges
img = noise(256, (238, 238, 244), 6, (190, 190, 200, 255), 8)
ImageDraw.Draw(img).rectangle([96, 0, 165, 39], fill=(6, 6, 8, 255))
img.save(OUT + "sovereign_p2.png")
p2 = EYES + [(32, 0, 4, 7, WHITE), (40, 0, 12, 2, WHITE), (40, 24, 10, 5, WHITE), (128, 8, 40, 8, WHITE)]
edges = [(0, 0, 32, 16, (255, 255, 255, 200)), (0, 24, 36, 19, (255, 255, 255, 200)),
         (0, 48, 20, 19, (255, 255, 255, 200)), (24, 48, 20, 19, (255, 255, 255, 200)),
         (48, 48, 20, 17, (255, 255, 255, 200)), (72, 48, 20, 17, (255, 255, 255, 200))]
glow(256, p2, edges).save(OUT + "sovereign_p2_glow.png")

# ---- Heavenly Dragon: white scales with gold lines, glowing gold seals and eyes
noise(128, (240, 240, 248), 5, (212, 175, 55, 255), 10).save(OUT + "dragon.png")
glow(128, [(96, 0, 20, 4, GOLD), (56, 14, 34, 17, PALE), (18, 48, 4, 2, GOLD), (23, 48, 4, 2, GOLD)]).save(OUT + "dragon_glow.png")

# ---- plain white pixel used for solid tinted spheres
Image.new("RGBA", (16, 16), (255, 255, 255, 255)).save(OUT + "solid.png")
print("textures ok")
