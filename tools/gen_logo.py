"""Renders the mod icon: an isometric Low Belt (Low Shaft end, one segment, Low Shaft with Gear end) drawn from
Create's own belt, belt-casing and shaft textures.

Usage (repo root):  python3 tools/gen_logo.py path/to/create-1.21.1-6.0.10.jar
Writes src/main/resources/blightworks_logo.png (256x256). Needs Pillow.
"""
import io
import math
import sys
import zipfile

from PIL import Image, ImageDraw, ImageFilter

OUT = "src/main/resources/blightworks_logo.png"
SIZE = 256
K = 4.2                      # screen pixels per texel
C, S = math.cos(math.radians(30)), math.sin(math.radians(30))


def tex(jar, path):
    with zipfile.ZipFile(jar) as z:
        return Image.open(io.BytesIO(z.read("assets/create/textures/" + path))).convert("RGBA")


def proj(x, y, z):
    return ((x - z) * C * K, ((x + z) * S - y) * K)


def warp(canvas, img, origin, u_axis, v_axis, shade=1.0):
    """Paste `img` (texel grid) so texel (u, v) lands at origin + u*u_axis + v*v_axis (3D texel units)."""
    if shade != 1.0:
        r, g, b, a = img.split()
        img = Image.merge("RGBA", [ch.point(lambda p: int(p * shade)) for ch in (r, g, b)] + [a])
    ox, oy = proj(*origin)
    ux, uy = (lambda p: (p[0] - ox, p[1] - oy))(proj(*[o + d for o, d in zip(origin, u_axis)]))
    vx, vy = (lambda p: (p[0] - ox, p[1] - oy))(proj(*[o + d for o, d in zip(origin, v_axis)]))
    det = ux * vy - uy * vx
    # inverse: screen (X, Y) -> texel (u, v); PIL wants output->input coefficients
    a, b = vy / det, -vx / det
    d, e = -uy / det, ux / det
    off_x, off_y = canvas.offset
    c = -(a * (ox + off_x) + b * (oy + off_y))
    f = -(d * (ox + off_x) + e * (oy + off_y))
    layer = img.transform(canvas.image.size, Image.AFFINE, (a, b, c, d, e, f), resample=Image.NEAREST)
    canvas.image.alpha_composite(layer)


class Canvas:
    def __init__(self, size, offset):
        self.image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        self.offset = offset


def strip(img, box):
    return img.crop(box)


def main(jar):
    belt = tex(jar, "block/belt.png")
    casing = tex(jar, "block/belt/andesite_belt_casing.png")
    axis = tex(jar, "block/axis.png")
    axis_top = tex(jar, "block/axis_top.png")
    gearbox = tex(jar, "block/gearbox.png")

    blocks = 3
    length = 16 * blocks

    # --- face textures (texel grids) ---------------------------------------------------------------------
    # belt top: Create's belt runs along the texture's v; turn it so the run goes along +x, 14 wide (u 1..15)
    run = belt.crop((1, 0, 15, 16)).rotate(90, expand=True)           # 16 long x 14 wide
    top = Image.new("RGBA", (length, 14))
    for i in range(blocks):
        top.paste(run, (16 * i, 0))

    # belt edge (2 rows) from the belt texture's outer column, then a dark inset row
    edge_col = belt.crop((0, 0, 2, 16)).rotate(90, expand=True)       # 16 x 2
    belt_side = Image.new("RGBA", (length, 3), (28, 26, 30, 255))
    for i in range(blocks):
        belt_side.paste(edge_col, (16 * i, 0))

    # casing side: ends use the pulley-window strip (with Create's gearbox behind the window),
    # the middle uses the continuous strip; rows mirror the low_belt_end / low_belt_body models
    end_strip = casing.crop((0, 8, 16, 28))                           # 16 x 20 = v 0.5..1.75 at 4 px/uv... scaled below
    end_strip = casing.crop((0, 2, 16, 7))                            # 5 rows: window over a frame line
    behind = gearbox.crop((0, 6, 16, 11))
    end_full = behind.copy()
    end_full.alpha_composite(end_strip)
    mid_strip = casing.crop((16, 6, 32, 11))                          # continuous wood + grey band
    casing_side = Image.new("RGBA", (length, 5))
    for i in range(blocks):
        casing_side.paste(end_full if i in (0, blocks - 1) else mid_strip, (16 * i, 0))

    cap = casing.crop((18, 27, 30, 32))                               # recessed end cap, 12 wide, 5 rows
    belt_cap = Image.new("RGBA", (14, 3), (28, 26, 30, 255))
    belt_cap.paste(belt.crop((1, 0, 15, 2)), (0, 0))

    # --- layout ------------------------------------------------------------------------------------------
    min_x = proj(0, 0, 16)[0]
    max_x = proj(length, 0, 0)[0]
    min_y = proj(0, 8, 0)[1]
    max_y = proj(length, 0, 16)[1]
    w, h = max_x - min_x, max_y - min_y
    canvas = Canvas(SIZE, (SIZE / 2 - (min_x + w / 2), SIZE / 2 - (min_y + h / 2) + 6))

    # shadow
    shadow = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    pts = [proj(-2, 0, 0), proj(length + 2, 0, 0), proj(length + 2, 0, 18), proj(-2, 0, 18)]
    pts = [(x + canvas.offset[0], y + canvas.offset[1] + 4) for x, y in pts]
    ImageDraw.Draw(shadow).polygon(pts, fill=(0, 0, 0, 110))
    canvas.image.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(5)))

    # casing body (z 2..14, y 0..5): south (+z) and east (+x) faces
    warp(canvas, casing_side, (0, 5, 14), (1, 0, 0), (0, -1, 0), 0.82)
    warp(canvas, cap, (length, 5, 14), (0, 0, -1), (0, -1, 0), 0.66)
    # axle stubs out of the south side of both end blocks (x 6..10 and 38..42, y 2..6, z 14..16)
    for cx in (8, length - 8):
        warp(canvas, axis.crop((6, 0, 10, 2)).rotate(90, expand=True), (cx + 2, 6, 14), (0, 0, 1), (0, -1, 0), 0.62)
        warp(canvas, axis.crop((6, 0, 10, 2)), (cx - 2, 6, 14), (1, 0, 0), (0, 0, 1), 1.0)
        warp(canvas, axis_top.crop((6, 6, 10, 10)), (cx - 2, 6, 16), (1, 0, 0), (0, -1, 0), 0.88)
    # belt run (z 1..15, y 5..8): side, end and top
    warp(canvas, belt_side, (0, 8, 15), (1, 0, 0), (0, -1, 0), 0.78)
    warp(canvas, belt_cap, (length, 8, 15), (0, 0, -1), (0, -1, 0), 0.62)
    warp(canvas, top, (0, 8, 1), (1, 0, 0), (0, 0, 1), 1.0)

    canvas.image.save(OUT)
    print("wrote", OUT)


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else "libs/create-1.21.1-6.0.10.jar")
