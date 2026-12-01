package io.github.cheerslovedani.createpipes.gametest;

import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.assertConnected;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.at;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.barrel;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.count;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.floor;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.insert;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.kineticPipe;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.pipe;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.place;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.transport;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllDisplaySources;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.api.schematic.requirement.SpecialBlockItemRequirement;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.simibubi.create.content.redstone.DirectedDirectionalBlock;
import com.simibubi.create.content.redstone.smartObserver.SmartObserverBlock;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchObservable;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;

import io.github.cheerslovedani.createpipes.CreatePipes;
import io.github.cheerslovedani.createpipes.block.ExtractionPipeBlock;
import io.github.cheerslovedani.createpipes.block.ExtractionTier;
import io.github.cheerslovedani.createpipes.blockentity.DiamondPipeBlockEntity;
import io.github.cheerslovedani.createpipes.blockentity.ExtractionPipeBlockEntity;
import io.github.cheerslovedani.createpipes.config.PipesConfig;
import io.github.cheerslovedani.createpipes.pipe.PipeTransport;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import io.github.cheerslovedani.createpipes.pipe.TravellingItem;
import io.github.cheerslovedani.createpipes.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** How pipes behave next to the rest of Create. Same layout convention as {@link PipeGameTests}. */
@GameTestHolder(CreatePipes.ID)
@PrefixGameTestTemplate(false)
public final class PipeCreateTests {
    private static final String EMPTY = "empty";

    private PipeCreateTests() {
    }

    // ------------------------------------------------------------------ copper pipes and arms

    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void copperPipeIsOtherwiseAPlainPipe(GameTestHelper helper) {
        floor(helper, 0, 5);
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.COPPER);
        insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.STICK, 3));
        helper.succeedWhen(() -> {
            helper.assertTrue(transport(helper, at(2, 2)).isEmpty(), "nothing stays in the copper pipe");
            helper.assertTrue(helper.getEntities(EntityType.ITEM).size() == 1, "the item drops out of its open end");
        });
    }

    @GameTest(template = EMPTY)
    public static void armsUseCopperPipesOnly(GameTestHelper helper) {
        floor(helper, 0, 5);
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(3, 2), PipeType.COPPER);
        BlockPos cobble = helper.absolutePos(at(1, 2));
        BlockPos copper = helper.absolutePos(at(3, 2));
        helper.assertTrue(ArmInteractionPoint.create(helper.getLevel(), cobble, helper.getLevel().getBlockState(cobble))
                == null, "an arm cannot target a cobblestone pipe");
        ArmInteractionPoint point = ArmInteractionPoint.create(helper.getLevel(), copper,
                helper.getLevel().getBlockState(copper));
        helper.assertTrue(point != null, "an arm can target a copper pipe");

        ItemStack rest = point.insert(null, new ItemStack(Items.STICK, 5), true);
        helper.assertTrue(rest.isEmpty() && transport(helper, at(3, 2)).isEmpty(), "simulating changes nothing");
        point.insert(null, new ItemStack(Items.STICK, 5), false);
        helper.assertTrue(point.getSlotCount(null) == 1, "the arm sees what it dropped in");
        helper.assertTrue(point.extract(null, 0, 64, true).getCount() == 5, "simulated take");
        helper.assertTrue(point.getSlotCount(null) == 1, "simulating takes nothing");
        ItemStack taken = point.extract(null, 0, 2, false);
        helper.assertTrue(taken.is(Items.STICK) && taken.getCount() == 2, "takes part of the stack");
        taken = point.extract(null, 0, 64, false);
        helper.assertTrue(taken.getCount() == 3, "takes the rest");
        helper.assertTrue(transport(helper, at(3, 2)).isEmpty(), "pipe is empty");
        helper.assertTrue(helper.getEntities(EntityType.ITEM).isEmpty(), "nothing dropped");
        helper.succeed();
    }

    // ------------------------------------------------------------------ leaving an open end

    /** Items leave an open end straight on, not through the side of the pipe. */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void itemsLeaveAnOpenEndInTheDirectionOfTravel(GameTestHelper helper) {
        floor(helper, 0, 7);
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        for (int i = 0; i < 6; i++)
            insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.STICK));
        helper.runAfterDelay(60, () -> {
            var dropped = helper.getEntities(EntityType.ITEM);
            helper.assertTrue(!dropped.isEmpty(), "items dropped out of the open end");
            for (var entity : dropped) {
                var pos = entity.position().subtract(net.minecraft.world.phys.Vec3.atLowerCornerOf(
                        helper.absolutePos(BlockPos.ZERO)));
                helper.assertTrue(pos.x > 3.0 && Math.abs(pos.z - 2.5) < 0.3, "east of the pipe, in line with it: "
                        + pos);
            }
            helper.succeed();
        });
    }

    /** A pipe that ends in the air above a spot drops items straight down onto it. */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void itemsFallStraightDownFromAPipeEndingInTheAir(GameTestHelper helper) {
        floor(helper, 0, 7);
        place(helper, new BlockPos(3, 4, 2), ModBlocks.get(PipeType.COBBLESTONE).getDefaultState());
        place(helper, new BlockPos(3, 3, 2), ModBlocks.get(PipeType.COBBLESTONE).getDefaultState());
        for (int i = 0; i < 6; i++)
            insert(helper, new BlockPos(3, 4, 2), Direction.UP, new ItemStack(Items.STICK));
        helper.runAfterDelay(60, () -> {
            var dropped = helper.getEntities(EntityType.ITEM);
            helper.assertTrue(!dropped.isEmpty(), "items dropped");
            for (var entity : dropped) {
                var pos = entity.position().subtract(net.minecraft.world.phys.Vec3.atLowerCornerOf(
                        helper.absolutePos(BlockPos.ZERO)));
                helper.assertTrue(Math.abs(pos.x - 3.5) < 0.2 && Math.abs(pos.z - 2.5) < 0.2 && pos.y < 1.5,
                        "directly below the pipe: " + pos);
            }
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void pipesJoinFunnelsMountedOnThemButSendNothingBack(GameTestHelper helper) {
        floor(helper, 0, 7);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        pipe(helper, at(3, 2), PipeType.COBBLESTONE);
        barrel(helper, at(4, 2));
        helper.setBlock(new BlockPos(2, 2, 2), AllBlocks.ANDESITE_FUNNEL.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.UP));
        assertConnected(helper, at(2, 2), Direction.UP, true);
        assertConnected(helper, at(3, 2), Direction.UP, false);
        // Coming the other way, the only places to go are the funnel and the open end: neither takes it.
        insert(helper, at(3, 2), Direction.EAST, new ItemStack(Items.STICK, 4));
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(helper.getEntities(EntityType.ITEM).size() == 1, "dropped out of the open end");
            helper.assertTrue(helper.getEntities(EntityType.ITEM).get(0).getY() < helper.absolutePos(at(2, 2)).getY() + 1,
                    "not thrown up at the funnel");
            helper.succeed();
        });
    }

    /** barrel - wooden - pipe - depot: once the depot is full the rest goes back, nothing spills. */
    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void aFullDepotSendsItemsBackInsteadOfSpilling(GameTestHelper helper) {
        floor(helper, 0, 7);
        barrel(helper, at(1, 2), new ItemStack(Items.WHEAT, 64), new ItemStack(Items.WHEAT, 64));
        kineticPipe(helper, at(2, 2), PipeType.WOODEN, Direction.WEST, ExtractionTier.BRASS);
        pipe(helper, at(3, 2), PipeType.COBBLESTONE);
        helper.setBlock(at(4, 2), AllBlocks.DEPOT.getDefaultState());
        PipeGameTests.power(helper, at(2, 2), 64);
        helper.runAtTickTime(350, () -> {
            helper.assertTrue(helper.getEntities(EntityType.ITEM).isEmpty(), "nothing on the ground");
            int total = count(helper, at(1, 2), Items.WHEAT);
            for (BlockPos pos : new BlockPos[] {at(2, 2), at(3, 2)})
                for (TravellingItem item : transport(helper, pos).items())
                    total += item.stack.getCount();
            IItemHandler depot = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,
                    helper.absolutePos(at(4, 2)), null);
            int onDepot = 0;
            for (int slot = 0; slot < depot.getSlots(); slot++)
                onDepot += depot.getStackInSlot(slot).getCount();
            helper.assertTrue(onDepot >= 1, "the depot took what it has room for, has " + onDepot);
            helper.assertTrue(total + onDepot == 128, "nothing lost: " + total + " + " + onDepot);
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------ sensors

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void smartObserverSeesItemsInAPipe(GameTestHelper helper) {
        floor(helper, 0, 5);
        BlockState observer = AllBlocks.SMART_OBSERVER.getDefaultState();
        Direction target = DirectedDirectionalBlock.getTargetDirection(observer);
        BlockPos observerPos = new BlockPos(2, 2, 2);
        BlockPos pipePos = observerPos.relative(target);
        pipe(helper, pipePos, PipeType.COPPER);
        helper.setBlock(observerPos, observer);
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(!helper.getBlockState(observerPos).getValue(SmartObserverBlock.POWERED),
                    "off while the pipe is empty");
            transport(helper, pipePos).insert(new TravellingItem(new ItemStack(Items.STICK), 0.01f), Direction.UP, 0f);
            helper.succeedWhen(() -> helper.assertTrue(
                    helper.getBlockState(observerPos).getValue(SmartObserverBlock.POWERED), "on with an item inside"));
        });
    }

    @GameTest(template = EMPTY)
    public static void thresholdSwitchReadsHowFullAPipeIs(GameTestHelper helper) {
        floor(helper, 0, 5);
        pipe(helper, at(1, 2), PipeType.COPPER);
        kineticPipe(helper, at(3, 2), PipeType.WOODEN, Direction.WEST);
        for (BlockPos pos : new BlockPos[] {at(1, 2), at(3, 2)}) {
            BlockEntity be = helper.getBlockEntity(pos);
            helper.assertTrue(be instanceof ThresholdSwitchObservable, "readable: " + be);
            ThresholdSwitchObservable readable = (ThresholdSwitchObservable) be;
            helper.assertTrue(readable.getCurrentValue() == 0 && readable.getMinValue() == 0, "empty");
            helper.assertTrue(readable.getMaxValue() == PipesConfig.maxStacksPerPipe, "up to the stack limit");
        }
        insert(helper, at(1, 2), Direction.UP, new ItemStack(Items.STICK, 64));
        insert(helper, at(1, 2), Direction.UP, new ItemStack(Items.STONE, 64));
        helper.assertTrue(((ThresholdSwitchObservable) helper.getBlockEntity(at(1, 2))).getCurrentValue() == 2,
                "counts stacks");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void displayLinksCanReadPipes(GameTestHelper helper) {
        for (PipeType type : PipeType.values())
            helper.assertTrue(DisplaySource.BY_BLOCK.get(ModBlocks.get(type).get())
                    .contains(AllDisplaySources.ITEM_NAMES.get()), "item names source on " + type);
        helper.succeed();
    }

    // ------------------------------------------------------------------ clipboard, schematics

    @GameTest(template = EMPTY)
    public static void clipboardCopiesFilters(GameTestHelper helper) {
        floor(helper, 0, 5);
        pipe(helper, at(1, 2), PipeType.DIAMOND);
        pipe(helper, at(3, 2), PipeType.DIAMOND);
        DiamondPipeBlockEntity from = helper.getBlockEntity(at(1, 2));
        DiamondPipeBlockEntity to = helper.getBlockEntity(at(3, 2));
        from.filters().setStackInSlot(13, new ItemStack(Items.DIAMOND));
        var registries = helper.getLevel().registryAccess();
        CompoundTag tag = new CompoundTag();
        helper.assertTrue(from.writeToClipboard(registries, tag, Direction.UP), "copies");
        helper.assertTrue(to.readFromClipboard(registries, tag, null, Direction.UP, true), "can paste");
        helper.assertTrue(to.filters().getStackInSlot(13).isEmpty(), "simulating changes nothing");
        helper.assertTrue(to.readFromClipboard(registries, tag, null, Direction.UP, false), "pastes");
        helper.assertTrue(to.filters().getStackInSlot(13).is(Items.DIAMOND), "filter arrived");

        kineticPipe(helper, at(1, 4), PipeType.EMERALD, Direction.WEST);
        kineticPipe(helper, at(3, 4), PipeType.EMERALD, Direction.WEST);
        kineticPipe(helper, at(5, 4), PipeType.WOODEN, Direction.WEST);
        ExtractionPipeBlockEntity emerald = helper.getBlockEntity(at(1, 4));
        ExtractionPipeBlockEntity other = helper.getBlockEntity(at(3, 4));
        ExtractionPipeBlockEntity wooden = helper.getBlockEntity(at(5, 4));
        emerald.filters().setStackInSlot(2, new ItemStack(Items.EMERALD));
        CompoundTag emeraldTag = new CompoundTag();
        helper.assertTrue(emerald.writeToClipboard(registries, emeraldTag, Direction.UP), "copies emerald filters");
        helper.assertTrue(other.readFromClipboard(registries, emeraldTag, null, Direction.UP, false), "pastes them");
        helper.assertTrue(other.filters().getStackInSlot(2).is(Items.EMERALD), "emerald filter arrived");
        helper.assertTrue(!wooden.writeToClipboard(registries, new CompoundTag(), Direction.UP),
                "a wooden pipe has nothing to copy");
        helper.assertTrue(!wooden.readFromClipboard(registries, emeraldTag, null, Direction.UP, false),
                "and takes no filters");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void schematicsNeedTheTierItemAndKeepSettingsNotItems(GameTestHelper helper) {
        floor(helper, 0, 5);
        BlockState brass = ModBlocks.get(PipeType.WOODEN).getDefaultState()
                .setValue(ExtractionPipeBlock.TIER, ExtractionTier.BRASS);
        ItemRequirement needed = ((SpecialBlockItemRequirement) brass.getBlock()).getRequiredItems(brass, null);
        helper.assertTrue(needed.getRequiredItems().size() == 1 && needed.getRequiredItems().get(0).stack
                .is(ModBlocks.item(PipeType.WOODEN, ExtractionTier.BRASS).asItem()), "needs the brass wooden pipe");

        pipe(helper, at(2, 2), PipeType.DIAMOND);
        DiamondPipeBlockEntity diamond = helper.getBlockEntity(at(2, 2));
        diamond.filters().setStackInSlot(0, new ItemStack(Items.DIAMOND));
        insert(helper, at(2, 2), Direction.UP, new ItemStack(Items.STICK));
        CompoundTag safe = new CompoundTag();
        diamond.writeSafe(safe, helper.getLevel().registryAccess());
        helper.assertTrue(safe.contains("Filters"), "filters are kept");
        helper.assertTrue(!safe.contains("PipeItems"), "items inside are not");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void oldGoldPipesBecomeBoosterPipes(GameTestHelper helper) {
        helper.assertTrue(BuiltInRegistries.BLOCK.get(CreatePipes.asResource("gold_pipe"))
                == ModBlocks.get(PipeType.BOOSTER).get(), "block");
        helper.assertTrue(BuiltInRegistries.ITEM.get(CreatePipes.asResource("gold_pipe"))
                == ModBlocks.get(PipeType.BOOSTER).get().asItem(), "item");
        helper.succeed();
    }

    // ------------------------------------------------------------------ machines

    /** A pipe next to the machine connects to it and an item sent down the pipe ends up inside. */
    private static void feeds(GameTestHelper helper, BlockState machine, ItemStack stack) {
        floor(helper, 0, 5);
        helper.setBlock(at(3, 2), machine);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        assertConnected(helper, at(2, 2), Direction.EAST, true);
        insert(helper, at(2, 2), Direction.WEST, stack.copy());
        helper.succeedWhen(() -> {
            helper.assertTrue(transport(helper, at(2, 2)).isEmpty(), "left the pipe");
            helper.assertTrue(helper.getEntities(EntityType.ITEM).isEmpty(), "not dropped");
            IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,
                    helper.absolutePos(at(3, 2)), null);
            helper.assertTrue(handler != null, "machine has an inventory");
            int found = 0;
            for (int slot = 0; slot < handler.getSlots(); slot++)
                if (handler.getStackInSlot(slot).is(stack.getItem()))
                    found += handler.getStackInSlot(slot).getCount();
            helper.assertTrue(found == stack.getCount(), "machine holds " + found + " of " + stack);
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void pipesFeedBasins(GameTestHelper helper) {
        feeds(helper, AllBlocks.BASIN.getDefaultState(), new ItemStack(Items.WHEAT, 4));
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void pipesFeedMillstones(GameTestHelper helper) {
        feeds(helper, AllBlocks.MILLSTONE.getDefaultState(), new ItemStack(Items.WHEAT, 4));
    }

    /** A drain takes the bucket, empties it and puts the empty one out itself. */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void pipesFeedItemDrains(GameTestHelper helper) {
        floor(helper, 0, 5);
        helper.setBlock(at(3, 2), AllBlocks.ITEM_DRAIN.getDefaultState());
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        assertConnected(helper, at(2, 2), Direction.EAST, true);
        insert(helper, at(2, 2), Direction.WEST, new ItemStack(Items.WATER_BUCKET));
        helper.succeedWhen(() -> {
            helper.assertTrue(transport(helper, at(2, 2)).isEmpty(), "left the pipe");
            var tank = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(at(3, 2)),
                    Direction.DOWN);
            helper.assertTrue(tank != null && tank.getFluidInTank(0).getAmount() == 1000, "the drain holds the water");
        });
    }

    @GameTest(template = EMPTY)
    public static void pipesDoNotConnectToBlazeBurnersOrOtherBlocksWithoutInventory(GameTestHelper helper) {
        floor(helper, 0, 5);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        helper.setBlock(at(3, 2), AllBlocks.BLAZE_BURNER.getDefaultState());
        helper.setBlock(at(1, 2), AllBlocks.SHAFT.getDefaultState());
        helper.setBlock(at(2, 1), AllBlocks.ANDESITE_CASING.getDefaultState());
        helper.setBlock(at(2, 3), AllBlocks.MECHANICAL_PRESS.getDefaultState());
        for (Direction side : Direction.Plane.HORIZONTAL)
            assertConnected(helper, at(2, 2), side, false);
        helper.succeed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void pipesDropItemsOntoBeltsAndPullThemOff(GameTestHelper helper) {
        floor(helper, 0, 5);
        for (int x = 1; x <= 4; x += 3)
            helper.setBlock(at(x, 2), AllBlocks.SHAFT.getDefaultState()
                    .setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
        BeltConnectorItem.createBelts(helper.getLevel(), helper.absolutePos(at(1, 2)), helper.absolutePos(at(4, 2)));
        // A pipe above the belt drops onto it. The belt needs a moment to set itself up.
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(AllBlocks.BELT.has(helper.getBlockState(at(2, 2))), "belt was built: "
                    + helper.getBlockState(at(2, 2)));
            place(helper, new BlockPos(2, 2, 2), ModBlocks.get(PipeType.COBBLESTONE).getDefaultState());
            assertConnected(helper, new BlockPos(2, 2, 2), Direction.DOWN, true);
            insert(helper, new BlockPos(2, 2, 2), Direction.UP, new ItemStack(Items.STICK, 8));
        });
        helper.runAfterDelay(11, () -> helper.succeedWhen(() -> {
            IItemHandler belt = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,
                    helper.absolutePos(at(2, 2)), Direction.UP);
            helper.assertTrue(belt != null, "belt has an inventory");
            helper.assertTrue(transport(helper, new BlockPos(2, 2, 2)).isEmpty(), "left the pipe");
            helper.assertTrue(belt.getStackInSlot(0).is(Items.STICK) && belt.getStackInSlot(0).getCount() == 8,
                    "sticks lie on the belt: " + belt.getStackInSlot(0));
            helper.assertTrue(!belt.extractItem(0, 64, true).isEmpty(), "and an extraction pipe could take them");
        }));
    }
}
