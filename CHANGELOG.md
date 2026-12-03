# Changelog

## 0.5.0

- **Teleport Pipe** (netherite ingot, ender pearls, glass; makes 4). Items come out of another
  teleport pipe on the same channel, at any distance and across dimensions. Channels are private
  to whoever placed the pipe unless made public. Items wait in the sending pipe while there is
  nobody to send to, so nothing is lost and no chunk is force-loaded. Logistics orders and their
  items cross a linked pair as if it were one connection.
- **Gate Pipe.** Gives a redstone signal while items flow, or while the inventory next to it is
  full, empty or holds a chosen item; and holds items back while powered or unpowered. Its own
  signal counts, so one gate can stop a line when a chest is full.
- **Stripes Pipe.** Places the blocks that reach its open end, and on a redstone pulse breaks the
  block in front and sends the drops back down the line. New setting `stripesBreakBlocks`.
- **Pipe Plugs and Pipe Facades.** A plug closes one side of a pipe. A facade is a thin plate
  that looks like any plain block and hides the pipe behind it.
- **Logistics Satellite Pipe.** A second way into a machine: a Crafting Pipe with the same number
  sends its bottom row of inputs there.
- **Logistics Firewall Pipe.** Splits a network: orders, stock and loose items cross only for the
  items it allows.
- **Logistics Chassis Pipe and five module cards** (provider, sink, polymorphic sink, mod sink,
  extractor): one pipe that does several jobs on one inventory.
- **Sink Pipe modes.** Besides its list, a sink can take in more of what its inventory holds, or
  everything from the mods of the items it lists.
- **By-products.** A Crafting Pipe has two more slots for other things each craft leaves behind.
  They are listed and can be ordered.
- **Request screen.** A switch for stock-only orders, and favourites: middle-click to star an
  item; starred items come first and have a view of their own.
- Items that were made to wait in a pipe now pick their way out afresh when they are let go.
- **Ponder scenes** for the teleport, gate, stripes, firewall, satellite and chassis pipes, and
  for plugs and facades.
- Facades of tinted blocks (grass, leaves) take the colour the block would have there.
- Fuel for a furnace is ordered by how long it burns (one coal for eight items), not one piece
  for every item.
- A crafting pipe on a crafter offers what the recipe's ingredients leave behind (empty bottles,
  buckets) as by-products.
- `tools/audit.py` checks that every block and item has its name, tooltip, recipe, loot table,
  textures, README entry and Ponder scene.
- Logistics pipes carry what a machine or hopper pushes into them at an extractor's pace (1 block
  a second) instead of a crawl: a crafter's output used to take five times as long to arrive.
- A schematic no longer carries a teleport pipe's owner: a printed pipe is public, so it cannot
  reach anyone's private channel.
- A stripes pipe asks before placing a block, as it already did before breaking one, so claim and
  protection mods can refuse it.
- Plugs, facades and dye need leave to build: not in adventure mode.
- Sounds of the mod's own, so subtitles read "Teleport Pipe sends" and "Pipe cover fitted".
- Jade shows a teleport pipe's channel and link, and what a gate pipe is doing.
- A facade of a glowing block gives that block's light.
- A pipe looks a second time at an inventory that was not ready when it was placed, such as a
  Tom's Simple Storage Inventory Proxy, and joins it.
- 55 new game tests (210 in all) in five new test classes: one sends items to the Nether, one
  runs a real furnace through a crafting pipe and a satellite.

## 0.4.0

- **Logistics pipes.** Six new pipes turn a set of pipes into a network you can order from. Each
  has its own colour and symbol, lit from within.
  - **Logistics Pipe**: the plain one, made eight at a time from sturdy sheets, glass and an
    electron tube. Every other logistics pipe is made from it. It joins pipes only and reads the
    address of ordered items, so orders take the right turn. Junctions of other pipes do not: an
    order may go astray there.
  - **Logistics Provider Pipe**: offers what is in the inventories next to it.
  - **Logistics Request Pipe**: right-click for a searchable list of everything the network has or can make,
    and order any amount.
  - **Logistics Crafting Pipe**: set what goes into the machine next to it and what comes out. Ordering the
    output orders the inputs, feeds the machine and sends on the result, through as many crafting
    pipes as the recipe chain needs. Tested with a millstone and with a depot under a press.
  - **Logistics Supplier Pipe**: keeps the inventory next to it stocked to set amounts.
  - **Logistics Sink Pipe**: takes in loose items, by filter or as the default for everything else.
- **New screens.** Every screen is redrawn to match its pipes: brass and andesite for the sorting and
  filter pipes, dark graphite with the pipe's own colour and mark for the logistics pipes.
  - The request screen sorts by count, name or mod, shows only stock or only what is made to order,
    searches by mod with `@`, has a scroll bar that can be dragged, and builds an order of several
    kinds of item that is sent in one go.
  - Logistics settings screens show the pipe's status in words, and have a button to clear every slot.
  - The crafting pipe's screen shows the machine it stands against and what that machine does, checks
    the recipe set against the machine's own recipes (heat and fluids included), and offers the
    output for the inputs given.
  - The diamond pipe's rows carry the colour and letter of their side; right-click a plate to clear the row.
  - The emerald pipe's three modes are buttons side by side, with a line saying what the chosen one does.
- **New pipe art.** Each material has its own look (plank seams, rivets, facets, flecks), and every
  arm ends in a raised coupling.
- **Status lamps** on every logistics pipe: dark when it is on its own, green when joined to a
  network, running lights while it works, blinking red when something is wrong. Engineer's Goggles
  name the fault.
- **Precision Logistics Booster Pipe**: the new top tier of the booster. Joined to a logistics
  network and turned at 128 RPM or more, it makes every logistics pipe on the network send items on
  at up to 6 blocks a second.
- **Wireless Requester**: opens the list of the Logistics Request Pipe it is tuned to from anywhere the pipe
  is loaded.
- Two new Ponder scenes for ordering and crafting.
- Create's packages work through plain pipes as before, now covered by tests: packagers,
  postboxes, frogports, stock tickers and Package Filters in diamond pipes.

## 0.3.0

- **Extraction tiers.** Wooden and emerald pipes now pull one item every five seconds at any speed
  and always launch items at 1 block a second. Andesite, Brass and Precision versions pull 0.8, 3.2
  and up to 25.6 items a second; each needs a minimum speed and more stress, and the precision one
  has a value box for its rate. This replaces the old rule, where rotation speed set both how much
  was pulled and how fast it left.
- **Booster pipe.** A small shaft-driven gearbox round the pipe throws items along it at a speed set
  by rotation, or back the way they came when turned the other way. Andesite and Brass versions gain
  from faster rotation, up to 6 blocks a second.
- **Gold pipes are gone**: the booster pipe is the golden one now, made with golden sheets. Gold pipes
  in existing worlds become booster pipes.
- **Copper pipe.** An open pipe: Mechanical Arms can drop items into it and pick passing items out of it.
- **More of Create works with pipes**: Smart Observers and Display Links see the items inside, Threshold
  Switches read how full a pipe is, the Clipboard copies diamond and emerald filters, and schematics
  ask for the right tier item and keep filters.
- **The wooden pipe is now called the Extractor Pipe** (its id is still `wooden_pipe`). It pulls even
  with nothing connected behind it: the items come out of its open end.
- A full inventory sends items back down the pipe instead of spilling them.
- Items leaving an open pipe end come out straight, not through the side.
- **Recipes that use Create.** Every tier is its own item: andesite at the crafting table with andesite
  alloy and a large cogwheel, brass with a Deployer and a brass sheet, precision with Mechanical
  Crafters, a precision mechanism and an electron tube.
- **Ponder scenes** for every pipe.
- Fixed: an extraction pipe left running in front of an empty inventory saved up energy and pulled a
  large burst when items arrived.

## 0.2.0

- Create's List, Attribute and Package Filters can be placed in diamond and emerald pipe filter slots.
- JEI: drag items from the item list into filter slots.
- Jade: shows how many items a pipe is carrying.
- Inventory Profiles Next and Mouse Tweaks no longer touch filter slots (the sort key could scramble them).
- Carry On cannot pick up powered pipes.
- Tests against Create's vaults, depots and chutes.

## 0.1.2

- Fixed: on clients, an item entering an inventory stayed visible at the end of the pipe for up to a second.
- Checked on a dedicated server with two players, with Sodium, Iris and shaders, and alongside a 100-mod pack.
- New soak test: a closed loop running for twenty minutes of game time.

## 0.1.1

- Wooden and emerald pipes no longer pull items when nothing is attached behind them.
- New server setting `bounceWhenBlocked` (off by default).
- Empty stacks can no longer enter or be saved in a pipe.
- Many more in-game tests, including randomised networks that check no item is ever lost or duplicated.

## 0.1.0

First version, for Minecraft 1.21.1, NeoForge and Create 6.0.10.

- Fourteen item pipes: wooden, emerald, obsidian, cobblestone, stone, sandstone, quartz, gold,
  iron, diamond, clay, void, lapis and daizuli.
- Wooden, emerald and obsidian pipes are driven by rotational force through a cog.
- Filter screens for diamond and emerald pipes.
- Engineer's Goggles information, item tooltips, F3 line.
- Server and client configuration.
