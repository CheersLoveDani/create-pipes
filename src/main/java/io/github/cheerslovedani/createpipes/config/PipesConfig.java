package io.github.cheerslovedani.createpipes.config;

import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server and client settings. Values are copied into plain static fields whenever a config file is
 * loaded, because they are read for every item on every tick and {@code ConfigValue.get()} is
 * comparatively slow.
 */
public final class PipesConfig {
    public static final ModConfigSpec SERVER_SPEC;
    public static final ModConfigSpec CLIENT_SPEC;

    private static final ModConfigSpec.DoubleValue SPEED_MULTIPLIER;
    private static final ModConfigSpec.DoubleValue ENERGY_PER_RPM;
    private static final ModConfigSpec.IntValue MAX_STACKS_PER_PIPE;
    private static final ModConfigSpec.IntValue OBSIDIAN_RANGE;
    private static final ModConfigSpec.BooleanValue BOUNCE_WHEN_BLOCKED;
    private static final ModConfigSpec.BooleanValue STRIPES_BREAK_BLOCKS;
    private static final ModConfigSpec.DoubleValue EXTRACTION_STRESS;

    private static final ModConfigSpec.IntValue ITEM_RENDER_DISTANCE;
    private static final ModConfigSpec.IntValue MAX_RENDERED_STACKS;

    // Baked values, with defaults so tests work before any config file exists.
    public static float speedMultiplier = 1f;
    public static float energyPerRpm = 0.125f;
    public static int maxStacksPerPipe = 64;
    public static int obsidianRange = 4;
    public static boolean bounceWhenBlocked = false;
    public static boolean stripesBreakBlocks = true;
    public static double extractionStress = 1.0;
    public static int itemRenderDistance = 48;
    public static int maxRenderedStacks = 8;

    static {
        ModConfigSpec.Builder server = new ModConfigSpec.Builder();
        server.push("transport");
        SPEED_MULTIPLIER = server
                .comment("Multiplies how fast items move through every pipe. 1.0 is BuildCraft's pace",
                        "(0.2 to 3 blocks per second).")
                .defineInRange("speedMultiplier", 1.0, 0.1, 10.0);
        MAX_STACKS_PER_PIPE = server
                .comment("How many stacks one pipe segment holds before it refuses more. Refused items",
                        "bounce back instead of making the pipe explode.")
                .defineInRange("maxStacksPerPipe", 64, 1, 1024);
        BOUNCE_WHEN_BLOCKED = server
                .comment("What an item does when it enters a pipe and finds no way forward. false: it drops",
                        "out, as in BuildCraft. true: it turns back once first, so a backed-up line returns",
                        "items to where they came from, and only drops them if that is blocked too.")
                .define("bounceWhenBlocked", false);
        STRIPES_BREAK_BLOCKS = server
                .comment("Whether a stripes pipe breaks the block in front of it on a redstone pulse.",
                        "Placing blocks is not affected.")
                .define("stripesBreakBlocks", true);
        server.pop();
        server.push("kinetics");
        ENERGY_PER_RPM = server
                .comment("Energy an obsidian pipe gains per tick for each RPM. Sucking an item in costs 10",
                        "energy for every block of distance.")
                .defineInRange("energyPerRpm", 0.125, 0.001, 10.0);
        OBSIDIAN_RANGE = server
                .comment("How many blocks in front of itself a powered obsidian pipe can reach.")
                .defineInRange("obsidianRange", 4, 0, 8);
        EXTRACTION_STRESS = server
                .comment("Multiplies the stress impact of every powered pipe. At 1.0 a basic wooden pipe,",
                        "an obsidian pipe and a booster pipe cost 1 SU per RPM, and upgraded extraction",
                        "pipes cost 2, 4 and up to 8.")
                .defineInRange("stressImpact", 1.0, 0.0, 64.0);
        server.pop();
        SERVER_SPEC = server.build();

        ModConfigSpec.Builder client = new ModConfigSpec.Builder();
        ITEM_RENDER_DISTANCE = client
                .comment("Items inside pipes are drawn up to this many blocks away.")
                .defineInRange("itemRenderDistance", 48, 8, 256);
        MAX_RENDERED_STACKS = client
                .comment("At most this many stacks are drawn per pipe segment.")
                .defineInRange("maxRenderedStacksPerPipe", 8, 1, 64);
        CLIENT_SPEC = client.build();
    }

    private PipesConfig() {
    }

    public static void onConfigEvent(ModConfigEvent event) {
        if (event instanceof ModConfigEvent.Unloading)
            return;
        if (event.getConfig().getSpec() == SERVER_SPEC) {
            speedMultiplier = SPEED_MULTIPLIER.get().floatValue();
            energyPerRpm = ENERGY_PER_RPM.get().floatValue();
            maxStacksPerPipe = MAX_STACKS_PER_PIPE.get();
            obsidianRange = OBSIDIAN_RANGE.get();
            bounceWhenBlocked = BOUNCE_WHEN_BLOCKED.get();
            stripesBreakBlocks = STRIPES_BREAK_BLOCKS.get();
            extractionStress = EXTRACTION_STRESS.get();
        } else if (event.getConfig().getSpec() == CLIENT_SPEC) {
            itemRenderDistance = ITEM_RENDER_DISTANCE.get();
            maxRenderedStacks = MAX_RENDERED_STACKS.get();
        }
    }
}
