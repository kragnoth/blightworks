"""Blackout Glass textures (original placeholder art, 16x16): smoky translucent glass in a riveted dark steel
frame. Run from the repo root: python3 tools/gen_blackout_textures.py  (needs Pillow)."""
import os
from PIL import Image

B = "src/main/resources/assets/blightworks/textures"
STEEL, STEEL_HI, STEEL_LO, RIVET = (52, 50, 58, 255), (78, 76, 86, 255), (32, 30, 36, 255), (118, 112, 122, 255)
GLASS, GLASS_STREAK, GLASS_DEEP = (34, 26, 40, 180), (58, 48, 66, 180), (24, 18, 28, 195)


def glass_fill(img, x0, y0, x1, y1):
    for y in range(y0, y1):
        for x in range(x0, x1):
            c = GLASS
            if (x - y) % 7 == 0 and 1 < (x + y) % 11 < 6:   # faint diagonal glare streaks
                c = GLASS_STREAK
            elif (x + 2 * y) % 13 == 0:
                c = GLASS_DEEP
            img.putpixel((x, y), c)


def frame(img, x0, y0, x1, y1, w=1):
    for x in range(x0, x1):
        for k in range(w):
            img.putpixel((x, y0 + k), STEEL_HI if k == 0 else STEEL)
            img.putpixel((x, y1 - 1 - k), STEEL_LO if k == 0 else STEEL)
    for y in range(y0, y1):
        for k in range(w):
            img.putpixel((x0 + k, y), STEEL_HI if k == 0 else STEEL)
            img.putpixel((x1 - 1 - k, y), STEEL_LO if k == 0 else STEEL)


def rivets(img, pts):
    for p in pts:
        img.putpixel(p, RIVET)


def save(img, path):
    full = os.path.join(B, path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    img.save(full)
    print("wrote", full)


def new():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


# full block: 1 px frame, corner rivets
g = new(); glass_fill(g, 1, 1, 15, 15); frame(g, 0, 0, 16, 16); rivets(g, [(1, 1), (14, 1), (1, 14), (14, 14)])
save(g, "block/blackout_glass.png")

# pane edge strip
e = new()
for y in range(16):
    for x in range(16):
        e.putpixel((x, y), STEEL_HI if x in (7,) else STEEL if x == 8 else STEEL_LO)
save(e, "block/blackout_glass_pane_top.png")

# door bottom: 2 px frame, kick plate, handle on the right
d = new(); glass_fill(d, 2, 0, 14, 12); frame(d, 0, 0, 16, 16, 2)
for y in range(12, 14):
    for x in range(2, 14):
        d.putpixel((x, y), STEEL)
for x in range(2, 14):
    d.putpixel((x, 12), STEEL_HI)
rivets(d, [(3, 13), (12, 13)]); d.putpixel((12, 3), RIVET); d.putpixel((12, 4), RIVET)
save(d, "block/blackout_glass_door_bottom.png")

# door top: 2 px frame, a cross bar
t = new(); glass_fill(t, 2, 2, 14, 16); frame(t, 0, 0, 16, 16, 2)
for x in range(2, 14):
    t.putpixel((x, 8), STEEL); t.putpixel((x, 7), STEEL_HI)
for y in range(16):  # top half continues into the bottom half: open bottom edge
    pass
rivets(t, [(3, 3), (12, 3)])
save(t, "block/blackout_glass_door_top.png")

# trapdoor: 2 px frame with a cross
td = new(); glass_fill(td, 2, 2, 14, 14); frame(td, 0, 0, 16, 16, 2)
for i in range(2, 14):
    td.putpixel((i, 7), STEEL_HI); td.putpixel((i, 8), STEEL)
    td.putpixel((7, i), STEEL_HI); td.putpixel((8, i), STEEL)
rivets(td, [(3, 3), (12, 3), (3, 12), (12, 12)])
save(td, "block/blackout_glass_trapdoor.png")

# door item icon
it = new(); glass_fill(it, 5, 2, 11, 14)
frame(it, 4, 1, 12, 15)
for x in range(5, 11):
    it.putpixel((x, 8), STEEL)
it.putpixel((10, 9), RIVET)
save(it, "item/blackout_glass_door.png")
