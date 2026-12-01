package io.github.cheerslovedani.createpipes.logic;

/**
 * Turns rotation into extraction pulses the way a BuildCraft wooden pipe turns engine power into
 * them: energy builds up every tick, an item costs {@link #COST_PER_ITEM}, a pull never happens
 * sooner than {@link #MIN_INTERVAL} ticks after the last one, and between {@link #MIN_INTERVAL}
 * and {@link #FULL_INTERVAL} ticks the pipe only pulls if it can afford the whole stack.
 */
public final class ExtractionBattery {
    public static final float CAPACITY = 2560f;
    public static final float COST_PER_ITEM = 10f;
    public static final int MIN_INTERVAL = 8;
    public static final int FULL_INTERVAL = 16;

    private float energy;
    private int ticksSincePull;

    /** Call once per tick with the absolute rotation speed and the configured energy per RPM. */
    public void charge(float rpm, float energyPerRpm) {
        energy = Math.min(CAPACITY, energy + Math.abs(rpm) * energyPerRpm);
        if (ticksSincePull < FULL_INTERVAL)
            ticksSincePull++;
    }

    /** True when it is worth looking at the inventory at all. */
    public boolean ready() {
        return ticksSincePull >= MIN_INTERVAL && energy >= COST_PER_ITEM;
    }

    /** How many of {@code available} items to pull right now (0 = wait). */
    public int itemsToPull(int available) {
        if (!ready() || available <= 0)
            return 0;
        if (ticksSincePull < FULL_INTERVAL && energy < COST_PER_ITEM * available)
            return 0;
        return Math.min(available, (int) (energy / COST_PER_ITEM));
    }

    /** A pull happened: BuildCraft empties the battery and restarts the interval. */
    public void onPulled() {
        energy = 0;
        ticksSincePull = 0;
    }

    /** Nothing could be pulled: wait a full interval before scanning the inventory again. */
    public void onNothingFound() {
        ticksSincePull = 0;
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
