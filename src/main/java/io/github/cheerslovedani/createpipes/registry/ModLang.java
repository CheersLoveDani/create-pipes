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
        add("itemGroup.createpipes", "Create Pipes");

        add("createpipes.goggles.pipe_contents", "Pipe Contents:");
        add("createpipes.goggles.items", "%1$s items");
        add("createpipes.goggles.speed", "up to %1$s blocks/s");
        add("createpipes.jade.contents", "Carrying %1$s items in %2$s stacks");
        add("config.jade.plugin_createpipes.pipe_contents", "Pipe contents");
        add("createpipes.goggles.extraction", "Extraction:");
        add("createpipes.goggles.extraction_rate", "%1$s items/s");
        add("createpipes.goggles.launch_speed", "launched at %1$s blocks/s");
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

        tooltip(PipeType.WOODEN, "Pulls items out of the inventory at its _banded end_ and sends them down the line.",
                "When Powered by Rotation",
                "_Faster rotation_ pulls _more items_ per stroke and launches them _faster_. Use a _Wrench_ to swap ends. Does not connect to other wooden or emerald pipes.");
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
        tooltip(PipeType.GOLD, "_Accelerates_ items: each golden pipe multiplies their speed by four, up to the limit.",
                "Use",
                "Place one every so often to keep a long line moving fast.");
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
        tooltip(PipeType.DAIZULI, "Items painted in _its colour_ leave through its output side. All other items never do.",
                "When R-Clicked with Dye or Wrenched",
                "Dye sets the colour, a _Wrench_ moves the output.");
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
