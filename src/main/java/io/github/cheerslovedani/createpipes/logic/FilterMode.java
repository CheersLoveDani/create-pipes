package io.github.cheerslovedani.createpipes.logic;

/** Emerald pipe extraction modes. */
public enum FilterMode {
    /** Pull only listed items; an empty list pulls nothing. */
    WHITELIST,
    /** Pull anything except listed items. */
    BLACKLIST,
    /** Pull one of each listed item in turn. */
    ROUND_ROBIN;

    private static final FilterMode[] VALUES = values();

    public FilterMode next() {
        return VALUES[(ordinal() + 1) % VALUES.length];
    }

    public static FilterMode byId(int id) {
        return VALUES[Math.floorMod(id, VALUES.length)];
    }
}
