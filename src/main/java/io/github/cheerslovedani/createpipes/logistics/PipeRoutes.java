package io.github.cheerslovedani.createpipes.logistics;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.blockentity.TeleportPipeBlockEntity;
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
    /** The way on is through a teleport pipe's link, not through a side. */
    private static final byte JUMP = 7;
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

    /**
     * The teleport pipe the one at {@code from} must send an item to for it to reach
     * {@code destination}, or null if the way on from there is an ordinary side (or there is none).
     */
    @Nullable
    public static BlockPos jump(Level level, BlockPos from, BlockPos destination) {
        Table table = table(level, destination);
        return table.towards.get(from.asLong()) == JUMP ? BlockPos.of(table.jumps.get(from.asLong())) : null;
    }

    /** The firewall pipes on the way between the pipe at {@code pos} and {@code other}; usually none. */
    public static List<BlockPos> walls(Level level, BlockPos pos, BlockPos other) {
        List<BlockPos> walls = table(level, pos).walls.get(other.asLong());
        return walls == null ? List.of() : walls;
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
            // What lies beyond this pipe lies beyond every firewall this pipe is behind, and itself if it is one.
            List<BlockPos> behind = table.walls.get(pos.asLong());
            if (type == PipeType.FIREWALL && !pos.equals(destination)) {
                List<BlockPos> more = new ArrayList<>(behind == null ? List.of() : behind);
                more.add(pos);
                behind = more;
            }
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
                if (behind != null)
                    table.walls.put(key, behind);
                queue.add(neighbour);
            }
            if (type == PipeType.TELEPORT && level.getBlockEntity(pos) instanceof TeleportPipeBlockEntity here)
                for (TeleportPipeBlockEntity sender : TeleportLinks.senders(here)) {
                    // Whatever enters a pipe that sends to this one comes out here.
                    BlockPos from = sender.getBlockPos();
                    if (sender.getLevel() != level || table.towards.containsKey(from.asLong()))
                        continue;
                    table.towards.put(from.asLong(), JUMP);
                    table.jumps.put(from.asLong(), pos.asLong());
                    if (behind != null)
                        table.walls.put(from.asLong(), behind);
                    queue.add(from);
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
        final it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap jumps = new it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap();
        final Map<PipeType, List<BlockPos>> byType = new EnumMap<>(PipeType.class);
        final it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap<List<BlockPos>> walls =
                new it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap<>();

        Table(int version) {
            this.version = version;
            towards.defaultReturnValue((byte) -1);
        }
    }
}
