package io.github.cheerslovedani.createpipes.gametest;

import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.at;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.barrel;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.count;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.floor;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.insert;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.pipe;

import io.github.cheerslovedani.createpipes.CreatePipes;
import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.block.PipeCoverActions;
import io.github.cheerslovedani.createpipes.item.FacadeItem;
import io.github.cheerslovedani.createpipes.pipe.PipeCovers;
import io.github.cheerslovedani.createpipes.pipe.PipeHost;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import io.github.cheerslovedani.createpipes.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Plugs and facades. Tests click with a mock player, at a point worked out from the pipe's place. */
@GameTestHolder(CreatePipes.ID)
@PrefixGameTestTemplate(false)
public final class PipeCoverTests {
    private static final String EMPTY = "empty";

    private PipeCoverTests() {
    }

    private static PipeCovers covers(GameTestHelper helper, BlockPos pos) {
        BlockEntity be = helper.getBlockEntity(pos);
        return ((PipeHost) be).covers();
    }

    /** A click on the pipe at {@code pos}, on the arm or face towards {@code side} (as the test sees it). */
    private static BlockHitResult click(GameTestHelper helper, BlockPos pos, Direction side) {
        Direction real = helper.getTestRotation().rotate(side);
        BlockPos absolute = helper.absolutePos(pos);
        Vec3 point = Vec3.atCenterOf(absolute).add(real.getStepX() * 0.4, real.getStepY() * 0.4, real.getStepZ() * 0.4);
        // The face that was hit looks another way, as it does when the end of an arm is out of reach.
        Direction face = real.getAxis() == Direction.Axis.Y ? Direction.NORTH : Direction.UP;
        return new BlockHitResult(point, face, absolute, false);
    }

    private static boolean joined(GameTestHelper helper, BlockPos pos, Direction side) {
        return ItemPipeBlock.isConnected(helper.getBlockState(pos), helper.getTestRotation().rotate(side));
    }

    private static Player holding(GameTestHelper helper, ItemStack stack) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return player;
    }

    private static void fit(GameTestHelper helper, Player player, BlockPos pos, Direction side) {
        PipeCoverActions.fit(player.getMainHandItem(), helper.getLevel(), helper.absolutePos(pos), player,
                click(helper, pos, side));
    }

    // ------------------------------------------------------------------ plugs

    @GameTest(template = EMPTY)
    public static void aPlugPartsTwoPipes(GameTestHelper helper) {
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        barrel(helper, at(0, 2));
        helper.assertTrue(joined(helper, at(1, 2), Direction.EAST) && joined(helper, at(2, 2), Direction.WEST)
                && joined(helper, at(1, 2), Direction.WEST), "joined to begin with");
        Player player = holding(helper, new ItemStack(ModItems.PIPE_PLUG.get(), 3));
        fit(helper, player, at(1, 2), Direction.EAST);
        helper.assertTrue(covers(helper, at(1, 2)).plugged(helper.getTestRotation().rotate(Direction.EAST)),
                "the plug is in the side that was clicked");
        helper.assertTrue(!joined(helper, at(1, 2), Direction.EAST) && !joined(helper, at(2, 2), Direction.WEST),
                "and both pipes have let go");
        helper.assertTrue(joined(helper, at(1, 2), Direction.WEST), "the barrel on the other side is still joined");
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "one plug was used");
        fit(helper, player, at(1, 2), Direction.EAST);
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "a second does not fit the same side");
        fit(helper, player, at(1, 2), Direction.WEST);
        helper.assertTrue(!joined(helper, at(1, 2), Direction.WEST), "a plug parts a pipe from an inventory too");
        // Off again with an empty hand, sneaking.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        InteractionResult taken = PipeCoverActions.take(helper.getLevel(), helper.absolutePos(at(1, 2)), player,
                click(helper, at(1, 2), Direction.EAST));
        helper.assertTrue(taken.consumesAction() && player.getInventory().countItem(ModItems.PIPE_PLUG.get()) == 1,
                "the plug comes back to the player");
        helper.assertTrue(joined(helper, at(1, 2), Direction.EAST) && joined(helper, at(2, 2), Direction.WEST),
                "and the pipes join again");
        helper.assertTrue(PipeCoverActions.take(helper.getLevel(), helper.absolutePos(at(1, 2)), player,
                click(helper, at(1, 2), Direction.UP)) == InteractionResult.PASS, "nothing to take where nothing is");
        helper.succeed();
    }

    /** barrel - pipe - pipe - barrel, and a barrel above the first pipe behind a plug: nothing goes up. */
    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void itemsDoNotPassAPlug(GameTestHelper helper) {
        floor(helper, 0, 8);
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        barrel(helper, at(3, 2));
        barrel(helper, at(1, 2).above());
        Player player = holding(helper, new ItemStack(ModItems.PIPE_PLUG.get()));
        fit(helper, player, at(1, 2), Direction.UP);
        for (int i = 0; i < 8; i++) {
            int delay = 1 + i * 4;
            helper.runAfterDelay(delay, () -> insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.COAL)));
        }
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(count(helper, at(3, 2), Items.COAL) == 8, "all eight went along the line");
            helper.assertTrue(count(helper, at(1, 2).above(), Items.COAL) == 0, "none into the plugged-off barrel");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void aNewPipeDoesNotJoinAPluggedSide(GameTestHelper helper) {
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        Player player = holding(helper, new ItemStack(ModItems.PIPE_PLUG.get()));
        // No arm yet: the open face of the core is clicked.
        BlockPos absolute = helper.absolutePos(at(1, 2));
        Direction east = helper.getTestRotation().rotate(Direction.EAST);
        Vec3 point = Vec3.atCenterOf(absolute).add(east.getStepX() * 0.25, 0, east.getStepZ() * 0.25);
        PipeCoverActions.fit(player.getMainHandItem(), helper.getLevel(), absolute, player,
                new BlockHitResult(point, east, absolute, false));
        helper.assertTrue(covers(helper, at(1, 2)).plugged(east), "a click on the core means the face that was hit");
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        helper.assertTrue(!joined(helper, at(1, 2), Direction.EAST) && !joined(helper, at(2, 2), Direction.WEST),
                "a pipe placed next to a plug stays apart");
        pipe(helper, at(1, 2).above(), PipeType.COBBLESTONE);
        helper.assertTrue(joined(helper, at(1, 2), Direction.UP), "the other sides join as ever");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void gearedPipesTakeNoCovers(GameTestHelper helper) {
        pipe(helper, at(1, 2), PipeType.WOODEN);
        BlockEntity be = helper.getBlockEntity(at(1, 2));
        helper.assertTrue(((PipeHost) be).covers() == null, "an extractor pipe has no place for covers");
        Player player = holding(helper, new ItemStack(ModItems.PIPE_PLUG.get(), 2));
        fit(helper, player, at(1, 2), Direction.UP);
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "and the plug stays in hand");
        helper.succeed();
    }

    // ------------------------------------------------------------------ facades

    @GameTest(template = EMPTY)
    public static void aFacadeTakesTheLookOfABlock(GameTestHelper helper) {
        helper.setBlock(at(1, 2), Blocks.POLISHED_ANDESITE);
        barrel(helper, at(2, 2));
        helper.setBlock(at(3, 2), Blocks.OAK_SLAB);
        Player player = holding(helper, new ItemStack(ModItems.PIPE_FACADE.get(), 6));
        ItemStack stack = player.getMainHandItem();
        helper.assertTrue(FacadeItem.look(stack) == null, "blank to begin with");
        use(helper, player, at(2, 2));
        use(helper, player, at(3, 2));
        helper.assertTrue(FacadeItem.look(stack) == null, "a barrel has contents and a slab is no whole block");
        use(helper, player, at(1, 2));
        helper.assertTrue(FacadeItem.look(stack) != null && FacadeItem.look(stack).is(Blocks.POLISHED_ANDESITE),
                "polished andesite will do");
        helper.assertTrue(stack.getCount() == 6, "the whole stack takes the look and none is used up");
        // The server has no translations: the name is checked by its key and what it is given.
        helper.assertTrue(stack.getItem().getName(stack).getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents name
                && name.getKey().equals("item.createpipes.pipe_facade.of") && name.getArgs().length == 1,
                "and its name says so");
        helper.succeed();
    }

    private static void use(GameTestHelper helper, Player player, BlockPos pos) {
        BlockPos absolute = helper.absolutePos(pos);
        player.getMainHandItem().useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                player.getMainHandItem(), new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false)));
    }

    @GameTest(template = EMPTY)
    public static void aFacadeCoversASideWithoutPartingAnything(GameTestHelper helper) {
        pipe(helper, at(1, 2), PipeType.DIAMOND);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        Direction up = Direction.UP;
        Direction east = helper.getTestRotation().rotate(Direction.EAST);
        Player player = holding(helper, new ItemStack(ModItems.PIPE_FACADE.get(), 4));
        fit(helper, player, at(1, 2), Direction.UP);
        helper.assertTrue(covers(helper, at(1, 2)).facade(up) == null && player.getMainHandItem().getCount() == 4,
                "a blank facade is not fitted");
        FacadeItem.setLook(player.getMainHandItem(), Blocks.STONE_BRICKS.defaultBlockState());
        fit(helper, player, at(1, 2), Direction.UP);
        fit(helper, player, at(1, 2), Direction.EAST);
        PipeCovers covers = covers(helper, at(1, 2));
        helper.assertTrue(covers.facade(up) != null && covers.facade(up).is(Blocks.STONE_BRICKS) && covers.facade(east) != null,
                "one on top and one on the joined side");
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "two were used");
        helper.assertTrue(joined(helper, at(1, 2), Direction.EAST), "the pipes stay joined behind the facade");
        BlockPos absolute = helper.absolutePos(at(1, 2));
        BlockState state = helper.getLevel().getBlockState(absolute);
        double top = state.getShape(helper.getLevel(), absolute).max(Direction.Axis.Y);
        helper.assertTrue(top == 1.0, "the shape now reaches the top of the block: " + top);
        helper.assertTrue(state.getShape(helper.getLevel(), helper.absolutePos(at(2, 2))).max(Direction.Axis.Y) < 1.0,
                "the other pipe's does not");
        // Saved, loaded, and given back.
        BlockEntity be = helper.getBlockEntity(at(1, 2));
        CompoundTag saved = be.saveWithFullMetadata(helper.getLevel().registryAccess());
        pipe(helper, at(4, 2), PipeType.DIAMOND);
        BlockEntity copy = helper.getBlockEntity(at(4, 2));
        saved.putInt("x", copy.getBlockPos().getX());
        saved.putInt("y", copy.getBlockPos().getY());
        saved.putInt("z", copy.getBlockPos().getZ());
        copy.loadWithComponents(saved, helper.getLevel().registryAccess());
        helper.assertTrue(covers(helper, at(4, 2)).facade(up) != null && covers(helper, at(4, 2)).facade(up).is(Blocks.STONE_BRICKS),
                "facades are saved with the pipe");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        PipeCoverActions.take(helper.getLevel(), absolute, player, new BlockHitResult(
                Vec3.atCenterOf(absolute).add(0, 0.5, 0), Direction.UP, absolute, false));
        helper.assertTrue(covers.facade(up) == null, "taken off the top");
        ItemStack back = player.getInventory().getItem(0);
        helper.assertTrue(back.is(ModItems.PIPE_FACADE.get()) && FacadeItem.look(back) != null
                && FacadeItem.look(back).is(Blocks.STONE_BRICKS), "and it still looks like stone bricks");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void aBrokenPipeDropsItsCovers(GameTestHelper helper) {
        floor(helper, 0, 4);
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        Player player = holding(helper, new ItemStack(ModItems.PIPE_PLUG.get(), 2));
        fit(helper, player, at(1, 2), Direction.EAST);
        fit(helper, player, at(1, 2), Direction.WEST);
        ItemStack facades = new ItemStack(ModItems.PIPE_FACADE.get(), 1);
        FacadeItem.setLook(facades, Blocks.OAK_PLANKS.defaultBlockState());
        player.setItemInHand(InteractionHand.MAIN_HAND, facades);
        fit(helper, player, at(1, 2), Direction.UP);
        helper.getLevel().destroyBlock(helper.absolutePos(at(1, 2)), false);
        int plugs = 0;
        int plates = 0;
        for (var entity : helper.getEntities(net.minecraft.world.entity.EntityType.ITEM)) {
            if (entity.getItem().is(ModItems.PIPE_PLUG.get()))
                plugs += entity.getItem().getCount();
            if (entity.getItem().is(ModItems.PIPE_FACADE.get()) && FacadeItem.look(entity.getItem()) != null)
                plates += entity.getItem().getCount();
        }
        helper.assertTrue(plugs == 2 && plates == 1, "two plugs and a facade lie on the ground: " + plugs + ", " + plates);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void aClickOnAnArmMeansItsSide(GameTestHelper helper) {
        BlockPos pos = new BlockPos(10, 20, 30);
        Vec3 centre = Vec3.atCenterOf(pos);
        helper.assertTrue(PipeCovers.sideAt(centre.add(0.4, 0.25, 0), pos, Direction.UP) == Direction.EAST,
                "the top of the east arm is the east side");
        helper.assertTrue(PipeCovers.sideAt(centre.add(0, -0.45, 0.1), pos, Direction.SOUTH) == Direction.DOWN,
                "the side of the down arm is the down side");
        helper.assertTrue(PipeCovers.sideAt(centre.add(0.1, 0.25, -0.2), pos, Direction.UP) == Direction.UP,
                "on the core it is the face that was hit");
        helper.assertTrue(PipeCovers.sideAt(centre.add(-0.5, 0.3, 0.2), pos, Direction.WEST) == Direction.WEST,
                "and on a plate the plate's own side");
        PipeCovers covers = new PipeCovers();
        helper.assertTrue(covers.isEmpty() && covers.signature() == new PipeCovers().signature(), "empty to begin with");
        covers.setPlug(Direction.UP, true);
        covers.setFacade(Direction.NORTH, Blocks.STONE.defaultBlockState());
        helper.assertTrue(covers.plugMask() == 1 << Direction.UP.get3DDataValue()
                && covers.facadeMask() == 1 << Direction.NORTH.get3DDataValue() && !covers.isEmpty(), "one of each");
        PipeCovers copy = covers.copy();
        covers.setPlug(Direction.UP, false);
        helper.assertTrue(copy.plugged(Direction.UP) && copy.signature() != covers.signature(), "a copy does not change");
        helper.succeed();
    }

    /** Adventure mode: no fitting, no taking off. */
    @GameTest(template = EMPTY)
    public static void coversNeedLeaveToBuild(GameTestHelper helper) {
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        Player visitor = helper.makeMockPlayer(net.minecraft.world.level.GameType.ADVENTURE);
        visitor.getAbilities().mayBuild = false;
        visitor.setItemInHand(InteractionHand.MAIN_HAND, ModItems.PIPE_PLUG.asStack());
        fit(helper, visitor, at(1, 2), Direction.UP);
        helper.assertTrue(covers(helper, at(1, 2)).isEmpty(), "a visitor fits nothing");
        Player builder = holding(helper, ModItems.PIPE_PLUG.asStack());
        fit(helper, builder, at(1, 2), Direction.UP);
        helper.assertTrue(!covers(helper, at(1, 2)).isEmpty(), "a builder does");
        helper.succeed();
    }

    /** A facade of a glowing block lights its surroundings, and stops when it comes off or the pipe goes. */
    @GameTest(template = EMPTY)
    public static void aGlowingFacadeGivesLight(GameTestHelper helper) {
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        BlockPos absolute = helper.absolutePos(at(1, 2));
        ServerLevel level = helper.getLevel();
        helper.assertTrue(level.getBlockState(absolute).getLightEmission(level, absolute) == 0, "a bare pipe is dark");
        Player player = holding(helper, FacadeItem.of(ModItems.PIPE_FACADE.get(), Blocks.STONE_BRICKS.defaultBlockState()));
        fit(helper, player, at(1, 2), Direction.DOWN);
        helper.assertTrue(level.getBlockState(absolute).getLightEmission(level, absolute) == 0, "stone bricks give none");
        player.setItemInHand(InteractionHand.MAIN_HAND, FacadeItem.of(ModItems.PIPE_FACADE.get(), Blocks.GLOWSTONE.defaultBlockState()));
        fit(helper, player, at(1, 2), Direction.UP);
        helper.assertTrue(level.getBlockState(absolute).getLightEmission(level, absolute) == 15, "glowstone gives 15");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        PipeCoverActions.take(level, absolute, player, new BlockHitResult(
                Vec3.atCenterOf(absolute).add(0, 0.5, 0), Direction.UP, absolute, false));
        helper.assertTrue(level.getBlockState(absolute).getLightEmission(level, absolute) == 0, "dark again once it is off");
        player.setItemInHand(InteractionHand.MAIN_HAND, FacadeItem.of(ModItems.PIPE_FACADE.get(), Blocks.GLOWSTONE.defaultBlockState()));
        fit(helper, player, at(1, 2), Direction.UP);
        level.destroyBlock(absolute, false);
        helper.assertTrue(level.getAuxLightManager(absolute).getLightAt(absolute) == 0, "no light left behind by a broken pipe");
        helper.succeed();
    }
}
