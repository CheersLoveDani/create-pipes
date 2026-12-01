package io.github.cheerslovedani.createpipes.logic;

import io.github.cheerslovedani.createpipes.pipe.PipeType;

/** Which pipe types refuse to join, as in BuildCraft's {@code PipeConnectionBans}. */
public final class ConnectionRules {
    private ConnectionRules() {
    }

    public static boolean canPipesConnect(PipeType a, PipeType b) {
        // Extracting pipes never join each other, so two can sit side by side on one inventory.
        if (a.kind() == PipeType.Kind.EXTRACTION && b.kind() == PipeType.Kind.EXTRACTION)
            return false;
        if (a == PipeType.OBSIDIAN && b == PipeType.OBSIDIAN)
            return false;
        // Stone, cobblestone and quartz run alongside each other without merging.
        return a == b || !(isMasonry(a) && isMasonry(b));
    }

    private static boolean isMasonry(PipeType type) {
        return type == PipeType.STONE || type == PipeType.COBBLESTONE || type == PipeType.QUARTZ;
    }
}
