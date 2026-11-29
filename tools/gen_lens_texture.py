"""Blight Lens item texture: a snooty brass monocle with a ruby stud, a little cog and a watch chain.
Usage (repo root): python3 tools/gen_lens_texture.py  (needs Pillow)."""
import math

from PIL import Image

OUT = "src/main/resources/assets/blightworks/textures/item/blight_lens.png"
OUTLINE = (52, 30, 14, 255)
BRASS_HI, BRASS, BRASS_LO = (244, 212, 128, 255), (200, 150, 60, 255), (132, 88, 32, 255)
GLASS, GLASS_LO, GLINT = (176, 212, 220, 205), (118, 158, 176, 215), (252, 253, 255, 255)
RUBY, RUBY_HI = (150, 22, 36, 255), (232, 90, 96, 255)
CHAIN, CHAIN_LO = (222, 178, 86, 255), (112, 74, 30, 255)

CX, CY = 6.5, 6.5


def main():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y in range(16):
        for x in range(16):
            dx, dy = x + 0.5 - CX, y + 0.5 - CY
            d = math.hypot(dx, dy)
            light = (-dx - dy) / max(d, 0.01)          # +1 toward the top-left, -1 toward the bottom-right
            if d <= 3.1:                                # lens
                px[x, y] = GLASS if light > -0.3 else GLASS_LO
            elif d <= 3.7:                              # inner lip
                px[x, y] = OUTLINE
            elif d <= 5.2:                              # brass rim, lit from the top-left
                px[x, y] = BRASS_HI if light > 0.45 else BRASS if light > -0.45 else BRASS_LO
            elif d <= 5.95:
                px[x, y] = OUTLINE
    for x, y in ((4, 4), (5, 4), (4, 5), (7, 4)):       # glint
        px[x, y] = GLINT
    # ruby stud on top of the rim
    px[6, 1], px[7, 1], px[6, 2], px[7, 2] = RUBY_HI, RUBY, RUBY, RUBY
    # little cog at the top-right of the rim
    for x, y in ((11, 1), (12, 2), (11, 3), (10, 2)):
        px[x, y] = BRASS_LO
    px[11, 2] = BRASS_HI
    px[12, 1], px[10, 1], px[12, 3], px[10, 3] = OUTLINE, OUTLINE, OUTLINE, OUTLINE
    # watch chain from the bottom-right of the rim
    for i, (x, y) in enumerate(((10, 11), (11, 12), (11, 13), (12, 14), (13, 14), (14, 15), (15, 14))):
        px[x, y] = CHAIN if i % 2 == 0 else CHAIN_LO
    img.save(OUT)
    print("wrote", OUT)


if __name__ == "__main__":
    main()
