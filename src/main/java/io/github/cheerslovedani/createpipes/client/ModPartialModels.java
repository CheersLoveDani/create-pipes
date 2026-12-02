package io.github.cheerslovedani.createpipes.client;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import io.github.cheerslovedani.createpipes.CreatePipes;

/** Models drawn by code instead of by a block state. */
public final class ModPartialModels {
    /**
     * The cog of kinetic pipes: a small cogwheel with the middle cut out for the pipe, modelled
     * round the Y axis like Create's cogwheels and textured with Create's cogwheel texture.
     */
    public static final PartialModel COG = PartialModel.of(CreatePipes.asResource("block/pipe/cog"));

    /** A plug on each side of a pipe, indexed by {@code Direction.get3DDataValue()}. */
    public static final PartialModel[] PLUGS = new PartialModel[6];

    static {
        for (net.minecraft.core.Direction side : net.minecraft.core.Direction.values())
            PLUGS[side.get3DDataValue()] = PartialModel.of(CreatePipes.asResource("block/pipe/plug_" + side.getName()));
    }

    private ModPartialModels() {
    }

    public static void init() {
        // Loads the class before models are baked.
    }
}
