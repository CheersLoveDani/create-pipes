package io.github.cheerslovedani.createpipes.gametest;

import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.at;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.barrel;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.count;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.floor;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.fullBarrel;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.insert;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.kineticPipe;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.pipe;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.place;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.power;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.transport;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.simibubi.create.AllItems;
import com.simibubi.create.content.equipment.wrench.IWrenchable;

import io.github.cheerslovedani.createpipes.CreatePipes;
import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.blockentity.DiamondPipeBlockEntity;
import io.github.cheerslovedani.createpipes.blockentity.ExtractionPipeBlockEntity;
import io.github.cheerslovedani.createpipes.config.PipesConfig;
import io.github.cheerslovedani.createpipes.logic.FilterMode;
import io.github.cheerslovedani.createpipes.logic.SpeedRules;
import io.github.cheerslovedani.createpipes.net.PipeItemsPayload;
import io.github.cheerslovedani.createpipes.pipe.PipeHost;
import io.github.cheerslovedani.createpipes.pipe.PipeTransport;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import io.github.cheerslovedani.createpipes.pipe.TravellingItem;
import io.github.cheerslovedani.createpipes.registry.ModBlocks;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.network.connection.ConnectionType;

/**
 * Edge cases: things changing while items are on their way, limits, tools, and randomised networks
 * that must never lose or duplicate an item.
 */
@GameTestHolder(CreatePipes.ID)
@PrefixGameTestTemplate(false)
public final class PipeEdgeCaseTests {
    private static final String EMPTY = "empty";
    private static final String LARGE = "empty_large";

    private PipeEdgeCaseTests() {
    }

    private static TravellingItem slow(Item item, int count) {
        return new TravellingItem(new ItemStack(item, count), 0.05f);
    }

    /** Item entities of one kind inside (and just around) the test area. */
    private static int onGround(GameTestHelper helper, Item item, int sizeX, int sizeZ) {
        BlockPos min = helper.absolutePos(new BlockPos(0, 0, 0));
        BlockPos max = helper.absolutePos(new BlockPos(sizeX, 4, sizeZ));
        AABB box = AABB.encapsulatingFullBlocks(min, max).inflate(2);
        int total = 0;
        for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class, box))
            if (entity.isAlive() && entity.getItem().is(item))
                total += entity.getItem().getCount();
        return total;
    }

    private static int onGround(GameTestHelper helper, Item item) {
        return onGround(helper, item, 8, 4);
    }

    private static UseOnContext wrenchOn(GameTestHelper helper, BlockPos pos, Direction face) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos absolute = helper.absolutePos(pos);
        return new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, AllItems.WRENCH.asStack(),
                new BlockHitResult(Vec3.atCenterOf(absolute), face, absolute, false));
    }

    private static void wrench(GameTestHelper helper, BlockPos pos, Direction face) {
        BlockState state = helper.getBlockState(pos);
        ((IWrenchable) state.getBlock()).onWrenched(state, wrenchOn(helper, pos, face));
    }

    // ------------------------------------------------------------------ changes while items travel

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void removingTheDestinationDropsItemsInsteadOfLosingThem(GameTestHelper helper) {
        floor(helper, 0, 8);
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        barrel(helper, at(3, 2));
        transport(helper, at(1, 2)).insert(slow(Items.REDSTONE, 7), Direction.WEST, 0f);
        helper.runAfterDelay(4, () -> helper.setBlock(at(3, 2), Blocks.AIR));
        helper.succeedWhen(() -> helper.assertTrue(onGround(helper, Items.REDSTONE) == 7, "7 on the ground"));
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void removingTheNextPipeDropsItemsAtTheOpenEnd(GameTestHelper helper) {
        floor(helper, 0, 8);
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        barrel(helper, at(3, 2));
        transport(helper, at(1, 2)).insert(slow(Items.REDSTONE, 7), Direction.WEST, 0f);
        helper.runAfterDelay(4, () -> helper.setBlock(at(2, 2), Blocks.AIR));
        helper.succeedWhen(() -> {
            helper.assertTrue(onGround(helper, Items.REDSTONE) == 7, "7 on the ground");
            helper.assertTrue(transport(helper, at(1, 2)).isEmpty(), "pipe is empty again");
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void addingAnInventoryLaterConnectsAndIsUsed(GameTestHelper helper) {
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        helper.assertBlockProperty(at(2, 2), ItemPipeBlock.sideProperty(Direction.EAST), false);
        helper.setBlock(at(3, 2), Blocks.BARREL);
        helper.assertBlockProperty(at(2, 2), ItemPipeBlock.sideProperty(Direction.EAST), true);
        insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.REDSTONE, 9));
        helper.succeedWhen(() -> helper.assertTrue(count(helper, at(3, 2), Items.REDSTONE) == 9, "delivered"));
    }

    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void aStackThatOnlyPartlyFitsIsSplitNotLost(GameTestHelper helper) {
        floor(helper, 0, 8);
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        fullBarrel(helper, at(3, 2), Items.DIRT);
        Container container = helper.getBlockEntity(at(3, 2));
        container.setItem(0, new ItemStack(Items.REDSTONE, 60)); // room for 4 more
        insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.REDSTONE, 10));
        helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(3, 2), Items.REDSTONE) == 64, "the barrel is topped up");
            helper.assertTrue(onGround(helper, Items.REDSTONE) == 6, "the other 6 drop");
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void ironPipeKeepsItemsCirculatingUntilThereIsRoom(GameTestHelper helper) {
        floor(helper, 0, 8);
        pipe(helper, at(1, 2), PipeType.IRON);
        pipe(helper, at(2, 2), PipeType.IRON);
        fullBarrel(helper, at(3, 2), Items.DIRT);
        helper.setBlock(at(2, 2), helper.getBlockState(at(2, 2)).setValue(ItemPipeBlock.FACING, Direction.EAST));
        // Both ends blocked: the barrel is full and the west end of the first pipe is open air.
        insert(helper, at(2, 2), Direction.WEST, new ItemStack(Items.REDSTONE, 5));
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(onGround(helper, Items.REDSTONE) == 0, "nothing may drop from bouncing pipes");
            Container container = helper.getBlockEntity(at(3, 2));
            container.setItem(0, ItemStack.EMPTY);
        });
        helper.succeedWhen(() -> helper.assertTrue(count(helper, at(3, 2), Items.REDSTONE) == 5, "delivered"));
    }

    // ------------------------------------------------------------------ item data, directions

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void itemDataSurvivesTheTrip(GameTestHelper helper) {
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.LAPIS);
        pipe(helper, at(3, 2), PipeType.QUARTZ);
        barrel(helper, at(4, 2));
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.set(DataComponents.CUSTOM_NAME, Component.literal("Pipe Cleaner"));
        sword.setDamageValue(17);
        insert(helper, at(1, 2), Direction.WEST, sword.copy());
        helper.succeedWhen(() -> {
            Container container = helper.getBlockEntity(at(4, 2));
            helper.assertTrue(ItemStack.matches(container.getItem(0), sword), "same item, name and damage");
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void itemsTravelUpAndDown(GameTestHelper helper) {
        // Up two pipes, across two, down into a barrel.
        List<BlockPos> line = List.of(new BlockPos(2, 1, 2), new BlockPos(2, 2, 2), new BlockPos(2, 3, 2),
                new BlockPos(3, 3, 2), new BlockPos(4, 3, 2));
        helper.setBlock(new BlockPos(4, 2, 2), Blocks.BARREL);
        for (BlockPos pos : line)
            helper.setBlock(pos, ModBlocks.get(PipeType.STONE).getDefaultState());
        for (BlockPos pos : line) // second pass, so each pipe sees both neighbours
            pipe(helper, pos, PipeType.STONE);
        helper.assertBlockProperty(new BlockPos(4, 3, 2), ItemPipeBlock.sideProperty(Direction.DOWN), true);
        insert(helper, new BlockPos(2, 1, 2), Direction.DOWN, new ItemStack(Items.REDSTONE, 12));
        helper.succeedWhen(() -> helper.assertTrue(count(helper, new BlockPos(4, 2, 2), Items.REDSTONE) == 12,
                "delivered round two corners"));
    }

    // ------------------------------------------------------------------ extraction

    /** With nothing behind it the pipe still pulls: items come out of its open end, straight on. */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void extractorWithNoLineBehindItSpitsItemsOutOfItsOpenEnd(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(1, 2), new ItemStack(Items.REDSTONE, 64));
        kineticPipe(helper, at(2, 2), PipeType.WOODEN, Direction.WEST);
        power(helper, at(2, 2));
        helper.runAtTickTime(100, () -> {
            int left = count(helper, at(1, 2), Items.REDSTONE);
            int dropped = onGround(helper, Items.REDSTONE);
            helper.assertTrue(dropped > 0, "items came out");
            helper.assertTrue(left + dropped + inPipe(helper) == 64, "nothing lost: " + left + " + " + dropped);
            for (var entity : helper.getEntities(net.minecraft.world.entity.EntityType.ITEM)) {
                var pos = entity.position().subtract(net.minecraft.world.phys.Vec3.atLowerCornerOf(
                        helper.absolutePos(BlockPos.ZERO)));
                helper.assertTrue(pos.x > 3.0 && Math.abs(pos.z - 2.5) < 0.3, "out of the far end, in line: " + pos);
            }
            helper.succeed();
        });
    }

    private static int inPipe(GameTestHelper helper) {
        int total = 0;
        for (TravellingItem item : transport(helper, at(2, 2)).items())
            total += item.stack.getCount();
        return total;
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void reverseRotationExtractsToo(GameTestHelper helper) {
        barrel(helper, at(1, 2), new ItemStack(Items.REDSTONE, 64));
        kineticPipe(helper, at(2, 2), PipeType.WOODEN, Direction.WEST);
        pipe(helper, at(3, 2), PipeType.COBBLESTONE);
        barrel(helper, at(4, 2));
        power(helper, at(2, 2), -256);
        helper.succeedWhen(() -> helper.assertTrue(count(helper, at(4, 2), Items.REDSTONE) == 64, "moved"));
    }

    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void extractionIntoABlockedLineLosesNothing(GameTestHelper helper) {
        floor(helper, 0, 8);
        fullBarrel(helper, at(1, 2), Items.REDSTONE);
        kineticPipe(helper, at(2, 2), PipeType.WOODEN, Direction.WEST);
        pipe(helper, at(3, 2), PipeType.IRON);
        fullBarrel(helper, at(4, 2), Items.DIRT);
        power(helper, at(2, 2));
        int total = 27 * 64;
        helper.runAtTickTime(250, () -> {
            int inPipes = 0;
            for (int x = 2; x <= 3; x++)
                for (TravellingItem item : transport(helper, at(x, 2)).items())
                    inPipes += item.stack.getCount();
            int sum = count(helper, at(1, 2), Items.REDSTONE) + inPipes + onGround(helper, Items.REDSTONE);
            helper.assertTrue(sum == total, "items must be conserved: " + sum + " of " + total);
            helper.assertTrue(transport(helper, at(3, 2)).items().size() <= PipesConfig.maxStacksPerPipe,
                    "a pipe never holds more than its limit");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void emeraldBlacklistSkipsListedItems(GameTestHelper helper) {
        barrel(helper, at(1, 2), new ItemStack(Items.REDSTONE, 8), new ItemStack(Items.COAL, 8));
        kineticPipe(helper, at(2, 2), PipeType.EMERALD, Direction.WEST);
        pipe(helper, at(3, 2), PipeType.COBBLESTONE);
        barrel(helper, at(4, 2));
        ExtractionPipeBlockEntity emerald = helper.getBlockEntity(at(2, 2));
        emerald.filters().setStackInSlot(4, new ItemStack(Items.COAL));
        emerald.setMode(FilterMode.BLACKLIST);
        power(helper, at(2, 2));
        helper.runAtTickTime(150, () -> {
            helper.assertTrue(count(helper, at(4, 2), Items.REDSTONE) == 8, "redstone moved");
            helper.assertTrue(count(helper, at(1, 2), Items.COAL) == 8, "coal stayed");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void emeraldPipeWithNoFiltersPullsNothingInWhitelistOrRoundRobin(GameTestHelper helper) {
        barrel(helper, at(1, 2), new ItemStack(Items.REDSTONE, 8));
        kineticPipe(helper, at(2, 2), PipeType.EMERALD, Direction.WEST);
        pipe(helper, at(3, 2), PipeType.COBBLESTONE);
        barrel(helper, at(4, 2));
        ExtractionPipeBlockEntity emerald = helper.getBlockEntity(at(2, 2));
        emerald.setMode(FilterMode.ROUND_ROBIN);
        power(helper, at(2, 2));
        helper.runAtTickTime(40, () -> emerald.setMode(FilterMode.WHITELIST));
        helper.runAtTickTime(80, () -> {
            helper.assertTrue(count(helper, at(1, 2), Items.REDSTONE) == 8, "nothing pulled");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------ sorting

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void diamondPipeDropsWhatNoSideWillTake(GameTestHelper helper) {
        floor(helper, 0, 8);
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.DIAMOND);
        fullBarrel(helper, at(3, 2), Items.DIRT); // east: listed, but full
        barrel(helper, at(2, 3)); // south: lists something else
        DiamondPipeBlockEntity diamond = helper.getBlockEntity(at(2, 2));
        int perSide = DiamondPipeBlockEntity.SLOTS_PER_SIDE;
        diamond.filters().setStackInSlot(Direction.EAST.get3DDataValue() * perSide, new ItemStack(Items.REDSTONE));
        diamond.filters().setStackInSlot(Direction.SOUTH.get3DDataValue() * perSide, new ItemStack(Items.COAL));
        // The west row lists coal as well: a filter on the side an item came from is never used.
        diamond.filters().setStackInSlot(Direction.WEST.get3DDataValue() * perSide, new ItemStack(Items.COAL));
        insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.REDSTONE, 3)); // listed, destination full
        insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.STICK, 2)); // not listed anywhere
        insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.COAL, 4)); // listed south
        helper.succeedWhen(() -> {
            helper.assertTrue(onGround(helper, Items.REDSTONE) == 3, "redstone drops");
            helper.assertTrue(onGround(helper, Items.STICK) == 2, "sticks drop");
            helper.assertTrue(count(helper, at(2, 3), Items.COAL) == 4, "coal goes south");
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void daizuliSendsUnpaintedItemsAwayFromItsOutput(GameTestHelper helper) {
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.DAIZULI);
        barrel(helper, at(3, 2));
        barrel(helper, at(2, 3));
        helper.setBlock(at(2, 2), helper.getBlockState(at(2, 2)).setValue(ItemPipeBlock.FACING, Direction.EAST));
        for (int i = 0; i < 8; i++)
            insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.REDSTONE));
        helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(2, 3), Items.REDSTONE) == 8, "all unpainted items go south");
            helper.assertTrue(count(helper, at(3, 2), Items.REDSTONE) == 0, "none through the output");
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void junctionSharesItemsBetweenAllOpenSides(GameTestHelper helper) {
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        barrel(helper, at(3, 2));
        barrel(helper, at(2, 3));
        barrel(helper, at(2, 1));
        for (int i = 0; i < 60; i++)
            insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.REDSTONE));
        helper.succeedWhen(() -> {
            int east = count(helper, at(3, 2), Items.REDSTONE);
            int south = count(helper, at(2, 3), Items.REDSTONE);
            int north = count(helper, at(2, 1), Items.REDSTONE);
            helper.assertTrue(east + south + north == 60, "all delivered");
            helper.assertTrue(east > 5 && south > 5 && north > 5, "spread over three sides: " + east + " " + south
                    + " " + north);
        });
    }

    // ------------------------------------------------------------------ tools

    @GameTest(template = EMPTY)
    public static void wrenchSwapsTheWorkingEndOfAKineticPipe(GameTestHelper helper) {
        barrel(helper, at(1, 2));
        kineticPipe(helper, at(2, 2), PipeType.OBSIDIAN, Direction.EAST);
        pipe(helper, at(3, 2), PipeType.COBBLESTONE);
        helper.assertBlockProperty(at(3, 2), ItemPipeBlock.sideProperty(Direction.WEST), false); // the mouth
        wrench(helper, at(2, 2), Direction.UP);
        helper.assertBlockProperty(at(2, 2), ItemPipeBlock.FACING, Direction.WEST);
        helper.assertBlockProperty(at(2, 2), ItemPipeBlock.sideProperty(Direction.EAST), true);
        helper.assertBlockProperty(at(2, 2), ItemPipeBlock.sideProperty(Direction.WEST), false);
        helper.assertBlockProperty(at(3, 2), ItemPipeBlock.sideProperty(Direction.WEST), true);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void wrenchAndDyeSetOutputsAndColours(GameTestHelper helper) {
        pipe(helper, at(2, 2), PipeType.IRON);
        barrel(helper, at(3, 2));
        barrel(helper, at(1, 2));
        barrel(helper, at(2, 3));
        helper.assertBlockProperty(at(2, 2), ItemPipeBlock.FACING, Direction.EAST); // the first side it joined
        wrench(helper, at(2, 2), Direction.WEST); // clicking an arm selects it
        helper.assertBlockProperty(at(2, 2), ItemPipeBlock.FACING, Direction.WEST);
        wrench(helper, at(2, 2), Direction.UP); // clicking elsewhere steps to the next connected side
        helper.assertBlockProperty(at(2, 2), ItemPipeBlock.FACING, Direction.EAST);
        wrench(helper, at(2, 2), Direction.EAST); // clicking the current output steps on as well
        helper.assertBlockProperty(at(2, 2), ItemPipeBlock.FACING, Direction.SOUTH);
        helper.setBlock(at(2, 3), Blocks.AIR); // the output loses its neighbour
        BlockState after = helper.getBlockState(at(2, 2));
        helper.assertTrue(ItemPipeBlock.isConnected(after, after.getValue(ItemPipeBlock.FACING)),
                "the output moves to a side that is still connected");

        pipe(helper, at(5, 2), PipeType.LAPIS);
        helper.assertBlockProperty(at(5, 2), ItemPipeBlock.COLOR, DyeColor.BLUE);
        wrench(helper, at(5, 2), Direction.UP);
        helper.assertBlockProperty(at(5, 2), ItemPipeBlock.COLOR, DyeColor.BROWN);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.RED_DYE));
        helper.useBlock(at(5, 2), player);
        helper.assertBlockProperty(at(5, 2), ItemPipeBlock.COLOR, DyeColor.RED);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void aLonePipeHasNoOutputToCycleTo(GameTestHelper helper) {
        pipe(helper, at(2, 2), PipeType.IRON);
        BlockState before = helper.getBlockState(at(2, 2));
        wrench(helper, at(2, 2), Direction.UP);
        helper.setBlock(at(2, 2).above(), Blocks.REDSTONE_BLOCK);
        helper.assertTrue(helper.getBlockState(at(2, 2)).getValue(ItemPipeBlock.FACING)
                == before.getValue(ItemPipeBlock.FACING), "nothing to change");
        helper.succeed();
    }

    // ------------------------------------------------------------------ other blocks, saving, network

    @GameTest(template = EMPTY)
    public static void otherBlocksCanInsertButNeverExtract(GameTestHelper helper) {
        floor(helper, 0, 8);
        for (PipeType type : List.of(PipeType.COBBLESTONE, PipeType.WOODEN, PipeType.DIAMOND, PipeType.OBSIDIAN)) {
            place(helper, at(5, 2), ModBlocks.get(type).getDefaultState());
            helper.assertTrue(helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,
                    helper.absolutePos(at(5, 2)), Direction.UP) != null, type + " pipes accept items");
        }
        helper.setBlock(at(5, 2), Blocks.AIR);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        pipe(helper, at(3, 2), PipeType.VOID);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,
                helper.absolutePos(at(2, 2)), Direction.UP);
        ItemStack stack = new ItemStack(Items.REDSTONE, 20);
        helper.assertTrue(handler.insertItem(0, stack, true).isEmpty(), "simulated insert is accepted");
        helper.assertTrue(transport(helper, at(2, 2)).isEmpty(), "and inserts nothing");
        helper.assertTrue(handler.insertItem(0, stack, false).isEmpty(), "real insert is accepted");
        helper.assertTrue(stack.getCount() == 20, "the caller's stack is not modified");
        stack.setCount(1);
        helper.assertTrue(transport(helper, at(2, 2)).items().get(0).stack.getCount() == 20, "the pipe has a copy");
        helper.assertTrue(handler.extractItem(0, 64, false).isEmpty(), "nothing can be pulled out");
        helper.assertTrue(handler.getStackInSlot(0).isEmpty(), "contents are not exposed");
        helper.assertTrue(handler.insertItem(0, ItemStack.EMPTY, false).isEmpty(), "empty stacks are ignored");
        helper.assertTrue(transport(helper, at(2, 2)).items().size() == 1, "one stack in the pipe");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void filtersSurviveSavingAndLoading(GameTestHelper helper) {
        pipe(helper, at(2, 2), PipeType.DIAMOND);
        kineticPipe(helper, at(5, 2), PipeType.EMERALD, Direction.EAST);
        DiamondPipeBlockEntity diamond = helper.getBlockEntity(at(2, 2));
        diamond.filters().setStackInSlot(53, new ItemStack(Items.COAL));
        ExtractionPipeBlockEntity emerald = helper.getBlockEntity(at(5, 2));
        emerald.filters().setStackInSlot(8, new ItemStack(Items.REDSTONE));
        emerald.setMode(FilterMode.ROUND_ROBIN);

        var registries = helper.getLevel().registryAccess();
        CompoundTag tag = diamond.saveWithFullMetadata(registries);
        DiamondPipeBlockEntity diamondCopy = (DiamondPipeBlockEntity) BlockEntity.loadStatic(diamond.getBlockPos(),
                diamond.getBlockState(), tag, registries);
        helper.assertTrue(diamondCopy.filters().getStackInSlot(53).is(Items.COAL), "diamond filter kept");
        TravellingItem coal = new TravellingItem(new ItemStack(Items.COAL), 0.1f);
        coal.input = Direction.WEST;
        helper.assertTrue(diamondCopy.filterOutputs(coal, 0b111111, 0) == 1 << Direction.EAST.get3DDataValue(),
                "the loaded filter is used for routing");

        tag = emerald.saveWithFullMetadata(registries);
        ExtractionPipeBlockEntity emeraldCopy = (ExtractionPipeBlockEntity) BlockEntity.loadStatic(
                emerald.getBlockPos(), emerald.getBlockState(), tag, registries);
        helper.assertTrue(emeraldCopy.filters().getStackInSlot(8).is(Items.REDSTONE), "emerald filter kept");
        helper.assertTrue(emeraldCopy.mode() == FilterMode.ROUND_ROBIN, "mode kept");

        // Junk in a save must not crash loading.
        CompoundTag junk = new CompoundTag();
        junk.putString("id", tag.getString("id"));
        junk.putByte("Mode", (byte) 99);
        junk.putByte("RoundRobin", (byte) -7);
        junk.putString("PipeItems", "not a list");
        BlockEntity fromJunk = BlockEntity.loadStatic(emerald.getBlockPos(), emerald.getBlockState(), junk, registries);
        helper.assertTrue(fromJunk instanceof ExtractionPipeBlockEntity, "junk still loads");
        helper.assertTrue(((ExtractionPipeBlockEntity) fromJunk).mode() != null, "with a valid mode");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void itemsOfRemovedModsAreSkippedOnLoad(GameTestHelper helper) {
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        pipe(helper, at(3, 2), PipeType.COBBLESTONE);
        transport(helper, at(2, 2)).insert(slow(Items.REDSTONE, 3), Direction.WEST, 0f);
        BlockEntity original = helper.getBlockEntity(at(2, 2));
        var registries = helper.getLevel().registryAccess();
        CompoundTag tag = original.saveWithFullMetadata(registries);
        CompoundTag ghost = tag.getList("PipeItems", 10).getCompound(0).copy();
        ghost.getCompound("Stack").putString("id", "some_removed_mod:widget");
        ghost.putByte("In", (byte) 42);
        tag.getList("PipeItems", 10).add(ghost);
        BlockEntity copy = BlockEntity.loadStatic(original.getBlockPos(), original.getBlockState(), tag, registries);
        helper.assertTrue(((PipeHost) copy).transport().items().size() == 1, "only the real item is loaded");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void packetsRoundTrip(GameTestHelper helper) {
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.set(DataComponents.CUSTOM_NAME, Component.literal("Pipe Cleaner"));
        TravellingItem item = new TravellingItem(sword, 0.07f);
        item.colour = 5;
        item.progress = 0.25f;
        item.input = Direction.UP;
        item.output = null;
        TravellingItem other = new TravellingItem(new ItemStack(Items.REDSTONE, 64), 0.15f);
        other.input = Direction.WEST;
        other.output = Direction.EAST;
        BlockPos farAway = new BlockPos(-30_000_000, -64, 30_000_000);
        PipeItemsPayload payload = new PipeItemsPayload(List.of(
                PipeItemsPayload.Entry.of(farAway, item), PipeItemsPayload.Entry.of(BlockPos.ZERO, other)));
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(),
                helper.getLevel().registryAccess(), ConnectionType.NEOFORGE);
        PipeItemsPayload.STREAM_CODEC.encode(buffer, payload);
        PipeItemsPayload decoded = PipeItemsPayload.STREAM_CODEC.decode(buffer);
        helper.assertTrue(buffer.readableBytes() == 0, "everything written is read");
        helper.assertTrue(decoded.entries().size() == 2, "two entries");
        TravellingItem back = decoded.entries().get(0).toItem();
        helper.assertTrue(decoded.entries().get(0).pos().equals(farAway), "position");
        helper.assertTrue(ItemStack.matches(back.stack, sword), "stack with its data");
        helper.assertTrue(back.colour == 5 && back.progress == 0.25f && back.speed == 0.07f, "numbers");
        helper.assertTrue(back.input == Direction.UP && back.output == null, "no output survives");
        helper.assertTrue(decoded.entries().get(1).toItem().output == Direction.EAST, "second entry");
        // The entry is a copy: changing the live item afterwards must not change the packet.
        other.stack.setCount(1);
        helper.assertTrue(payload.entries().get(1).stack().getCount() == 64, "entries are snapshots");
        helper.succeed();
    }

    /** Runs the client half of the movement code, which has no server to hand items over to. */
    @GameTest(template = EMPTY)
    public static void clientDropsItemsAtInventoriesAtOnceButWaitsForPipes(GameTestHelper helper) {
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        barrel(helper, at(2, 2));
        pipe(helper, at(5, 2), PipeType.COBBLESTONE);
        pipe(helper, at(6, 2), PipeType.COBBLESTONE);
        PipeTransport intoBarrel = transport(helper, at(1, 2));
        PipeTransport intoPipe = transport(helper, at(5, 2));
        insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.REDSTONE));
        insert(helper, at(5, 2), Direction.WEST, new ItemStack(Items.REDSTONE));
        long time = helper.getLevel().getGameTime();
        for (int i = 1; i <= 6; i++) {
            intoBarrel.tick(time + i, true);
            intoPipe.tick(time + i, true);
        }
        helper.assertTrue(intoBarrel.items().size() == 1 && intoPipe.items().size() == 1, "still travelling");
        for (int i = 7; i <= 10; i++) {
            intoBarrel.tick(time + i, true);
            intoPipe.tick(time + i, true);
        }
        helper.assertTrue(intoBarrel.isEmpty(), "an item entering an inventory disappears at once");
        helper.assertTrue(intoPipe.items().size() == 1, "an item entering a pipe waits for the hand-over");
        for (int i = 11; i <= 40; i++)
            intoPipe.tick(time + i, true);
        helper.assertTrue(intoPipe.isEmpty(), "but not for ever");
        helper.succeed();
    }

    // ------------------------------------------------------------------ settings (own batch: they are global)

    @BeforeBatch(batch = "settings")
    public static void beforeSettings(ServerLevel level) {
        PipesConfig.bounceWhenBlocked = true;
        PipesConfig.maxStacksPerPipe = 2;
    }

    @AfterBatch(batch = "settings")
    public static void afterSettings(ServerLevel level) {
        PipesConfig.bounceWhenBlocked = false;
        PipesConfig.maxStacksPerPipe = 64;
    }

    @GameTest(template = EMPTY, timeoutTicks = 300, batch = "settings")
    public static void withBouncingOnABlockedLineReturnsItemsToTheirSource(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 2));
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        fullBarrel(helper, at(3, 2), Items.DIRT);
        insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.REDSTONE, 5));
        helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(0, 2), Items.REDSTONE) == 5, "items come back");
            helper.assertTrue(onGround(helper, Items.REDSTONE) == 0, "nothing drops");
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 300, batch = "settings")
    public static void withBouncingOnATrulyStuckItemStillDrops(GameTestHelper helper) {
        floor(helper, 0, 8);
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        fullBarrel(helper, at(3, 2), Items.DIRT);
        insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.REDSTONE, 5));
        helper.succeedWhen(() -> helper.assertTrue(onGround(helper, Items.REDSTONE) == 5, "drops after one turn"));
    }

    @GameTest(template = EMPTY, timeoutTicks = 300, batch = "settings")
    public static void aFullPipeRefusesMoreAndNothingIsLost(GameTestHelper helper) {
        floor(helper, 0, 8);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        pipe(helper, at(3, 2), PipeType.COBBLESTONE);
        barrel(helper, at(4, 2));
        PipeTransport first = transport(helper, at(2, 2));
        first.insert(slow(Items.REDSTONE, 1), Direction.WEST, 0f);
        first.insert(slow(Items.REDSTONE, 1), Direction.WEST, 0f);
        helper.assertTrue(!first.canAccept(), "full at the limit of 2");
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,
                helper.absolutePos(at(2, 2)), Direction.UP);
        ItemStack refused = handler.insertItem(0, new ItemStack(Items.COAL, 3), false);
        helper.assertTrue(refused.getCount() == 3, "a full pipe hands the stack back");
        // Feed ten more as room appears; all of them must arrive.
        int[] sent = {2};
        helper.onEachTick(() -> {
            if (sent[0] < 12 && first.canAccept()) {
                first.insert(slow(Items.REDSTONE, 1), Direction.WEST, 0f);
                sent[0]++;
            }
            helper.assertTrue(first.items().size() <= 2 && transport(helper, at(3, 2)).items().size() <= 2,
                    "never above the limit");
        });
        helper.succeedWhen(() -> {
            int delivered = count(helper, at(4, 2), Items.REDSTONE);
            int dropped = onGround(helper, Items.REDSTONE);
            helper.assertTrue(delivered + dropped == 12 && delivered >= 2,
                    "all 12 accounted for: " + delivered + " delivered, " + dropped + " dropped");
        });
    }

    // ------------------------------------------------------------------ long running

    /**
     * Twenty minutes of game time of two powered pipes pumping the same items round a closed loop
     * between two barrels. Nothing may be lost, duplicated or left behind in the ticker.
     */
    @GameTest(template = EMPTY, timeoutTicks = 24_200, batch = "soak")
    public static void closedLoopRunsForTwentyMinutesWithoutLosingAnything(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(1, 2), new ItemStack(Items.REDSTONE, 64), new ItemStack(Items.COAL, 64),
                new ItemStack(Items.FLINT, 64), new ItemStack(Items.DIAMOND_SWORD), new ItemStack(Items.LAPIS_LAZULI, 64));
        barrel(helper, at(5, 2));
        // Out: barrel A <- wooden - stone - stone -> barrel B
        kineticPipe(helper, at(2, 2), PipeType.WOODEN, Direction.WEST);
        pipe(helper, at(4, 2), PipeType.STONE);
        pipe(helper, at(3, 2), PipeType.STONE);
        kineticPipe(helper, at(2, 2), PipeType.WOODEN, Direction.WEST);
        power(helper, at(2, 2), 128);
        // Back: barrel B <- wooden, then round the south side to barrel A
        List<BlockPos> back = List.of(at(5, 4), at(4, 4), at(3, 4), at(2, 4), at(1, 4), at(1, 3));
        kineticPipe(helper, at(5, 3), PipeType.WOODEN, Direction.NORTH);
        for (int pass = 0; pass < 2; pass++)
            for (BlockPos pos : back)
                pipe(helper, pos, PipeType.QUARTZ);
        kineticPipe(helper, at(5, 3), PipeType.WOODEN, Direction.NORTH);
        helper.setBlock(at(5, 3).above(), com.simibubi.create.AllBlocks.COGWHEEL.getDefaultState().setValue(
                net.minecraft.world.level.block.state.properties.BlockStateProperties.AXIS, Direction.Axis.Z));
        BlockPos motor = at(5, 2).above();
        helper.setBlock(motor, com.simibubi.create.AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(
                net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING, Direction.SOUTH));
        helper.runAfterDelay(2, () -> helper.<com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity>
                getBlockEntity(motor).generatedSpeed.setValue(200));

        List<BlockPos> pipes = new ArrayList<>(back);
        pipes.addAll(List.of(at(2, 2), at(3, 2), at(4, 2), at(5, 3)));
        Item[] kinds = {Items.REDSTONE, Items.COAL, Items.FLINT, Items.DIAMOND_SWORD, Items.LAPIS_LAZULI};
        int[] expected = {64, 64, 64, 1, 64};
        int[] arrivedAtB = {0};
        Runnable check = () -> {
            for (int i = 0; i < kinds.length; i++) {
                int found = count(helper, at(1, 2), kinds[i]) + count(helper, at(5, 2), kinds[i])
                        + onGround(helper, kinds[i]);
                for (BlockPos pos : pipes)
                    for (TravellingItem item : transport(helper, pos).items())
                        if (item.stack.is(kinds[i]))
                            found += item.stack.getCount();
                helper.assertTrue(found == expected[i], "tick " + helper.getTick() + ": " + kinds[i] + " expected "
                        + expected[i] + ", found " + found);
                helper.assertTrue(onGround(helper, kinds[i]) == 0, "nothing may spill from a working loop: tick " + helper.getTick() + " " + kinds[i] + " at " + helper.getEntities(net.minecraft.world.entity.EntityType.ITEM).stream().map(e -> helper.relativePos(e.blockPosition()).toShortString()).toList());
            }
            List<PipeTransport> active = io.github.cheerslovedani.createpipes.pipe.PipeTicker.active(helper.getLevel());
            helper.assertTrue(new java.util.HashSet<>(active).size() == active.size(), "a pipe is ticked twice");
            for (BlockPos pos : pipes)
                helper.assertTrue(transport(helper, pos).items().size() <= 16, "items are piling up in " + pos);
        };
        helper.onEachTick(() -> {
            if (count(helper, at(5, 2), Items.REDSTONE) > 0)
                arrivedAtB[0]++;
            if (helper.getTick() % 500 == 0)
                check.run();
        });
        helper.runAtTickTime(24_000, () -> {
            check.run();
            helper.assertTrue(arrivedAtB[0] > 100, "items should keep going round, seen at B " + arrivedAtB[0]);
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------ randomised networks

    private static final Item[] FUZZ_ITEMS = {Items.REDSTONE, Items.COAL, Items.LAPIS_LAZULI, Items.FLINT};
    private static final PipeType[] FUZZ_PIPES = {PipeType.COBBLESTONE, PipeType.COBBLESTONE, PipeType.QUARTZ,
            PipeType.QUARTZ, PipeType.STONE, PipeType.QUARTZ, PipeType.SANDSTONE, PipeType.IRON, PipeType.CLAY,
            PipeType.DIAMOND, PipeType.LAPIS, PipeType.DAIZULI};

    /**
     * Builds a random tangle of pipes and barrels, pours items in, breaks, adds and wrenches blocks
     * while they travel, and checks that every single item is still somewhere at the end.
     */
    private static void fuzz(GameTestHelper helper, long seed) {
        Random random = new Random(seed);
        for (int x = 0; x <= 32; x++)
            for (int z = 0; z <= 32; z++)
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        List<BlockPos> pipes = new ArrayList<>();
        for (int x = 4; x <= 28; x++)
            for (int z = 4; z <= 28; z++) {
                double roll = random.nextDouble();
                BlockPos pos = at(x, z);
                if (roll < 0.55) {
                    helper.setBlock(pos, ModBlocks.get(FUZZ_PIPES[random.nextInt(FUZZ_PIPES.length)]).getDefaultState());
                    pipes.add(pos);
                } else if (roll < 0.62) {
                    if (random.nextBoolean())
                        fullBarrel(helper, pos, Items.DIRT);
                    else
                        helper.setBlock(pos, Blocks.BARREL);
                }
            }
        // Second pass so every pipe sees all its neighbours, with random colours and filters.
        for (BlockPos pos : pipes) {
            BlockState state = helper.getBlockState(pos);
            if (state.hasProperty(ItemPipeBlock.COLOR))
                state = state.setValue(ItemPipeBlock.COLOR, DyeColor.byId(random.nextInt(3)));
            place(helper, pos, state);
            if (helper.getBlockEntity(pos) instanceof DiamondPipeBlockEntity diamond)
                for (int i = 0; i < 4; i++)
                    diamond.filters().setStackInSlot(random.nextInt(54),
                            new ItemStack(FUZZ_ITEMS[random.nextInt(FUZZ_ITEMS.length)]));
        }

        int[] inserted = new int[FUZZ_ITEMS.length];
        helper.onEachTick(() -> {
            long tick = helper.getTick();
            if (tick < 120)
                for (int i = 0; i < 4; i++) {
                    BlockPos pos = pipes.get(random.nextInt(pipes.size()));
                    if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof PipeHost host)
                            || !host.transport().canAccept())
                        continue;
                    int which = random.nextInt(FUZZ_ITEMS.length);
                    int amount = 1 + random.nextInt(64);
                    TravellingItem item = new TravellingItem(new ItemStack(FUZZ_ITEMS[which], amount),
                            SpeedRules.MIN_SPEED + random.nextFloat() * (SpeedRules.MAX_SPEED - SpeedRules.MIN_SPEED));
                    host.transport().insert(item, Direction.from2DDataValue(random.nextInt(4)), 0f);
                    inserted[which] += amount;
                }
            if (tick >= 40 && tick < 200 && tick % 4 == 0) {
                // Break a pipe, put one back, add a barrel, or wrench.
                BlockPos pos = pipes.get(random.nextInt(pipes.size()));
                switch (random.nextInt(4)) {
                    case 0 -> helper.setBlock(pos, Blocks.AIR);
                    case 1 -> place(helper, pos,
                            ModBlocks.get(FUZZ_PIPES[random.nextInt(FUZZ_PIPES.length)]).getDefaultState());
                    case 2 -> {
                        if (helper.getBlockState(pos).isAir())
                            helper.setBlock(pos, Blocks.BARREL);
                    }
                    default -> {
                        BlockState state = helper.getBlockState(pos);
                        if (state.getBlock() instanceof IWrenchable wrenchable
                                && state.hasProperty(ItemPipeBlock.FACING))
                            wrenchable.onWrenched(state,
                                    wrenchOn(helper, pos, Direction.from2DDataValue(random.nextInt(4))));
                    }
                }
            }
            if (tick % 20 == 0)
                for (BlockPos pos : pipes)
                    if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof PipeHost host) {
                        List<TravellingItem> items = host.transport().items();
                        helper.assertTrue(items.size() <= PipesConfig.maxStacksPerPipe, "pipe over its limit");
                        for (TravellingItem item : items) {
                            helper.assertTrue(!item.stack.isEmpty(), "empty stack in a pipe");
                            helper.assertTrue(item.progress >= 0f && item.progress <= 1.5f, "progress out of range");
                            helper.assertTrue(item.speed >= SpeedRules.MIN_SPEED && item.speed <= SpeedRules.MAX_SPEED,
                                    "speed out of range: " + item.speed);
                        }
                    }
        });

        helper.runAtTickTime(700, () -> {
            int[] found = new int[FUZZ_ITEMS.length];
            for (int x = 0; x <= 32; x++)
                for (int z = 0; z <= 32; z++) {
                    BlockEntity be = helper.getLevel().getBlockEntity(helper.absolutePos(at(x, z)));
                    for (int i = 0; i < FUZZ_ITEMS.length; i++) {
                        if (be instanceof PipeHost host) {
                            for (TravellingItem item : host.transport().items())
                                if (item.stack.is(FUZZ_ITEMS[i]))
                                    found[i] += item.stack.getCount();
                        } else if (be instanceof Container container) {
                            found[i] += container.countItem(FUZZ_ITEMS[i]);
                        }
                    }
                }
            for (int i = 0; i < FUZZ_ITEMS.length; i++) {
                found[i] += onGround(helper, FUZZ_ITEMS[i], 32, 32);
                helper.assertTrue(found[i] == inserted[i], "seed " + seed + ": " + FUZZ_ITEMS[i] + " inserted "
                        + inserted[i] + ", found " + found[i]);
            }
            helper.succeed();
        });
    }

    @GameTest(template = LARGE, timeoutTicks = 800, batch = "fuzz1")
    public static void randomNetworkNeverLosesOrDuplicatesItemsSeed1(GameTestHelper helper) {
        fuzz(helper, 1);
    }

    @GameTest(template = LARGE, timeoutTicks = 800, batch = "fuzz2")
    public static void randomNetworkNeverLosesOrDuplicatesItemsSeed2(GameTestHelper helper) {
        fuzz(helper, 20261201);
    }

    @GameTest(template = LARGE, timeoutTicks = 800, batch = "fuzz3")
    public static void randomNetworkNeverLosesOrDuplicatesItemsSeed3(GameTestHelper helper) {
        fuzz(helper, 987654321);
    }
}
