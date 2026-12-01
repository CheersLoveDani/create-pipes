package io.github.cheerslovedani.createpipes.logic;

import io.github.cheerslovedani.createpipes.pipe.PipeType;

/**
 * Item speed rules, taken from the {@code TransportConstants} and {@code PipeTransportItems}
 * classes of BuildCraft 7.1. Speeds are in blocks per tick.
 */
public final class SpeedRules {
    public static final float MIN_SPEED = 0.01f;
    public static final float MAX_SPEED = 0.15f;
    public static final float GOLD_MULTIPLIER = 4f;
    /** Rotation speed (RPM) at which an extracting pipe launches items at {@link #MAX_SPEED}. */
    public static final float FULL_SPEED_RPM = 256f;

    private SpeedRules() {
    }

    /** New speed of an item that just entered (or bounced inside) a pipe of the given type. */
    public static float onEnter(PipeType type, float speed) {
        if (type == PipeType.GOLD)
            return clamp(speed * GOLD_MULTIPLIER, MIN_SPEED * GOLD_MULTIPLIER, MAX_SPEED);
        speed = Math.min(speed, MAX_SPEED);
        if (speed > MIN_SPEED)
            speed -= type.slowdown();
        return Math.max(speed, MIN_SPEED);
    }

    /** Launch speed of an item pulled by a kinetic pipe turning at the given speed. */
    public static float extractionSpeed(float rpm) {
        return clamp(MAX_SPEED * Math.abs(rpm) / FULL_SPEED_RPM, MIN_SPEED, MAX_SPEED);
    }

    private static float clamp(float value, float min, float max) {
        return value < min ? min : Math.min(value, max);
    }
}
