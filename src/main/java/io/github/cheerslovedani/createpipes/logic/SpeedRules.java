package io.github.cheerslovedani.createpipes.logic;

import io.github.cheerslovedani.createpipes.pipe.PipeType;

/**
 * Item speed rules, taken from the {@code TransportConstants} and {@code PipeTransportItems}
 * classes of BuildCraft 7.1. Speeds are in blocks per tick.
 */
public final class SpeedRules {
    public static final float MIN_SPEED = 0.01f;
    public static final float MAX_SPEED = 0.15f;
    /** Booster pipes may throw items faster than anything in BuildCraft moved. */
    public static final float BOOST_MAX_SPEED = 0.3f;
    /** Rotation speed (RPM) at which a booster pipe throws items at {@link #BOOST_MAX_SPEED}. */
    public static final float FULL_SPEED_RPM = 256f;

    private SpeedRules() {
    }

    /** New speed of an item that just entered (or bounced inside) a pipe of the given type. */
    public static float onEnter(PipeType type, float speed) {
        speed = Math.min(speed, BOOST_MAX_SPEED);
        if (speed > MIN_SPEED)
            speed -= type.slowdown();
        return Math.max(speed, MIN_SPEED);
    }

    /** Every extracting pipe launches items at this speed, whatever its tier or rotation. */
    public static final float EXTRACTION_SPEED = 0.05f;

    /**
     * Speed a booster pipe throws items at: in proportion to rotation, reaching
     * {@link #BOOST_MAX_SPEED} at {@link #FULL_SPEED_RPM}. 0 when it stands still or turns slower than {@code minRpm};
     * rotation above {@code maxRpm} adds nothing.
     */
    public static float boostSpeed(float rpm, float minRpm, float maxRpm) {
        rpm = Math.abs(rpm);
        if (rpm == 0 || rpm < minRpm)
            return 0;
        return clamp(BOOST_MAX_SPEED * Math.min(rpm, maxRpm) / FULL_SPEED_RPM, MIN_SPEED, BOOST_MAX_SPEED);
    }

    private static float clamp(float value, float min, float max) {
        return value < min ? min : Math.min(value, max);
    }
}
