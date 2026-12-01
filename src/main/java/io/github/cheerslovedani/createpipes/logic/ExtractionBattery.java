package io.github.cheerslovedani.createpipes.logic;

/**
 * The energy store of an obsidian pipe: rotation charges it every tick, and sucking an item in
 * costs {@link #COST_PER_ITEM} for every block of distance.
 */
public final class ExtractionBattery {
    public static final float CAPACITY = 2560f;
    public static final float COST_PER_ITEM = 10f;

    private float energy;

    /** Call once per tick with the absolute rotation speed and the configured energy per RPM. */
    public void charge(float rpm, float energyPerRpm) {
        energy = Math.min(CAPACITY, energy + Math.abs(rpm) * energyPerRpm);
    }

    /** How many of {@code count} items can be paid for at {@code costPerItem} each. */
    public int affordable(int count, float costPerItem) {
        if (costPerItem <= 0)
            return count;
        return Math.min(count, (int) (energy / costPerItem));
    }

    public void spend(float amount) {
        energy = Math.max(0, energy - amount);
    }

    public float energy() {
        return energy;
    }

    public void setEnergy(float energy) {
        this.energy = Math.max(0, Math.min(CAPACITY, energy));
    }
}
