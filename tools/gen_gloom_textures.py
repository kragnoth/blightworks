"""Gloom Lantern textures: the vanilla lantern with blackened iron and an inverted, light-drinking violet "flame".
Usage (repo root): python3 tools/gen_gloom_textures.py <minecraft-1.21.1-client.jar>  (needs Pillow)."""
import colorsys
import io
import sys
import zipfile

from PIL import Image

OUT = "src/main/resources/assets/blightworks/textures/"
OUTER, CORE = (112, 72, 150), (16, 6, 28)


def recolor(img):
    img = img.convert("RGBA")
    for y in range(img.height):
        for x in range(img.width):
            r, g, b, a = img.getpixel((x, y))
            if a == 0:
                continue
            h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            if (h < 0.2 or h > 0.95) and s > 0.12:      # flame and the warm glass: invert into gloom
                t = min(1.0, v)                           # the brighter it was, the darker it becomes
                c = tuple(int(o + (k - o) * t) for o, k in zip(OUTER, CORE))
                img.putpixel((x, y), c + (a,))
            else:                                          # iron frame: blackened, faintly blight-green
                c = (int(r * 0.55 + 8), int(g * 0.6 + 10), int(b * 0.45 + 6))
                img.putpixel((x, y), c + (a,))
    return img


def main(jar):
    with zipfile.ZipFile(jar) as z:
        for kind in ("block", "item"):
            src = Image.open(io.BytesIO(z.read(f"assets/minecraft/textures/{kind}/lantern.png")))
            recolor(src).save(OUT + f"{kind}/gloom_lantern.png")
        meta = z.read("assets/minecraft/textures/block/lantern.png.mcmeta")
    open(OUT + "block/gloom_lantern.png.mcmeta", "wb").write(meta)
    print("wrote gloom_lantern textures")


if __name__ == "__main__":
    main(sys.argv[1])
