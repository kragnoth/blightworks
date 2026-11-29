"""Worn Blight Lens models, the parts texture they use, and the Lensed Goggles icon.

The worn monocle is an item model drawn in the item's "head" view (like Create's goggles), in skin pixels: with the
head transform below the head spans x 4..12 and y 0.4..8.4, the face is at z 4, and the eyes sit on the fifth row
from the top (y 3.4..4.4). Create's goggles sit higher, pushed up on the forehead (their lenses are at y 7..8).
x 9..11 is the wearer's right eye.

Usage (repo root): python3 tools/gen_lens_models.py <create-1.21.1-6.0.10.jar>  (needs Pillow).
"""
import io
import json
import sys
import zipfile

from PIL import Image

A = "src/main/resources/assets/blightworks/"
HEAD_DISPLAY = {"head": {"translation": [0, 5.75, 0], "scale": [1.6, 1.6, 1.6]}}

# parts sheet regions (16x16 texture): uv boxes in 0..16
BRASS, BRASS_DARK, RUBY, GLINT, GLASS = [0, 0, 4, 4], [4, 0, 8, 4], [8, 0, 12, 4], [12, 0, 16, 4], [0, 4, 8, 12]


def parts_texture():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    def fill(box, rgba, jitter=0):
        import random
        rnd = random.Random(box[0] * 31 + box[1])
        for y in range(box[1], box[3]):
            for x in range(box[0], box[2]):
                k = rnd.randint(-jitter, jitter)
                img.putpixel((x, y), tuple(max(0, min(255, c + k)) for c in rgba[:3]) + (rgba[3],))
    fill(BRASS, (206, 158, 66, 255), 18)
    fill(BRASS_DARK, (128, 86, 32, 255), 10)
    fill(RUBY, (176, 26, 42, 255), 16)
    fill(GLINT, (252, 253, 255, 255))
    fill(GLASS, (190, 225, 235, 110), 6)
    img.save(A + "textures/item/blight_lens_parts.png")


def box(frm, to, uv, faces=("north", "south", "east", "west", "up", "down")):
    return {"from": frm, "to": to, "faces": {f: {"uv": uv, "texture": "#parts"} for f in faces}}


def monocle(dz):
    """Monocle elements over the right eye; dz moves it forward (negative = further from the face)."""
    cx, cy, r, t = 10.0, 3.9, 1.75, 0.5
    z0, z1 = 3.25 + dz, 3.75 + dz
    x0, x1, y0, y1 = cx - r, cx + r, cy - r, cy + r
    return [
        box([x0, y1 - t, z0], [x1, y1, z1], BRASS),            # top
        box([x0, y0, z0], [x1, y0 + t, z1], BRASS),            # bottom
        box([x0, y0 + t, z0], [x0 + t, y1 - t, z1], BRASS),    # wearer's left side of the rim
        box([x1 - t, y0 + t, z0], [x1, y1 - t, z1], BRASS_DARK),
        box([x0 + t, y0 + t, z0 + 0.25], [x1 - t, y1 - t, z0 + 0.25], GLASS, ("north", "south")),
        box([x1 - t - 0.6, y1 - t - 0.6, z0 + 0.2], [x1 - t - 0.2, y1 - t - 0.2, z0 + 0.2], GLINT, ("north",)),
        box([cx - 0.35, y1, z0 - 0.05], [cx + 0.35, y1 + 0.55, z1 + 0.05], RUBY),   # ruby stud on top
    ]


def write(path, obj):
    with open(A + path, "w") as f:
        json.dump(obj, f, indent=2)
        f.write("\n")


def main(create_jar):
    parts_texture()
    worn = {"render_type": "minecraft:translucent", "textures": {"parts": "blightworks:item/blight_lens_parts",
            "particle": "blightworks:item/blight_lens_parts"}, "display": HEAD_DISPLAY}
    write("models/item/blight_lens_worn.json", dict(worn, elements=monocle(0.0)))
    # with Create's goggles: they sit on the forehead, the monocle on the eye just below, so no offset needed;
    # nudged out a touch to clear the goggles' strap
    write("models/item/blight_lens_worn_goggles.json", dict(worn, elements=monocle(-0.1)))

    write("models/item/blight_lens.json", {
        "loader": "neoforge:separate_transforms",
        "base": {"parent": "minecraft:item/generated", "textures": {"layer0": "blightworks:item/blight_lens"}},
        "perspectives": {"head": {"parent": "blightworks:item/blight_lens_worn"}}})
    write("models/item/lensed_goggles.json", {
        "loader": "neoforge:separate_transforms",
        "base": {"parent": "minecraft:item/generated", "textures": {"layer0": "blightworks:item/lensed_goggles"}},
        "perspectives": {"head": {
            "loader": "neoforge:composite",
            "textures": {"particle": "create:block/brass_casing"},
            "display": HEAD_DISPLAY,
            "children": {
                "goggles": {"parent": "create:block/goggles"},
                "monocle": {"parent": "blightworks:item/blight_lens_worn_goggles"}}}}})

    # icon: Create's goggles with a brass monocle ring (and ruby) around the left-hand lens
    with zipfile.ZipFile(create_jar) as z:
        icon = Image.open(io.BytesIO(z.read("assets/create/textures/item/goggles.png"))).convert("RGBA")
    import math
    brass_hi, brass, dark, outline, ruby = (250, 214, 120, 255), (214, 164, 70, 255), (140, 94, 34, 255), \
        (56, 32, 14, 255), (196, 30, 48, 255)
    cx, cy = 4.0, 9.5                                       # the left-hand lens
    for y in range(16):
        for x in range(9):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            d = math.hypot(dx, dy)
            light = (-dx - dy) / max(d, 0.01)
            if 2.7 <= d <= 3.6:
                icon.putpixel((x, y), brass_hi if light > 0.4 else brass if light > -0.4 else dark)
            elif 3.6 < d <= 4.3 and icon.getpixel((x, y))[3] == 0:
                icon.putpixel((x, y), outline)
    icon.putpixel((3, 5), ruby)
    icon.putpixel((4, 5), ruby)
    icon.save(A + "textures/item/lensed_goggles.png")
    print("wrote lens models and textures")


if __name__ == "__main__":
    main(sys.argv[1])
