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
