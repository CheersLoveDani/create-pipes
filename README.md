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

![An extractor pipe pulling items out of a barrel, its cog driven by a Create cogwheel](docs/images/wooden_pipe.png)

Create Pipes adds the classic thin item pipes to Create: items you can watch travel through
glass-windowed pipes, sorted, painted, sped up and delivered. Extraction is powered the Create way:
extractor pipes carry a cog that meshes with any cogwheel, and the faster it turns, the more they
pull and the faster the items fly.

- **17 pipes** with BuildCraft's rules for connecting, routing and item speed, and **9 logistics pipes**
  that turn them into a network you can order from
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
- [Logistics pipes](#logistics-pipes)
- [Works with](#works-with)
- [Differences from BuildCraft](#differences-from-buildcraft)
- [Configuration](#configuration)
- [Performance](#performance)
- [Installing](#installing)
- [Building and testing](#building-and-testing)
- [Project layout](#project-layout)
- [License and credits](#license-and-credits)

## The pipes

Every recipe is one row, `material, glass, material`, and makes **8 pipes**. The extractor, emerald
and obsidian pipes also take a Create cogwheel above the glass. The booster pipe and the better
tiers of powered pipes have their own recipes, see [Rotation](#rotation).

Pipes show what they are made of, and a coupling marks where each joins the next.

![The plain pipes in a row](docs/images/pipes_lineup.png)

The sorting pipe's screen has one row per side, in the colour of that side of the pipe; the
filtered extractor shows its three modes side by side.

![The diamond pipe's screen](docs/images/diamond_screen.png) ![The emerald pipe's screen](docs/images/emerald_screen.png)

| Pipe | Material | What it does |
|---|---|---|
| **Extractor** ⚙ | Planks | Pulls items out of the inventory at its banded end. Needs rotation. Comes in four tiers. |
| **Emerald** ⚙ | Emerald | An extractor pipe with a 9-slot filter: whitelist, blacklist or round robin. |
| **Obsidian** ⚙ | Obsidian | Sucks up dropped items at its open mouth; rotation extends its reach to 4 blocks. |
| **Cobblestone** | Cobblestone | The basic pipe. Items slow down quickly. |
| **Stone** | Stone | Items slow down half as quickly. |
| **Quartz** | Quartz block | Items slow down a quarter as quickly. |
| **Booster** ⚙ | Golden sheets, shafts, pipe | Throws items onward (or back) at a speed set by rotation. Comes in four tiers; the top one speeds up a whole logistics network. |
| **Sandstone** | Sandstone | Connects to pipes only, never to inventories. |
| **Copper** | Copper sheet | Open pipe: Mechanical Arms can drop items in and pick passing items out. Otherwise a plain pipe. |
| **Iron** | Iron ingot | One output side. A wrench or a redstone pulse moves it. |
| **Diamond** | Diamond | Sorts items with a filter row for each side. |
| **Clay** | Clay block | Fills adjacent inventories before passing items on. |
| **Void** | Black dye + redstone | Destroys everything that reaches it. |
| **Lapis** | Lapis block | Paints passing items with its colour. |
| **Daizuli** | Lapis block + diamond | Sends items painted in its colour out of one side, all others elsewhere. |

| **Stripes** | Yellow dye + piston | The working end of a line: places the blocks that reach it, and breaks the block in front on a redstone pulse. |
| **Gate** | Redstone torch + comparator | Gives a redstone signal for what happens in it, and holds items back on a signal. |
| **Teleport** | Netherite ingot, ender pearls, glass | Items come out of another teleport pipe on the same channel, at any distance. Makes 4. |

⚙ = needs rotational force. The logistics pipes have [their own section](#logistics-pipes).

### Teleport, gate and stripes pipes

![The teleport pipe's screen](docs/images/teleport_screen.png) ![The gate pipe's screen](docs/images/gate_screen.png)

**Teleport pipe.** Right-click to set a channel from 0 to 9999 (click or scroll for 1, Shift for 10,
Ctrl for 100). What enters one teleport pipe comes out of another on the same channel, however
far away and in whatever dimension, as long as that pipe is loaded. With several receivers, items
take turns. With none, or with the far chunk unloaded, items wait inside the sending pipe: nothing
is lost and no chunk is kept loaded. Each pipe sends, receives or does both.

A channel is **private** to whoever placed the pipe, so two players can both use channel 7.
Switch a pipe to **public** and it joins everyone's public pipes on that number. Only the owner
(or an operator) can change a private pipe. A logistics network treats a linked pair as one
connection: stock on the far side shows up in a Request Pipe's list, and orders and their items
cross by themselves (within one dimension).

**Gate pipe.** Two rows of choices. *Redstone signal while*: items are flowing through, or the
inventory next to it is full, is empty, or holds a chosen item. *Hold items*: never, while powered,
or while unpowered; held items wait inside the pipe. The gate's own signal counts as power, so a
gate set to *Full* and *Powered* stops its line when the chest fills up and starts it again when
there is room.

**Stripes pipe.** At the open end of a line it places each block item that arrives in front of
itself, one block per stack, and sends the rest of the stack back. Items that are not blocks drop
out in front. A redstone pulse makes it break the block in front and send the drops back down the
line (never bedrock, liquids or blocks with contents; `stripesBreakBlocks` turns breaking off).
It joins pipes only, and in the middle of a line it is an ordinary pipe.

### Plugs and facades

![A plug in a pipe and facades on two others](docs/images/covers.png)

- **Pipe Plug** (andesite alloy over planks, makes 8): right-click a side or an arm of a pipe and
  that side joins nothing any more, neither pipe nor inventory. Use it to run two lines side by
  side or to keep a pipe out of a chest it passes.
- **Pipe Facade** (paper, andesite alloy, paper, makes 6): right-click any plain, whole block and
  the stack takes its look. Right-click a side of a pipe to fit one: a thin plate of that block
  that hides the pipe from that side. Facades do not stop the pipe joining anything.

Sneak-right-click with an empty hand takes a plug or facade off again. Both drop when the pipe is
broken. Geared pipes (extractor, emerald, obsidian, booster) take neither.

### Which pipes connect

Pipes connect to each other and to anything that holds items, with these exceptions:

- **Cobblestone, stone and quartz** pipes do not connect to each other, so lines can run side by
  side without mixing.
- **Extractor and emerald** pipes do not connect to each other.
- **Obsidian** pipes do not connect to each other.
- **Sandstone and void** pipes ignore inventories.

## Getting started

1. Place a **extractor pipe** against a chest. Its banded end faces the chest.
2. Continue the line from its other end with any transport pipe, and end it at another inventory.
3. Put a **cogwheel** next to the extractor pipe's cog and turn it (water wheel, windmill, anything).

Items start flowing. Hold a **wrench** to adjust things:

| Pipe | Wrench | Other |
|---|---|---|
| Extractor, emerald, obsidian | Swap the working end | |
| Iron | Choose the output (click an arm), or step to the next | Redstone pulse steps to the next |
| Daizuli | Choose the output | Right-click with a dye to set the colour |
| Lapis | Next colour | Right-click with a dye to set the colour |
| Diamond, emerald | | Right-click to open the filter |
| Any pipe | Sneak + wrench picks it up | |

**Engineer's Goggles** show what a pipe holds and, for powered pipes, how fast they work at the
current speed. The **F3** screen shows how many pipes around you are carrying items.

## How items move

The rules are BuildCraft 7.1's, read from its source code.

- **Speed** is between 0.2 and 3 blocks per second (up to 6 from a brass booster). Each time an item enters a pipe it loses
  speed: 0.2 blocks/s in most pipes, 0.1 in stone, 0.05 in quartz, lapis and daizuli. A **booster**
  pipe sets it from its rotation. So: quartz for long runs, a booster pipe every so often to stay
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

Extractor, emerald and obsidian pipes carry a small cogwheel: put it beside another small cogwheel or
diagonal to a large one. A booster pipe has no cog: a shaft runs through its box and out of both
sides, so drive it with a shaft.

### Extraction tiers

An extractor or emerald pipe pulls at a **fixed rate** once it turns fast enough for its tier; turning
it faster changes nothing. Items always leave at 1 block a second; a booster pipe is what makes a
line fast. Every tier is its own item, crafted from the one below it.

| Pipe | Made from | Needs | Pulls | Stress |
|---|---|---|---|---|
| Extractor Pipe / Emerald Pipe | planks or emerald, glass, cogwheel | any rotation | 0.2 items/s | 1 SU/RPM |
| Andesite Extractor Pipe / Andesite Emerald Pipe | the basic pipe + andesite alloy + large cogwheel (crafting table) | 32 RPM | 0.8 items/s | 2 SU/RPM |
| Brass Extractor Pipe / Brass Emerald Pipe | a **Deployer** applies a brass sheet to the andesite pipe | 64 RPM | 3.2 items/s | 4 SU/RPM |
| Precision Extractor Pipe / Precision Emerald Pipe | **Mechanical Crafters**: brass pipe, precision mechanism, electron tube, two brass sheets | 128 RPM | 1.6 to 25.6 items/s | 0.5 to 8 SU/RPM |

- Below its minimum speed a tier does nothing. Goggles say so.
- Stress is per RPM, so run a pipe at its minimum speed: faster only costs more.
- The precision tier has a value box on the pipe for its multiplier (x1 to x16). Stress follows it.
- A pipe that sits idle does not save up: when items arrive it carries on at its normal pace.
- All tiers are the same block, so a broken pipe drops the item of its tier.

### Booster pipe

A straight pipe through a small gearbox, with a shaft across it. While the shaft turns, every item
that enters is thrown along the pipe at a speed set by the rotation, never slower than it already
was. Turning the other way throws items back the way they came, so it also works as a one-way
gate. Standing still, or below its minimum speed, it is a plain pipe.

| Pipe | Made from | Works from | Gains up to | Fastest throw | Stress |
|---|---|---|---|---|---|
| Booster Pipe | cobblestone pipe, two golden sheets, two shafts (makes 2) | any speed | 64 RPM | 1.5 blocks/s | 1 SU/RPM |
| Andesite Booster Pipe | booster + andesite alloy + large cogwheel | 32 RPM | 128 RPM | 3 blocks/s | 2 SU/RPM |
| Brass Booster Pipe | a **Deployer** applies a brass sheet to the andesite booster | 64 RPM | 256 RPM | 6 blocks/s | 4 SU/RPM |
| Precision Logistics Booster Pipe | **Mechanical Crafters**: brass booster, electron tube, brass sheets, precision mechanism | 128 RPM | 256 RPM | 6 blocks/s, for every logistics pipe joined to it | 8 SU/RPM |

## Logistics pipes

Six dark, lit pipes turn a set of pipes into a network you can order from. They are the dear end
of the mod and the step up from plain pipes.

![A logistics network: storage, a millstone and a press on a trunk of logistics pipes](docs/images/logistics_network.png)

Each kind has its own colour and its own symbol on every closed face, and both glow in the dark.

![One of each logistics pipe](docs/images/logistics_pipes.png)

![The same pipes at night](docs/images/logistics_glow.png)

| Pipe | Colour, symbol | Made from | What it does |
|---|---|---|---|
| **Logistics Pipe** | white, node | Electron tube over `sturdy sheet, glass, sturdy sheet`, makes **8** | The plain one. Joins pipes only and knows the way: put one at every junction. |
| **Logistics Provider Pipe** | cyan, arrow | `brass sheet, Logistics Pipe, electron tube` | Offers everything in the inventories next to it. |
| **Logistics Request Pipe** | orange, target | `brass sheet, Logistics Pipe, precision mechanism` | Where you order. Right-click for the list of everything the network has or can make. |
| **Logistics Sink Pipe** | pink, funnel | `brass sheet, Logistics Pipe, brass funnel` | Takes in loose items that match its filters. With no filters it takes whatever nobody else wants. |
| **Logistics Supplier Pipe** | yellow, plus | `brass sheet, Logistics Pipe, precision mechanism` | Keeps the inventory next to it stocked: set items and amounts, it orders what runs low. |
| **Logistics Crafting Pipe** | violet, grid | `brass sheet, Logistics Pipe, Mechanical Crafter` | Teaches the network a recipe for the machine next to it. |

**Ordering.** Put a Logistics Provider Pipe on your storage and a Logistics Request Pipe anywhere on the same pipes.
Right-click the Logistics Request Pipe, pick an item and an amount, press Request. The items are taken out
and travel **addressed** to the pipe that asked. They land in the inventory next to the Logistics Request
Pipe, or drop out of it if there is none. Right-clicking the pipe with an item in hand orders a stack
of that item at once.

![The request screen](docs/images/request_screen.png)

The list can be searched (`@create` finds by mod), sorted by count, name or mod, and narrowed to what
is in stock or what is made to order. Clicking items builds an **order** of up to nine kinds below
the list: one per click, a stack with Shift, ten with Ctrl, right-click for one fewer. Scroll over a
line of the order to change its amount, then press Request or Enter to send it all at once. A
violet corner marks items that can be made as well as taken from stock.

Sink, supplier and crafting pipes open a settings screen in the colour of the pipe, with a strip
that says in words what the pipe's lamps show.

![The crafting pipe's settings](docs/images/crafting_screen.png)

A crafting pipe knows the machine it stands against. The line under the title shows the machine and
what it does there (a basin under a mixer mixes, under a press it compacts), and checks what you set
against that machine's recipes: whether the inputs make the output, whether the recipe needs a lit
Blaze Burner or a fluid as well. Set only the inputs and the output slot shows what the machine would
make of them; click it to take that as the output. Furnaces, the crafter, basins, depots under a
press or spout, millstones, saws, crushing wheels and item drains are recognised. Next to anything
else the recipe is set by hand, as before.

**Junctions need a logistics pipe.** Only logistics pipes read addresses. Along a line any pipe will
do, but at a junction of any other pipe an ordered item picks a side at random like everything
else, and may end up in the wrong chest. Put a plain Logistics Pipe (or any other logistics pipe) at
every junction and orders always take the right turn. An item that did go astray keeps its address
and is sent back by the next logistics pipe it meets.

**Lamps.** Every logistics pipe has small lamps on its frame:

![Lamps: dark on its own, green when joined, red when something is wrong](docs/images/logistics_lamps.png)

| Lamps | Meaning |
|---|---|
| dark | No other logistics pipe is joined to it. |
| steady green | Part of a network, nothing to do. |
| running white | Items on the way, or an order being worked on. |
| blinking red | Something is wrong. Engineer's Goggles say what: no inventory next to it, no recipe set, a full sink, a supplier that cannot get its stock, a machine that makes nothing, or an order that could not be met. |

**Precision Logistics Booster Pipe.** The precision tier of the booster pipe (Mechanical Crafters:
brass booster, electron tube, brass sheets, precision mechanism). Join it anywhere to a logistics
network, a stub off the side is enough, and turn its shaft at 128 RPM or more: every logistics pipe
on that network then sends items on at its speed, up to 6 blocks a second at 256 RPM, for 8 SU per
RPM. Unlike the other boosters it lets items through both ways.

![Items on their way through a boosted network, lamps running](docs/images/logistics_flow.png)

**Wireless Requester.** A handheld (transmitter, brass sheets, Logistics Request Pipe, precision mechanism).
Right-click a Logistics Request Pipe to tune it; after that, using it anywhere in the same dimension opens
that pipe's list, as long as the pipe is loaded. Orders still arrive at the pipe.

**Making things to order.** Put a Logistics Crafting Pipe against a machine (anything that takes items in and
lets them be taken out; tested with a millstone and with a depot under a press) and tell it
what goes in and what comes out; the mouse wheel over a slot sets the amount. From then on the
output shows up in every Logistics Request Pipe's list as *made to order*. Ordering it makes the Crafting
Pipe order its inputs, feed the machine and send on the result. An input that another Crafting
Pipe makes is ordered from that one in turn, as many steps deep as it takes. If anything along the
chain is lacking, nothing moves and you are told what was missing.

- Finished output already lying in the machine is used before anything new is made.
- By-products (the seeds a millstone gives with flour) are taken out and treated as loose items,
  unless someone ordered them, see [More logistics pipes](#more-logistics-pipes).
- A line that ends somewhere else works too: if the result comes back into the network loose,
  say off the end of a belt through a funnel, it is sent to whoever ordered it.
- Breaking a Logistics Crafting Pipe drops what it was holding for its machine and forgets its open orders.

**Loose items.** Anything without an address that reaches a logistics pipe is sent to a Logistics Sink Pipe:
first one whose filters name it, else one without filters. Sinks with no room are passed over. This
is how items coming in from belts, funnels or extractor pipes find a home, and where an order goes
that does not fit where it was sent. With no sink, loose items behave as in any other pipe.

### More logistics pipes

![The new logistics pipes](docs/images/new_pipes.png)

**Stock only.** The grid button beside *Request* on the request screen switches crafting off: an
order is then met from stock or not at all. **Favourites.** Middle-click an item in the list to
star it. Starred items come first in every sort order, and the *Stars* view shows only them. The
stars are kept on your computer (`config/createpipes-favourites.txt`), so they follow you to
every world.

**By-products.** The two slots under a Crafting Pipe's output name other things each craft leaves
behind (the seeds with the flour). They appear in the request list and can be ordered; ordering
one runs the machine and the main output waits there for its next order. A by-product nobody
ordered still leaves as a loose item. The *offer* in the output slot fills them in for Create
recipes that always give more than one thing, and for crafter recipes whose ingredients leave
something behind (honey bottles give sugar and the empty bottles).

**Logistics Satellite Pipe** (brass sheet, Logistics Pipe, transmitter). A second way in. Give it
a number, give a Crafting Pipe the same number with its **#** button, and that pipe's bottom row
of inputs is delivered to the satellite instead. A furnace is the usual case: the Crafting Pipe
sits under it, where fuel goes in and ingots come out, and the satellite on top puts the ore in.

**Logistics Firewall Pipe** (brass sheet, Logistics Pipe, iron bars). Splits a network. Orders,
stock lists and loose items cross it only for the items it lists (*Allow*), or for everything but
those (*Block*). It joins pipes only.

![The chassis pipe's screen](docs/images/chassis_screen.png)

**Logistics Chassis Pipe** (brass sheet, Logistics Pipe, brass casing). One pipe that does several
jobs on one inventory, set by up to four **module cards** (brass sheet, paper and one more part):

| Module | Extra part | What it makes the chassis do |
|---|---|---|
| **Provider Module** | Electron tube | Offer what is in the inventory, like a Provider Pipe. |
| **Sink Module** | Brass funnel | Take in loose items it lists, or anything if it lists nothing. |
| **Polymorphic Sink Module** | Brass funnel, comparator | Take in more of whatever the inventory already holds. |
| **Mod Sink Module** | Brass funnel, book | Take in anything from the same mods as the items it lists. |
| **Extractor Module** | Electron tube, hopper | Push out whatever another pipe on the network has a place for. |

The **Logistics Sink Pipe** has the same three ways of choosing built in: its button cycles
*Listed*, *Contents* and *By mod*.

Create's own packages, packagers, frogports and stock tickers are untouched and still work with
every pipe, see the next section.

## With the rest of Create

| Create block | What happens |
|---|---|
| Chests, barrels, vaults, depots, basins, millstones, saws, crushing wheels, deployers, crafters, chutes, item drains, packagers, toolboxes, portable storage interfaces | Pipes connect and deliver into them; extractor and emerald pipes pull out of them. |
| Belts | A pipe pointing at a belt drops items onto it; an extraction pipe takes items off it. |
| Funnels | A funnel placed on a pipe puts items into it. Funnels cannot take items out of pipes. |
| Mechanical Arm | Works with **copper pipes only**: as an output it drops items in, as an input it picks out items passing through. |
| Smart Observer | Pointed at a pipe, it pulses when an item matching its filter is inside. |
| Threshold Switch | Pointed at a pipe, it reads how many stacks are inside (out of the pipe's limit, 64 by default). |
| Display Link | "Combine Item Names" shows what the pipe is carrying. |
| Clipboard | Copies the filters of a diamond or emerald pipe to another one. |
| Schematicannon | Asks for the right tier item and prints filters and settings, never the items inside. |
| Wrench, goggles | Wrench swaps ends, picks the iron output or picks the pipe up (sneaking); goggles show contents and rates. |
| Blaze Burner, Mechanical Press, Mixer, Spout | No connection, as with Create's own funnels and chutes: use a depot, belt or basin. |
| Encased Fan | Does not process items inside pipes. |
| Contraptions | Pipes cannot be pushed or carried by contraptions. |

Worlds from before 0.3.0: gold pipes turn into booster pipes.

## Works with

Pipes talk to other blocks through NeoForge's standard item handler, so anything that holds items
works as a source or destination: vanilla containers, Create's vaults, depots, basins and chutes,
Sophisticated Storage, Storage Drawers and so on. Beyond that:

| Mod | What you get |
|---|---|
| **Create** | Wrench, Engineer's Goggles, stress values and tooltips. **Filter items work in pipe filters**: put a List, Attribute or Package Filter in a diamond or emerald pipe slot and it matches whatever that filter matches. Pipes keep their items when moved by a contraption. |
| **JEI** | Drag an item from the item list straight into a filter slot. Recipes show up as normal crafting recipes. |
| **Jade** | Looking at a pipe shows how many items it is carrying, a teleport pipe's channel and a gate pipe's state. |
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
- **Full inventories send items back** instead of spilling them.
- **Extraction is paced by tier, not by energy.** Items always launch at 1 block a second.
- **Emerald pipes** cost the same energy per item as extractor pipes, and filters can be in any slot.
- **Diamond pipes** pick at random among several matching sides instead of alternating.
- **Gates are a pipe, not a part fitted to one:** the Gate Pipe gives and takes redstone signals;
  there are no wires or logic gates. Facades are thin plates on single sides.
- **Not included:** fluid and power pipes (Create has pipes and shafts), emzuli pipes and pipe
  painting.

## Configuration

`serverconfig/createpipes-server.toml` in the world folder:

| Setting | Default | Meaning |
|---|---|---|
| `speedMultiplier` | 1.0 | Multiplies item speed in every pipe. |
| `maxStacksPerPipe` | 64 | Stacks one pipe holds before refusing more. |
| `stripesBreakBlocks` | true | Whether a stripes pipe breaks the block in front of it on a redstone pulse. |
| `bounceWhenBlocked` | false | If true, an item with no way forward turns back once before it drops, so a backed-up line returns items to their source instead of spilling them. |
| `energyPerRpm` | 0.125 | Energy an obsidian pipe gains per tick per RPM (10 energy per item and block of reach). |
| `obsidianRange` | 4 | Reach of a powered obsidian pipe, in blocks. |
| `stressImpact` | 1.0 | Multiplies the stress impact of every powered pipe. |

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
  logistics/    routes through pipe networks, orders and the crafting planner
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
