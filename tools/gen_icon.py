"""Renders the mod logo (src/main/resources/icon.png) from the wooden pipe's item model.

A small software renderer: it reads the item model JSON, turns it the way Minecraft shows items in
an inventory slot and paints the faces back to front. The pipe uses the mod's own texture. The cog
is painted in flat wood colours instead of Create's cogwheel texture, which this mod only ever
refers to and never copies. Run after gen_textures.py and gen_models.py. Needs Pillow.
"""
import json
import math
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
MODEL = ROOT / "src/main/resources/assets/createpipes/models/block/pipe/item_kinetic.json"
TEXTURE = ROOT / "src/main/resources/assets/createpipes/textures/block/wooden_pipe.png"
OUT = ROOT / "src/main/resources/icon.png"

SIZE = 256
SCALE = 11.5  # pixels per model unit
BACKGROUND = (52, 56, 60, 255)
COG = (148, 108, 70)
LIGHT = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "east": 0.62, "west": 0.62}

# For each face: the corner the texture starts at, then the model axis and direction that the
# texture's u and v run along, as Minecraft lays textures on a box.
#          fixed axis, at 'to'?, u axis, u sign, v axis, v sign
FACES = {
    "up": (1, True, 0, 1, 2, 1),
    "down": (1, False, 0, 1, 2, -1),
    "north": (2, False, 0, -1, 1, -1),
    "south": (2, True, 0, 1, 1, -1),
    "west": (0, False, 2, 1, 1, -1),
    "east": (0, True, 2, -1, 1, -1),
}


def rot(point, axis, degrees, origin=(0, 0, 0)):
    a = math.radians(degrees)
    c, s = math.cos(a), math.sin(a)
    x, y, z = (point[i] - origin[i] for i in range(3))
    if axis == "x":
        y, z = y * c - z * s, y * s + z * c
    elif axis == "y":
        x, z = x * c + z * s, -x * s + z * c
    else:
        x, y = x * c - y * s, x * s + y * c
    return (x + origin[0], y + origin[1], z + origin[2])


def view(point):
    """The inventory view of the item models: turned 225 degrees round Y, tilted 30 round X."""
    p = tuple(v - 8 for v in point)
    p = rot(p, "y", 225)
    p = rot(p, "x", 30)
    return p


def default_uv(side, lo, hi):
    x0, y0, z0 = lo
    x1, y1, z1 = hi
    return {"up": [x0, z0, x1, z1], "down": [x0, 16 - z1, x1, 16 - z0],
            "north": [16 - x1, 16 - y1, 16 - x0, 16 - y0], "south": [x0, 16 - y1, x1, 16 - y0],
            "west": [z0, 16 - y1, z1, 16 - y0], "east": [16 - z1, 16 - y1, 16 - z0, 16 - y0]}[side]


def quads(element, texture):
    """Yields (depth, corners, colour) for every visible texel-sized patch of the element."""
    lo, hi = element["from"], element["to"]
    rotation = element.get("rotation")
    for side, face in element["faces"].items():
        fixed, at_to, ua, us, va, vs = FACES[side]
        textured = face.get("texture") == "#pipe"
        uv = face.get("uv") or default_uv(side, lo, hi)
        u_len, v_len = hi[ua] - lo[ua], hi[va] - lo[va]
        if u_len <= 0 or v_len <= 0:
            continue
        nu, nv = max(1, round(abs(uv[2] - uv[0]))), max(1, round(abs(uv[3] - uv[1])))
        if not textured:
            nu, nv = max(1, math.ceil(u_len)), max(1, math.ceil(v_len))

        # The viewer is on the +z side after the view turn: skip faces whose outside points away.
        normal = [0.0, 0.0, 0.0]
        normal[fixed] = 1.0 if at_to else -1.0
        if rotation:
            normal = rot(normal, rotation["axis"], rotation["angle"])
        normal = rot(rot(normal, "y", 225), "x", 30)
        if normal[2] <= 0.01:
            continue

        def corner(fu, fv):
            p = [0.0, 0.0, 0.0]
            p[fixed] = hi[fixed] if at_to else lo[fixed]
            p[ua] = (lo[ua] + fu * u_len) if us > 0 else (hi[ua] - fu * u_len)
            p[va] = (lo[va] + fv * v_len) if vs > 0 else (hi[va] - fv * v_len)
            if rotation:
                p = rot(p, rotation["axis"], rotation["angle"], rotation["origin"])
            return view(p)

        for i in range(nu):
            for j in range(nv):
                if textured:
                    tu = uv[0] + (i + 0.5) * (uv[2] - uv[0]) / nu
                    tv = uv[1] + (j + 0.5) * (uv[3] - uv[1]) / nv
                    pixel = texture.getpixel((min(15, max(0, int(tu))), min(15, max(0, int(tv)))))
                    if pixel[3] < 128:
                        continue
                    colour = pixel[:3]
                else:
                    colour = COG
                corners = [corner(i / nu, j / nv), corner((i + 1) / nu, j / nv),
                           corner((i + 1) / nu, (j + 1) / nv), corner(i / nu, (j + 1) / nv)]
                yield sum(c[2] for c in corners) / 4, corners, tuple(int(c * LIGHT[side]) for c in colour)


def main():
    model = json.loads(MODEL.read_text())
    texture = Image.open(TEXTURE).convert("RGBA")
    patches = [q for element in model["elements"] for q in quads(element, texture)]
    patches.sort(key=lambda q: q[0])  # far ones first, so near ones paint over them

    image = Image.new("RGBA", (SIZE, SIZE), BACKGROUND)
    draw = ImageDraw.Draw(image)
    for _, corners, colour in patches:
        draw.polygon([(SIZE / 2 + c[0] * SCALE, SIZE / 2 - c[1] * SCALE) for c in corners], fill=colour + (255,))
    image.save(OUT)
    print("icon written to", OUT, "from", len(patches), "patches")


if __name__ == "__main__":
    main()
