"""Lapis light textures (original placeholder art, 16x16). Run from the repo root:
python3 tools/gen_lapis_textures.py  (needs Pillow)."""
import os, random
from PIL import Image

B = "src/main/resources/assets/blightworks/textures/block"
DEEP, MID, BRIGHT, GLOW, WHITE = (18, 38, 110), (34, 74, 170), (70, 130, 230), (140, 200, 255), (220, 240, 255)
FRAME, FRAME_HI, FRAME_LO = (52, 50, 58), (78, 76, 86), (32, 30, 36)
GOLD = (196, 160, 60)


def save(img, name):
    os.makedirs(B, exist_ok=True)
    img.save(os.path.join(B, name))
    print("wrote", name)


def crackle(seed, lit=True, hot=False):
    """Blue glowstone-style crackle: dark cells with bright veins (hot = a lit lamp, one shade brighter)."""
    r = random.Random(seed)
    img = Image.new("RGBA", (16, 16), DEEP + (255,))
    shades = (MID, BRIGHT, GLOW) if hot else (DEEP, MID, BRIGHT)
    for y in range(16):
        for x in range(16):
            v = r.random()
            c = shades[0] if v < 0.35 else shades[1] if v < 0.7 else shades[2]
            img.putpixel((x, y), c + (255,))
    for _ in range(26 if lit else 10):  # veins of light
        x, y = r.randrange(16), r.randrange(16)
        img.putpixel((x, y), (GLOW if lit else BRIGHT) + (255,))
        if lit and r.random() < 0.35:
            img.putpixel((x, y), WHITE + (255,))
    return img


def lamp(lit, inverted):
    img = crackle(7, True, hot=True) if lit else Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    if not lit:  # unlit: dull lapis panes
        r = random.Random(5)
        for y in range(16):
            for x in range(16):
                img.putpixel((x, y), (DEEP if r.random() < 0.6 else MID) + (255,))
    # redstone-lamp-style frame and cross
    for i in range(16):
        for (x, y), c in (((i, 0), FRAME_HI), ((0, i), FRAME_HI), ((i, 15), FRAME_LO), ((15, i), FRAME_LO),
                          ((i, 7), FRAME), ((7, i), FRAME), ((i, 8), FRAME_LO), ((8, i), FRAME_LO)):
            img.putpixel((x, y), c + (255,))
    corner = GOLD if inverted else FRAME_HI  # inverted lamp: brass corners
    for p in ((1, 1), (14, 1), (1, 14), (14, 14), (6, 6), (9, 9), (6, 9), (9, 6)):
        img.putpixel(p, corner + (255,))
    return img


save(crackle(3), "lapis_light.png")
save(lamp(False, False), "lapis_lamp.png")
save(lamp(True, False), "lapis_lamp_on.png")
save(lamp(False, True), "inverted_lapis_lamp.png")
save(lamp(True, True), "inverted_lapis_lamp_on.png")
