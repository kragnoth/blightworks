"""Chromatic Pickaxe and Spawner Siphon item textures.

usage: gen_spawner_tool_textures.py <Mekanism's mekanismtools/textures/item/osmium/pickaxe.png>
The pickaxe takes its shape and shading from Mekanism's (MIT, see src/main/resources/licenses/mekanism.txt); the head is
recoloured with the colours of Create's Chromatic Compound.
"""
import sys
from PIL import Image

OUT = "src/main/resources/assets/blightworks/textures/item/"
RAMP = [(48, 26, 62), (107, 48, 116), (158, 68, 122), (212, 93, 121), (234, 144, 133), (255, 214, 190)]


def ramp(t):
    t = max(0.0, min(0.9999, t)) * (len(RAMP) - 1)
    i = int(t)
    return tuple(round(a + (b - a) * (t - i)) for a, b in zip(RAMP[i], RAMP[i + 1]))


src = Image.open(sys.argv[1]).convert("RGBA")
head = {(x, y): sum(src.getpixel((x, y))[:3]) for x in range(16) for y in range(16)
        if src.getpixel((x, y))[3] and src.getpixel((x, y))[2] >= src.getpixel((x, y))[0]}
low, high = min(head.values()), max(head.values())
out = src.copy()
for (x, y), light in head.items():
    # mostly the original shading, with a slight shift from violet to peach along the head
    t = 0.85 * (light - low) / (high - low) + 0.15 * (x - y + 15) / 30
    out.putpixel((x, y), ramp(t) + (255,))
out.save(OUT + "chromatic_pickaxe.png")

# Siphon: a brass syringe with a soul-blue chamber, needle to the lower left
C = {"o": (52, 34, 24), "b": (196, 142, 62), "B": (240, 200, 110), "d": (138, 90, 44),
     "s": (70, 190, 200), "S": (160, 240, 235), "g": (30, 74, 92), "n": (150, 160, 166), "N": (214, 222, 226)}
ART = """
.............oo.
............oBbo
..........ooobdo
.........oBboo..
........obBdo...
.......ogobbo...
......ogsgobo...
.....ogsSsgo....
....ogsSssgo....
...oosSssgo.....
...obossgo......
..obBbogo.......
..odbdoo........
..nood..........
.Nn.............
n...............
""".strip().split("\n")
img = Image.new("RGBA", (16, 16))
for y, row in enumerate(ART):
    for x, c in enumerate(row):
        if c in C:
            img.putpixel((x, y), C[c] + (255,))
img.save(OUT + "spawner_siphon.png")
