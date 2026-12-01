# Changelog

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
