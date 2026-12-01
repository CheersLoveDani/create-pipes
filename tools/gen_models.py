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


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    # A connected side: the pipe running from the core to the north edge of the block.
    write("arm", {**BASE, "textures": {"particle": "#pipe"}, "elements": [
        {"from": [4, 4, 0], "to": [12, 12, 4], "faces": {"up": PIPE, "down": PIPE, "east": PIPE, "west": PIPE}}]})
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

    # Items: a straight piece of pipe.
    cap = {"texture": "#pipe", "uv": [4, 4, 12, 12]}
    straight = {"from": [4, 4, 0], "to": [12, 12, 16], "faces": {
        "up": PIPE, "down": PIPE, "east": PIPE, "west": PIPE, "north": cap, "south": cap}}
    write("item", {**BASE, "textures": {"particle": "#pipe"}, "display": DISPLAY, "elements": [straight]})
    write("item_banded", {**BASE, "textures": {"particle": "#pipe", "band": "createpipes:block/pipe_band"},
                          "display": DISPLAY, "elements": [straight, {
                              "from": [3.95, 3.95, 0], "to": [12.05, 12.05, 16], "faces": {
                                  "up": band([4, 0, 12, 16]), "down": band([4, 0, 12, 16]),
                                  "east": band([0, 4, 16, 12]), "west": band([0, 4, 16, 12])}}]})

    # The spinning cog of kinetic pipes (drawn by code), and their item: upright pipe plus cog.
    cog_textures = {"cog": "create:block/cogwheel", "particle": "#cog"}
    write("cog", {**BASE, "textures": cog_textures, "elements": cog_elements()})
    upright = {"from": [4, 0, 4], "to": [12, 16, 12], "faces": {
        "north": PIPE, "south": PIPE, "east": PIPE, "west": PIPE, "up": cap, "down": cap}}
    write("item_kinetic", {**BASE, "textures": {"particle": "#pipe", "cog": "create:block/cogwheel"},
                           "display": DISPLAY, "elements": [upright] + cog_elements()})
    print("models written to", OUT)


if __name__ == "__main__":
    main()
