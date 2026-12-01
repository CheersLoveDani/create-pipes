package io.github.cheerslovedani.createpipes.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RoutingTest {
    // Side indices follow Direction.get3DDataValue().
    private static final int DOWN = 0, UP = 1, NORTH = 2, SOUTH = 3, WEST = 4, EAST = 5;

    private static int mask(int... sides) {
        int mask = 0;
        for (int side : sides)
            mask |= Routing.bit(side);
        return mask;
    }

    @Test
    void ironOnlyLetsItemsOutOfItsOutputSide() {
        assertEquals(mask(SOUTH), Routing.iron(mask(NORTH, SOUTH, EAST), SOUTH));
        assertEquals(0, Routing.iron(mask(NORTH, EAST), SOUTH), "output not available: nowhere to go");
    }

    @Test
    void daizuliSendsItsColourToTheOutputAndEverythingElseAway() {
        int candidates = mask(NORTH, SOUTH, EAST);
        assertEquals(mask(SOUTH), Routing.daizuli(candidates, SOUTH, 14, 14));
        assertEquals(mask(NORTH, EAST), Routing.daizuli(candidates, SOUTH, 3, 14));
        assertEquals(mask(NORTH, EAST), Routing.daizuli(candidates, SOUTH, -1, 14), "unpainted items");
    }

    @Test
    void clayPrefersInventories() {
        assertEquals(mask(DOWN), Routing.clay(mask(DOWN, EAST), mask(DOWN)));
        assertEquals(mask(EAST, WEST), Routing.clay(mask(EAST, WEST), 0), "no inventory: any pipe");
        assertEquals(mask(EAST), Routing.clay(mask(EAST), mask(DOWN)), "full inventory is not a candidate");
    }

    @Test
    void diamondSendsListedItemsToTheirSide() {
        assertEquals(mask(EAST), Routing.diamond(mask(EAST, SOUTH, UP), mask(EAST), mask(UP)));
    }

    @Test
    void diamondSendsUnlistedItemsOnlyToUnfilteredSides() {
        assertEquals(mask(UP), Routing.diamond(mask(EAST, SOUTH, UP), 0, mask(UP)));
        assertEquals(0, Routing.diamond(mask(EAST, SOUTH), 0, mask(UP)), "every open side is filtered");
    }

    @Test
    void diamondFallsBackWhenTheListedSideIsBlocked() {
        // The item is listed for east, but east cannot take it, so it uses the unfiltered side.
        assertEquals(mask(UP), Routing.diamond(mask(SOUTH, UP), mask(EAST), mask(UP)));
    }

    @Test
    void nthWalksTheSetSidesInOrder() {
        int mask = mask(UP, SOUTH, EAST);
        assertEquals(UP, Routing.nth(mask, 0));
        assertEquals(SOUTH, Routing.nth(mask, 1));
        assertEquals(EAST, Routing.nth(mask, 2));
        assertEquals(-1, Routing.nth(0, 0));
    }

    @Test
    void nthCoversEverySideOfEveryMask() {
        for (int mask = 1; mask <= Routing.ALL_SIDES; mask++) {
            int seen = 0;
            for (int n = 0; n < Integer.bitCount(mask); n++) {
                int side = Routing.nth(mask, n);
                assertTrue(Routing.has(mask, side));
                assertFalse(Routing.has(seen, side), "side returned twice");
                seen |= Routing.bit(side);
            }
            assertEquals(mask, seen);
        }
    }

    @Test
    void filterModesCycle() {
        assertEquals(FilterMode.BLACKLIST, FilterMode.WHITELIST.next());
        assertEquals(FilterMode.ROUND_ROBIN, FilterMode.BLACKLIST.next());
        assertEquals(FilterMode.WHITELIST, FilterMode.ROUND_ROBIN.next());
        assertEquals(FilterMode.WHITELIST, FilterMode.byId(3), "ids wrap instead of failing");
        assertEquals(FilterMode.ROUND_ROBIN, FilterMode.byId(-1));
    }
}
