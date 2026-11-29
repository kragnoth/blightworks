"""Slime / Magma / Ender / Frozen / Drowned Loam textures: Grave Loam with its coloured flecks recoloured and its dark soil tinted.
Run from the repo root: python3 tools/gen_loam_variant_textures.py  (needs Pillow)."""
import colorsys
from PIL import Image

B = "src/main/resources/assets/blightworks/textures/block/"
base = Image.open(B + "grave_loam.png").convert("RGBA")

# (target hue 0..1, fleck saturation boost, soil tint rgb, soil tint strength)
VARIANTS = {
    "slime_loam": (0.30, 1.0, (40, 90, 40), 0.18),
    "magma_loam": (0.04, 1.2, (110, 40, 10), 0.22),
    "ender_loam": (0.80, 1.0, (70, 30, 100), 0.20),
    "frozen_loam": (0.55, 0.55, (180, 210, 228), 0.34),
    "drowned_loam": (0.47, 1.0, (20, 70, 70), 0.24),
}

for name, (hue, sat_boost, tint, strength) in VARIANTS.items():
    img = base.copy()
    for y in range(16):
        for x in range(16):
            r, g, b, a = img.getpixel((x, y))
            h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            if s > 0.35:  # a coloured fleck: move it to the variant's hue
                nr, ng, nb = colorsys.hsv_to_rgb(hue, min(1.0, s * sat_boost), min(1.0, v * 1.05))
                img.putpixel((x, y), (int(nr * 255), int(ng * 255), int(nb * 255), a))
            else:  # soil: light tint
                img.putpixel((x, y), tuple(int(c + (t - c) * strength) for c, t in zip((r, g, b), tint)) + (a,))
    img.save(B + name + ".png")
    print("wrote", name)
