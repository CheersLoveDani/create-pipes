package io.github.cheerslovedani.createpipes.logistics;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import io.github.cheerslovedani.createpipes.blockentity.TeleportPipeBlockEntity;

/**
 * Which teleport pipes are on which channel. Only loaded pipes are listed: a pipe in an unloaded
 * chunk is simply not there, and items meant for it wait in the pipe that would send them.
 * Channels of different owners never meet; public channels are shared by everyone. Server only.
 */
public final class TeleportLinks {
    /** @param owner null for a public channel */
    public record Key(@Nullable UUID owner, int channel) {
    }

    private static final Map<Key, List<TeleportPipeBlockEntity>> PIPES = new HashMap<>();

    private TeleportLinks() {
    }

    /** Forgets everything, for when a server stops. */
    public static void clear() {
        PIPES.clear();
    }

    public static void add(TeleportPipeBlockEntity pipe, Key key) {
        List<TeleportPipeBlockEntity> list = PIPES.computeIfAbsent(key, k -> new ArrayList<>());
        if (!list.contains(pipe))
            list.add(pipe);
        changed(list);
    }

    public static void remove(TeleportPipeBlockEntity pipe, Key key) {
        List<TeleportPipeBlockEntity> list = PIPES.get(key);
        if (list == null || !list.remove(pipe))
            return;
        if (list.isEmpty())
            PIPES.remove(key);
        changed(list);
    }

    /** A pipe changed between sending and receiving: the others on its channel count again. */
    public static void changed(Key key) {
        List<TeleportPipeBlockEntity> list = PIPES.get(key);
        if (list != null)
            changed(list);
    }

    private static void changed(List<TeleportPipeBlockEntity> list) {
        PipeRoutes.changed();
        for (TeleportPipeBlockEntity pipe : List.copyOf(list))
            pipe.linksChanged();
    }

    private static List<TeleportPipeBlockEntity> others(TeleportPipeBlockEntity pipe, boolean receiving) {
        List<TeleportPipeBlockEntity> list = PIPES.get(pipe.key());
        if (list == null)
            return List.of();
        List<TeleportPipeBlockEntity> found = new ArrayList<>(list.size());
        for (TeleportPipeBlockEntity other : list)
            if (other != pipe && !other.isRemoved() && other.getLevel() != null
                    && (receiving ? other.mode().receives() : other.mode().sends()))
                found.add(other);
        return found;
    }

    /** The pipes this one can send to. */
    public static List<TeleportPipeBlockEntity> receivers(TeleportPipeBlockEntity pipe) {
        return pipe.mode().sends() ? others(pipe, true) : List.of();
    }

    /** The pipes that can send to this one. */
    public static List<TeleportPipeBlockEntity> senders(TeleportPipeBlockEntity pipe) {
        return pipe.mode().receives() ? others(pipe, false) : List.of();
    }
}
