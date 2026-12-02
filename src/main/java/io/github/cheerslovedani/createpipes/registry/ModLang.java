package io.github.cheerslovedani.createpipes.registry;

import com.simibubi.create.foundation.data.CreateRegistrate;

import io.github.cheerslovedani.createpipes.CreatePipes;
import io.github.cheerslovedani.createpipes.pipe.PipeType;

/**
 * English text that is not a block name. Data generation writes it to {@code en_us.json}.
 * Tooltips use Create's format: {@code _underscores_} highlight, and each "condition" line is
 * followed by a "behaviour" line.
 */
public final class ModLang {
    private static final CreateRegistrate REGISTRATE = CreatePipes.registrate();

    private ModLang() {
    }

    public static void register() {
        // Ponder text is collected from the scenes themselves, which only exist on the client.
        REGISTRATE.addDataGenerator(com.tterrag.registrate.providers.ProviderType.LANG, provider -> PonderText.provide(provider::add));
        add("itemGroup.createpipes", "Create Pipes");

        add("createpipes.goggles.pipe_contents", "Pipe Contents:");
        add("createpipes.goggles.items", "%1$s items");
        add("createpipes.goggles.speed", "up to %1$s blocks/s");
        add("createpipes.jade.contents", "Carrying %1$s items in %2$s stacks");
        add("config.jade.plugin_createpipes.pipe_contents", "Pipe contents");
        add("createpipes.goggles.extraction", "Extraction:");
        add("createpipes.goggles.extraction_rate", "%1$s items/s");
        add("createpipes.goggles.too_slow", "needs at least %1$s RPM");
        add("createpipes.goggles.logistics", "Logistics:");
        add("createpipes.goggles.status.off", "Not linked: no other logistics pipe on these pipes");
        add("createpipes.goggles.status.linked", "Linked");
        add("createpipes.goggles.status.active", "Working");
        add("createpipes.goggles.status.fault", "Fault");
        add("createpipes.goggles.fault.no_inventory", "No inventory next to it");
        add("createpipes.goggles.fault.no_recipe", "No recipe set");
        add("createpipes.goggles.fault.stalled", "Its machine is making nothing");
        add("createpipes.goggles.fault.short", "Cannot get what it should keep in stock");
        add("createpipes.goggles.fault.full", "The inventory is full");
        add("createpipes.goggles.fault.unmet", "The last order could not be met");
        add("createpipes.goggles.boosted", "Boosted to %1$s blocks/s");
        add("createpipes.goggles.booster_network", "every logistics pipe joined to it sends at %1$s blocks/s");
        add("createpipes.request.sent", "Ordered %1$s x %2$s");
        add("createpipes.request.missing", "Missing: %1$s");
        add("createpipes.request.empty", "Nothing in this network yet");
        add("createpipes.requester.tuned", "Tuned to the Logistics Request Pipe at %1$s, %2$s, %3$s");
        add("createpipes.requester.untuned", "R-Click a Logistics Request Pipe to tune");
        add("createpipes.requester.unreachable", "The Logistics Request Pipe is gone or too far away to be loaded");
        add("createpipes.gui.request.title", "Request Items");
        add("createpipes.gui.request.search", "Search...");
        add("createpipes.gui.request.amount", "Amount");
        add("createpipes.gui.request.button", "Request");
        add("createpipes.gui.request.hint", "Click items to order. Enter sends.");
        add("createpipes.gui.request.kinds", "%1$s kinds");
        add("createpipes.gui.request.clear", "Clear");
        add("createpipes.gui.request.order", "Order");
        add("createpipes.gui.request.items", "%1$s items");
        add("createpipes.gui.request.order_hint", "Click items above to add them");
        add("createpipes.gui.request.order_full", "The order holds nine kinds at most");
        add("createpipes.gui.request.no_match", "Nothing matches");
        add("createpipes.gui.request.ordering", "Ordering %1$s");
        add("createpipes.gui.request.line_hint", "Scroll: amount. Right-click: remove.");
        add("createpipes.gui.request.click_hint", "Click: +1. Shift: a stack. Ctrl: +10.");
        add("createpipes.gui.request.click_hint2", "Right-click: one fewer.");
        add("createpipes.gui.request.sort.amount", "Count");
        add("createpipes.gui.request.sort.name", "A-Z");
        add("createpipes.gui.request.sort.mod", "Mod");
        add("createpipes.gui.request.sort.amount.tooltip", "Sorted by how many there are");
        add("createpipes.gui.request.sort.name.tooltip", "Sorted by name");
        add("createpipes.gui.request.sort.mod.tooltip", "Sorted by mod, then name");
        add("createpipes.gui.request.view.all", "All");
        add("createpipes.gui.request.view.stock", "Stock");
        add("createpipes.gui.request.view.craftable", "Made");
        add("createpipes.gui.request.view.all.tooltip", "Showing everything");
        add("createpipes.gui.request.view.stock.tooltip", "Showing only what is in stock");
        add("createpipes.gui.request.view.craftable.tooltip", "Showing only what can be made to order");
        add("createpipes.gui.status.off", "Not linked");
        add("createpipes.gui.status.linked", "Linked");
        add("createpipes.gui.status.active", "Working");
        add("createpipes.gui.status.fault", "Fault");
        add("createpipes.gui.clear_filters", "Clear all slots");
        add("createpipes.gui.sink_default", "Empty: takes anything");
        add("createpipes.gui.side.clear", "Right-click: clear this row");
        add("createpipes.gui.diamond.unlisted", "Empty row: anything not listed on another side may leave here");
        add("createpipes.gui.request.in_stock", "%1$s in stock");
        add("createpipes.gui.request.craftable", "Made to order");
        add("createpipes.gui.scroll_amount", "Scroll: amount");
        add("createpipes.gui.process.crafting", "Crafting");
        add("createpipes.gui.process.smelting", "Smelting");
        add("createpipes.gui.process.blasting", "Blasting");
        add("createpipes.gui.process.smoking", "Smoking");
        add("createpipes.gui.process.mixing", "Mixing");
        add("createpipes.gui.process.compacting", "Compacting");
        add("createpipes.gui.process.pressing", "Pressing");
        add("createpipes.gui.process.milling", "Milling");
        add("createpipes.gui.process.crushing", "Crushing");
        add("createpipes.gui.process.cutting", "Cutting");
        add("createpipes.gui.process.filling", "Filling");
        add("createpipes.gui.process.emptying", "Draining");
        add("createpipes.gui.machine.none", "No machine");
        add("createpipes.gui.machine.none.hint", "Place one beside it");
        add("createpipes.gui.machine.other", "Set the recipe by hand");
        add("createpipes.gui.machine.on", "on a %1$s");
        add("createpipes.gui.machine.inputs", "Set what goes in");
        add("createpipes.gui.machine.no_recipe", "No such recipe here");
        add("createpipes.gui.machine.makes", "Makes %1$s");
        add("createpipes.gui.machine.makes_other", "This makes %1$s");
        add("createpipes.gui.machine.ok", "Recipe checks out");
        add("createpipes.gui.machine.fluid", "Also needs %1$s");
        add("createpipes.gui.machine.heat.heated", "Needs a lit burner below");
        add("createpipes.gui.machine.heat.superheated", "Needs superheating");
        add("createpipes.gui.machine.burner.none", "No heat below");
        add("createpipes.gui.machine.burner.smouldering", "Burner below is not lit");
        add("createpipes.gui.machine.burner.fading", "Heated");
        add("createpipes.gui.machine.burner.kindled", "Heated");
        add("createpipes.gui.machine.burner.seething", "Superheated");
        add("createpipes.gui.machine.set_output", "Click to set as the output");
        add("item.createpipes.wireless_requester.tooltip.summary", "Opens a _Logistics Request Pipe's_ list from anywhere, as long as the pipe is loaded. Orders still arrive at the pipe.");
        add("item.createpipes.wireless_requester.tooltip.condition1", "When R-Clicked on a Logistics Request Pipe");
        add("item.createpipes.wireless_requester.tooltip.behaviour1", "_Tunes_ it to that pipe.");
        add("createpipes.gui.threshold_stacks", "%1$s Stacks");
        add("createpipes.goggles.at_limit", "gains nothing above %1$s RPM");
        add("createpipes.goggles.booster", "Booster:");
        add("createpipes.goggles.booster_throw", "throws items %1$s at %2$s blocks/s");
        add("createpipes.gui.multiplier", "Extraction Multiplier");
        add("createpipes.goggles.vacuum", "Vacuum:");
        add("createpipes.goggles.vacuum_reach", "reach %1$s blocks");

        add("createpipes.gui.mode.whitelist", "Whitelist");
        add("createpipes.gui.mode.blacklist", "Blacklist");
        add("createpipes.gui.mode.round_robin", "Round Robin");
        add("createpipes.gui.mode.whitelist.description", "Pulls only the listed items");
        add("createpipes.gui.mode.blacklist.description", "Pulls everything except the listed items");
        add("createpipes.gui.mode.round_robin.description", "Pulls one of each listed item in turn");
        add("createpipes.gui.side.down", "Down");
        add("createpipes.gui.side.up", "Up");
        add("createpipes.gui.side.north", "North");
        add("createpipes.gui.side.south", "South");
        add("createpipes.gui.side.west", "West");
        add("createpipes.gui.side.east", "East");
        add("createpipes.gui.side.hint", "Items listed in this row leave through the %1$s side");

        tierTooltips();
        tooltip(PipeType.WOODEN, "Pulls items out of the inventory at its _banded end_ and sends them down the line.",
                "When Powered by Rotation",
                "Pulls _one item every five seconds_ at any speed. _Andesite_, _Brass_ and _Precision_ versions pull more. Items always leave slowly; use a _Booster Pipe_ to speed them up. A _Wrench_ swaps ends.");
        tooltip(PipeType.EMERALD, "A wooden pipe with a _filter_. Pulls only what you allow.",
                "When R-Clicked",
                "Opens the filter. Choose _whitelist_, _blacklist_ or _round robin_, which takes one of each listed item in turn.");
        tooltip(PipeType.OBSIDIAN, "Sucks _dropped items_ into the pipe line through its open mouth.",
                "When Powered by Rotation",
                "Reaches up to _four blocks_ in front of the mouth. Without rotation it only takes items lying right at it.");
        tooltip(PipeType.COBBLESTONE, "The basic pipe. Items lose speed quickly here.",
                "Connections",
                "Does not connect to _stone_ or _quartz_ pipes, so lines can run side by side.");
        tooltip(PipeType.STONE, "Items lose speed _half_ as quickly as in cobblestone pipes.",
                "Connections",
                "Does not connect to _cobblestone_ or _quartz_ pipes.");
        tooltip(PipeType.SANDSTONE, "Connects to _pipes only_, never to inventories or machines.",
                "Use",
                "Run a line past chests and machines without it feeding them.");
        tooltip(PipeType.QUARTZ, "The smoothest pipe: items lose speed a _quarter_ as quickly as in cobblestone.",
                "Connections",
                "Does not connect to _cobblestone_ or _stone_ pipes.");
        tooltip(PipeType.COPPER, "An _open_ pipe. The only one _Mechanical Arms_ can reach into.",
                "When Targeted by a Mechanical Arm",
                "As an output the arm _drops items in_; as an input it _picks out_ items passing through.");
        tooltip(PipeType.LOGISTICS, "The plain logistics pipe. Joins _pipes only_ and _knows the way_: ordered items always take the right turn here.",
                "Use",
                "Put one at _every junction_ of a logistics network. At a junction of any other pipe, ordered items pick a side at random like everything else.");
        tooltip(PipeType.PROVIDER, "Offers everything in the _inventories next to it_ to the pipes it is joined to.",
                "When Something is Ordered",
                "Takes the items out and sends them, _addressed_, straight to where they were ordered. Addressed items find their own way at every junction.");
        tooltip(PipeType.REQUEST, "Orders items from the _Provider_ and _Logistics Crafting Pipes_ it is joined to. What arrives goes into the inventory next to it.",
                "When R-Clicked",
                "Opens the list of everything the network _has or can make_. With an _item_ in hand: orders a stack of it at once.");
        tooltip(PipeType.SINK, "Takes in _loose items_: anything in the network that nobody ordered and that matches its filters.",
                "When it has No Filters",
                "It is the place for _everything nobody else wants_. Items arriving from belts or funnels end up here.");
        tooltip(PipeType.SUPPLIER, "Keeps the inventory next to it _stocked_: set items and how many there should be.",
                "When Something Runs Low",
                "Orders the difference from the network, _crafting_ it if need be.");
        tooltip(PipeType.CRAFTING, "Teaches the network a recipe: what goes _into_ the machine next to it and what comes _out_.",
                "When its Output is Ordered",
                "Orders the inputs, feeds the machine and sends on the result. Inputs that are themselves made by a Logistics Crafting Pipe are _ordered in turn_.");
        tooltip(PipeType.IRON, "Items leave through _one side only_, whichever side they came from.",
                "When Wrenched or Pulsed with Redstone",
                "Moves the output to the _next connected side_. Wrench a specific arm to choose it.");
        tooltip(PipeType.DIAMOND, "Sorts items by a _filter for each side_.",
                "When R-Clicked",
                "Opens six colour-coded filter rows. Listed items go to their side; unlisted items only leave through sides with an _empty row_.");
        tooltip(PipeType.CLAY, "Prefers _inventories_: items go into an adjacent inventory if one has room, and only otherwise on down the pipe.",
                "Use",
                "Chain storage along a line so each chest fills before the next.");
        tooltip(PipeType.VOID, "_Destroys_ every item that reaches its centre.",
                "Use",
                "An overflow drain at the end of a line.");
        tooltip(PipeType.LAPIS, "_Paints_ passing items with its colour. Painted items keep their colour until they leave the pipes.",
                "When R-Clicked with Dye or Wrenched",
                "Changes the colour.");
        tooltip(PipeType.BOOSTER, "A small gearbox round the pipe that _throws_ passing items along it.",
                "When Powered by Rotation",
                "Turn the _shaft_ that sticks out of either side. Items leave faster the _faster_ it turns, up to 64 RPM; turning the _other way_ throws them _back_. _Andesite_ and _Brass_ versions gain from up to 128 and 256 RPM.");
        tooltip(PipeType.DAIZULI, "Items painted in _its colour_ leave through its output side. All other items never do.",
                "When R-Clicked with Dye or Wrenched",
                "Dye sets the colour, a _Wrench_ moves the output.");
    }

    /** Tooltips of the upgraded pipes, which share their block (and so its tooltip key) with the basic one. */
    private static void tierTooltips() {
        for (String pipe : new String[] {"wooden", "emerald"}) {
            String what = pipe.equals("emerald") ? "A filtered extraction pipe" : "An extraction pipe";
            tierTooltip("andesite_" + pipe, what + " that pulls _0.8 items a second_, four times as much as the basic one.",
                    "Needs at least _32 RPM_. Turning it faster changes nothing. Costs 2 SU per RPM.");
            tierTooltip("brass_" + pipe, what + " that pulls _3.2 items a second_, sixteen times as much as the basic one.",
                    "Needs at least _64 RPM_. Turning it faster changes nothing. Costs 4 SU per RPM.");
            tierTooltip("precision_" + pipe, what + " with an _adjustable rate_, from 1.6 up to _25.6 items a second_.",
                    "Needs at least _128 RPM_. Set the multiplier in the _value box_ on the pipe; stress follows it, up to 8 SU per RPM.");
        }
        tierTooltip("andesite_booster", "A booster pipe that throws items at up to _3 blocks a second_.",
                "Works from _32 RPM_ and gains up to _128 RPM_. Costs 2 SU per RPM.");
        tierTooltip("precision_booster", "A booster for a whole _logistics network_: every logistics pipe joined to it sends items on at its speed, up to _6 blocks a second_.",
                "Works from _128 RPM_ and gains up to _256 RPM_. Items pass it _both ways_. Costs 8 SU per RPM.");
        tierTooltip("brass_booster", "A booster pipe that throws items at up to _6 blocks a second_, the fastest a pipe allows.",
                "Works from _64 RPM_ and gains up to _256 RPM_. Costs 4 SU per RPM.");
    }

    private static void tierTooltip(String name, String summary, String behaviour) {
        String base = "item.createpipes." + name + "_pipe.tooltip";
        add(base + ".summary", summary);
        add(base + ".condition1", "When Powered by Rotation");
        add(base + ".behaviour1", behaviour);
    }

    private static void tooltip(PipeType type, String summary, String condition, String behaviour) {
        String base = "block.createpipes." + type.id() + ".tooltip";
        add(base + ".summary", summary);
        add(base + ".condition1", condition);
        add(base + ".behaviour1", behaviour);
    }

    private static void add(String key, String value) {
        REGISTRATE.addRawLang(key, value);
    }
}
