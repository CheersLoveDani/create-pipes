package io.github.cheerslovedani.createpipes.net;

import java.util.ArrayList;
import java.util.Map;
import java.util.WeakHashMap;

import io.github.cheerslovedani.createpipes.pipe.TravellingItem;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Collects "item entered a pipe" messages during a tick and sends one packet per chunk at the end
 * of it, only to players who are watching that chunk.
 */
public final class PipeSync {
    private static final Map<ServerLevel, Long2ObjectOpenHashMap<ArrayList<PipeItemsPayload.Entry>>> PENDING =
            new WeakHashMap<>();

    private PipeSync() {
    }

    public static void queue(Level level, BlockPos pos, TravellingItem item) {
        if (!(level instanceof ServerLevel serverLevel))
            return;
        ChunkPos chunk = new ChunkPos(pos);
        if (serverLevel.getChunkSource().chunkMap.getPlayers(chunk, false).isEmpty())
            return;
        PENDING.computeIfAbsent(serverLevel, l -> new Long2ObjectOpenHashMap<>())
                .computeIfAbsent(chunk.toLong(), c -> new ArrayList<>())
                .add(PipeItemsPayload.Entry.of(pos, item));
    }

    public static void flush(ServerLevel level) {
        Long2ObjectOpenHashMap<ArrayList<PipeItemsPayload.Entry>> pending = PENDING.get(level);
        if (pending == null || pending.isEmpty())
            return;
        for (Long2ObjectMap.Entry<ArrayList<PipeItemsPayload.Entry>> entry : pending.long2ObjectEntrySet())
            PacketDistributor.sendToPlayersTrackingChunk(level, new ChunkPos(entry.getLongKey()),
                    new PipeItemsPayload(entry.getValue()));
        pending.clear();
    }

    public static void forget(ServerLevel level) {
        PENDING.remove(level);
    }
}
