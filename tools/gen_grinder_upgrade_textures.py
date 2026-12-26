"""Item textures of the Grinder Head upgrades: three saw discs, the Experience Condenser and the Wide Arbor."""
import math
from PIL import Image

OUT = "src/main/resources/assets/blightworks/textures/item/"
BLADES = {
    "steel_blades": [(44, 50, 60), (92, 104, 118), (138, 152, 166), (190, 202, 212)],
    "shadow_blades": [(18, 14, 26), (48, 38, 64), (80, 64, 102), (138, 112, 168)],
    "radiant_blades": [(128, 96, 40), (222, 190, 104), (250, 232, 168), (255, 252, 232)],
}
for name, (dark, mid, light, shine) in BLADES.items():
    img = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            dx, dy = x - 7.5, y - 7.5
            r, a = math.hypot(dx, dy), math.atan2(dy, dx)
            tooth = (a / (2 * math.pi) * 10) % 1.0  # ten raked teeth
            if r > 6.2 + 1.7 * tooth:
                continue
            if r > 5.6:
                c = dark
            elif r < 1.2:
                c = (30, 24, 20)
            elif r < 2.5:
                c = (196, 142, 62)
            else:
                lit = math.cos(a + 2.35) * (1 if r < 9 else 0)
                c = shine if lit > 0.8 else light if lit > 0.1 else mid
            img.putpixel((x, y), c + (255,))
    img.save(OUT + name + ".png")

C = {"o": (52, 34, 24), "b": (196, 142, 62), "B": (240, 200, 110), "d": (138, 90, 44), "g": (34, 92, 40),
     "x": (98, 204, 76), "X": (206, 250, 150), "s": (70, 74, 82), "S": (150, 158, 168), "W": (208, 214, 220)}
ART = {
    "experience_condenser": """
................
....oooooooo....
...oBBBBBBBbo...
...obddddddbo...
....ogxxxxgo....
...ogxxXXxxgo...
...ogxXXxxxgo...
...ogxXxxXxgo...
...ogxxxXXxgo...
...ogxxxxxxgo...
....ogxxxxgo....
...obddddddbo...
...oBBBBBBBbo...
....oooooooo....
......oSSo......
................""",
    "wide_arbor": """
................
................
..ss........ss..
.sWSs......sWSs.
.sWSs.oooo.sWSs.
.sWSsoBBBbosWSs.
osWSsoBddbosWSso
SsWSsbdoodbsWSsS
SsWSsbdoodbsWSsS
osWSsoBddbosWSso
.sWSsobbbdosWSs.
.sWSs.oooo.sWSs.
.sSSs......sSSs.
..ss........ss..
................
................""",
}
for name, art in ART.items():
    img = Image.new("RGBA", (16, 16))
    for y, row in enumerate(art.strip().split("\n")):
        for x, c in enumerate(row):
            if c in C:
                img.putpixel((x, y), C[c] + (255,))
    img.save(OUT + name + ".png")
