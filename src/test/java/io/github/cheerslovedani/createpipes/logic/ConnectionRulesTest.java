package io.github.cheerslovedani.createpipes.logic;

import static io.github.cheerslovedani.createpipes.pipe.PipeType.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import io.github.cheerslovedani.createpipes.pipe.PipeType;

class ConnectionRulesTest {
    @Test
    void masonryPipesDoNotMix() {
        assertFalse(ConnectionRules.canPipesConnect(COBBLESTONE, STONE));
        assertFalse(ConnectionRules.canPipesConnect(COBBLESTONE, QUARTZ));
        assertFalse(ConnectionRules.canPipesConnect(STONE, QUARTZ));
    }

    @Test
    void masonryPipesConnectToTheirOwnKind() {
        assertTrue(ConnectionRules.canPipesConnect(COBBLESTONE, COBBLESTONE));
        assertTrue(ConnectionRules.canPipesConnect(STONE, STONE));
        assertTrue(ConnectionRules.canPipesConnect(QUARTZ, QUARTZ));
    }

    @Test
    void extractingPipesNeverJoinEachOther() {
        assertFalse(ConnectionRules.canPipesConnect(WOODEN, WOODEN));
        assertFalse(ConnectionRules.canPipesConnect(WOODEN, EMERALD));
        assertFalse(ConnectionRules.canPipesConnect(EMERALD, EMERALD));
    }

    @Test
    void obsidianDoesNotJoinObsidian() {
        assertFalse(ConnectionRules.canPipesConnect(OBSIDIAN, OBSIDIAN));
        assertTrue(ConnectionRules.canPipesConnect(OBSIDIAN, COBBLESTONE));
        assertTrue(ConnectionRules.canPipesConnect(OBSIDIAN, WOODEN));
    }

    @Test
    void everythingElseConnects() {
        assertTrue(ConnectionRules.canPipesConnect(WOODEN, COBBLESTONE));
        assertTrue(ConnectionRules.canPipesConnect(IRON, STONE));
        assertTrue(ConnectionRules.canPipesConnect(SANDSTONE, QUARTZ));
        assertTrue(ConnectionRules.canPipesConnect(IRON, DIAMOND));
        assertTrue(ConnectionRules.canPipesConnect(LAPIS, DAIZULI));
        assertTrue(ConnectionRules.canPipesConnect(VOID, CLAY));
    }

    @Test
    void rulesAreSymmetric() {
        for (PipeType a : PipeType.values())
            for (PipeType b : PipeType.values())
                assertEquals(ConnectionRules.canPipesConnect(a, b), ConnectionRules.canPipesConnect(b, a),
                        a + " / " + b);
    }

    @Test
    void sandstoneAndVoidIgnoreInventories() {
        assertFalse(SANDSTONE.connectsToInventories());
        assertFalse(VOID.connectsToInventories());
        assertTrue(COBBLESTONE.connectsToInventories());
        assertTrue(WOODEN.connectsToInventories());
    }

    @Test
    void onlyKineticPipesNeedRotation() {
        for (PipeType type : PipeType.values())
            assertEquals(type == WOODEN || type == EMERALD || type == OBSIDIAN || type == PipeType.BOOSTER,
                    type.isKinetic(), type.toString());
    }
}
