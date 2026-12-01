#!/usr/bin/env python3
"""Draws every texture of the mod. Needs Pillow:  python tools/gen_textures.py

All art is original and procedural, in the style of classic thin item pipes: a
frame in the pipe's material with a clear window down the middle so the items
inside stay visible.

A pipe texture is a 16x16 "plus": a vertical and a horizontal strip, each eight
pixels wide, crossing in the middle. The models use plain position-based UVs,
so the middle 8x8 is a closed face of the pipe core, and the four ends of the
plus are the sides of an arm running out to the edge of the block.

Across a strip the pixels are: outline, frame, four of window, frame, outline.
"""
import random
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
BLOCK = ROOT / "src/main/resources/assets/createpipes/textures/block"
GLASS = (222, 238, 244, 255)
CLEAR = (0, 0, 0, 0)

# base colour, noise amount
MATERIALS = {
    "wooden": ((162, 124, 76), 12),
    "emerald": ((42, 178, 96), 14),
    "obsidian": ((44, 32, 66), 8),
    "cobblestone": ((126, 126, 126), 22),
    "stone": ((150, 150, 150), 8),
    "sandstone": ((222, 208, 160), 8),
    "quartz": ((238, 232, 224), 5),
    "copper": ((196, 112, 80), 12),
    "iron": ((204, 206, 210), 8),
    "diamond": ((104, 224, 218), 12),
    "clay": ((160, 167, 182), 7),
    "void": ((34, 32, 40), 6),
    "lapis": ((40, 74, 168), 12),
    "daizuli": ((40, 74, 168), 12),
    "booster": ((248, 210, 62), 14),
}
# Diamond pipe arms and the rows of its screen share these colours.
SIDE_COLOURS = {
    "down": (0x1D, 0x1D, 0x21), "up": (0xF9, 0xFF, 0xFE), "north": (0xB0, 0x2E, 0x26),
    "south": (0x3C, 0x44, 0xAA), "west": (0x5E, 0x7C, 0x16), "east": (0xFE, 0xD8, 0x3D),
}
BRASS = (214, 166, 80)
ANDESITE = (136, 140, 136)


def shade(colour, factor, jitter=0, rng=None):
    j = rng.randint(-jitter, jitter) if rng and jitter else 0
    return tuple(max(0, min(255, int(c * factor) + j)) for c in colour) + (255,)


def strip_pixel(across, along, base, noise, rng, band=None, rails=None):
    """One pixel of a strip. across: 0..7 over the width; along: 0..15 from one block edge."""
    edge = along in (0, 15)
    rail = rails or base
    if band and along in band[1]:
        if across in (0, 7):
            return shade(band[0], 0.55)
        return shade(band[0], 1.08 if across in (1, 2) else 0.9, 4, rng)
    if across in (0, 7):
        return shade(rail, 0.55, noise // 3, rng)
    if across in (1, 6) or edge:
        return shade(rail, 1.1 if across == 1 else (0.95 if across != 6 else 0.82), noise, rng)
    # window: clear, with a broken diagonal glint
    if (along + across) % 6 == 0 and across in (2, 3, 4):
        return GLASS
    return CLEAR


def pipe_texture(name, base, noise, band=None, rails=None, core=True):
    rng = random.Random(name)
    image = Image.new("RGBA", (16, 16), CLEAR)
    px = image.load()
    for along in range(16):
        for across in range(8):
            if 4 <= along <= 11:
                continue  # the crossing is drawn below
            colour = strip_pixel(across, along, base, noise, rng, band, rails)
            px[4 + across, along] = colour  # vertical strip
            px[along, 4 + across] = colour  # horizontal strip
    if core:
        for y in range(8):
            for x in range(8):
                ring = min(x, y, 7 - x, 7 - y)
                if ring == 0:
                    colour = shade(base, 0.55, noise // 3, rng)
                elif ring == 1:
                    colour = shade(base, 1.1 if x == 1 or y == 1 else 0.85, noise, rng)
                elif (x + y) % 5 == 0 and not name.startswith("copper"):
                    colour = GLASS  # copper pipes are open: no glass
                else:
                    colour = CLEAR
                if name.startswith("void") and ring >= 2:
                    colour = shade((70, 30, 110), 1.0, 20, rng) if (x * 3 + y) % 4 == 0 else (12, 10, 16, 255)
                px[4 + x, 4 + y] = colour
    return image


def cap_texture(name, base, noise):
    """The closed end of a pipe that always has two arms: a solid plate with a rim and four rivets."""
    rng = random.Random(name + "cap")
    image = Image.new("RGBA", (16, 16), CLEAR)
    px = image.load()
    for y in range(8):
        for x in range(8):
            ring = min(x, y, 7 - x, 7 - y)
            if ring == 0:
                colour = shade(base, 0.55, noise // 3, rng)
            elif ring == 1:
                colour = shade(base, 1.1 if x == 1 or y == 1 else 0.85, noise, rng)
            elif (x, y) in ((2, 2), (5, 2), (2, 5), (5, 5)):
                colour = shade(base, 0.5, 0, rng)
            else:
                colour = shade(base, 0.72, noise // 2, rng)
            px[4 + x, 4 + y] = colour
    return image


def band_texture():
    """White marks, tinted in game with the colour of a lapis or daizuli pipe."""
    image = Image.new("RGBA", (16, 16), CLEAR)
    px = image.load()
    white = (255, 255, 255, 255)
    for along in (1, 2, 13, 14):
        for across in range(1, 7):
            px[4 + across, along] = white
            px[along, 4 + across] = white
    for i in range(2, 6):
        for a, b in ((i, 2), (i, 5), (2, i), (5, i)):
            px[4 + a, 4 + b] = white
    return image


def icon():
    """Mod logo: a wooden pipe with its gear, drawn at 16x16 and scaled up."""
    rng = random.Random("icon")
    image = Image.new("RGBA", (16, 16), (52, 56, 60, 255))
    px = image.load()
    base = MATERIALS["wooden"][0]
    for x in range(16):
        for across in range(8):
            px[x, 4 + across] = strip_pixel(across, x, base, 10, rng) if across in (0, 1, 6, 7) \
                else (GLASS if (x + across) % 5 == 0 else (86, 110, 122, 255))
    for y in range(1, 15):
        for x in range(6, 10):
            tooth = y in (1, 2, 13, 14) or 3 <= y <= 12
            if tooth:
                px[x, y] = shade((148, 108, 70), 1.05 if x == 6 else 0.9, 5, rng)
    for y in (1, 14):
        px[6, y] = px[9, y] = (52, 56, 60, 255)
    px[7, 7] = px[8, 8] = shade(BRASS, 1.0)
    return image.resize((256, 256), Image.NEAREST)


def main():
    BLOCK.mkdir(parents=True, exist_ok=True)
    for name, (base, noise) in MATERIALS.items():
        pipe_texture(name, base, noise).save(BLOCK / f"{name}_pipe.png")
    # The working end of a kinetic pipe carries brass bands.
    for name in ("wooden", "emerald", "obsidian"):
        base, noise = MATERIALS[name]
        pipe_texture(name + "w", base, noise, band=(BRASS, (0, 1, 3, 12, 14, 15))).save(
            BLOCK / f"{name}_pipe_working.png")
    for name in ("wooden", "emerald", "obsidian", "booster"):
        base, noise = MATERIALS[name]
        cap_texture(name, base, noise).save(BLOCK / f"{name}_pipe_cap.png")
    # The output arm of an iron or daizuli pipe.
    pipe_texture("iron_out", MATERIALS["iron"][0], 8, band=((214, 92, 40), (1, 2, 13, 14))).save(
        BLOCK / "iron_pipe_output.png")
    pipe_texture("daizuli_out", MATERIALS["daizuli"][0], 12, band=(MATERIALS["diamond"][0], (0, 1, 14, 15))).save(
        BLOCK / "daizuli_pipe_output.png")
    for side, colour in SIDE_COLOURS.items():
        pipe_texture("diamond_" + side, MATERIALS["diamond"][0], 12, band=(colour, (0, 1, 2, 13, 14, 15))).save(
            BLOCK / f"diamond_pipe_{side}.png")
    band_texture().save(BLOCK / "pipe_band.png")
    # The mod logo is rendered from the wooden pipe item by tools/gen_icon.py.
    print("textures written to", BLOCK)


if __name__ == "__main__":
    main()
