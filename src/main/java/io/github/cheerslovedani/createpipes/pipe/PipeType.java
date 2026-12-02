package io.github.cheerslovedani.createpipes.pipe;

import java.util.Locale;

/**
 * Every pipe the mod adds. Deliberately free of Minecraft classes so the rules that depend on it
 * ({@code logic} package) can be unit tested without starting the game.
 */
public enum PipeType {
    /** Pulls items out of an inventory when driven by rotation. */
    WOODEN(Kind.EXTRACTION, 0.01f),
    /** Wooden pipe with a filter and round-robin mode. */
    EMERALD(Kind.EXTRACTION, 0.01f),
    /** Sucks up dropped items; rotation extends its reach. */
    OBSIDIAN(Kind.VACUUM, 0.01f),
    COBBLESTONE(Kind.TRANSPORT, 0.01f),
    STONE(Kind.TRANSPORT, 0.005f),
    /** Connects to pipes only, never to inventories. */
    SANDSTONE(Kind.TRANSPORT, 0.01f),
    QUARTZ(Kind.TRANSPORT, 0.0025f),
    /** Open: Mechanical Arms can put items in and take passing items out. Otherwise a plain pipe. */
    COPPER(Kind.TRANSPORT, 0.01f),
    /** One output side, chosen with a wrench or a redstone pulse. */
    IRON(Kind.TRANSPORT, 0.01f),
    /** Sorts items by per-side filters. */
    DIAMOND(Kind.TRANSPORT, 0.01f),
    /** Prefers adjacent inventories over pipes. */
    CLAY(Kind.TRANSPORT, 0.01f),
    /** Destroys everything that reaches its centre. */
    VOID(Kind.TRANSPORT, 0.01f),
    /** Paints passing items with its colour. */
    LAPIS(Kind.TRANSPORT, 0.0025f),
    /** Sends items painted in its colour out of one side, everything else out of the others. */
    DAIZULI(Kind.TRANSPORT, 0.0025f),
    /** A small gearbox round the pipe throws items onward, or back, at a speed set by rotation. */
    BOOSTER(Kind.BOOST, 0.01f),
    /** The plain logistics pipe: carries items and knows the way at junctions. Joins pipes only. */
    LOGISTICS(Kind.TRANSPORT, 0.0025f),
    /** Offers the contents of the inventories next to it to the network. */
    PROVIDER(Kind.TRANSPORT, 0.0025f),
    /** Where items are asked for; what arrives goes into the inventory next to it. */
    REQUEST(Kind.TRANSPORT, 0.0025f),
    /** Takes in loose items that match its filters, or anything if it has none. */
    SINK(Kind.TRANSPORT, 0.0025f),
    /** Keeps the inventory next to it stocked by placing orders. */
    SUPPLIER(Kind.TRANSPORT, 0.0025f),
    /** Feeds the machine next to it and passes on what the machine makes. */
    CRAFTING(Kind.TRANSPORT, 0.0025f),
    /** A second way into a machine: a crafting pipe sends some of its inputs here. */
    SATELLITE(Kind.TRANSPORT, 0.0025f),
    /** Lets orders and loose items across only for the items it lists. */
    FIREWALL(Kind.TRANSPORT, 0.0025f),
    /** Does what the module cards put into it say: provide, take in, push out. */
    CHASSIS(Kind.TRANSPORT, 0.0025f),
    /** Places the blocks that reach its open end, and breaks the block in front on a redstone pulse. */
    STRIPES(Kind.TRANSPORT, 0.0025f),
    /** Gives a redstone signal for what happens in it, and holds items on a signal. */
    GATE(Kind.TRANSPORT, 0.0025f),
    /** Sends items to the other teleport pipes on its channel, however far away. */
    TELEPORT(Kind.TRANSPORT, 0.0025f);

    public enum Kind {
        TRANSPORT, EXTRACTION, VACUUM, BOOST
    }

    private final Kind kind;
    private final float slowdown;
    private final String id;

    PipeType(Kind kind, float slowdown) {
        this.kind = kind;
        this.slowdown = slowdown;
        this.id = name().toLowerCase(Locale.ROOT) + "_pipe";
    }

    /** Registry path, e.g. {@code cobblestone_pipe}. */
    public String id() {
        return id;
    }

    public Kind kind() {
        return kind;
    }

    /** Speed lost (blocks per tick) each time an item enters this pipe. */
    public float slowdown() {
        return slowdown;
    }

    /** Kinetic pipes carry a gear and need rotational force. */
    public boolean isKinetic() {
        return kind != Kind.TRANSPORT;
    }

    /** Whether an item with nowhere to go may turn round instead of dropping out. */
    public boolean allowsBounce() {
        return this == IRON || this == CLAY || this == DAIZULI || this == BOOSTER;
    }

    /** Pipes that take part in requests, as opposed to just carrying items. */
    public boolean isLogistics() {
        return switch (this) {
            case LOGISTICS, PROVIDER, REQUEST, SINK, SUPPLIER, CRAFTING, SATELLITE, FIREWALL, CHASSIS -> true;
            default -> false;
        };
    }

    /** Pipes in which an addressed item takes the way to its destination. */
    public boolean knowsRoutes() {
        return isLogistics() || this == TELEPORT;
    }

    public boolean connectsToInventories() {
        return this != SANDSTONE && this != VOID && this != LOGISTICS && this != FIREWALL && this != STRIPES;
    }
}
