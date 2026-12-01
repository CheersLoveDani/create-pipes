package io.github.cheerslovedani.createpipes.blockentity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;

import dev.engine_room.flywheel.lib.transform.TransformStack;
import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import net.createmod.catnip.math.AngleHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Where the value box of a kinetic pipe sits: on the arm that joins the pipe line, between the cog
 * and the edge of the block. On top for a level pipe, on the north side for an upright one.
 */
public class PipeValueBox extends ValueBoxTransform {
    private static Direction side(BlockState state) {
        return state.getValue(ItemPipeBlock.FACING).getAxis().isVertical() ? Direction.NORTH : Direction.UP;
    }

    @Override
    public Vec3 getLocalOffset(LevelAccessor level, BlockPos pos, BlockState state) {
        if (!state.hasProperty(ItemPipeBlock.FACING))
            return null;
        Direction back = state.getValue(ItemPipeBlock.FACING).getOpposite();
        Direction side = side(state);
        double out = 4.25 / 16;
        double along = 5.5 / 16;
        return new Vec3(0.5 + side.getStepX() * out + back.getStepX() * along,
                0.5 + side.getStepY() * out + back.getStepY() * along,
                0.5 + side.getStepZ() * out + back.getStepZ() * along);
    }

    @Override
    public void rotate(LevelAccessor level, BlockPos pos, BlockState state, PoseStack ms) {
        Direction side = side(state);
        float yRot = AngleHelper.horizontalAngle(side) + 180;
        float xRot = side == Direction.UP ? 90 : 0;
        TransformStack.of(ms).rotateYDegrees(yRot).rotateXDegrees(xRot);
    }

    @Override
    public float getScale() {
        return 0.4f;
    }
}
