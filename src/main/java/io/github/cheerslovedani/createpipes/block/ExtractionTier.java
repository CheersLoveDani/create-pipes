package io.github.cheerslovedani.createpipes.block;

import java.util.Locale;

import net.minecraft.util.StringRepresentable;

/**
 * How good an extracting or booster pipe is. Each tier is its own item, crafted from the tier
 * below with parts from Create.
 *
 * <p>An extracting pipe pulls at a fixed rate once it turns at its minimum speed; turning faster
 * changes nothing. A booster pipe throws faster the faster it turns, up to its maximum speed.
 */
public enum ExtractionTier implements StringRepresentable {
    BASIC(0, 64, 0.2f, 1, 1f),
    ANDESITE(32, 128, 0.8f, 1, 2f),
    BRASS(64, 256, 3.2f, 1, 4f),
    /** The multiplier of this tier is chosen on the pipe, from 1 to {@link #multiplier}. */
    PRECISION(128, 256, 1.6f, 16, 8f);

    private final int minRpm;
    private final int maxRpm;
    private final float itemsPerSecond;
    private final int multiplier;
    private final float stress;
    private final String id = name().toLowerCase(Locale.ROOT);

    ExtractionTier(int minRpm, int maxRpm, float itemsPerSecond, int multiplier, float stress) {
        this.minRpm = minRpm;
        this.maxRpm = maxRpm;
        this.itemsPerSecond = itemsPerSecond;
        this.multiplier = multiplier;
        this.stress = stress;
    }

    /** The slowest rotation the pipe works at. */
    public int minRpm() {
        return minRpm;
    }

    /** Boosters only: rotation above this adds no more speed. */
    public int maxRpm() {
        return maxRpm;
    }

    /** Extracting pipes only: items pulled each second, at a multiplier of 1. */
    public float itemsPerSecond() {
        return itemsPerSecond;
    }

    /** Largest multiplier of this tier: 1, except for {@link #PRECISION}. */
    public int multiplier() {
        return multiplier;
    }

    /** Stress impact in SU per RPM at the largest multiplier, before the config factor. */
    public float stress() {
        return stress;
    }

    public boolean isAdjustable() {
        return this == PRECISION;
    }

    @Override
    public String getSerializedName() {
        return id;
    }
}
