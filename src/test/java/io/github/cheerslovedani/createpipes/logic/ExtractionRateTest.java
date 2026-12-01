package io.github.cheerslovedani.createpipes.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ExtractionRateTest {
    /** Runs a pipe in front of a full chest and returns how many items it took. */
    private static int run(ExtractionRate rate, float itemsPerSecond, int ticks) {
        int pulled = 0;
        for (int i = 0; i < ticks; i++) {
            rate.tick(itemsPerSecond);
            int amount = rate.itemsToPull(64);
            if (amount > 0) {
                rate.onPulled(amount);
                pulled += amount;
            }
        }
        return pulled;
    }

    @Test
    void rotationIsASwitchNotAThrottle() {
        assertEquals(0f, ExtractionRate.itemsPerSecond(0, 0, 0.2f));
        assertEquals(0.2f, ExtractionRate.itemsPerSecond(1, 0, 0.2f));
        assertEquals(0.2f, ExtractionRate.itemsPerSecond(-256, 0, 0.2f));
        assertEquals(0f, ExtractionRate.itemsPerSecond(63, 64, 3.2f));
        assertEquals(3.2f, ExtractionRate.itemsPerSecond(64, 64, 3.2f));
        assertEquals(3.2f, ExtractionRate.itemsPerSecond(256, 64, 3.2f));
    }

    @Test
    void aBasicPipePullsOneItemEveryFiveSeconds() {
        assertEquals(2, run(new ExtractionRate(), 0.2f, 20 * 10 + 2));
    }

    @Test
    void fastRatesAreMetOverTime() {
        int pulled = run(new ExtractionRate(), 51.2f, 20 * 10);
        assertTrue(pulled >= 480 && pulled <= 512, "pulled " + pulled);
    }

    @Test
    void neverLooksMoreOftenThanTheInterval() {
        ExtractionRate rate = new ExtractionRate();
        rate.setEarned(5);
        rate.tick(20);
        assertTrue(rate.ready());
        rate.onNothingFound();
        for (int i = 0; i < ExtractionRate.INTERVAL - 1; i++) {
            rate.tick(20);
            assertFalse(rate.ready());
        }
        rate.tick(20);
        assertTrue(rate.ready());
    }

    @Test
    void anIdlePipeDoesNotSaveUpABurst() {
        ExtractionRate rate = new ExtractionRate();
        for (int i = 0; i < 20 * 600; i++) { // ten minutes in front of an empty chest
            rate.tick(0.2f);
            if (rate.ready())
                rate.onNothingFound();
        }
        // Items arrive: one comes out at the next look, and then the normal pace resumes.
        assertEquals(1, run(rate, 0.2f, ExtractionRate.INTERVAL));
        assertEquals(0, run(rate, 0.2f, 20 * 4));
        assertEquals(1, run(rate, 0.2f, 20 * 2));
    }
}
