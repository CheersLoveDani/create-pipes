package io.github.cheerslovedani.createpipes.client;

import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;

import io.github.cheerslovedani.createpipes.blockentity.BoosterPipeBlockEntity;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Draws the turning shaft through a booster pipe when instanced rendering is unavailable (with it
 * on, the visual registered next to the block entity type does). The box is part of the block
 * model.
 */
public class BoosterPipeRenderer extends KineticBlockEntityRenderer<BoosterPipeBlockEntity> {
    public BoosterPipeRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected BlockState getRenderedBlockState(BoosterPipeBlockEntity be) {
        return shaft(getRotationAxisOf(be));
    }
}
