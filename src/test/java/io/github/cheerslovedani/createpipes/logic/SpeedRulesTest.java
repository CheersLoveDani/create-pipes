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
    void itemsNeverDropBelowMinimumHoweverLongTheLine() {
        float speed = SpeedRules.MAX_SPEED;
        for (int pipe = 0; pipe < 100; pipe++)
            speed = SpeedRules.onEnter(PipeType.COBBLESTONE, speed);
        assertEquals(SpeedRules.MIN_SPEED, speed, EPSILON);
    }

    @Test
    void boostSpeedScalesWithRotationWithinTheTierLimits() {
        assertEquals(0f, SpeedRules.boostSpeed(0, 0, 64), EPSILON);
        assertEquals(SpeedRules.MIN_SPEED, SpeedRules.boostSpeed(4, 0, 64), EPSILON);
        assertEquals(0.075f, SpeedRules.boostSpeed(64, 0, 64), EPSILON);
        assertEquals(0.075f, SpeedRules.boostSpeed(256, 0, 64), EPSILON, "nothing gained above the limit");
        assertEquals(0f, SpeedRules.boostSpeed(63, 64, 256), EPSILON, "nothing below the minimum");
        assertEquals(SpeedRules.BOOST_MAX_SPEED, SpeedRules.boostSpeed(256, 64, 256), EPSILON);
        assertEquals(SpeedRules.BOOST_MAX_SPEED, SpeedRules.boostSpeed(-256, 64, 256), EPSILON,
                "direction must not matter");
    }

    @Test
    void boostedItemsKeepTheirSpeedInOtherPipes() {
        float thrown = SpeedRules.BOOST_MAX_SPEED;
        assertEquals(thrown - PipeType.COBBLESTONE.slowdown(), SpeedRules.onEnter(PipeType.COBBLESTONE, thrown), EPSILON);
    }
}
