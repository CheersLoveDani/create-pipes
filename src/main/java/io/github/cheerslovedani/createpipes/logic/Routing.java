package io.github.cheerslovedani.createpipes.logic;

/**
 * Output selection rules. Sides are bit masks indexed by {@code Direction.ordinal()}
 * (down, up, north, south, west, east), which keeps routing allocation-free.
 */
public final class Routing {
    public static final int ALL_SIDES = 0b111111;

    private Routing() {
    }

    public static int bit(int side) {
        return 1 << side;
    }

    public static boolean has(int mask, int side) {
        return (mask & (1 << side)) != 0;
    }

    /** Iron pipe: only the chosen output side. */
    public static int iron(int candidates, int outputSide) {
        return candidates & bit(outputSide);
    }

    /** Daizuli pipe: matching colour goes only to the chosen side, everything else never does. */
    public static int daizuli(int candidates, int outputSide, int itemColour, int pipeColour) {
        return itemColour == pipeColour ? candidates & bit(outputSide) : candidates & ~bit(outputSide);
    }

    /** Clay pipe: adjacent inventories win over pipes. */
    public static int clay(int candidates, int inventorySides) {
        int inventories = candidates & inventorySides;
        return inventories != 0 ? inventories : candidates;
    }

    /**
     * Diamond pipe: sides whose filter lists the item win; if none does, the item may only leave
     * through sides whose filter is empty.
     */
    public static int diamond(int candidates, int matchingSides, int unfilteredSides) {
        int matching = candidates & matchingSides;
        return matching != 0 ? matching : candidates & unfilteredSides;
    }

    /**
     * Picks the {@code n}-th set side (0-based, {@code n < Integer.bitCount(mask)}).
     *
     * @return the side index, or -1 if the mask is empty
     */
    public static int nth(int mask, int n) {
        for (int side = 0; side < 6; side++) {
            if ((mask & (1 << side)) == 0)
                continue;
            if (n-- == 0)
                return side;
        }
        return -1;
    }
}
