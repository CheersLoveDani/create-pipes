<div align="center">

<img src="src/main/resources/icon.png" width="128" alt="Create Pipes logo">

# Create Pipes

**BuildCraft-style item pipes for [Create](https://github.com/Creators-of-Create/Create), driven by rotational force.**

[![Build](https://github.com/CheersLoveDani/create-pipes/actions/workflows/build.yml/badge.svg)](https://github.com/CheersLoveDani/create-pipes/actions/workflows/build.yml)
![Minecraft 1.21.1](https://img.shields.io/badge/Minecraft-1.21.1-62b47a)
![NeoForge](https://img.shields.io/badge/Loader-NeoForge-d7742f)
![Create 6.0.10+](https://img.shields.io/badge/Create-6.0.10%2B-e0b34d)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

</div>

![A wooden pipe pulling items out of a barrel, its cog driven by a Create cogwheel](docs/images/wooden_pipe.png)

Create Pipes adds the classic thin item pipes to Create: items you can watch travel through
glass-windowed pipes, sorted, painted, sped up and delivered. Extraction is powered the Create way:
wooden pipes carry a cog that meshes with any cogwheel, and the faster it turns, the more they
pull and the faster the items fly.

- **14 pipes** with BuildCraft's rules for connecting, routing and item speed
- **No new materials and no world generation**: every recipe uses vanilla items, plus a Create
  cogwheel for the three powered pipes
- **Works with what you have**: any inventory, hoppers, Create funnels, chutes, depots and vaults
- **Built for big bases**: a pipe with nothing in it costs nothing per tick and nothing per frame

![All fourteen pipes in two lines](docs/images/overview.png)

## Contents

- [The pipes](#the-pipes)
- [Getting started](#getting-started)
- [How items move](#how-items-move)
- [Rotation](#rotation)
- [Works with](#works-with)
- [Differences from BuildCraft](#differences-from-buildcraft)
- [Configuration](#configuration)
- [Performance](#performance)
- [Installing](#installing)
- [Building and testing](#building-and-testing)
- [Project layout](#project-layout)
- [License and credits](#license-and-credits)

## The pipes

Every recipe is one row, `material, glass, material`, and makes **8 pipes**. The three powered
pipes also take a Create cogwheel above the glass.

| Pipe | Material | What it does |
|---|---|---|
| **Wooden** ⚙ | Planks | Pulls items out of the inventory at its banded end. Needs rotation. |
| **Emerald** ⚙ | Emerald | A wooden pipe with a 9-slot filter: whitelist, blacklist or round robin. |
| **Obsidian** ⚙ | Obsidian | Sucks up dropped items at its open mouth; rotation extends its reach to 4 blocks. |
| **Cobblestone** | Cobblestone | The basic pipe. Items slow down quickly. |
| **Stone** | Stone | Items slow down half as quickly. |
| **Quartz** | Quartz block | Items slow down a quarter as quickly. |
| **Sandstone** | Sandstone | Connects to pipes only, never to inventories. |
| **Gold** | Gold ingot | Multiplies item speed by four. |
| **Iron** | Iron ingot | One output side. A wrench or a redstone pulse moves it. |
| **Diamond** | Diamond | Sorts items with a filter row for each side. |
| **Clay** | Clay block | Fills adjacent inventories before passing items on. |
| **Void** | Black dye + redstone | Destroys everything that reaches it. |
| **Lapis** | Lapis block | Paints passing items with its colour. |
| **Daizuli** | Lapis block + diamond | Sends items painted in its colour out of one side, all others elsewhere. |

⚙ = has a cog and needs rotational force.

### Which pipes connect

Pipes connect to each other and to anything that holds items, with these exceptions:

- **Cobblestone, stone and quartz** pipes do not connect to each other, so lines can run side by
  side without mixing.
- **Wooden and emerald** pipes do not connect to each other.
- **Obsidian** pipes do not connect to each other.
- **Sandstone and void** pipes ignore inventories.

## Getting started

1. Place a **wooden pipe** against a chest. Its banded end faces the chest.
2. Continue the line from its other end with any transport pipe, and end it at another inventory.
3. Put a **cogwheel** next to the wooden pipe's cog and turn it (water wheel, windmill, anything).

Items start flowing. Hold a **wrench** to adjust things:

| Pipe | Wrench | Other |
|---|---|---|
| Wooden, emerald, obsidian | Swap the working end | |
| Iron | Choose the output (click an arm), or step to the next | Redstone pulse steps to the next |
| Daizuli | Choose the output | Right-click with a dye to set the colour |
| Lapis | Next colour | Right-click with a dye to set the colour |
| Diamond, emerald | | Right-click to open the filter |
| Any pipe | Sneak + wrench picks it up | |

**Engineer's Goggles** show what a pipe holds and, for powered pipes, how fast they work at the
current speed. The **F3** screen shows how many pipes around you are carrying items.

## How items move

The rules are BuildCraft 7.1's, read from its source code.

- **Speed** is between 0.2 and 3 blocks per second. Each time an item enters a pipe it loses
  speed: 0.2 blocks/s in most pipes, 0.1 in stone, 0.05 in quartz, lapis and daizuli. A **gold**
  pipe multiplies speed by four. So: quartz for long runs, a gold pipe every few blocks to stay
  fast.
- **Routing**: at a junction an item picks a random side that can take it, never the one it came
  from. Special pipes narrow that choice (iron, diamond, clay, daizuli).
- **Full or blocked**: if the inventory at the end of a pipe fills up while an item is on its way,
  the item turns round and tries another route. An item that enters a pipe with no way forward
  drops onto the ground. Iron, clay and daizuli pipes send it back the way it came instead.
- **Diamond pipe**: an item listed in a side's filter row goes to that side. An unlisted item only
  leaves through sides whose row is empty.
- **Painted items** keep their colour until they leave the pipes. Only daizuli pipes care.

## Rotation

The cog on a powered pipe is a small cogwheel: put it beside another small cogwheel or diagonal to
a large one. Stress impact is 1 SU per RPM (configurable).

| Speed | Wooden pipe pulls about | Items leave at |
|---|---|---|
| 16 RPM | 4 items a second | 0.2 blocks/s |
| 64 RPM | 16 items a second | 0.75 blocks/s |
| 256 RPM | a stack a second | 3 blocks/s |

Under the hood it is BuildCraft's engine logic with rotation as the fuel: energy builds up each
tick, an item costs 10, and the pipe pulls at most every 8 ticks.

## Works with

Pipes talk to other blocks through NeoForge's standard item handler, so anything that holds items
works as a source or destination: vanilla containers, Create's vaults, depots, basins and chutes,
Sophisticated Storage, Storage Drawers and so on. Beyond that:

| Mod | What you get |
|---|---|
| **Create** | Wrench, Engineer's Goggles, stress values and tooltips. **Filter items work in pipe filters**: put a List, Attribute or Package Filter in a diamond or emerald pipe slot and it matches whatever that filter matches. Pipes keep their items when moved by a contraption. |
| **JEI** | Drag an item from the item list straight into a filter slot. Recipes show up as normal crafting recipes. |
| **Jade** | Looking at a pipe shows how many items it is carrying. |
| **Inventory Profiles Next** | Sorting and move-all only touch your own inventory on pipe screens, never the filter slots. |
| **Mouse Tweaks** | Wheel scrolling is turned off on pipe screens for the same reason. |
| **Carry On** | Powered pipes cannot be picked up (a carried kinetic block keeps stale rotation data); other pipes can, with their contents. |
| **Sodium, Iris** | Items in pipes render with or without shaders. |

All of these are optional. Block tag `createpipes:pipes` and item tag `createpipes:pipes` list every
pipe for data packs and other mods.

## Differences from BuildCraft

- **Powered pipes are straight pieces**, like Create's mechanical pump: one working end, one end to
  the pipe line, and a cog round the middle. Branch with the next pipe.
- **Pipes never explode.** A full pipe (64 stacks) refuses more, and the refused item bounces.
- **Powered pipes wait for a line.** A wooden or emerald pipe with nothing attached behind it pulls
  nothing, instead of emptying the chest onto the floor.
- **Launch speed scales with RPM.** BuildCraft always launched at the minimum speed.
- **Emerald pipes** cost the same energy per item as wooden pipes, and filters can be in any slot.
- **Diamond pipes** pick at random among several matching sides instead of alternating.
- **Not included:** fluid and power pipes (Create has pipes and shafts), stripes and emzuli pipes,
  pipe painting, gates and facades.

## Configuration

`serverconfig/createpipes-server.toml` in the world folder:

| Setting | Default | Meaning |
|---|---|---|
| `speedMultiplier` | 1.0 | Multiplies item speed in every pipe. |
| `maxStacksPerPipe` | 64 | Stacks one pipe holds before refusing more. |
| `bounceWhenBlocked` | false | If true, an item with no way forward turns back once before it drops, so a backed-up line returns items to their source instead of spilling them. |
| `energyPerRpm` | 0.125 | Extraction energy per tick per RPM (10 energy per item). |
| `obsidianRange` | 4 | Reach of a powered obsidian pipe, in blocks. |
| `stressImpact` | 1.0 | Stress impact of powered pipes, in SU per RPM. |

`config/createpipes-client.toml`:

| Setting | Default | Meaning |
|---|---|---|
| `itemRenderDistance` | 48 | Items in pipes are drawn up to this many blocks away. |
| `maxRenderedStacksPerPipe` | 8 | Stacks drawn per pipe segment. |

## Performance

Pipe mods are known for lag, so this one is built round one rule: **only pipes that hold items do
any work.**

- Pipes have no block entity ticker. A pipe joins a per-world list when an item enters and leaves
  it when empty.
- Pipes have no block entity renderer. One pass per frame draws the items of the pipes on that
  same list, skipping those out of range or out of view.
- The output side is chosen once, when an item enters a pipe, so a pipe tells clients about an item
  once. Those messages are batched per chunk per tick and sent only to players watching the chunk.
- Routing uses bit masks and cached inventory lookups; it allocates nothing.

The test suite includes a stress test: 496 pipes carrying 1,600 stacks at once cost roughly
0.3 to 0.6 ms per server tick on a desktop PC (about 0.2 to 0.4 microseconds per stack).

## Installing

Requires **Minecraft 1.21.1**, **NeoForge 21.1.219 or newer** and **Create 6.0.10 or newer** (6.0.x),
on both server and clients.

Download the jar from [Releases](https://github.com/CheersLoveDani/create-pipes/releases) and put
it in your `mods` folder.

## Building and testing

You need a JDK 21. Gradle downloads everything else.

```sh
./gradlew build               # compiles, runs the unit tests, writes build/libs/createpipes-*.jar
./gradlew test                # unit tests only (speed, connection, routing and extraction rules)
./gradlew runGameTestServer   # in-game tests on a real server with Create loaded
./gradlew runClient           # the game, with the mod and Create
./gradlew runData             # regenerates src/generated (models, recipes, loot, language)
```

`./gradlew runClient -PquickPlay=<world folder>` opens a single-player world directly.
`./gradlew runClient -PquickJoin=<host:port>` joins a server directly (for example one started with
`./gradlew runServer`). Add `-Pusername=<name>` for a second client.

There are two layers of tests:

- **Unit tests** (`src/test`) cover the rules that need no game: item speed, which pipes connect,
  output selection and the extraction battery.
- **Game tests** (`gametest/`) build real set-ups in a test world. `PipeGameTests` covers extraction
  with a creative motor and cogwheel, every special pipe, bouncing, dropping, hoppers, saving and
  loading, the filter menus, and the stress test. `PipeEdgeCaseTests` covers blocks removed or added
  while items travel, partly full inventories, wrench and dye, corrupt saves, the packet format,
  the settings, and three randomised networks of several hundred pipes that are broken, rebuilt and
  wrenched while thousands of items move through them; every item must be accounted for at the end,
  and a closed loop that runs for twenty minutes of game time. `PipeCompatTests` covers Create's filter
  items, vaults, depots and chutes, pipes being moved with their data, and the recipe viewer packet.

Textures and the base models are generated by small scripts, so they are easy to change:

```sh
python tools/gen_textures.py         # needs Pillow
python tools/gen_models.py
python tools/gen_test_structures.py
```

## Project layout

```
src/main/java/io/github/cheerslovedani/createpipes/
  logic/        the rules, free of Minecraft classes (unit tested)
  pipe/         PipeType, the items in a pipe (PipeTransport), the ticker
  block/        pipe blocks: connections, shapes, wrench and redstone behaviour
  blockentity/  plain, diamond, extraction and obsidian pipe block entities
  net/          the one packet, and its batching
  menu/         diamond and emerald filter menus
  client/       item rendering, the cog, screens
  datagen/      block states, models and recipes
  registry/     blocks, block entities, menus, creative tab, language
  gametest/     in-game tests
```

Adding a pipe: add it to `PipeType`, give it a material in `PipeRecipes` and `gen_textures.py`, and
put any routing rule in `Routing` with a unit test.

## License and credits

Create Pipes is open source under the [MIT License](LICENSE): code, models and textures.

- **Create** by simibubi and the Creators of Create. Create Pipes is an unofficial addon. Its cog
  is drawn with Create's cogwheel texture, which is loaded from your Create installation and is
  not part of this repository (Create's art is All Rights Reserved).
- **BuildCraft** by SpaceToad and the BuildCraft team, for the pipes this mod is a tribute to. No
  BuildCraft code or art is used; the transport rules were re-implemented from its documented
  behaviour and constants.
