package io.github.cheerslovedani.createpipes.logic;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;

import javax.annotation.Nullable;

/**
 * The items a player has starred on the request screen: a set of item ids kept in a small text
 * file, one id to a line, so it is the same on every server and survives the game closing.
 * A file that cannot be read or written is no reason to fail: the stars then last for the session.
 */
public final class Favourites {
    private final Set<String> ids = new LinkedHashSet<>();
    @Nullable
    private final Path file;

    /** @param file where the list is kept, or null to keep it in memory only */
    public Favourites(@Nullable Path file) {
        this.file = file;
        if (file == null || !Files.isRegularFile(file))
            return;
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String id = line.trim();
                if (!id.isEmpty() && !id.startsWith("#"))
                    ids.add(id);
            }
        } catch (IOException | RuntimeException ignored) {
            // Start with none.
        }
    }

    public boolean contains(String id) {
        return ids.contains(id);
    }

    public boolean isEmpty() {
        return ids.isEmpty();
    }

    public int size() {
        return ids.size();
    }

    /** Stars the item, or takes its star away. Returns whether it is starred now. */
    public boolean toggle(String id) {
        boolean added = ids.add(id);
        if (!added)
            ids.remove(id);
        save();
        return added;
    }

    private void save() {
        if (file == null)
            return;
        try {
            if (file.getParent() != null)
                Files.createDirectories(file.getParent());
            Files.write(file, ids, StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException ignored) {
            // Kept in memory.
        }
    }
}
