#!/usr/bin/env python3
"""Writes the hand-designed base models under assets/createpipes/models/block/pipe.

    python tools/gen_models.py

Everything else (one model per pipe type, block states, item models) is produced
by data generation from these parents, see PipeModels.java.

The cog is our own geometry: the outline of a small Create cogwheel with the
middle cut out so a pipe fits through it. It carries no texture of its own and
points at Create's cogwheel texture instead, which is loaded from Create at run
time. Create's art is All Rights Reserved, so none of it is copied into this
repository.
"""
import json
from pathlib import Path

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/createpipes/models/block/pipe"
BASE = {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "ambientocclusion": False}
PIPE = {"texture": "#pipe"}
DISPLAY = {
    "gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.8, 0.8, 0.8]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.4, 0.4, 0.4]},
    "fixed": {"rotation": [0, 90, 0], "translation": [0, 0, 0], "scale": [0.8, 0.8, 0.8]},
    "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.5, 0.5, 0.5]},
    "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 2, 0], "scale": [0.55, 0.55, 0.55]},
    "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 2, 0], "scale": [0.55, 0.55, 0.55]},
}


def write(name, model):
    (OUT / f"{name}.json").write_text(json.dumps(model, indent=2) + "\n", encoding="utf-8", newline="\n")


def band(uv):
    return {"texture": "#band", "uv": uv, "tintindex": 0}


def cog_face(uv, rotation=0):
    face = {"texture": "#cog", "uv": uv}
    if rotation:
        face["rotation"] = rotation
    return face


def cog_elements():
    """A small cogwheel round the Y axis with an 8x8 hole (4..12) for the pipe.

    UVs address Create's 32x32 cogwheel texture: tooth sides along v 8..9.5, tooth tops along
    v 6..7.5, tooth ends at u 5..6.5, the disc top at 4..10 x 0..6 and its rim at 0..6 x 6..7.5.
    """
    elements = []
    side = lambda a, b: cog_face([a, 8, b, 9.5])
    top = lambda a, b, rot=0: cog_face([a, 6, b, 7.5], rot)
    end = cog_face([5, 8, 6.5, 9.5])

    def teeth_along_x(rotation=None):
        for from_x, to_x, low in ((-1, 4, True), (12, 17, False)):
            near, far = (7, 9.5) if low else (13.5, 16)
            mirrored = (13.5, 16) if low else (7, 9.5)
            element = {"from": [from_x, 6.5, 6.5], "to": [to_x, 9.5, 9.5], "faces": {
                "north": side(*mirrored), "south": side(near, far),
                "up": top(near, far), "down": top(near, far),
                ("west" if low else "east"): end}}
            if rotation:
                element["rotation"] = {"angle": rotation, "axis": "y", "origin": [8, 8, 8]}
            elements.append(element)

    teeth_along_x()
    teeth_along_x(45)
    teeth_along_x(-45)
    for from_z, to_z, low in ((-1, 4, True), (12, 17, False)):
        near, far = (7, 9.5) if low else (13.5, 16)
        mirrored = (13.5, 16) if low else (7, 9.5)
        elements.append({"from": [6.5, 6.5, from_z], "to": [9.5, 9.5, to_z], "faces": {
            "east": side(*mirrored), "west": side(near, far),
            "up": top(near, far, 90), "down": top(near, far, 90),
            ("north" if low else "south"): end}})

    # The disc between the teeth, as four strips round the hole.
    rim = lambda a, b: cog_face([a, 6, b, 7.5])
    disc = lambda u0, v0, u1, v1: cog_face([u0, v0, u1, v1])
    y0, y1 = 6.55, 9.45
    elements.append({"from": [2, y0, 2], "to": [4, y1, 14], "faces": {
        "west": rim(0, 6), "north": rim(5, 6), "south": rim(0, 1), "up": disc(4, 0, 5, 6), "down": disc(4, 0, 5, 6)}})
    elements.append({"from": [12, y0, 2], "to": [14, y1, 14], "faces": {
        "east": rim(0, 6), "north": rim(0, 1), "south": rim(5, 6), "up": disc(9, 0, 10, 6), "down": disc(9, 0, 10, 6)}})
    elements.append({"from": [4, y0, 2], "to": [12, y1, 4], "faces": {
        "north": rim(1, 5), "up": disc(5, 0, 9, 1), "down": disc(5, 5, 9, 6)}})
    elements.append({"from": [4, y0, 12], "to": [12, y1, 14], "faces": {
        "south": rim(1, 5), "up": disc(5, 5, 9, 6), "down": disc(5, 0, 9, 1)}})
    return elements


def lying(elements):
    """Turns elements modelled round an upright (Y) pipe into the same thing round a north-south
    (Z) pipe, by swapping the Y and Z axes. Items show every pipe lying the same way."""
    names = {"up": "south", "down": "north", "south": "up", "north": "down"}
    swap = lambda p: [p[0], p[2], p[1]]
    turned = []
    for element in elements:
        new = {"from": swap(element["from"]), "to": swap(element["to"]),
               "faces": {names.get(side, side): face for side, face in element["faces"].items()}}
        if "rotation" in element:
            rotation = dict(element["rotation"])
            rotation["axis"] = {"y": "z", "z": "y"}.get(rotation["axis"], rotation["axis"])
            rotation["origin"] = swap(rotation["origin"])
            new["rotation"] = rotation
        turned.append(new)
    return turned


def booster_box_elements():
    """The booster pipe gearbox, for a pipe running north-south with the shaft east-west: a small
    copy of the look of a Create gearbox, with casing plates above and below a darker core."""
    casing = lambda uv: {"texture": "#casing", "uv": uv}
    core = lambda uv: {"texture": "#core", "uv": uv}
    plate = lambda y0, y1, v: {"from": [2, y0, 3], "to": [14, y1, 13], "faces": {
        "north": casing([2, v, 14, v + 1.5]), "south": casing([2, v, 14, v + 1.5]),
        "east": casing([3, v, 13, v + 1.5]), "west": casing([3, v, 13, v + 1.5]),
        "up": casing([2, 3, 14, 13]), "down": casing([2, 3, 14, 13])}}
    return [
        plate(2, 3.5, 14.5),
        plate(12.5, 14, 0),
        {"from": [2.5, 3.5, 3.5], "to": [13.5, 12.5, 12.5], "faces": {
            "north": core([2.5, 3.5, 13.5, 12.5]), "south": core([2.5, 3.5, 13.5, 12.5]),
            "east": core([3.5, 3.5, 12.5, 12.5]), "west": core([3.5, 3.5, 12.5, 12.5])}},
    ]


BOX_TEXTURES = {"casing": "create:block/andesite_casing", "core": "create:block/gearbox"}


def collar(texture):
    """An upgrade collar round the working (north) arm, textured with a Create block."""
    face = {"texture": "#collar", "uv": [0, 0, 10, 2]}
    end = {"texture": "#collar", "uv": [3, 3, 13, 13]}
    return {**BASE, "textures": {"collar": texture, "particle": "#collar"}, "elements": [
        {"from": [3, 3, 0.5], "to": [13, 13, 2.5], "faces": {
            "up": face, "down": face, "east": face, "west": face, "north": end, "south": end}}]}


def flange(z0, z1):
    """The coupling round the end of an arm: four bars standing half a pixel proud of the pipe,
    textured with the first row of the pipe's strip, which is drawn as a collar."""
    along = {"texture": "#pipe", "uv": [4, 0, 12, 1]}
    lip = {"texture": "#pipe", "uv": [5, 0, 11, 1]}
    end = {"texture": "#pipe", "uv": [4, 0, 5, 1]}
    return [
        {"from": [3.5, 12, z0], "to": [12.5, 12.5, z1], "faces": {
            "up": along, "north": lip, "south": lip, "east": end, "west": end}},
        {"from": [3.5, 3.5, z0], "to": [12.5, 4, z1], "faces": {
            "down": along, "north": lip, "south": lip, "east": end, "west": end}},
        {"from": [3.5, 4, z0], "to": [4, 12, z1], "faces": {
            "west": {"texture": "#pipe", "uv": [0, 4, 1, 12]}, "north": lip, "south": lip}},
        {"from": [12, 4, z0], "to": [12.5, 12, z1], "faces": {
            "east": {"texture": "#pipe", "uv": [0, 4, 1, 12]}, "north": lip, "south": lip}},
    ]


def plug_models():
    """A stopper on the open face of the core, one model per side."""
    boxes = {
        "down": ([5, 2.5, 5], [11, 4, 11]), "up": ([5, 12, 5], [11, 13.5, 11]),
        "north": ([5, 5, 2.5], [11, 11, 4]), "south": ([5, 5, 12], [11, 11, 13.5]),
        "west": ([2.5, 5, 5], [4, 11, 11]), "east": ([12, 5, 5], [13.5, 11, 11]),
    }
    for side, (start, end) in boxes.items():
        faces = {face: {"texture": "#plug", "uv": [0, 0, 16, 16] if face == side else [0, 0, 16, 4]}
                 for face in ("down", "up", "north", "south", "west", "east")}
        write(f"plug_{side}", {**BASE, "textures": {"plug": "createpipes:block/pipe_plug", "particle": "#plug"},
                               "elements": [{"from": start, "to": end, "faces": faces}]})


def main():
    plug_models()
    OUT.mkdir(parents=True, exist_ok=True)
    write("booster_box", {**BASE, "textures": {**BOX_TEXTURES, "particle": "#casing"},
                          "elements": booster_box_elements()})
    write("collar_andesite", collar("create:block/andesite_casing"))
    write("collar_brass", collar("create:block/brass_casing"))
    write("collar_precision", collar("create:block/railway_casing"))
    # A connected side: the pipe running from the core to the north edge of the block.
    write("arm", {**BASE, "textures": {"particle": "#pipe"}, "elements": [
        {"from": [4, 4, 0], "to": [12, 12, 4], "faces": {"up": PIPE, "down": PIPE, "east": PIPE, "west": PIPE}}]
        + flange(0, 1)})
    # A connected arm carries on a little past the edge of the block, slightly thinner than the pipe.
    # Against a chute, tank or anything else narrower than a block it bridges the gap; inside a
    # full block or the arm of the next pipe it cannot be seen.
    ud = {"texture": "#pipe", "uv": [4, 0, 12, 3]}
    ew = {"texture": "#pipe", "uv": [0, 4, 3, 12]}
    write("arm_sleeve", {**BASE, "textures": {"particle": "#pipe"}, "elements": [
        {"from": [4.5, 4.5, -3], "to": [11.5, 11.5, 0], "faces": {"up": ud, "down": ud, "east": ew, "west": ew}}]})
    # The end of an arm that leads nowhere, for pipes that always show both arms.
    write("arm_cap", {**BASE, "textures": {"particle": "#cap"}, "elements": [
        {"from": [4, 4, 0], "to": [12, 12, 4], "faces": {"north": {"texture": "#cap", "uv": [4, 4, 12, 12]}}}]})
    # An unconnected side: the closed north face of the core.
    write("core_face", {**BASE, "textures": {"particle": "#pipe"}, "elements": [
        {"from": [4, 4, 4], "to": [12, 12, 12], "faces": {"north": PIPE}}]})

    # Tinted overlays for pipes that have a colour, a hair outside the pipe surface.
    band_textures = {"band": "createpipes:block/pipe_band", "particle": "#band"}
    write("arm_band", {**BASE, "textures": band_textures, "elements": [
        {"from": [3.95, 3.95, 0], "to": [12.05, 12.05, 4], "faces": {
            "up": band([4, 0, 12, 4]), "down": band([4, 12, 12, 16]),
            "east": band([12, 4, 16, 12]), "west": band([0, 4, 4, 12])}}]})
    write("core_face_band", {**BASE, "textures": band_textures, "elements": [
        {"from": [3.95, 3.95, 3.95], "to": [12.05, 12.05, 12.05], "faces": {"north": band([4, 4, 12, 12])}}]})

    # Glowing overlays of the logistics pipes: their coloured marks, and their status lamps.
    lit = lambda uv: {"texture": "#light", "uv": uv}
    glow = {"block_light": 15, "sky_light": 15, "ambient_occlusion": False}
    write("arm_light", {**BASE, "textures": {"particle": "#light"}, "elements": [
        {"from": [3.95, 3.95, 0], "to": [12.05, 12.05, 4], "shade": False, "neoforge_data": glow, "faces": {
            "up": lit([4, 0, 12, 4]), "down": lit([4, 12, 12, 16]),
            "east": lit([12, 4, 16, 12]), "west": lit([0, 4, 4, 12])}}]})
    write("core_face_light", {**BASE, "textures": {"particle": "#light"}, "elements": [
        {"from": [3.95, 3.95, 3.95], "to": [12.05, 12.05, 12.05], "shade": False, "neoforge_data": glow,
         "faces": {"north": lit([4, 4, 12, 12])}}]})

    # Items: a straight piece of pipe.
    cap = {"texture": "#pipe", "uv": [4, 4, 12, 12]}
    straight = {"from": [4, 4, 0], "to": [12, 12, 16], "faces": {
        "up": PIPE, "down": PIPE, "east": PIPE, "west": PIPE, "north": cap, "south": cap}}
    write("item", {**BASE, "textures": {"particle": "#pipe"}, "display": DISPLAY, "elements": [straight] + flange(0, 1) + flange(15, 16)})
    write("item_banded", {**BASE, "textures": {"particle": "#pipe", "band": "createpipes:block/pipe_band"},
                          "display": DISPLAY, "elements": flange(0, 1) + flange(15, 16) + [straight, {
                              "from": [3.95, 3.95, 0], "to": [12.05, 12.05, 16], "faces": {
                                  "up": band([4, 0, 12, 16]), "down": band([4, 0, 12, 16]),
                                  "east": band([0, 4, 16, 12]), "west": band([0, 4, 16, 12])}}]})

    write("item_logistics", {**BASE, "textures": {"particle": "#pipe"}, "display": DISPLAY, "elements": flange(0, 1) + flange(15, 16) + [straight, {
        "from": [3.95, 3.95, -0.05], "to": [12.05, 12.05, 16.05], "shade": False, "neoforge_data": glow, "faces": {
            "up": lit([4, 0, 12, 16]), "down": lit([4, 0, 12, 16]),
            "east": lit([0, 4, 16, 12]), "west": lit([0, 4, 16, 12]),
            "north": lit([4, 4, 12, 12]), "south": lit([4, 4, 12, 12])}}]})

    # The spinning cog of kinetic pipes (drawn by code), and their item: the same straight pipe as the others, plus the cog.
    cog_textures = {"cog": "create:block/cogwheel", "particle": "#cog"}
    write("cog", {**BASE, "textures": cog_textures, "elements": cog_elements()})
    write("item_kinetic", {**BASE, "textures": {"particle": "#pipe", "cog": "create:block/cogwheel"},
                           "display": DISPLAY, "elements": [straight] + flange(0, 1) + flange(15, 16) + lying(cog_elements())})
    axis = {"texture": "#axis", "uv": [6, 0, 10, 16], "rotation": 90}
    axis_end = {"texture": "#axis_top", "uv": [6, 6, 10, 10]}
    shaft = {"from": [0, 6, 6], "to": [16, 10, 10], "faces": {
        "north": axis, "south": axis, "up": axis, "down": axis, "east": axis_end, "west": axis_end}}
    write("item_booster", {**BASE, "textures": {"particle": "#pipe", **BOX_TEXTURES,
                                                "axis": "create:block/axis", "axis_top": "create:block/axis_top"},
                           "display": DISPLAY, "elements": [straight, shaft] + booster_box_elements()})
    # Items of the upgraded tiers: the basic item plus collars in the material of the tier.
    booster_textures = {"particle": "#pipe", **BOX_TEXTURES, "axis": "create:block/axis",
                        "axis_top": "create:block/axis_top"}
    for tier, texture in (("andesite", "create:block/andesite_casing"), ("brass", "create:block/brass_casing"),
                          ("precision", "create:block/railway_casing")):
        side = {"texture": "#collar", "uv": [0, 0, 10, 2]}
        end = {"texture": "#collar", "uv": [3, 3, 13, 13]}
        ring = {"from": [3, 12.5, 3], "to": [13, 14.5, 13], "faces": {
            "north": side, "south": side, "east": side, "west": side, "up": end, "down": end}}
        write(f"item_kinetic_{tier}", {**BASE, "textures": {"particle": "#pipe", "cog": "create:block/cogwheel",
                                                            "collar": texture},
                                       "display": DISPLAY,
                                       "elements": [straight] + lying(cog_elements() + [ring])})
        rings = [{"from": [3, 3, z], "to": [13, 13, z + 2], "faces": {
            "up": side, "down": side, "east": side, "west": side, "north": end, "south": end}} for z in (0.5, 13.5)]
        write(f"item_booster_{tier}", {**BASE, "textures": {**booster_textures, "collar": texture},
                                       "display": DISPLAY,
                                       "elements": [straight, shaft] + booster_box_elements() + rings})
    print("models written to", OUT)


if __name__ == "__main__":
    main()
