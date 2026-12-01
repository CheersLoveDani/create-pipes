package io.github.cheerslovedani.createpipes.client;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import io.github.cheerslovedani.createpipes.CreatePipes;

/** Models drawn by code instead of by a block state: the spinning gear of kinetic pipes. */
public final class ModPartialModels {
    /** Modelled round the Y axis, like Create's cogwheels. */
    public static final PartialModel GEAR = PartialModel.of(CreatePipes.asResource("block/pipe/gear"));

    private ModPartialModels() {
    }

    public static void init() {
        // Loads the class before models are baked.
    }
}
