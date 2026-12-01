package io.github.cheerslovedani.createpipes.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ExtractionBatteryTest {
    private static final float ENERGY_PER_RPM = 0.125f;

    private static void run(ExtractionBattery battery, float rpm, int ticks) {
        for (int i = 0; i < ticks; i++)
            battery.charge(rpm, ENERGY_PER_RPM);
    }

    @Test
    void doesNothingWithoutRotation() {
        ExtractionBattery battery = new ExtractionBattery();
        run(battery, 0, 200);
        assertFalse(battery.ready());
        assertEquals(0, battery.itemsToPull(64));
    }

    @Test
    void neverPullsSoonerThanEightTicksAfterTheLastPull() {
        ExtractionBattery battery = new ExtractionBattery();
        run(battery, 256, ExtractionBattery.MIN_INTERVAL - 1);
        assertFalse(battery.ready());
        assertEquals(0, battery.itemsToPull(1));
        run(battery, 256, 1);
        assertTrue(battery.ready());
    }

    @Test
    void fastRotationPullsAWholeStackAtTheEarliestMoment() {
        ExtractionBattery battery = new ExtractionBattery();
        run(battery, 256, 8); // 256 energy: 25 items
        assertEquals(16, battery.itemsToPull(16));
    }

    @Test
    void waitsForTheFullIntervalIfItCannotAffordTheStack() {
        ExtractionBattery battery = new ExtractionBattery();
        run(battery, 64, 8); // 64 energy: 6 items, the stack has 64
        assertEquals(0, battery.itemsToPull(64));
        run(battery, 64, 8); // 16 ticks, 128 energy
        assertEquals(12, battery.itemsToPull(64));
    }

    @Test
    void slowRotationStillPullsSingleItems() {
        ExtractionBattery battery = new ExtractionBattery();
        run(battery, 8, 16); // 1 energy per tick
        assertEquals(1, battery.itemsToPull(64));
    }

    @Test
    void pullingEmptiesTheBatteryAndRestartsTheInterval() {
        ExtractionBattery battery = new ExtractionBattery();
        run(battery, 256, 16);
        battery.onPulled();
        assertEquals(0f, battery.energy());
        assertFalse(battery.ready());
    }

    @Test
    void energyIsCapped() {
        ExtractionBattery battery = new ExtractionBattery();
        run(battery, 256, 10_000);
        assertEquals(ExtractionBattery.CAPACITY, battery.energy());
        assertEquals(64, battery.itemsToPull(64));
    }

    @Test
    void fasterRotationMovesMoreItemsOverTime() {
        assertTrue(throughput(256) > throughput(64));
        assertTrue(throughput(64) > throughput(16));
        assertTrue(throughput(16) > 0);
    }

    /** Items pulled from an endless stack of 64 in one minute. */
    private static int throughput(float rpm) {
        ExtractionBattery battery = new ExtractionBattery();
        int total = 0;
        for (int tick = 0; tick < 1200; tick++) {
            battery.charge(rpm, ENERGY_PER_RPM);
            int pulled = battery.itemsToPull(64);
            if (pulled > 0) {
                total += pulled;
                battery.onPulled();
            }
        }
        return total;
    }

    @Test
    void anEmptyInventoryBacksOffInsteadOfBeingScannedEveryTick() {
        ExtractionBattery battery = new ExtractionBattery();
        run(battery, 256, 16);
        battery.onNothingFound();
        assertFalse(battery.ready());
        run(battery, 256, ExtractionBattery.MIN_INTERVAL);
        assertTrue(battery.ready());
    }

    @Test
    void obsidianReachCostsEnergyPerItemAndDistance() {
        ExtractionBattery battery = new ExtractionBattery();
        battery.setEnergy(100);
        assertEquals(10, battery.affordable(64, 10)); // distance 1
        assertEquals(2, battery.affordable(64, 40)); // distance 4
        assertEquals(64, battery.affordable(64, 0)); // touching the mouth is free
        battery.spend(80);
        assertEquals(20f, battery.energy());
        battery.spend(500);
        assertEquals(0f, battery.energy());
    }
}
