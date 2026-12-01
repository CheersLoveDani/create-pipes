package io.github.cheerslovedani.createpipes.pipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import io.github.cheerslovedani.createpipes.net.PipeSync;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Ticks only the pipes that currently hold items.
 *
 * <p>Pipes have no block entity ticker. A pipe joins the active list of its level when an item
 * enters and leaves it when it is empty, so a base with thousands of idle pipes costs nothing per
 * tick. The client keeps its own list, which doubles as the list of pipes whose items are drawn.
 */
public final class PipeTicker {
    // The integrated server and the client run on different threads, so they never share a map.
    private static final Map<Level, ArrayList<PipeTransport>> SERVER = new WeakHashMap<>();
    private static final Map<Level, ArrayList<PipeTransport>> CLIENT = new WeakHashMap<>();

    /** Test hook: while true, the time spent ticking pipes is added to {@link #profiledNanos}. */
    public static volatile boolean profiling;
    public static long profiledNanos;

    private PipeTicker() {
    }

    private static Map<Level, ArrayList<PipeTransport>> mapFor(Level level) {
        return level.isClientSide ? CLIENT : SERVER;
    }

    static void activate(PipeTransport transport) {
        if (transport.active)
            return;
        Level level = transport.blockEntity().getLevel();
        if (level == null)
            return;
        transport.active = true;
        mapFor(level).computeIfAbsent(level, l -> new ArrayList<>()).add(transport);
    }

    /** Pipes holding items in the given level. Do not modify. */
    public static List<PipeTransport> active(Level level) {
        ArrayList<PipeTransport> list = mapFor(level).get(level);
        return list == null ? Collections.emptyList() : list;
    }

    public static void onLevelTick(LevelTickEvent.Post event) {
        Level level = event.getLevel();
        if (profiling) {
            long start = System.nanoTime();
            tick(level);
            profiledNanos += System.nanoTime() - start;
        } else {
            tick(level);
        }
        if (level instanceof ServerLevel serverLevel)
            PipeSync.flush(serverLevel);
    }

    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof Level level) {
            ArrayList<PipeTransport> list = mapFor(level).remove(level);
            if (list != null)
                for (PipeTransport transport : list)
                    transport.active = false;
            if (level instanceof ServerLevel serverLevel)
                PipeSync.forget(serverLevel);
        }
    }

    static void tick(Level level) {
        ArrayList<PipeTransport> list = mapFor(level).get(level);
        if (list == null || list.isEmpty())
            return;
        if (!level.tickRateManager().runsNormally())
            return;
        long gameTime = level.getGameTime();
        boolean client = level.isClientSide;
        int count = list.size();
        int kept = 0;
        for (int i = 0; i < count; i++) {
            PipeTransport transport = list.get(i);
            BlockEntity be = transport.blockEntity();
            if (be.isRemoved() || be.getLevel() != level) {
                transport.active = false;
                continue;
            }
            // Same rule as vanilla block entity tickers: nothing moves in border chunks.
            if (client || level.shouldTickBlocksAt(be.getBlockPos()))
                transport.tick(gameTime, client);
            if (transport.isEmpty()) {
                transport.active = false;
                continue;
            }
            list.set(kept++, transport);
        }
        // Pipes that became active during this pass were appended; keep them for the next tick.
        for (int i = count; i < list.size(); i++)
            list.set(kept++, list.get(i));
        list.subList(kept, list.size()).clear();
    }
}
