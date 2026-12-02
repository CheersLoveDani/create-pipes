package io.github.cheerslovedani.createpipes.logistics;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Finds the way through connected pipes. For a destination it floods outwards over every pipe
 * joined to it and remembers, for each one, which side leads back towards the destination. That
 * table also is the list of everything on the same network.
 *
 * <p>Only logistics pipes follow it. In any other pipe an addressed item does what every item
 * does there, so a junction that is not a logistics pipe may send it the wrong way.
 *
 * <p>Tables are kept until any pipe anywhere is placed, broken or changes a connection; then all
 * of them are thrown away and rebuilt when next asked for. Only block states are read, never
 * block entities, so building one is cheap. Server only.
 */
public final class PipeRoutes {
    /** A network larger than this is not searched to the end; the far part is out of reach. */
    public static final int MAX_PIPES = 20_000;

    private static final Direction[] DIRECTIONS = Direction.values();
    private static final byte HERE = 6;
    private static final Map<ResourceKey<Level>, Map<BlockPos, Table>> TABLES = new HashMap<>();
    private static int version;

    private PipeRoutes() {
    }

    /** Call whenever a pipe is placed, removed or changes state. */
    public static void changed() {
        version++;
    }

    /** Forgets everything, for when a server stops. */
    public static void clear() {
        TABLES.clear();
        version++;
    }

    /** The side to leave the pipe at {@code from} through to get to {@code destination}, or null if there is no way. */
    @Nullable
    public static Direction next(Level level, BlockPos from, BlockPos destination) {
        byte side = table(level, destination).towards.get(from.asLong());
        return side >= 0 && side < 6 ? DIRECTIONS[side] : null;
    }

    /** Every pipe of the given type joined to the pipe at {@code pos}, nearest first. */
    public static List<BlockPos> connected(Level level, BlockPos pos, PipeType type) {
        return table(level, pos).byType.getOrDefault(type, List.of());
    }

    public static boolean reaches(Level level, BlockPos from, BlockPos destination) {
        return table(level, destination).towards.containsKey(from.asLong());
    }

    private static Table table(Level level, BlockPos destination) {
        Map<BlockPos, Table> tables = TABLES.computeIfAbsent(level.dimension(), key -> new HashMap<>());
        Table table = tables.get(destination);
        if (table == null || table.version != version) {
            if (tables.size() > 512)
                tables.values().removeIf(old -> old.version != version);
            table = build(level, destination.immutable());
            tables.put(destination.immutable(), table);
        }
        return table;
    }

    private static Table build(Level level, BlockPos destination) {
        Table table = new Table(version);
        if (!isPipe(level, destination))
            return table;
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(destination);
        table.towards.put(destination.asLong(), HERE);
        while (!queue.isEmpty() && table.towards.size() < MAX_PIPES) {
            BlockPos pos = queue.poll();
            BlockState state = level.getBlockState(pos);
            PipeType type = ((ItemPipeBlock) state.getBlock()).type();
            if (type.isLogistics() || type == PipeType.BOOSTER)
                table.byType.computeIfAbsent(type, key -> new ArrayList<>()).add(pos);
            for (Direction side : DIRECTIONS) {
                if (!ItemPipeBlock.isConnected(state, side))
                    continue;
                BlockPos neighbour = pos.relative(side);
                long key = neighbour.asLong();
                if (table.towards.containsKey(key) || !level.isLoaded(neighbour))
                    continue;
                BlockState other = level.getBlockState(neighbour);
                if (!(other.getBlock() instanceof ItemPipeBlock) || !ItemPipeBlock.isConnected(other, side.getOpposite()))
                    continue;
                table.towards.put(key, (byte) side.getOpposite().get3DDataValue());
                queue.add(neighbour);
            }
        }
        return table;
    }

    private static boolean isPipe(Level level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockState(pos).getBlock() instanceof ItemPipeBlock;
    }

    private static final class Table {
        final int version;
        final Long2ByteOpenHashMap towards = new Long2ByteOpenHashMap();
        final Map<PipeType, List<BlockPos>> byType = new EnumMap<>(PipeType.class);

        Table(int version) {
            this.version = version;
            towards.defaultReturnValue((byte) -1);
        }
    }
}
