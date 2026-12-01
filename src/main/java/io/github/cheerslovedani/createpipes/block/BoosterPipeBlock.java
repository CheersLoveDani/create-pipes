package io.github.cheerslovedani.createpipes.block;

import io.github.cheerslovedani.createpipes.pipe.PipeType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A straight pipe through a small gearbox. A shaft runs across the pipe and out of both sides of
 * the box; rotation on it throws passing items onward, or back when it turns the other way. There
 * are no gears to see, so nothing suggests a cogwheel could mesh with it.
 *
 * <p>{@code FACING} only records which way the pipe runs. The shaft is level and across the pipe
 * for a level pipe, and runs east-west for an upright one.
 */
public class BoosterPipeBlock extends UpgradablePipeBlock {
    private static final VoxelShape[] SHAPES = new VoxelShape[3];

    public BoosterPipeBlock(PipeType type, Properties properties) {
        super(type, properties);
    }

    /** The axis of the shaft through the box. */
    public static Axis shaftAxis(BlockState state) {
        return state.getValue(FACING).getAxis() == Axis.X ? Axis.Z : Axis.X;
    }

    /** The way items are thrown at the given rotation speed, or null when the shaft stands still. */
    public static Direction throwDirection(BlockState state, float speed) {
        if (speed == 0)
            return null;
        boolean positive = speed > 0;
        return switch (state.getValue(FACING).getAxis()) {
            case X -> positive ? Direction.WEST : Direction.EAST;
            case Z -> positive ? Direction.SOUTH : Direction.NORTH;
            case Y -> positive ? Direction.DOWN : Direction.UP;
        };
    }

    @Override
    protected BlockState placementBase(BlockPlaceContext context) {
        Direction clickedOn = context.getClickedFace().getOpposite();
        boolean onPipe = context.getLevel().getBlockState(context.getClickedPos().relative(clickedOn))
                .getBlock() instanceof ItemPipeBlock;
        return defaultBlockState().setValue(FACING, onPipe ? clickedOn : context.getNearestLookingDirection());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Axis pipe = state.getValue(FACING).getAxis();
        VoxelShape shape = SHAPES[pipe.ordinal()];
        if (shape == null) {
            int ends = 1 << Direction.fromAxisAndDirection(pipe, Direction.AxisDirection.POSITIVE).get3DDataValue()
                    | 1 << Direction.fromAxisAndDirection(pipe, Direction.AxisDirection.NEGATIVE).get3DDataValue();
            VoxelShape box = switch (pipe) {
                case X -> Shapes.or(Block.box(3, 2, 2, 13, 14, 14), Block.box(6, 6, 0, 10, 10, 16));
                case Z -> Shapes.or(Block.box(2, 2, 3, 14, 14, 13), Block.box(0, 6, 6, 16, 10, 10));
                case Y -> Shapes.or(Block.box(2, 3, 2, 14, 13, 14), Block.box(0, 6, 6, 16, 10, 10));
            };
            SHAPES[pipe.ordinal()] = shape = Shapes.or(shape(ends), box).optimize();
        }
        return shape;
    }

    // ------------------------------------------------------------------ kinetics

    /** Driven through the shaft only. */
    @Override
    public boolean isSmallCog() {
        return false;
    }

    @Override
    public Axis getRotationAxis(BlockState state) {
        return shaftAxis(state);
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face.getAxis() == shaftAxis(state);
    }

    /** Nothing to swap: reverse the rotation to reverse the throw. */
    @Override
    public BlockState getRotatedBlockState(BlockState originalState, Direction targetedFace) {
        return originalState;
    }
}
