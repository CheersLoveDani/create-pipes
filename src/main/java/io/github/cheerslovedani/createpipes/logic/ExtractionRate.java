package io.github.cheerslovedani.createpipes.logic;

/**
 * Paces an extracting pipe. While it turns it earns a fraction of an item every tick; the pipe looks at its
 * inventory at most every {@link #INTERVAL} ticks and takes as many whole items as it has earned.
 *
 * <p>What it may save up is capped at one interval of earnings plus one item, so
 * a pipe that sat in front of an empty chest does not empty it in one go when something arrives.
 */
public final class ExtractionRate {
    public static final int INTERVAL = 8;

    private float earned;
    private int ticksSinceLook = INTERVAL;

    /**
     * Items per second of a pipe whose tier pulls {@code tierRate} once it turns at {@code minRpm}.
     * Rotation is a switch, not a throttle: 0 when still or too slow, the full rate otherwise.
     */
    public static float itemsPerSecond(float rpm, float minRpm, float tierRate) {
        rpm = Math.abs(rpm);
        return rpm <= 0 || rpm < minRpm ? 0 : tierRate;
    }

    /** Call once per tick. */
    public void tick(float itemsPerSecond) {
        // One spare item of room, so the fraction left after a pull is not lost.
        float cap = 1f + itemsPerSecond * INTERVAL / 20f;
        earned = Math.min(cap, earned + itemsPerSecond / 20f);
        if (ticksSinceLook < INTERVAL)
            ticksSinceLook++;
    }

    /** True when it is worth looking at the inventory. */
    public boolean ready() {
        return ticksSinceLook >= INTERVAL && earned >= 1f;
    }

    /** How many of {@code available} items to take now. */
    public int itemsToPull(int available) {
        return ready() ? Math.min(available, (int) earned) : 0;
    }

    public void onPulled(int count) {
        earned = Math.max(0, earned - count);
        ticksSinceLook = 0;
    }

    /** Nothing to take, or nowhere to send it: look again after a full interval. */
    public void onNothingFound() {
        ticksSinceLook = 0;
    }

    public float earned() {
        return earned;
    }

    public void setEarned(float earned) {
        this.earned = Math.max(0, earned);
    }
}
