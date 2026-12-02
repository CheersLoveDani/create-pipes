package io.github.cheerslovedani.createpipes.gametest;

import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.at;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.barrel;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.count;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.floor;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.fullBarrel;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.insert;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.pipe;

import java.util.List;
import java.util.Optional;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

import io.github.cheerslovedani.createpipes.CreatePipes;
import io.github.cheerslovedani.createpipes.blockentity.LogisticsPipeBlockEntity;
import io.github.cheerslovedani.createpipes.item.WirelessRequesterItem;
import io.github.cheerslovedani.createpipes.logistics.Machine;
import io.github.cheerslovedani.createpipes.logistics.PipeLogistics;
import io.github.cheerslovedani.createpipes.logistics.RequestAccess;
import io.github.cheerslovedani.createpipes.menu.LogisticsPipeMenu;
import io.github.cheerslovedani.createpipes.net.OrderPayload;
import io.github.cheerslovedani.createpipes.net.StockPayload;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import io.github.cheerslovedani.createpipes.registry.ModItems;
import io.github.cheerslovedani.createpipes.registry.ModMenus;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;

/** The logistics pipes working together: sinks, queued providers, crafting chains, suppliers. */
@GameTestHolder(CreatePipes.ID)
@PrefixGameTestTemplate(false)
public final class PipeNetworkTests {
    private static final String EMPTY = "empty";

    private PipeNetworkTests() {
    }

    private static LogisticsPipeBlockEntity logistics(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockEntity(pos);
    }

    private static Container container(GameTestHelper helper, BlockPos pos) {
        Container container = helper.getBlockEntity(pos);
        return container;
    }

    private static void take(Container container, Item item, int amount) {
        for (int slot = 0; slot < container.getContainerSize() && amount > 0; slot++)
            if (container.getItem(slot).is(item))
                amount -= container.removeItem(slot, amount).getCount();
    }

    private static void give(Container container, ItemStack stack) {
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack there = container.getItem(slot);
            if (there.isEmpty()) {
                container.setItem(slot, stack);
                return;
            }
            if (ItemStack.isSameItemSameComponents(there, stack) && there.getCount() < there.getMaxStackSize()) {
                there.grow(1);
                return;
            }
        }
    }

    /** Stands in for a machine: every tick, turns the inputs lying in the barrel into one output. */
    private static void machine(GameTestHelper helper, BlockPos pos, Item output, Object... inputs) {
        helper.setBlock(pos, Blocks.BARREL);
        helper.onEachTick(() -> {
            Container container = helper.getBlockEntity(pos);
            for (int i = 0; i < inputs.length; i += 2)
                if (container.countItem((Item) inputs[i]) < (Integer) inputs[i + 1])
                    return;
            for (int i = 0; i < inputs.length; i += 2)
                take(container, (Item) inputs[i], (Integer) inputs[i + 1]);
            give(container, new ItemStack(output));
        });
    }

    private static int dropped(GameTestHelper helper) {
        return helper.getEntities(EntityType.ITEM).stream().mapToInt(entity -> entity.getItem().getCount()).sum();
    }

    // ------------------------------------------------------------------ sinks

    /**
     * Loose items come in through a plain pipe and reach a logistics pipe. Sticks belong to the
     * sink that names them; everything else to the sink with no filter.
     */
    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void looseItemsGoToTheSinkThatWantsThem(GameTestHelper helper) {
        floor(helper, 0, 8);
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.REQUEST);
        pipe(helper, at(3, 2), PipeType.LOGISTICS);
        pipe(helper, at(3, 1), PipeType.SINK);
        barrel(helper, at(3, 0));
        pipe(helper, at(4, 2), PipeType.LOGISTICS);
        pipe(helper, at(4, 3), PipeType.COBBLESTONE);
        barrel(helper, at(4, 4)); // a plain dead end that must stay empty
        pipe(helper, at(5, 2), PipeType.SINK);
        barrel(helper, at(6, 2));
        logistics(helper, at(3, 1)).setFilter(0, new ItemStack(Items.STICK), 1);
        helper.runAfterDelay(2, () -> {
            for (int i = 0; i < 6; i++) {
                insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.STICK, 4));
                insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.COBBLESTONE, 4));
            }
        });
        helper.runAfterDelay(3, () -> helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(3, 0), Items.STICK) == 24, "all sticks in their sink: "
                    + count(helper, at(3, 0), Items.STICK));
            helper.assertTrue(count(helper, at(6, 2), Items.COBBLESTONE) == 24, "everything else in the default sink: "
                    + count(helper, at(6, 2), Items.COBBLESTONE));
            helper.assertTrue(count(helper, at(3, 0), Items.COBBLESTONE) == 0, "no cobblestone with the sticks");
            helper.assertTrue(dropped(helper) == 0, "nothing dropped");
        }));
    }

    /** A sink whose inventory is full is passed over for the default one. */
    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void aFullSinkIsPassedOver(GameTestHelper helper) {
        floor(helper, 0, 8);
        pipe(helper, at(1, 2), PipeType.REQUEST);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 1), PipeType.SINK);
        fullBarrel(helper, at(2, 0), Items.STICK);
        pipe(helper, at(3, 2), PipeType.SINK);
        barrel(helper, at(4, 2));
        logistics(helper, at(2, 1)).setFilter(0, new ItemStack(Items.STICK), 1);
        helper.runAfterDelay(2, () -> {
            for (int i = 0; i < 8; i++)
                insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.STICK, 2));
        });
        helper.runAfterDelay(3, () -> helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(4, 2), Items.STICK) == 16, "the sticks went to the default sink");
            helper.assertTrue(dropped(helper) == 0, "nothing dropped");
        }));
    }

    /** What a request pipe was sent but cannot store goes on to a sink instead of spilling. */
    @GameTest(template = EMPTY, timeoutTicks = 500)
    public static void anOrderThatDoesNotFitOverflowsToASink(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 2), new ItemStack(Items.IRON_INGOT, 64));
        pipe(helper, at(1, 2), PipeType.PROVIDER);
        pipe(helper, at(2, 2), PipeType.LOGISTICS);
        pipe(helper, at(2, 1), PipeType.SINK);
        barrel(helper, at(2, 0));
        pipe(helper, at(3, 2), PipeType.REQUEST);
        fullBarrel(helper, at(4, 2), Items.STICK);
        BlockPos request = helper.absolutePos(at(3, 2));
        helper.runAfterDelay(2, () -> helper.assertTrue(
                PipeLogistics.request(helper.getLevel(), request, new ItemStack(Items.IRON_INGOT), 32) == 32, "32 sent"));
        helper.runAfterDelay(3, () -> helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(2, 0), Items.IRON_INGOT) == 32, "the ingots ended up in the sink");
            helper.assertTrue(dropped(helper) == 0, "nothing dropped");
        }));
    }

    // ------------------------------------------------------------------ providers

    /** More than a pipe can hold at once is promised in one go and sent as there is room. */
    @GameTest(template = EMPTY, timeoutTicks = 800)
    public static void aLargeRequestIsQueuedAndAllOfItArrives(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 2), new ItemStack(Items.IRON_INGOT, 64), new ItemStack(Items.IRON_INGOT, 64),
                new ItemStack(Items.IRON_INGOT, 64), new ItemStack(Items.IRON_INGOT, 64),
                new ItemStack(Items.IRON_INGOT, 64), new ItemStack(Items.IRON_INGOT, 64));
        pipe(helper, at(1, 2), PipeType.PROVIDER);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        pipe(helper, at(3, 2), PipeType.REQUEST);
        barrel(helper, at(4, 2));
        BlockPos request = helper.absolutePos(at(3, 2));
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(PipeLogistics.request(helper.getLevel(), request, new ItemStack(Items.IRON_INGOT), 300) == 300,
                    "300 promised");
            helper.assertTrue(PipeLogistics.count(helper.getLevel(), request, new ItemStack(Items.IRON_INGOT)) == 84,
                    "what is promised is no longer on offer");
            helper.assertTrue(PipeLogistics.request(helper.getLevel(), request, new ItemStack(Items.IRON_INGOT), 200) == 84,
                    "and cannot be promised twice");
        });
        helper.runAfterDelay(3, () -> helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(4, 2), Items.IRON_INGOT) == 384, "all 384 arrived: "
                    + count(helper, at(4, 2), Items.IRON_INGOT));
            helper.assertTrue(logistics(helper, at(1, 2)).orders().isEmpty(), "nothing left owed");
            helper.assertTrue(dropped(helper) == 0, "nothing dropped");
        }));
    }

    // ------------------------------------------------------------------ crafting

    /**
     * stock - provider - C1 (3 wheat -> bread) - C2 (2 bread + 1 stick -> cake) - request.
     * Ordering cakes makes the bread first, in the right amounts, and delivers only cakes.
     */
    private static void bakery(GameTestHelper helper, int sticks) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 2), new ItemStack(Items.WHEAT, 64), new ItemStack(Items.STICK, Math.max(1, sticks)));
        if (sticks == 0)
            container(helper, at(0, 2)).setItem(1, ItemStack.EMPTY);
        pipe(helper, at(1, 2), PipeType.PROVIDER);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        machine(helper, at(3, 1), Items.BREAD, Items.WHEAT, 3);
        pipe(helper, at(3, 2), PipeType.CRAFTING);
        pipe(helper, at(4, 2), PipeType.COBBLESTONE);
        machine(helper, at(5, 1), Items.CAKE, Items.BREAD, 2, Items.STICK, 1);
        pipe(helper, at(5, 2), PipeType.CRAFTING);
        pipe(helper, at(6, 2), PipeType.COBBLESTONE);
        pipe(helper, at(7, 2), PipeType.REQUEST);
        barrel(helper, at(8, 2));
        LogisticsPipeBlockEntity bread = logistics(helper, at(3, 2));
        bread.setFilter(0, new ItemStack(Items.WHEAT), 3);
        bread.setFilter(LogisticsPipeBlockEntity.OUTPUT, new ItemStack(Items.BREAD), 1);
        LogisticsPipeBlockEntity cake = logistics(helper, at(5, 2));
        cake.setFilter(0, new ItemStack(Items.BREAD), 2);
        cake.setFilter(4, new ItemStack(Items.STICK), 1);
        cake.setFilter(LogisticsPipeBlockEntity.OUTPUT, new ItemStack(Items.CAKE), 1);
    }

    @GameTest(template = EMPTY, timeoutTicks = 1200)
    public static void anOrderIsCraftedDownTheChain(GameTestHelper helper) {
        bakery(helper, 10);
        BlockPos request = helper.absolutePos(at(7, 2));
        helper.runAfterDelay(2, () -> {
            List<ItemStack> craftable = PipeLogistics.craftable(helper.getLevel(), request);
            helper.assertTrue(craftable.size() == 2, "bread and cake can be made, found " + craftable.size());
            PipeLogistics.Result result = PipeLogistics.order(helper.getLevel(), request, new ItemStack(Items.CAKE), 3, false);
            helper.assertTrue(result.ok() && result.sent() == 3, "the order is accepted: " + result);
        });
        helper.runAfterDelay(3, () -> helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(8, 2), Items.CAKE) == 3, "three cakes arrived: "
                    + count(helper, at(8, 2), Items.CAKE));
            helper.assertTrue(count(helper, at(8, 2), Items.BREAD) + count(helper, at(8, 2), Items.WHEAT) == 0,
                    "and nothing else");
            helper.assertTrue(count(helper, at(0, 2), Items.WHEAT) == 64 - 18, "18 wheat used: "
                    + count(helper, at(0, 2), Items.WHEAT));
            helper.assertTrue(count(helper, at(0, 2), Items.STICK) == 7, "three sticks used");
            helper.assertTrue(logistics(helper, at(3, 2)).orders().isEmpty()
                    && logistics(helper, at(5, 2)).orders().isEmpty(), "no orders left open");
            helper.assertTrue(dropped(helper) == 0, "nothing dropped");
        }));
    }

    /** If any part of the chain is lacking nothing moves at all, and the order says what was lacking. */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void anOrderThatCannotBeMetMovesNothing(GameTestHelper helper) {
        bakery(helper, 0);
        BlockPos request = helper.absolutePos(at(7, 2));
        helper.runAfterDelay(2, () -> {
            PipeLogistics.Result result = PipeLogistics.order(helper.getLevel(), request, new ItemStack(Items.CAKE), 2, false);
            helper.assertTrue(!result.ok() && result.sent() == 0, "refused");
            helper.assertTrue(result.missing().size() == 1 && result.missing().get(0).is(Items.STICK)
                    && result.missing().get(0).getCount() == 2, "two sticks are what is missing: " + result.missing());
            Component told = RequestAccess.order(helper.getLevel(), request, new ItemStack(Items.CAKE), 2);
            helper.assertTrue(told.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents contents
                    && contents.getKey().equals("createpipes.request.missing")
                    && contents.getArgs()[0].toString().contains("2 x"), "the player is told what is missing: " + told);
        });
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(count(helper, at(0, 2), Items.WHEAT) == 64, "no wheat left the stock");
            helper.assertTrue(logistics(helper, at(3, 2)).orders().isEmpty(), "no orders were placed");
            helper.succeed();
        });
    }

    /** Output already lying in the machine is used before anything new is made. */
    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void finishedOutputInTheMachineIsUsedFirst(GameTestHelper helper) {
        bakery(helper, 10);
        container(helper, at(3, 1)).setItem(5, new ItemStack(Items.BREAD, 4));
        BlockPos request = helper.absolutePos(at(7, 2));
        helper.runAfterDelay(2, () -> helper.assertTrue(
                PipeLogistics.order(helper.getLevel(), request, new ItemStack(Items.BREAD), 6, false).ok(), "accepted"));
        helper.runAfterDelay(3, () -> helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(8, 2), Items.BREAD) == 6, "six loaves arrived");
            helper.assertTrue(count(helper, at(0, 2), Items.WHEAT) == 64 - 6, "only two were baked: "
                    + count(helper, at(0, 2), Items.WHEAT));
        }));
    }

    /**
     * A line that does not end where it started: the crafting pipe feeds one machine, the result
     * turns up loose somewhere else in the network (as off the end of a belt) and still reaches
     * whoever ordered it.
     */
    @GameTest(template = EMPTY, timeoutTicks = 600)
    public static void aResultThatComesBackElsewhereStillReachesWhoOrderedIt(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 2), new ItemStack(Items.WHEAT, 64));
        pipe(helper, at(1, 2), PipeType.PROVIDER);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        barrel(helper, at(3, 1)); // the start of the line: takes wheat, gives nothing back
        pipe(helper, at(3, 2), PipeType.CRAFTING);
        pipe(helper, at(4, 2), PipeType.LOGISTICS);
        pipe(helper, at(4, 3), PipeType.COBBLESTONE); // where the end of the line feeds back in
        pipe(helper, at(5, 2), PipeType.SINK);
        barrel(helper, at(5, 1));
        pipe(helper, at(6, 2), PipeType.REQUEST);
        barrel(helper, at(7, 2));
        LogisticsPipeBlockEntity crafter = logistics(helper, at(3, 2));
        crafter.setFilter(0, new ItemStack(Items.WHEAT), 3);
        crafter.setFilter(LogisticsPipeBlockEntity.OUTPUT, new ItemStack(Items.BREAD), 1);
        BlockPos request = helper.absolutePos(at(6, 2));
        helper.runAfterDelay(2, () -> helper.assertTrue(
                PipeLogistics.order(helper.getLevel(), request, new ItemStack(Items.BREAD), 2, false).ok(), "accepted"));
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(count(helper, at(3, 1), Items.WHEAT) == 6, "the wheat reached the line: "
                    + count(helper, at(3, 1), Items.WHEAT));
            // The line's far end: three loaves come back in, one more than was ordered.
            for (int i = 0; i < 3; i++)
                insert(helper, at(4, 3), Direction.SOUTH, new ItemStack(Items.BREAD));
        });
        helper.runAfterDelay(101, () -> helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(7, 2), Items.BREAD) == 2, "the two ordered loaves arrived: "
                    + count(helper, at(7, 2), Items.BREAD));
            helper.assertTrue(count(helper, at(5, 1), Items.BREAD) == 1, "the spare one went to the sink");
            helper.assertTrue(crafter.orders().isEmpty(), "the order is closed");
        }));
    }

    /** A real Create machine: wheat is ordered into a millstone and the flour sent on. */
    @GameTest(template = EMPTY, timeoutTicks = 1200)
    public static void aMillstoneMakesFlourToOrder(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 2), new ItemStack(Items.WHEAT, 32));
        pipe(helper, at(1, 2), PipeType.PROVIDER);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        BlockPos motor = new BlockPos(3, 0, 1);
        helper.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.UP));
        helper.setBlock(at(3, 1), AllBlocks.MILLSTONE.getDefaultState());
        pipe(helper, at(3, 2), PipeType.CRAFTING);
        pipe(helper, at(4, 2), PipeType.REQUEST);
        barrel(helper, at(5, 2));
        LogisticsPipeBlockEntity crafter = logistics(helper, at(3, 2));
        crafter.setFilter(0, new ItemStack(Items.WHEAT), 1);
        crafter.setFilter(LogisticsPipeBlockEntity.OUTPUT, AllItems.WHEAT_FLOUR.asStack(), 1);
        BlockPos request = helper.absolutePos(at(4, 2));
        helper.runAfterDelay(5, () -> {
            helper.<CreativeMotorBlockEntity>getBlockEntity(motor).generatedSpeed.setValue(256);
            helper.assertBlockProperty(at(3, 2), io.github.cheerslovedani.createpipes.block.ItemPipeBlock
                    .sideProperty(Direction.NORTH), true);
            helper.assertTrue(PipeLogistics.order(helper.getLevel(), request, AllItems.WHEAT_FLOUR.asStack(), 4, false).ok(),
                    "accepted");
        });
        helper.runAfterDelay(6, () -> helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(5, 2), AllItems.WHEAT_FLOUR.get()) == 4, "four flour arrived: "
                    + count(helper, at(5, 2), AllItems.WHEAT_FLOUR.get()));
            helper.assertTrue(count(helper, at(0, 2), Items.WHEAT) == 28, "four wheat used");
        }));
    }

    // ------------------------------------------------------------------ supplier

    @GameTest(template = EMPTY, timeoutTicks = 800)
    public static void supplierKeepsItsInventoryStocked(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 2), new ItemStack(Items.COAL, 64), new ItemStack(Items.STICK, 64));
        pipe(helper, at(1, 2), PipeType.PROVIDER);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        pipe(helper, at(3, 2), PipeType.SUPPLIER);
        barrel(helper, at(4, 2));
        logistics(helper, at(3, 2)).setFilter(0, new ItemStack(Items.COAL), 16);
        boolean[] used = new boolean[1];
        helper.succeedWhen(() -> {
            int coal = count(helper, at(4, 2), Items.COAL);
            if (!used[0]) {
                helper.assertTrue(coal == 16, "stocked to sixteen, has " + coal);
                take(container(helper, at(4, 2)), Items.COAL, 10); // something burns ten
                used[0] = true;
            }
            helper.assertTrue(coal == 16 && count(helper, at(0, 2), Items.COAL) == 64 - 26,
                    "topped up to exactly sixteen again: " + coal + ", stock " + count(helper, at(0, 2), Items.COAL));
            helper.assertTrue(count(helper, at(4, 2), Items.STICK) == 0, "and nothing it was not asked to keep");
        });
    }

    /** A supplier orders through the same planner, so what it keeps can be made to order. */
    @GameTest(template = EMPTY, timeoutTicks = 1200)
    public static void supplierHasThingsCraftedForIt(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 2), new ItemStack(Items.WHEAT, 64));
        pipe(helper, at(1, 2), PipeType.PROVIDER);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        machine(helper, at(3, 1), Items.BREAD, Items.WHEAT, 3);
        pipe(helper, at(3, 2), PipeType.CRAFTING);
        pipe(helper, at(4, 2), PipeType.SUPPLIER);
        barrel(helper, at(5, 2));
        LogisticsPipeBlockEntity crafter = logistics(helper, at(3, 2));
        crafter.setFilter(0, new ItemStack(Items.WHEAT), 3);
        crafter.setFilter(LogisticsPipeBlockEntity.OUTPUT, new ItemStack(Items.BREAD), 1);
        logistics(helper, at(4, 2)).setFilter(0, new ItemStack(Items.BREAD), 5);
        helper.runAfterDelay(300, () -> helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(5, 2), Items.BREAD) == 5, "five loaves kept: "
                    + count(helper, at(5, 2), Items.BREAD));
            helper.assertTrue(count(helper, at(0, 2), Items.WHEAT) == 64 - 15, "and not one more baked: "
                    + count(helper, at(0, 2), Items.WHEAT));
        }));
    }

    // ------------------------------------------------------------------ the machine a crafting pipe feeds

    @GameTest(template = EMPTY)
    public static void aCraftingPipeKnowsItsMachine(GameTestHelper helper) {
        floor(helper, 0, 8);
        // A furnace beside one pipe, a basin under a mixer beside another, a barrel beside a third.
        helper.setBlock(at(1, 1), Blocks.FURNACE);
        pipe(helper, at(1, 2), PipeType.CRAFTING);
        helper.setBlock(at(4, 2), AllBlocks.BASIN.getDefaultState());
        helper.setBlock(at(4, 2).above(2), AllBlocks.MECHANICAL_MIXER.getDefaultState());
        pipe(helper, at(3, 2), PipeType.CRAFTING);
        helper.setBlock(at(6, 1), Blocks.BARREL);
        pipe(helper, at(6, 2), PipeType.CRAFTING);
        pipe(helper, at(8, 2), PipeType.CRAFTING);
        var level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        Machine furnace = Machine.detect(level, helper.absolutePos(at(1, 2)));
        helper.assertTrue(furnace != null && furnace.process() == Machine.Process.SMELTING, "a furnace smelts: " + furnace);
        LogisticsPipeBlockEntity smelter = logistics(helper, at(1, 2));
        LogisticsPipeMenu menu = new LogisticsPipeMenu(ModMenus.LOGISTICS_PIPE.get(), 3, player.getInventory(), smelter);
        helper.assertTrue(!menu.clickMenuButton(player, LogisticsPipeMenu.BUTTON_RECIPE), "nothing to make of no inputs");
        smelter.setFilter(0, new ItemStack(Items.RAW_IRON), 8);
        smelter.setFilter(1, new ItemStack(Items.COAL), 1);
        helper.assertTrue(menu.clickMenuButton(player, LogisticsPipeMenu.BUTTON_RECIPE), "raw iron and fuel is a recipe");
        helper.assertTrue(smelter.output().is(Items.IRON_INGOT) && smelter.amount(LogisticsPipeBlockEntity.OUTPUT) == 8,
                "eight ore make eight ingots: " + smelter.output() + " x" + smelter.amount(LogisticsPipeBlockEntity.OUTPUT));
        helper.assertTrue(furnace.matches(level, List.of(new ItemStack(Items.DIRT))).isEmpty(), "dirt smelts to nothing");

        Machine mixer = Machine.detect(level, helper.absolutePos(at(3, 2)));
        helper.assertTrue(mixer != null && mixer.process() == Machine.Process.MIXING
                && AllBlocks.MECHANICAL_MIXER.isIn(mixer.icon()) && AllBlocks.BASIN.isIn(mixer.holder()),
                "a basin under a mixer mixes: " + mixer);
        List<Machine.Match> brass = mixer.matches(level, List.of(new ItemStack(Items.COPPER_INGOT),
                new ItemStack(AllItems.ZINC_INGOT.get())));
        helper.assertTrue(brass.size() == 1 && AllItems.BRASS_INGOT.isIn(brass.get(0).result())
                && brass.get(0).result().getCount() == 2, "copper and zinc make two brass: " + brass);
        helper.assertTrue(!mixer.hotEnough(brass.get(0)), "but not without heat");
        helper.setBlock(at(4, 2).below(), AllBlocks.BLAZE_BURNER.getDefaultState().setValue(
                com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HEAT_LEVEL,
                com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel.KINDLED));
        mixer = Machine.detect(level, helper.absolutePos(at(3, 2)));
        helper.assertTrue(mixer.hotEnough(brass.get(0)), "a lit burner below is enough");
        helper.assertTrue(mixer.matches(level, List.of(new ItemStack(Items.COPPER_INGOT, 3),
                new ItemStack(AllItems.ZINC_INGOT.get()))).isEmpty(), "three copper to one zinc is no recipe");

        Machine barrel = Machine.detect(level, helper.absolutePos(at(6, 2)));
        helper.assertTrue(barrel != null && barrel.process() == Machine.Process.OTHER
                && barrel.matches(level, List.of(new ItemStack(Items.RAW_IRON))).isEmpty(), "a barrel has no recipes");
        helper.assertTrue(Machine.detect(level, helper.absolutePos(at(8, 2))) == null, "a pipe on its own has no machine");
        helper.succeed();
    }

    // ------------------------------------------------------------------ settings, saving, access

    @GameTest(template = EMPTY)
    public static void settingsMenuSetsFiltersAndAmounts(GameTestHelper helper) {
        pipe(helper, at(2, 2), PipeType.CRAFTING);
        LogisticsPipeBlockEntity crafter = logistics(helper, at(2, 2));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        LogisticsPipeMenu menu = new LogisticsPipeMenu(ModMenus.LOGISTICS_PIPE.get(), 3, player.getInventory(), crafter);
        helper.assertTrue(menu.ghostSlotCount() == 12 && menu.hasAmounts(), "nine inputs, an output and two by-products, with amounts");
        menu.setCarried(new ItemStack(Items.WHEAT, 12));
        menu.clicked(0, 0, ClickType.PICKUP, player);
        helper.assertTrue(crafter.filters().getStackInSlot(0).is(Items.WHEAT) && crafter.amount(0) == 12,
                "a stack of twelve sets the amount to twelve");
        helper.assertTrue(menu.getCarried().getCount() == 12, "and stays in the hand");
        menu.clickMenuButton(player, 0 * 4);
        menu.clickMenuButton(player, 0 * 4 + 2);
        helper.assertTrue(crafter.amount(0) == 29, "+1 and +16, is " + crafter.amount(0));
        menu.clickMenuButton(player, 0 * 4 + 3);
        menu.clickMenuButton(player, 0 * 4 + 3);
        helper.assertTrue(crafter.amount(0) == 1, "never below one");
        helper.assertTrue(!menu.clickMenuButton(player, 99 * 4), "buttons for slots that do not exist do nothing");
        menu.setCarried(ItemStack.EMPTY);
        menu.clicked(0, 0, ClickType.PICKUP, player);
        helper.assertTrue(crafter.filters().getStackInSlot(0).isEmpty(), "an empty hand clears the slot");
        helper.assertTrue(!crafter.hasRecipe(), "no recipe without inputs and an output");
        // The clear button empties every slot and puts the amounts back to one.
        menu.setCarried(new ItemStack(Items.SUGAR, 7));
        menu.clicked(3, 0, ClickType.PICKUP, player);
        menu.clicked(LogisticsPipeBlockEntity.OUTPUT, 0, ClickType.PICKUP, player);
        helper.assertTrue(crafter.amount(3) == 7, "seven set");
        helper.assertTrue(menu.clickMenuButton(player, LogisticsPipeMenu.BUTTON_CLEAR), "clear");
        helper.assertTrue(crafter.filters().getStackInSlot(3).isEmpty()
                && crafter.filters().getStackInSlot(LogisticsPipeBlockEntity.OUTPUT).isEmpty() && crafter.amount(3) == 1,
                "everything cleared");
        menu.setCarried(ItemStack.EMPTY);

        pipe(helper, at(3, 3), PipeType.SINK);
        LogisticsPipeMenu sink = new LogisticsPipeMenu(ModMenus.LOGISTICS_PIPE.get(), 4, player.getInventory(),
                logistics(helper, at(3, 3)));
        helper.assertTrue(sink.ghostSlotCount() == 9 && !sink.hasAmounts(), "a sink has nine plain filters");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void ordersAndSettingsSurviveSaving(GameTestHelper helper) {
        pipe(helper, at(2, 2), PipeType.CRAFTING);
        pipe(helper, at(3, 2), PipeType.REQUEST);
        LogisticsPipeBlockEntity crafter = logistics(helper, at(2, 2));
        crafter.setFilter(0, new ItemStack(Items.WHEAT), 3);
        crafter.setFilter(LogisticsPipeBlockEntity.OUTPUT, new ItemStack(Items.BREAD), 2);
        crafter.addOrder(new ItemStack(Items.BREAD), 7, helper.absolutePos(at(3, 2)));
        CompoundTag saved = crafter.saveWithoutMetadata(helper.getLevel().registryAccess());
        helper.setBlock(at(2, 2), Blocks.AIR);
        pipe(helper, at(2, 2), PipeType.CRAFTING);
        LogisticsPipeBlockEntity loaded = logistics(helper, at(2, 2));
        helper.assertTrue(loaded.orders().isEmpty() && !loaded.hasRecipe(), "a new pipe starts blank");
        loaded.loadWithComponents(saved, helper.getLevel().registryAccess());
        helper.assertTrue(loaded.hasRecipe() && loaded.amount(0) == 3 && loaded.amount(LogisticsPipeBlockEntity.OUTPUT) == 2,
                "the recipe is back");
        helper.assertTrue(loaded.orders().size() == 1 && loaded.orders().get(0).count == 7
                && loaded.orders().get(0).destination.equals(helper.absolutePos(at(3, 2))), "and so is the order");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void wirelessRequesterReachesOnlyThePipeItIsTunedTo(GameTestHelper helper) {
        pipe(helper, at(2, 2), PipeType.REQUEST);
        pipe(helper, at(4, 2), PipeType.REQUEST);
        pipe(helper, at(6, 2), PipeType.COBBLESTONE);
        BlockPos tuned = helper.absolutePos(at(2, 2));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(tuned.getX() + 0.5, tuned.getY(), tuned.getZ() + 0.5);
        helper.assertTrue(RequestAccess.canUse(player, tuned), "standing at the pipe is enough");
        helper.assertTrue(!RequestAccess.canUse(player, helper.absolutePos(at(6, 2))), "a plain pipe is not a request pipe");
        player.setPos(tuned.getX() + 200, tuned.getY(), tuned.getZ());
        helper.assertTrue(!RequestAccess.canUse(player, tuned), "too far away without a requester");
        ItemStack requester = ModItems.WIRELESS_REQUESTER.asStack();
        helper.assertTrue(WirelessRequesterItem.tunedTo(requester, helper.getLevel()) == null, "starts untuned");
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, requester);
        helper.assertTrue(!RequestAccess.canUse(player, tuned), "an untuned requester opens nothing");
        WirelessRequesterItem.tune(requester, helper.getLevel(), tuned);
        helper.assertTrue(tuned.equals(WirelessRequesterItem.tunedTo(requester, helper.getLevel())), "tuned");
        helper.assertTrue(RequestAccess.canUse(player, tuned), "now it reaches its pipe from afar");
        helper.assertTrue(!RequestAccess.canUse(player, helper.absolutePos(at(4, 2))), "but no other request pipe");
        helper.setBlock(at(2, 2), Blocks.AIR);
        helper.assertTrue(!RequestAccess.canUse(player, tuned), "and nothing once the pipe is gone");
        helper.succeed();
    }

    /** The list the request screen shows, and that both packets survive the wire. */
    @GameTest(template = EMPTY)
    public static void stockListNamesWhatIsThereAndWhatCanBeMade(GameTestHelper helper) {
        bakery(helper, 10);
        container(helper, at(0, 2)).setItem(2, new ItemStack(Items.WHEAT, 64));
        container(helper, at(0, 2)).setItem(3, new ItemStack(Items.BREAD, 5));
        BlockPos request = helper.absolutePos(at(7, 2));
        helper.runAfterDelay(2, () -> {
            List<StockPayload.Entry> stock = RequestAccess.stock(helper.getLevel(), request);
            helper.assertTrue(stock.size() == 4, "wheat, sticks, bread and cake: " + stock.size());
            for (StockPayload.Entry entry : stock) {
                if (entry.stack().is(Items.WHEAT))
                    helper.assertTrue(entry.count() == 128 && !entry.craftable(), "128 wheat, not craftable");
                if (entry.stack().is(Items.BREAD))
                    helper.assertTrue(entry.count() == 5 && entry.craftable(), "5 bread, also craftable");
                if (entry.stack().is(Items.CAKE))
                    helper.assertTrue(entry.count() == 0 && entry.craftable(), "cake only to order");
            }
            RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(),
                    helper.getLevel().registryAccess(), ConnectionType.NEOFORGE);
            StockPayload.STREAM_CODEC.encode(buffer, new StockPayload(request, true, stock,
                    Optional.of(Component.literal("hello"))));
            StockPayload back = StockPayload.STREAM_CODEC.decode(buffer);
            helper.assertTrue(back.pos().equals(request) && back.open() && back.entries().size() == 4
                    && back.message().orElseThrow().getString().equals("hello"), "the stock list survives the wire");
            int wheat = back.entries().stream().filter(entry -> entry.stack().is(Items.WHEAT))
                    .mapToInt(StockPayload.Entry::count).sum();
            helper.assertTrue(wheat == 128, "with counts past a stack intact");
            OrderPayload.STREAM_CODEC.encode(buffer, new OrderPayload(request, new ItemStack(Items.CAKE), 3));
            OrderPayload order = OrderPayload.STREAM_CODEC.decode(buffer);
            helper.assertTrue(order.amount() == 3 && order.stack().is(Items.CAKE), "and so does an order");
            helper.succeed();
        });
    }

    /** Breaking a crafting pipe gives back what it was holding for its machine. */
    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void aBrokenCraftingPipeDropsWhatItHeld(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 2), new ItemStack(Items.WHEAT, 64));
        pipe(helper, at(1, 2), PipeType.PROVIDER);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        pipe(helper, at(3, 2), PipeType.CRAFTING);
        fullBarrel(helper, at(3, 1), Items.WHEAT); // a machine with no room
        pipe(helper, at(4, 2), PipeType.REQUEST);
        barrel(helper, at(5, 2));
        LogisticsPipeBlockEntity crafter = logistics(helper, at(3, 2));
        crafter.setFilter(0, new ItemStack(Items.WHEAT), 3);
        crafter.setFilter(LogisticsPipeBlockEntity.OUTPUT, new ItemStack(Items.BREAD), 1);
        BlockPos request = helper.absolutePos(at(4, 2));
        helper.runAfterDelay(2, () -> helper.assertTrue(
                PipeLogistics.order(helper.getLevel(), request, new ItemStack(Items.BREAD), 2, false).ok(), "accepted"));
        helper.runAfterDelay(120, () -> {
            int held = crafter.buffer().stream().mapToInt(ItemStack::getCount).sum();
            helper.assertTrue(held == 6, "the pipe holds the six wheat the machine has no room for: " + held);
            helper.assertTrue(dropped(helper) == 0, "nothing spilled while waiting");
            helper.setBlock(at(3, 2), Blocks.AIR);
        });
        helper.runAfterDelay(125, () -> {
            helper.assertTrue(dropped(helper) == 6, "the wheat dropped with the pipe: " + dropped(helper));
            helper.succeed();
        });
    }

    /** A request pipe with nothing to put the order in hands it over on the spot. */
    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void aRequestPipeWithoutAnInventoryDropsTheOrderWhereItWasAsked(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 2), new ItemStack(Items.IRON_INGOT, 64));
        pipe(helper, at(1, 2), PipeType.PROVIDER);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        pipe(helper, at(3, 2), PipeType.REQUEST);
        pipe(helper, at(4, 2), PipeType.COBBLESTONE);
        barrel(helper, at(5, 2)); // further down the line: must not get the order
        BlockPos request = helper.absolutePos(at(3, 2));
        helper.runAfterDelay(2, () -> PipeLogistics.request(helper.getLevel(), request, new ItemStack(Items.IRON_INGOT), 8));
        helper.runAfterDelay(3, () -> helper.succeedWhen(() -> {
            helper.assertTrue(dropped(helper) == 8, "the eight ingots lie at the pipe: " + dropped(helper));
            helper.assertItemEntityPresent(Items.IRON_INGOT, at(3, 2), 1.5);
            helper.assertTrue(count(helper, at(5, 2), Items.IRON_INGOT) == 0, "none went on down the line");
        }));
    }
}
