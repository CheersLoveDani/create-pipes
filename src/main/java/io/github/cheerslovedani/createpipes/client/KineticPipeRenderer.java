package io.github.cheerslovedani.createpipes.client;

import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;

import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.blockentity.KineticPipeBlockEntity;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Draws the spinning gear when Flywheel's instanced rendering is unavailable (with instancing on,
 * the visual registered next to the block entity type draws it instead). Items inside the pipe are
 * drawn by {@link PipeItemRenderer}, as for every other pipe.
 */
public class KineticPipeRenderer extends KineticBlockEntityRenderer<KineticPipeBlockEntity> {
    public KineticPipeRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected SuperByteBuffer getRotatedModel(KineticPipeBlockEntity be, BlockState state) {
        return CachedBuffers.partialFacingVertical(ModPartialModels.GEAR, state, state.getValue(ItemPipeBlock.FACING));
    }

    @Override
    protected RenderType getRenderType(KineticPipeBlockEntity be, BlockState state) {
        return RenderType.cutoutMipped();
    }
}
