package io.github.cheerslovedani.createpipes.block;

import javax.annotation.Nullable;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.ICogWheel;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntityTicker;

import io.github.cheerslovedani.createpipes.blockentity.KineticPipeBlockEntity;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;

/**
 * A pipe with a gear round it that needs rotational force: wooden and emerald pipes (extraction)
 * and the obsidian pipe (vacuum).
 *
 * <p>Like Create's mechanical pump it is a straight piece. {@code FACING} is the working end (the
 * inventory it pulls from, or the open mouth of an obsidian pipe), the other end joins the pipe
 * line, and the gear turns round that axis and meshes with cogwheels next to it.
 */
public class KineticPipeBlock extends ItemPipeBlock implements ICogWheel {
    private static final VoxelShape[][] SHAPES = new VoxelShape[3][64];

    public KineticPipeBlock(PipeType type, Properties properties) {
        super(type, properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACING);
    }

    // ------------------------------------------------------------------ pipe

    @Override
    public boolean allowsSide(BlockState state, Direction side) {
        Direction facing = state.getValue(FACING);
        if (type == PipeType.OBSIDIAN)
            return side == facing.getOpposite(); // the mouth stays open
        return side.getAxis() == facing.getAxis();
    }

    @Override
    protected BlockState placementBase(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction clickedOn = context.getClickedFace().getOpposite();
        Direction facing;
        if (type == PipeType.OBSIDIAN) {
            // Placed against a pipe: point the mouth away from it.
            boolean onPipe = level.getBlockState(pos.relative(clickedOn)).getBlock() instanceof ItemPipeBlock;
            facing = onPipe ? clickedOn.getOpposite() : context.getNearestLookingDirection();
        } else {
            facing = hasInventory(level, pos, clickedOn) ? clickedOn : null;
            if (facing == null)
                for (Direction side : DIRECTIONS)
                    if (hasInventory(level, pos, side)) {
                        facing = side;
                        break;
                    }
            if (facing == null)
                facing = context.getNearestLookingDirection();
        }
        return defaultBlockState().setValue(FACING, facing);
    }

    private static boolean hasInventory(Level level, BlockPos pos, Direction side) {
        BlockPos target = pos.relative(side);
        if (level.getBlockState(target).getBlock() instanceof ItemPipeBlock)
            return false;
        return level.getCapability(Capabilities.ItemHandler.BLOCK, target, side.getOpposite()) != null;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Axis axis = state.getValue(FACING).getAxis();
        // The model always shows both ends, so the shape does too.
        int mask = connectionMask(state)
                | 1 << Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE).get3DDataValue()
                | 1 << Direction.fromAxisAndDirection(axis, Direction.AxisDirection.NEGATIVE).get3DDataValue();
        VoxelShape shape = SHAPES[axis.ordinal()][mask];
        if (shape == null) {
            VoxelShape gear = switch (axis) {
                case X -> Block.box(6, 0, 0, 10, 16, 16);
                case Y -> Block.box(0, 6, 0, 16, 10, 16);
                case Z -> Block.box(0, 0, 6, 16, 16, 10);
            };
            SHAPES[axis.ordinal()][mask] = shape = Shapes.or(shape(mask), gear).optimize();
        }
        return shape;
    }

    @Override
    protected void removeBlockEntity(BlockState state, Level level, BlockPos pos, BlockState newState,
                                     boolean isMoving) {
        if (!level.isClientSide)
            io.github.cheerslovedani.createpipes.logistics.PipeRoutes.changed();
        IBE.onRemove(state, level, pos, newState);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> blockEntityType) {
        return new SmartBlockEntityTicker<>();
    }

    // ------------------------------------------------------------------ kinetics

    @Override
    public Axis getRotationAxis(BlockState state) {
        return state.getValue(FACING).getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return false;
    }

    /** Wrench: swap which end is the working end. */
    @Override
    public BlockState getRotatedBlockState(BlockState originalState, Direction targetedFace) {
        return originalState.setValue(FACING, originalState.getValue(FACING).getOpposite());
    }

    // The three methods below mirror Create's KineticBlock, which this class cannot extend.

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        if (!level.isClientSide)
            io.github.cheerslovedani.createpipes.logistics.PipeRoutes.changed();
        if (level.getBlockEntity(pos) instanceof KineticBlockEntity kinetic) {
            kinetic.preventSpeedUpdate = 0;
            if (oldState.getBlock() != state.getBlock() || state.hasBlockEntity() != oldState.hasBlockEntity())
                return;
            if (getRotationAxis(state) != getRotationAxis(oldState))
                return;
            // Only connections or the working end changed: the kinetic network is untouched.
            kinetic.preventSpeedUpdate = 2;
        }
    }

    @Override
    protected void updateIndirectNeighbourShapes(BlockState state, LevelAccessor level, BlockPos pos, int flags,
                                                 int recursionLeft) {
        if (level.isClientSide())
            return;
        if (!(level.getBlockEntity(pos) instanceof KineticBlockEntity kinetic) || kinetic.preventSpeedUpdate > 0)
            return;
        kinetic.warnOfMovement();
        kinetic.clearKineticInformation();
        kinetic.updateSpeed = true;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer,
                            ItemStack stack) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof KineticPipeBlockEntity pipe)
            pipe.showRotationIndicators();
    }
}
