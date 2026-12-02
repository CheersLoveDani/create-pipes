#!/usr/bin/env python3
"""Writes the recipes of the upgraded pipes, which use Create's own recipe types.

    python tools/gen_recipes.py

The basic pipes are plain crafting recipes and come from data generation (PipeRecipes.java).
Each better tier is made from the one below it, a step further into Create:

    andesite   crafting table: pipe + andesite alloy + large cogwheel
    brass      a Deployer puts a brass sheet on the andesite pipe
    precision  Mechanical Crafters: brass pipe, precision mechanism, electron tube, brass sheets
"""
import json
from pathlib import Path

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/data/createpipes/recipe"
MOD = "createpipes"
TIERS = {"wooden_pipe": 3, "emerald_pipe": 3, "booster_pipe": 3}


def item(name):
    return {"item": name}


def write(name, recipe):
    (OUT / f"{name}.json").write_text(json.dumps(recipe, indent=2) + "\n", encoding="utf-8", newline="\n")


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for pipe, tiers in TIERS.items():
        write(f"andesite_{pipe}", {
            "type": "minecraft:crafting_shapeless",
            "category": "misc",
            "ingredients": [item(f"{MOD}:{pipe}"), item("create:andesite_alloy"), item("create:large_cogwheel")],
            "result": {"count": 1, "id": f"{MOD}:andesite_{pipe}"},
        })
        write(f"brass_{pipe}", {
            "type": "create:deploying",
            "ingredients": [item(f"{MOD}:andesite_{pipe}"), item("create:brass_sheet")],
            "results": [{"id": f"{MOD}:brass_{pipe}"}],
        })
        if tiers >= 3:
            write(f"precision_{pipe}", {
                "type": "create:mechanical_crafting",
                "accept_mirrored": False,
                "category": "misc",
                "key": {
                    "T": item("create:electron_tube"),
                    "S": item("create:brass_sheet"),
                    "P": item(f"{MOD}:brass_{pipe}"),
                    "M": item("create:precision_mechanism"),
                },
                "pattern": [" T ", "SPS", " M "],
                "result": {"count": 1, "id": f"{MOD}:precision_{pipe}"},
                "show_notification": False,
            })
    print("recipes written to", OUT)


if __name__ == "__main__":
    main()
