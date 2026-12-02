package io.github.cheerslovedani.createpipes.block;

import java.util.Locale;

import net.minecraft.util.StringRepresentable;

/** What the lamps of a logistics pipe show. */
public enum PipeStatus implements StringRepresentable {
    /** Dark: no other logistics pipe is joined to it. */
    OFF,
    /** Steady green: part of a network, nothing to do. */
    LINKED,
    /** Running lights: items on the way, or orders being worked on. */
    ACTIVE,
    /** Blinking red: something is wrong; the goggles say what. */
    FAULT;

    private final String id = name().toLowerCase(Locale.ROOT);

    @Override
    public String getSerializedName() {
        return id;
    }
}
