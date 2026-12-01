package io.github.cheerslovedani.createpipes.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ExtractionBatteryTest {
    @Test
    void energyIsCapped() {
        ExtractionBattery battery = new ExtractionBattery();
        for (int i = 0; i < 100_000; i++)
            battery.charge(256, 1f);
        assertEquals(ExtractionBattery.CAPACITY, battery.energy());
    }

    @Test
    void reachCostsEnergyPerItemAndDistance() {
        ExtractionBattery battery = new ExtractionBattery();
        battery.setEnergy(100);
        assertEquals(10, battery.affordable(64, ExtractionBattery.COST_PER_ITEM));
        assertEquals(2, battery.affordable(64, ExtractionBattery.COST_PER_ITEM * 4));
        assertEquals(5, battery.affordable(5, ExtractionBattery.COST_PER_ITEM));
        battery.spend(80);
        assertEquals(20f, battery.energy());
        battery.spend(500);
        assertEquals(0f, battery.energy());
    }
}
