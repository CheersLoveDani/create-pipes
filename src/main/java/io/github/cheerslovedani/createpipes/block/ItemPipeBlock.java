package io.github.cheerslovedani.createpipes.block;

import io.github.cheerslovedani.createpipes.pipe.PipeCovers;
import javax.annotation.Nullable;

import com.simibubi.create.content.equipment.wrench.IWrenchable;

import io.github.cheerslovedani.createpipes.blockentity.ExtractionPipeBlockEntity;
import io.github.cheerslovedani.createpipes.logic.ConnectionRules;
import io.github.cheerslovedani.createpipes.logistics.PipeRoutes;
import io.github.cheerslovedani.createpipes.pipe.PipeHost;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import io.github.cheerslovedani.createpipes.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.Tags;
import com.simibubi.create.content.logistics.funnel.AbstractFunnelBlock;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * A plain item pipe: eight pixels thick, with one boolean per side saying whether it is joined to
 * the neighbour there. Subclasses add an output side, a colour or a gear.
 */
public class ItemPipeBlock extends Block implements SimpleWaterloggedBlock, IWrenchable, EntityBlock {
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    /** Output side (iron, daizuli) or the side a kinetic pipe works on. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final EnumProperty<DyeColor> COLOR = EnumProperty.create("color", DyeColor.class);
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    /** The lamps of a logistics pipe. */
    public static final EnumProperty<PipeStatus> STATUS = EnumProperty.create("status", PipeStatus.class);

    protected static final Direction[] DIRECTIONS = Direction.values();
    private static final java.util.Map<Integer, VoxelShape> FACADE_SHAPES = new java.util.concurrent.ConcurrentHashMap<>();
    /** Connection property per side, indexed by {@link Direction#get3DDataValue()}. */
    private static final BooleanProperty[] SIDES = {
            BlockStateProperties.DOWN, BlockStateProperties.UP, BlockStateProperties.NORTH,
            BlockStateProperties.SOUTH, BlockStateProperties.WEST, BlockStateProperties.EAST
    };
    private static final VoxelShape[] SHAPES = new VoxelShape[64];
    private static final int RETRY_TICKS = 40;

    protected final PipeType type;

    public ItemPipeBlock(PipeType type, Properties properties) {
        super(properties);
        this.type = type;
        BlockState state = stateDefinition.any().setValue(WATERLOGGED, false);
        for (BooleanProperty side : SIDES)
            state = state.setValue(side, false);
        registerDefaultState(state);
    }

    public PipeType type() {
        return type;
    }

    public static BooleanProperty sideProperty(Direction side) {
        return SIDES[side.get3DDataValue()];
    }

    public static boolean isConnected(BlockState state, Direction side) {
        return state.getValue(SIDES[side.get3DDataValue()]);
    }

    /** Bit per connected side, indexed by {@link Direction#get3DDataValue()}. */
    public static int connectionMask(BlockState state) {
        int mask = 0;
        for (int i = 0; i < 6; i++)
            if (state.getValue(SIDES[i]))
                mask |= 1 << i;
        return mask;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SIDES).add(WATERLOGGED);
    }

    // ------------------------------------------------------------------ connections

    /** Whether this pipe can have a connection on that side at all. */
    public boolean allowsSide(BlockState state, Direction side) {
        return true;
    }

    public boolean connectsTo(BlockGetter level, BlockPos pos, BlockState state, Direction side) {
        if (!allowsSide(state, side) || plugged(level, pos, side))
            return false;
        BlockPos neighbourPos = pos.relative(side);
        BlockState neighbour = level.getBlockState(neighbourPos);
        if (neighbour.getBlock() instanceof ItemPipeBlock other)
            return ConnectionRules.canPipesConnect(type, other.type)
                    && other.allowsSide(neighbour, side.getOpposite())
                    && !plugged(level, neighbourPos, side.getOpposite());
        // A funnel mounted on this pipe feeds it. It has no inventory of its own to find, and
        // nothing is ever routed towards it; the arm is there so the two look joined.
        if (neighbour.getBlock() instanceof AbstractFunnelBlock && AbstractFunnelBlock.getFunnelFacing(neighbour) == side)
            return true;
        if (!type.connectsToInventories() || !(level instanceof Level world))
            return false;
        IItemHandler handler = world.getCapability(Capabilities.ItemHandler.BLOCK, neighbourPos, side.getOpposite());
        return handler != null && handler.getSlots() > 0;
    }

    /** Whether a plug has been fitted to that side of the pipe at {@code pos}. */
    public static boolean plugged(BlockGetter level, BlockPos pos, Direction side) {
        PipeCovers covers = level.getBlockEntity(pos) instanceof PipeHost host ? host.covers() : null;
        return covers != null && covers.plugged(side);
    }

    /** Works out every connection afresh, for when something other than a neighbour changed. */
    public void refreshConnections(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() != this)
            return;
        BlockState updated = afterConnectionChange(withConnections(state, level, pos));
        if (updated != state)
            level.setBlock(pos, updated, Block.UPDATE_ALL);
        else
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
        // A neighbouring pipe looks at this pipe's plugs too.
        for (Direction side : DIRECTIONS) {
            BlockPos other = pos.relative(side);
            BlockState neighbour = level.getBlockState(other);
            if (neighbour.getBlock() instanceof ItemPipeBlock pipe) {
                BlockState fixed = pipe.recheckSide(neighbour, level, other, pos);
                if (fixed != neighbour)
                    level.setBlock(other, fixed, Block.UPDATE_ALL);
            }
        }
    }

    protected BlockState withConnections(BlockState state, BlockGetter level, BlockPos pos) {
        for (Direction side : DIRECTIONS)
            state = state.setValue(sideProperty(side), connectsTo(level, pos, state, side));
        return state;
    }

    /** Lets subclasses react after any connection changed (for example to pick a valid output). */
    protected BlockState afterConnectionChange(BlockState state) {
        return state;
    }

    /** The state before connections are worked out; subclasses choose their facing here. */
    protected BlockState placementBase(BlockPlaceContext context) {
        return defaultBlockState();
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = placementBase(context)
                .setValue(WATERLOGGED, level.getFluidState(pos).getType() == Fluids.WATER);
        return afterConnectionChange(withConnections(state, level, pos));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbourState,
                                     LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        if (state.getValue(WATERLOGGED))
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        boolean connected = connectsTo(level, pos, state, direction);
        if (connected == isConnected(state, direction))
            return state;
        return afterConnectionChange(state.setValue(sideProperty(direction), connected));
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos,
                                   boolean isMoving) {
        if (level.isClientSide)
            return;
        BlockState updated = recheckSide(state, level, pos, fromPos);
        if (updated != state)
            level.setBlock(pos, updated, Block.UPDATE_ALL);
    }

    /**
     * Re-evaluates the connection towards a neighbour that just changed. This catches inventories
     * that appear without a shape update, such as a block entity gaining an item handler.
     */
    protected BlockState recheckSide(BlockState state, Level level, BlockPos pos, BlockPos neighbourPos) {
        Direction side = Direction.fromDelta(neighbourPos.getX() - pos.getX(), neighbourPos.getY() - pos.getY(),
                neighbourPos.getZ() - pos.getZ());
        if (side == null)
            return state;
        boolean connected = connectsTo(level, pos, state, side);
        if (!connected)
            lookAgainLater(level, pos, side);
        if (connected == isConnected(state, side))
            return state;
        return afterConnectionChange(state.setValue(sideProperty(side), connected));
    }

    /**
     * Some inventories are not ready when they are placed, and say nothing when they are: a
     * storage network's proxy has no slots until it has found its network. A pipe with a block
     * entity beside it that it did not join looks once more, two seconds on.
     */
    private void lookAgainLater(Level level, BlockPos pos, Direction side) {
        if (level.isClientSide || !type.connectsToInventories())
            return;
        BlockState neighbour = level.getBlockState(pos.relative(side));
        if (neighbour.hasBlockEntity() && !(neighbour.getBlock() instanceof ItemPipeBlock))
            level.scheduleTick(pos, this, RETRY_TICKS);
    }

    @Override
    protected void tick(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos,
                        net.minecraft.util.RandomSource random) {
        BlockState updated = afterConnectionChange(withConnections(state, level, pos));
        if (updated != state)
            level.setBlock(pos, updated, Block.UPDATE_ALL);
        if (!type.connectsToInventories())
            return;
        // An inventory with no slots yet may still get some: keep looking while there is one.
        for (Direction side : DIRECTIONS) {
            if (isConnected(updated, side) || !allowsSide(updated, side) || plugged(level, pos, side)
                    || level.getBlockState(pos.relative(side)).getBlock() instanceof ItemPipeBlock)
                continue;
            IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos.relative(side), side.getOpposite());
            if (handler != null && handler.getSlots() == 0) {
                level.scheduleTick(pos, this, RETRY_TICKS);
                return;
            }
        }
    }

    // ------------------------------------------------------------------ interaction

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        // A wrench in hand means the player wants to wrench, not to open the filter.
        if (player.getMainHandItem().is(Tags.Items.TOOLS_WRENCH))
            return InteractionResult.PASS;
        if (player.isShiftKeyDown() && player.getMainHandItem().isEmpty()) {
            InteractionResult taken = PipeCoverActions.take(level, pos, player, hit);
            if (taken != InteractionResult.PASS)
                return taken;
        }
        BlockEntity be = level.getBlockEntity(pos);
        MenuProvider provider = be instanceof MenuProvider direct ? direct
                : be instanceof ExtractionPipeBlockEntity extraction && extraction.hasFilter()
                        ? extraction.menuProvider() : null;
        if (provider == null)
            return InteractionResult.PASS;
        if (!level.isClientSide)
            player.openMenu(provider, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (PipeCoverActions.isCover(stack))
            return PipeCoverActions.fit(stack, level, pos, player, hit);
        if (state.hasProperty(COLOR) && stack.getItem() instanceof DyeItem dye && player.mayBuild()) {
            if (state.getValue(COLOR) == dye.getDyeColor())
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (!level.isClientSide)
                level.setBlock(pos, state.setValue(COLOR, dye.getDyeColor()), Block.UPDATE_ALL);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** Called for every change of state too, so routes are worked out afresh after any change. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        if (!level.isClientSide && !onlyLamps(oldState, state))
            PipeRoutes.changed();
        if (!state.is(oldState.getBlock()))
            for (Direction side : DIRECTIONS)
                if (!isConnected(state, side))
                    lookAgainLater(level, pos, side);
        super.onPlace(state, level, pos, oldState, isMoving);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!level.isClientSide && !onlyLamps(state, newState))
            PipeRoutes.changed();
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof PipeHost host) {
            host.transport().dropAll();
            if (host.covers() != null && !level.isClientSide)
                PipeCoverActions.drop(level, pos, host.covers());
        }
        if (!state.is(newState.getBlock()) && level.getAuxLightManager(pos) != null)
            level.getAuxLightManager(pos).removeLightAt(pos);
        removeBlockEntity(state, level, pos, newState, isMoving);
    }

    // ------------------------------------------------------------------ light of facades

    @Override
    public boolean hasDynamicLightEmission(BlockState state) {
        return true;
    }

    @Override
    public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos) {
        net.neoforged.neoforge.common.world.AuxiliaryLightManager lights = level.getAuxLightManager(pos);
        return lights == null ? 0 : lights.getLightAt(pos);
    }

    /** Whether the two states differ in nothing but their lamps, which no route depends on. */
    private static boolean onlyLamps(BlockState before, BlockState after) {
        return before.getBlock() == after.getBlock() && before.hasProperty(STATUS)
                && before.setValue(STATUS, after.getValue(STATUS)) == after;
    }

    protected void removeBlockEntity(BlockState state, Level level, BlockPos pos, BlockState newState,
                                     boolean isMoving) {
        super.onRemove(state, level, pos, newState, isMoving);
    }

    // ------------------------------------------------------------------ block entity

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return ModBlockEntities.typeFor(type).create(pos, state);
    }

    // ------------------------------------------------------------------ shape and misc

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return withFacades(shape(connectionMask(state)), connectionMask(state), level, pos);
    }

    /** Adds the plates of any facades on the pipe at {@code pos} to its shape. */
    protected static VoxelShape withFacades(VoxelShape shape, int mask, BlockGetter level, BlockPos pos) {
        PipeCovers covers = level.getBlockEntity(pos) instanceof PipeHost host ? host.covers() : null;
        int facades = covers == null ? 0 : covers.facadeMask();
        if (facades == 0)
            return shape;
        return FACADE_SHAPES.computeIfAbsent(mask | facades << 6, key -> {
            VoxelShape all = shape;
            for (Direction side : DIRECTIONS)
                if ((facades & 1 << side.get3DDataValue()) != 0)
                    all = Shapes.or(all, plate(side));
            return all.optimize();
        });
    }

    private static VoxelShape plate(Direction side) {
        return switch (side) {
            case DOWN -> Block.box(0, 0, 0, 16, 1, 16);
            case UP -> Block.box(0, 15, 0, 16, 16, 16);
            case NORTH -> Block.box(0, 0, 0, 16, 16, 1);
            case SOUTH -> Block.box(0, 0, 15, 16, 16, 16);
            case WEST -> Block.box(0, 0, 0, 1, 16, 16);
            case EAST -> Block.box(15, 0, 0, 16, 16, 16);
        };
    }

    protected static VoxelShape shape(int mask) {
        VoxelShape shape = SHAPES[mask];
        if (shape == null) {
            shape = Block.box(4, 4, 4, 12, 12, 12);
            for (Direction side : DIRECTIONS)
                if ((mask & (1 << side.get3DDataValue())) != 0)
                    shape = Shapes.or(shape, arm(side));
            SHAPES[mask] = shape = shape.optimize();
        }
        return shape;
    }

    private static VoxelShape arm(Direction side) {
        return switch (side) {
            case DOWN -> Block.box(4, 0, 4, 12, 4, 12);
            case UP -> Block.box(4, 12, 4, 12, 16, 12);
            case NORTH -> Block.box(4, 4, 0, 12, 12, 4);
            case SOUTH -> Block.box(4, 4, 12, 12, 12, 16);
            case WEST -> Block.box(0, 4, 4, 4, 12, 12);
            case EAST -> Block.box(12, 4, 4, 16, 12, 12);
        };
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return !state.getValue(WATERLOGGED);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState rotated = state;
        for (Direction side : DIRECTIONS)
            rotated = rotated.setValue(sideProperty(rotation.rotate(side)), isConnected(state, side));
        if (state.hasProperty(FACING))
            rotated = rotated.setValue(FACING, rotation.rotate(state.getValue(FACING)));
        return rotated;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState result = state;
        for (Direction side : DIRECTIONS)
            result = result.setValue(sideProperty(mirror.mirror(side)), isConnected(state, side));
        if (state.hasProperty(FACING))
            result = result.setValue(FACING, mirror.mirror(state.getValue(FACING)));
        return result;
    }
}
