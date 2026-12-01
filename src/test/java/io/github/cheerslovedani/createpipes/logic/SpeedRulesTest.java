package io.github.cheerslovedani.createpipes.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import io.github.cheerslovedani.createpipes.pipe.PipeType;

class SpeedRulesTest {
    private static final float EPSILON = 1e-6f;

    @Test
    void cobblestoneSlowsByOneHundredthPerPipe() {
        assertEquals(0.09f, SpeedRules.onEnter(PipeType.COBBLESTONE, 0.10f), EPSILON);
    }

    @Test
    void stoneSlowsHalfAsMuchAndQuartzAQuarter() {
        assertEquals(0.095f, SpeedRules.onEnter(PipeType.STONE, 0.10f), EPSILON);
        assertEquals(0.0975f, SpeedRules.onEnter(PipeType.QUARTZ, 0.10f), EPSILON);
    }

    @Test
    void goldMultipliesByFourWithinItsLimits() {
        assertEquals(0.04f, SpeedRules.onEnter(PipeType.GOLD, 0.01f), EPSILON);
        assertEquals(0.08f, SpeedRules.onEnter(PipeType.GOLD, 0.02f), EPSILON);
        assertEquals(SpeedRules.MAX_SPEED, SpeedRules.onEnter(PipeType.GOLD, 0.10f), EPSILON);
    }

    @ParameterizedTest
    @EnumSource(PipeType.class)
    void speedAlwaysStaysWithinBounds(PipeType type) {
        for (float speed : new float[] {0f, 0.005f, 0.01f, 0.011f, 0.05f, 0.15f, 0.5f, 100f}) {
            float result = SpeedRules.onEnter(type, speed);
            assertTrue(result >= SpeedRules.MIN_SPEED - EPSILON, type + " at " + speed + " gave " + result);
            assertTrue(result <= SpeedRules.MAX_SPEED + EPSILON, type + " at " + speed + " gave " + result);
        }
    }

    @Test
    void itemsNeverDropBelowMinimumHoweverLongTheLine() {
        float speed = SpeedRules.MAX_SPEED;
        for (int pipe = 0; pipe < 100; pipe++)
            speed = SpeedRules.onEnter(PipeType.COBBLESTONE, speed);
        assertEquals(SpeedRules.MIN_SPEED, speed, EPSILON);
    }

    @Test
    void aGoldPipeEveryFewBlocksKeepsItemsFast() {
        float speed = SpeedRules.MIN_SPEED;
        for (int pipe = 0; pipe < 40; pipe++)
            speed = SpeedRules.onEnter(pipe % 4 == 0 ? PipeType.GOLD : PipeType.QUARTZ, speed);
        assertTrue(speed > 0.1f, "expected a fast line, got " + speed);
    }

    @Test
    void extractionSpeedScalesWithRotation() {
        assertEquals(SpeedRules.MIN_SPEED, SpeedRules.extractionSpeed(0), EPSILON);
        assertEquals(SpeedRules.MIN_SPEED, SpeedRules.extractionSpeed(8), EPSILON);
        assertEquals(0.075f, SpeedRules.extractionSpeed(128), EPSILON);
        assertEquals(SpeedRules.MAX_SPEED, SpeedRules.extractionSpeed(256), EPSILON);
        assertEquals(SpeedRules.MAX_SPEED, SpeedRules.extractionSpeed(-256), EPSILON, "direction must not matter");
        assertTrue(SpeedRules.extractionSpeed(64) < SpeedRules.extractionSpeed(128));
    }
}
