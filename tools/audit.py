import json, pathlib, re, sys
ROOT = pathlib.Path(__file__).resolve().parent.parent
GEN = ROOT / "src/generated/resources"
RES = ROOT / "src/main/resources"
SRC = ROOT / "src/main/java"
lang = json.loads((GEN / "assets/createpipes/lang/en_us.json").read_text(encoding="utf-8"))
problems = []

def exists(rel):
    return (GEN / rel).exists() or (RES / rel).exists()

# 1. every literal translation key used in code is in the language file
code = "\n".join(p.read_text(encoding="utf-8") for p in SRC.rglob("*.java"))
keys = set(re.findall(r'translatable\(\s*"([a-z0-9_.]+)"', code))
keys |= set(re.findall(r'"(createpipes\.[a-z0-9_.]+)"', code))
used = 0
for k in sorted(keys):
    if k.endswith(".") or not k.startswith(("createpipes.", "block.createpipes", "item.createpipes")):
        continue
    used += 1
    if k not in lang and not any(x.startswith(k + ".") for x in lang):
        problems.append("lang key missing: " + k)
# prefixes built at run time: createpipes.gui.gate.sense.<x>(.tooltip) and so on
for prefix, names in (("createpipes.gui.gate.sense.", ["off", "passing", "full", "empty", "has"]),
                      ("createpipes.gui.gate.hold.", ["never", "powered", "unpowered"])):
    found = [k for k in lang if k.startswith(prefix)]
    if len(found) < len(names) * 2:
        problems.append(f"{prefix}*: only {len(found)} keys")

# 2. every block and item: name, summary tooltip, model, recipe, loot table
blocks = sorted(p.stem for p in (GEN / "assets/createpipes/blockstates").glob("*.json"))
items = sorted(p.stem for p in (GEN / "assets/createpipes/models/item").glob("*.json")) if (GEN / "assets/createpipes/models/item").exists() else []
items += sorted(p.stem for p in (RES / "assets/createpipes/models/item").glob("*.json")) if (RES / "assets/createpipes/models/item").exists() else []
items = sorted(set(items))
recipes = {p.stem for p in (GEN / "data/createpipes/recipe").rglob("*.json")} | {p.stem for p in (RES / "data/createpipes/recipe").rglob("*.json")}
recipe_text = "\n".join(p.read_text(encoding="utf-8") for d in (GEN, RES) for p in (d / "data/createpipes/recipe").rglob("*.json"))
tag_text = "\n".join(p.read_text(encoding="utf-8") for d in (GEN, RES) for p in (d / "data").rglob("tags/**/*.json"))
for b in blocks:
    if f"block.createpipes.{b}" not in lang: problems.append("no name: block " + b)
    if f"block.createpipes.{b}.tooltip.summary" not in lang: problems.append("no tooltip: block " + b)
    if not exists(f"data/createpipes/loot_table/blocks/{b}.json"): problems.append("no loot table: " + b)
    if f'"createpipes:{b}"' not in recipe_text: problems.append("no recipe makes: " + b)
    if f'"createpipes:{b}"' not in tag_text: problems.append("in no tag (tool to mine it?): " + b)
for i in items:
    if i in blocks: continue
    if f"item.createpipes.{i}" not in lang: problems.append("no name: item " + i)
    if f"item.createpipes.{i}.tooltip.summary" not in lang: problems.append("no tooltip: item " + i)
    if f'"createpipes:{i}"' not in recipe_text: problems.append("no recipe makes: " + i)

# 3. every model's textures exist
for d in (GEN, RES):
    for p in (d / "assets/createpipes/models").rglob("*.json"):
        for tex in re.findall(r'"createpipes:((?:block|item|gui)/[a-z0-9_/]+)"', p.read_text(encoding="utf-8")):
            if not exists(f"assets/createpipes/textures/{tex}.png") and not exists(f"assets/createpipes/models/{tex}.json"):
                problems.append(f"{p.name}: missing texture or parent {tex}")

# 4. README: images exist, in-page links resolve, every block and item is mentioned
readme = (ROOT / "README.md").read_text(encoding="utf-8")
for img in re.findall(r'\]\((docs/[^)]+)\)', readme):
    if not (ROOT / img).exists(): problems.append("README image missing: " + img)
heads = {re.sub(r"[^a-z0-9 -]", "", h.lower()).strip().replace(" ", "-") for h in re.findall(r"^#+ (.+)$", readme, re.M)}
for anchor in re.findall(r'\]\(#([^)]+)\)', readme):
    if anchor not in heads: problems.append("README link to nowhere: #" + anchor)
low = readme.lower()
for name in blocks + [i for i in items if i not in blocks]:
    shown = lang.get(f"block.createpipes.{name}") or lang.get(f"item.createpipes.{name}") or name
    words = shown.lower().replace(" pipe", "").replace("logistics ", "")
    tiered = re.match(r"(andesite|brass|precision) ", shown.lower())
    if (shown.lower() not in low) if tiered else (words not in low): problems.append(f"README never mentions: {shown}")

# 5. ponder: every scene file is used and every used scene has a file and a title
ponder = {str(p.relative_to(RES / "assets/createpipes/ponder")).replace("\\", "/")[:-4] for p in (RES / "assets/createpipes/ponder").rglob("*.nbt")}
plugin = (SRC / "io/github/cheerslovedani/createpipes/ponder/PipesPonderPlugin.java").read_text(encoding="utf-8")
boards = set(re.findall(r'addStoryBoard\("([^"]+)"', plugin))
for x in sorted(boards - ponder): problems.append("ponder scene without schematic: " + x)
for x in sorted(ponder - boards): problems.append("ponder schematic never used: " + x)
with_scene = set(re.findall(r"PipeType\.([A-Z_]+)", plugin))
types = re.findall(r"^\s+([A-Z_]+)\(", (SRC / "io/github/cheerslovedani/createpipes/pipe/PipeType.java").read_text(encoding="utf-8"), re.M)
for t in types:
    if t not in with_scene: problems.append("pipe with no Ponder scene: " + t)

print(f"{len(blocks)} blocks, {len(items)} item models, {used} text keys used, {len(lang)} in the file, {len(boards)} ponder scenes, {len(types)} pipe types")
print(f"{len(problems)} problems")
for p in problems: print(" -", p)
