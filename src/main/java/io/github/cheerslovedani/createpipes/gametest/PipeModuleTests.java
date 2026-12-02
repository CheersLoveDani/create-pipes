package io.github.cheerslovedani.createpipes.gametest;

import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.at;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.barrel;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.count;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.floor;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.insert;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.pipe;

import com.simibubi.create.AllItems;

import io.github.cheerslovedani.createpipes.CreatePipes;
import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.block.PipeStatus;
import io.github.cheerslovedani.createpipes.blockentity.LogisticsPipeBlockEntity;
import io.github.cheerslovedani.createpipes.blockentity.LogisticsPipeBlockEntity.Fault;
import io.github.cheerslovedani.createpipes.blockentity.LogisticsPipeBlockEntity.SinkMode;
import io.github.cheerslovedani.createpipes.item.ModuleItem;
import io.github.cheerslovedani.createpipes.logistics.PipeLogistics;
import io.github.cheerslovedani.createpipes.menu.LogisticsPipeMenu;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import io.github.cheerslovedani.createpipes.registry.ModItems;
import io.github.cheerslovedani.createpipes.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Sink modes, firewalls, satellites, by-products and the chassis pipe with its module cards. */
@GameTestHolder(CreatePipes.ID)
@PrefixGameTestTemplate(false)
public final class PipeModuleTests {
    private static final String EMPTY = "empty";

    private PipeModuleTests() {
    }

    private static LogisticsPipeBlockEntity logistics(GameTestHelper helper, BlockPos pos, PipeType type) {
        pipe(helper, pos, type);
        return helper.getBlockEntity(pos);
    }

    private static LogisticsPipeBlockEntity chassis(GameTestHelper helper, BlockPos pos, ModuleItem.Kind... kinds) {
        LogisticsPipeBlockEntity pipe = logistics(helper, pos, PipeType.CHASSIS);
        for (int i = 0; i < kinds.length; i++)
            pipe.modules().setStackInSlot(i, ModItems.module(kinds[i]));
        return pipe;
    }

    private static int stock(GameTestHelper helper, BlockPos pos, Item item) {
        return PipeLogistics.count(helper.getLevel(), helper.absolutePos(pos), new ItemStack(item));
    }

    private static PipeLogistics.Result order(GameTestHelper helper, BlockPos pos, Item item, int amount) {
        return PipeLogistics.order(helper.getLevel(), helper.absolutePos(pos), new ItemStack(item), amount, false);
    }

    // ------------------------------------------------------------------ sinks

    /**
     * plain - logistics - sink (by contents) - barrel holding one stick, and a default sink above.
     * Sticks join the stick; stone has no place but the default.
     */
    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void aSinkCanTakeMoreOfWhatItHolds(GameTestHelper helper) {
        floor(helper, 0, 8);
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.LOGISTICS);
        LogisticsPipeBlockEntity sink = logistics(helper, at(3, 2), PipeType.SINK);
        barrel(helper, at(4, 2), new ItemStack(Items.STICK));
        logistics(helper, at(2, 2).above(), PipeType.SINK);
        barrel(helper, at(2, 2).above(2));
        sink.setMode(SinkMode.CONTENTS.ordinal());
        helper.assertTrue(!sink.isDefaultSink() && sink.sinkMatches(new ItemStack(Items.STICK))
                && !sink.sinkMatches(new ItemStack(Items.STONE)), "it wants sticks and nothing else");
        helper.runAfterDelay(2, () -> {
            insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.STICK, 12));
            insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.STONE, 5));
        });
        helper.runAfterDelay(3, () -> helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(4, 2), Items.STICK) == 13, "the sticks joined the stick");
            helper.assertTrue(count(helper, at(2, 2).above(2), Items.STONE) == 5, "the stone went to the default sink");
        }));
    }

    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void aSinkCanTakeWholeMods(GameTestHelper helper) {
        floor(helper, 0, 8);
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.LOGISTICS);
        LogisticsPipeBlockEntity sink = logistics(helper, at(3, 2), PipeType.SINK);
        barrel(helper, at(4, 2));
        logistics(helper, at(2, 2).above(), PipeType.SINK);
        barrel(helper, at(2, 2).above(2));
        sink.setFilter(0, AllItems.ANDESITE_ALLOY.asStack(), 1);
        sink.setMode(SinkMode.MODS.ordinal());
        helper.assertTrue(sink.sinkMatches(AllItems.BRASS_SHEET.asStack()) && !sink.sinkMatches(new ItemStack(Items.STONE)),
                "anything from Create, nothing from elsewhere");
        helper.runAfterDelay(2, () -> {
            insert(helper, at(1, 2), Direction.WEST, AllItems.BRASS_SHEET.asStack(6));
            insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.STONE, 5));
        });
        helper.runAfterDelay(3, () -> helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(4, 2), AllItems.BRASS_SHEET.get()) == 6, "Create's sheets went to the mod sink");
            helper.assertTrue(count(helper, at(2, 2).above(2), Items.STONE) == 5, "the stone went to the default sink");
        }));
    }

    // ------------------------------------------------------------------ firewall

    /** barrel - provider - firewall - request - barrel, with a default sink on the provider's side. */
    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void aFirewallLetsOnlyListedItemsAcross(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 2), new ItemStack(Items.REDSTONE, 40), new ItemStack(Items.DIAMOND, 9));
        pipe(helper, at(1, 2), PipeType.PROVIDER);
        logistics(helper, at(1, 2).above(), PipeType.SINK);
        barrel(helper, at(1, 2).above(2));
        LogisticsPipeBlockEntity wall = logistics(helper, at(2, 2), PipeType.FIREWALL);
        pipe(helper, at(3, 2), PipeType.REQUEST);
        barrel(helper, at(4, 2));
        wall.setFilter(0, new ItemStack(Items.REDSTONE), 1);
        Level level = helper.getLevel();
        BlockPos request = helper.absolutePos(at(3, 2));
        BlockPos sink = helper.absolutePos(at(1, 2).above());
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(stock(helper, at(3, 2), Items.REDSTONE) == 40, "redstone is seen through the wall");
            helper.assertTrue(stock(helper, at(3, 2), Items.DIAMOND) == 0, "diamonds are not");
            helper.assertTrue(stock(helper, at(1, 2), Items.DIAMOND) == 9, "on their own side they are");
            helper.assertTrue(!order(helper, at(3, 2), Items.DIAMOND, 1).ok(), "and they cannot be ordered across");
            helper.assertTrue(sink.equals(PipeLogistics.home(level, request, new ItemStack(Items.REDSTONE))),
                    "loose redstone may go home across the wall");
            helper.assertTrue(PipeLogistics.home(level, request, new ItemStack(Items.DIAMOND)) == null,
                    "a loose diamond may not");
            wall.setMode(1);
            helper.assertTrue(stock(helper, at(3, 2), Items.REDSTONE) == 0 && stock(helper, at(3, 2), Items.DIAMOND) == 9,
                    "blocking the list turns it round");
            wall.setMode(0);
            helper.assertTrue(order(helper, at(3, 2), Items.REDSTONE, 24).ok(), "redstone can be ordered");
        });
        helper.runAfterDelay(3, () -> helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(4, 2), Items.REDSTONE) == 24, "and it arrives");
            helper.assertTrue(count(helper, at(0, 2), Items.DIAMOND) == 9, "the diamonds never moved");
        }));
    }

    @GameTest(template = EMPTY)
    public static void aFirewallJoinsPipesButNotInventories(GameTestHelper helper) {
        barrel(helper, at(1, 2));
        pipe(helper, at(2, 2), PipeType.FIREWALL);
        pipe(helper, at(3, 2), PipeType.LOGISTICS);
        var state = helper.getBlockState(at(2, 2));
        helper.assertTrue(ItemPipeBlock.isConnected(state, helper.getTestRotation().rotate(Direction.EAST))
                && !ItemPipeBlock.isConnected(state, helper.getTestRotation().rotate(Direction.WEST)),
                "joined to the pipe, not to the barrel");
        helper.succeed();
    }

    // ------------------------------------------------------------------ satellite

    /**
     * barrel - provider - crafting - satellite - request - barrel, with the machine behind the
     * crafting pipe and a second barrel behind the satellite. Planks go to the machine, coal to
     * the satellite's barrel.
     */
    private static LogisticsPipeBlockEntity smithy(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 2), new ItemStack(Items.OAK_PLANKS, 16), new ItemStack(Items.COAL, 16));
        pipe(helper, at(1, 2), PipeType.PROVIDER);
        LogisticsPipeBlockEntity crafter = logistics(helper, at(2, 2), PipeType.CRAFTING);
        LogisticsPipeBlockEntity satellite = logistics(helper, at(3, 2), PipeType.SATELLITE);
        pipe(helper, at(4, 2), PipeType.REQUEST);
        barrel(helper, at(5, 2));
        barrel(helper, at(3, 2).above());
        // The machine: two planks make a stick.
        helper.setBlock(at(2, 2).above(), Blocks.BARREL);
        helper.onEachTick(() -> {
            Container machine = helper.getBlockEntity(at(2, 2).above());
            if (machine.countItem(Items.OAK_PLANKS) < 2)
                return;
            machine.removeItem(slotOf(machine, Items.OAK_PLANKS), 2);
            for (int slot = 0; slot < machine.getContainerSize(); slot++)
                if (machine.getItem(slot).isEmpty()) {
                    machine.setItem(slot, new ItemStack(Items.STICK));
                    break;
                }
        });
        crafter.setFilter(0, new ItemStack(Items.OAK_PLANKS), 2);
        crafter.setFilter(LogisticsPipeBlockEntity.SATELLITE_INPUTS, new ItemStack(Items.COAL), 1);
        crafter.setFilter(LogisticsPipeBlockEntity.OUTPUT, new ItemStack(Items.STICK), 1);
        crafter.setSatellite(3);
        satellite.setSatellite(3);
        return crafter;
    }

    private static int slotOf(Container container, Item item) {
        for (int slot = 0; slot < container.getContainerSize(); slot++)
            if (container.getItem(slot).is(item) && container.getItem(slot).getCount() >= 2)
                return slot;
        for (int slot = 0; slot < container.getContainerSize(); slot++)
            if (container.getItem(slot).is(item))
                return slot;
        return 0;
    }

    @GameTest(template = EMPTY, timeoutTicks = 600)
    public static void aSatelliteTakesTheBottomRowOfInputs(GameTestHelper helper) {
        LogisticsPipeBlockEntity crafter = smithy(helper);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(crafter.usesSatellite() && helper.absolutePos(at(3, 2)).equals(crafter.satellitePos()),
                    "the crafting pipe finds its satellite");
            helper.assertTrue(crafter.ownInputs().size() == 1 && crafter.satelliteInputs().size() == 1, "one input each");
            PipeLogistics.Result result = order(helper, at(4, 2), Items.STICK, 3);
            helper.assertTrue(result.ok(), "the order is accepted: " + result);
        });
        helper.runAfterDelay(3, () -> helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(5, 2), Items.STICK) == 3, "three sticks arrive");
            helper.assertTrue(count(helper, at(3, 2).above(), Items.COAL) == 3, "the coal went in through the satellite: "
                    + count(helper, at(3, 2).above(), Items.COAL));
            helper.assertTrue(count(helper, at(2, 2).above(), Items.COAL) == 0, "and none into the machine itself");
            helper.assertTrue(count(helper, at(0, 2), Items.OAK_PLANKS) == 10 && count(helper, at(0, 2), Items.COAL) == 13,
                    "no more was taken than needed");
        }));
    }

    @GameTest(template = EMPTY)
    public static void aMissingSatelliteStopsTheOrder(GameTestHelper helper) {
        LogisticsPipeBlockEntity crafter = smithy(helper);
        crafter.setSatellite(5);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(crafter.satellitePos() == null, "no satellite has number five");
            PipeLogistics.Result result = order(helper, at(4, 2), Items.STICK, 1);
            helper.assertTrue(!result.ok() && result.missing().stream().anyMatch(stack -> stack.is(Items.COAL)),
                    "the coal has nowhere to go: " + result);
            helper.assertTrue(count(helper, at(0, 2), Items.OAK_PLANKS) == 16, "so nothing moved");
            crafter.refreshStatus();
            helper.assertTrue(crafter.fault() == Fault.NO_SATELLITE, "and the pipe says why: " + crafter.fault());
            crafter.setSatellite(0);
            helper.assertTrue(!crafter.usesSatellite() && crafter.ownInputs().size() == 2,
                    "without a number every input is the pipe's own");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------ by-products

    /** barrel - provider - crafting (machine above) - request - barrel, default sink above the provider. */
    private static LogisticsPipeBlockEntity sawmill(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 2), new ItemStack(Items.OAK_LOG, 16));
        pipe(helper, at(1, 2), PipeType.PROVIDER);
        logistics(helper, at(1, 2).above(), PipeType.SINK);
        barrel(helper, at(1, 2).above(2));
        LogisticsPipeBlockEntity crafter = logistics(helper, at(2, 2), PipeType.CRAFTING);
        pipe(helper, at(3, 2), PipeType.REQUEST);
        barrel(helper, at(4, 2));
        // The machine: a log makes four planks and leaves a stick.
        helper.setBlock(at(2, 2).above(), Blocks.BARREL);
        helper.onEachTick(() -> {
            Container machine = helper.getBlockEntity(at(2, 2).above());
            if (machine.countItem(Items.OAK_LOG) < 1)
                return;
            machine.removeItem(slotOf(machine, Items.OAK_LOG), 1);
            for (ItemStack made : new ItemStack[] {new ItemStack(Items.OAK_PLANKS, 4), new ItemStack(Items.STICK)})
                for (int slot = 0; slot < machine.getContainerSize(); slot++) {
                    ItemStack there = machine.getItem(slot);
                    if (there.isEmpty()) {
                        machine.setItem(slot, made);
                        break;
                    }
                    if (ItemStack.isSameItem(there, made) && there.getCount() + made.getCount() <= 64) {
                        there.grow(made.getCount());
                        break;
                    }
                }
        });
        crafter.setFilter(0, new ItemStack(Items.OAK_LOG), 1);
        crafter.setFilter(LogisticsPipeBlockEntity.OUTPUT, new ItemStack(Items.OAK_PLANKS), 4);
        crafter.setFilter(LogisticsPipeBlockEntity.BYPRODUCT, new ItemStack(Items.STICK), 1);
        return crafter;
    }

    @GameTest(template = EMPTY, timeoutTicks = 600)
    public static void aByProductNobodyOrderedGoesToASink(GameTestHelper helper) {
        LogisticsPipeBlockEntity crafter = sawmill(helper);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(crafter.makes(new ItemStack(Items.OAK_PLANKS)) == 4 && crafter.makes(new ItemStack(Items.STICK)) == 1
                    && crafter.makes(new ItemStack(Items.STONE)) == 0, "four planks and a stick a craft");
            helper.assertTrue(crafter.products().size() == 2, "two products");
            helper.assertTrue(PipeLogistics.craftable(helper.getLevel(), helper.absolutePos(at(3, 2))).stream()
                    .anyMatch(stack -> stack.is(Items.STICK)), "the by-product is on the list of what can be made");
            helper.assertTrue(order(helper, at(3, 2), Items.OAK_PLANKS, 8).ok(), "planks can be ordered");
        });
        helper.runAfterDelay(3, () -> helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(4, 2), Items.OAK_PLANKS) == 8, "eight planks arrive");
            helper.assertTrue(count(helper, at(1, 2).above(2), Items.STICK) == 2, "the two sticks went to the sink");
            helper.assertTrue(count(helper, at(0, 2), Items.OAK_LOG) == 14, "two logs were used");
        }));
    }

    @GameTest(template = EMPTY, timeoutTicks = 600)
    public static void aByProductCanBeOrdered(GameTestHelper helper) {
        sawmill(helper);
        helper.runAfterDelay(2, () -> {
            PipeLogistics.Result result = order(helper, at(3, 2), Items.STICK, 3);
            helper.assertTrue(result.ok(), "sticks can be ordered: " + result);
        });
        helper.runAfterDelay(3, () -> helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(4, 2), Items.STICK) == 3, "three sticks arrive");
            helper.assertTrue(count(helper, at(0, 2), Items.OAK_LOG) == 13, "for three logs");
            helper.assertTrue(count(helper, at(2, 2).above(), Items.OAK_PLANKS) == 12,
                    "the planks nobody asked for wait in the machine");
            helper.assertTrue(count(helper, at(4, 2), Items.OAK_PLANKS) == 0, "and were not sent along");
        }));
    }

    // ------------------------------------------------------------------ chassis

    /** barrel - chassis - request - barrel. One pipe on one barrel both offers and takes in. */
    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void aChassisProvidesAndTakesIn(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 2), new ItemStack(Items.IRON_INGOT, 20));
        LogisticsPipeBlockEntity chassis = chassis(helper, at(1, 2), ModuleItem.Kind.PROVIDER, ModuleItem.Kind.SINK);
        pipe(helper, at(2, 2), PipeType.REQUEST);
        barrel(helper, at(3, 2));
        pipe(helper, at(2, 2).above(), PipeType.COBBLESTONE);
        helper.assertTrue(chassis.provides() && chassis.sinks() && chassis.isDefaultSink(), "both jobs, and nothing listed");
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(stock(helper, at(2, 2), Items.IRON_INGOT) == 20, "its barrel is in stock");
            helper.assertTrue(order(helper, at(2, 2), Items.IRON_INGOT, 5).ok(), "and can be ordered from");
            insert(helper, at(2, 2).above(), Direction.UP, new ItemStack(Items.GOLD_INGOT, 3));
        });
        helper.runAfterDelay(3, () -> helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(3, 2), Items.IRON_INGOT) == 5, "the iron arrives");
            helper.assertTrue(count(helper, at(0, 2), Items.GOLD_INGOT) == 3, "the loose gold was taken in");
            helper.assertTrue(count(helper, at(0, 2), Items.IRON_INGOT) == 15, "and the rest of the iron stayed");
        }));
    }

    @GameTest(template = EMPTY)
    public static void aChassisDoesOnlyWhatItsCardsSay(GameTestHelper helper) {
        barrel(helper, at(0, 2), new ItemStack(Items.IRON_INGOT, 20), AllItems.ANDESITE_ALLOY.asStack());
        LogisticsPipeBlockEntity chassis = chassis(helper, at(1, 2));
        pipe(helper, at(2, 2), PipeType.REQUEST);
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        ItemStack gold = new ItemStack(Items.GOLD_INGOT);
        ItemStack zinc = AllItems.ZINC_INGOT.asStack();
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(!chassis.provides() && !chassis.sinks(), "no cards, no jobs");
            helper.assertTrue(stock(helper, at(2, 2), Items.IRON_INGOT) == 0, "so nothing is in stock");
            chassis.refreshStatus();
            helper.assertTrue(chassis.fault() == Fault.NO_MODULES && chassis.status() == PipeStatus.FAULT,
                    "and it says so: " + chassis.fault());
            chassis.modules().setStackInSlot(0, ModItems.module(ModuleItem.Kind.POLYMORPHIC));
            helper.assertTrue(chassis.sinks() && !chassis.isDefaultSink() && chassis.sinkMatches(iron)
                    && !chassis.sinkMatches(gold), "polymorphic: what the barrel holds");
            chassis.modules().setStackInSlot(0, ModItems.module(ModuleItem.Kind.MOD));
            chassis.setFilter(0, AllItems.BRASS_SHEET.asStack(), 1);
            helper.assertTrue(chassis.sinkMatches(zinc) && !chassis.sinkMatches(iron), "mod: what comes from the listed mods");
            chassis.modules().setStackInSlot(0, ModItems.module(ModuleItem.Kind.SINK));
            helper.assertTrue(chassis.sinkMatches(AllItems.BRASS_SHEET.asStack()) && !chassis.sinkMatches(zinc)
                    && !chassis.isDefaultSink(), "sink: what is listed");
            chassis.modules().setStackInSlot(1, ModItems.module(ModuleItem.Kind.PROVIDER));
            helper.assertTrue(stock(helper, at(2, 2), Items.IRON_INGOT) == 20, "a provider card puts the barrel in stock");
            chassis.refreshStatus();
            helper.assertTrue(chassis.fault() == Fault.NONE, "and the fault is gone");
            helper.assertTrue(!chassis.modules().isItemValid(2, iron) && chassis.modules().getSlotLimit(2) == 1,
                    "only cards fit, one to a slot");
            helper.succeed();
        });
    }

    /** barrel - chassis (extractor) - sink (sticks) - barrel: the chassis pushes out what has a home elsewhere. */
    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void anExtractorCardPushesOutWhatBelongsElsewhere(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 2), new ItemStack(Items.STICK, 30), new ItemStack(Items.STONE, 10));
        chassis(helper, at(1, 2), ModuleItem.Kind.EXTRACTOR);
        LogisticsPipeBlockEntity sink = logistics(helper, at(2, 2), PipeType.SINK);
        barrel(helper, at(3, 2));
        sink.setFilter(0, new ItemStack(Items.STICK), 1);
        helper.runAfterDelay(100, () -> helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(3, 2), Items.STICK) == 30, "the sticks were pushed to their sink");
            helper.assertTrue(count(helper, at(0, 2), Items.STONE) == 10, "the stone has no home and stayed");
        }));
    }

    // ------------------------------------------------------------------ screens and saving

    @GameTest(template = EMPTY)
    public static void theSettingsScreenWorksTheNewControls(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        LogisticsPipeBlockEntity sink = logistics(helper, at(1, 2), PipeType.SINK);
        LogisticsPipeMenu sinkMenu = new LogisticsPipeMenu(ModMenus.LOGISTICS_PIPE.get(), 1, player.getInventory(), sink);
        sinkMenu.clickMenuButton(player, LogisticsPipeMenu.BUTTON_MODE);
        helper.assertTrue(sink.mode() == SinkMode.CONTENTS.ordinal() && sinkMenu.mode() == sink.mode(), "by contents");
        sinkMenu.clickMenuButton(player, LogisticsPipeMenu.BUTTON_MODE);
        sinkMenu.clickMenuButton(player, LogisticsPipeMenu.BUTTON_MODE);
        helper.assertTrue(sink.mode() == SinkMode.ITEMS.ordinal(), "and round again");
        helper.assertTrue(!sinkMenu.clickMenuButton(player, LogisticsPipeMenu.BUTTON_SATELLITE_UP), "a sink has no satellite");

        LogisticsPipeBlockEntity satellite = logistics(helper, at(3, 2), PipeType.SATELLITE);
        LogisticsPipeMenu satelliteMenu = new LogisticsPipeMenu(ModMenus.LOGISTICS_PIPE.get(), 2, player.getInventory(), satellite);
        helper.assertTrue(satelliteMenu.ghostSlotCount() == 0, "a satellite has no filter slots");
        satelliteMenu.clickMenuButton(player, LogisticsPipeMenu.BUTTON_SATELLITE_DOWN);
        helper.assertTrue(satellite.satellite() == LogisticsPipeBlockEntity.MAX_SATELLITE, "down from nothing is the last number");
        satelliteMenu.clickMenuButton(player, LogisticsPipeMenu.BUTTON_SATELLITE_UP);
        satelliteMenu.clickMenuButton(player, LogisticsPipeMenu.BUTTON_SATELLITE_UP);
        helper.assertTrue(satellite.satellite() == 1 && satelliteMenu.satellite() == 1, "and up twice is one");
        helper.assertTrue(!satelliteMenu.clickMenuButton(player, LogisticsPipeMenu.BUTTON_MODE), "a satellite has no mode");

        LogisticsPipeBlockEntity crafter = logistics(helper, at(5, 2), PipeType.CRAFTING);
        LogisticsPipeMenu craftMenu = new LogisticsPipeMenu(ModMenus.LOGISTICS_PIPE.get(), 3, player.getInventory(), crafter);
        helper.assertTrue(craftMenu.ghostSlotCount() == LogisticsPipeBlockEntity.SLOTS, "inputs, output and two by-products");
        craftMenu.setCarried(new ItemStack(Items.STICK, 3));
        craftMenu.clicked(LogisticsPipeBlockEntity.BYPRODUCT + 1, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
        helper.assertTrue(crafter.filters().getStackInSlot(LogisticsPipeBlockEntity.BYPRODUCT + 1).is(Items.STICK)
                && crafter.amount(LogisticsPipeBlockEntity.BYPRODUCT + 1) == 3, "a by-product and its amount are set");
        helper.assertTrue(craftMenu.getCarried().getCount() == 3, "and the stack stays in hand");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void moduleCardsMoveInAndOutAndAreKept(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        LogisticsPipeBlockEntity chassis = chassis(helper, at(1, 2));
        LogisticsPipeMenu menu = new LogisticsPipeMenu(ModMenus.LOGISTICS_PIPE.get(), 1, player.getInventory(), chassis);
        int first = menu.moduleStart();
        int inventory = first + LogisticsPipeBlockEntity.MODULES;
        helper.assertTrue(first == 9, "nine filters, then the cards");
        player.getInventory().setItem(9, new ItemStack(ModItems.MODULES.get(ModuleItem.Kind.PROVIDER).get(), 3));
        player.getInventory().setItem(10, new ItemStack(Items.STICK, 5));
        menu.quickMoveStack(player, inventory);
        helper.assertTrue(chassis.hasModule(ModuleItem.Kind.PROVIDER) && menu.hasModule(ModuleItem.Kind.PROVIDER),
                "shift-click puts a card in");
        helper.assertTrue(chassis.modules().getStackInSlot(0).getCount() == 1 && chassis.modules().getStackInSlot(2).getCount() == 1 && chassis.modules().getStackInSlot(3).isEmpty()
                && player.getInventory().getItem(9).isEmpty(), "one to a slot: three cards, three slots");
        menu.quickMoveStack(player, inventory + 1);
        helper.assertTrue(chassis.filters().getStackInSlot(0).is(Items.STICK) && player.getInventory().getItem(10).getCount() == 5,
                "anything else becomes a filter and stays in the inventory");
        helper.assertTrue(!menu.slots.get(first + 3).mayPlace(new ItemStack(Items.STICK)), "sticks are not cards");
        menu.quickMoveStack(player, first);
        helper.assertTrue(chassis.modules().getStackInSlot(0).isEmpty() && player.getInventory().countItem(
                ModItems.MODULES.get(ModuleItem.Kind.PROVIDER).get()) == 1, "shift-click takes a card out");
        // Saved with the pipe.
        chassis.modules().setStackInSlot(0, ModItems.module(ModuleItem.Kind.EXTRACTOR));
        CompoundTag saved = chassis.saveWithFullMetadata(helper.getLevel().registryAccess());
        LogisticsPipeBlockEntity copy = logistics(helper, at(3, 2), PipeType.CHASSIS);
        saved.putInt("x", copy.getBlockPos().getX());
        saved.putInt("y", copy.getBlockPos().getY());
        saved.putInt("z", copy.getBlockPos().getZ());
        copy.loadWithComponents(saved, helper.getLevel().registryAccess());
        helper.assertTrue(copy.hasModule(ModuleItem.Kind.EXTRACTOR) && copy.hasModule(ModuleItem.Kind.PROVIDER),
                "the cards are saved with the pipe");
        // And dropped when it is broken.
        helper.getLevel().destroyBlock(helper.absolutePos(at(3, 2)), true);
        helper.assertItemEntityPresent(ModItems.MODULES.get(ModuleItem.Kind.EXTRACTOR).get(), at(3, 2), 2);
        helper.succeed();
    }

    /**
     * A real furnace: the crafting pipe under it puts coal in and takes ingots out, the satellite
     * on top puts the ore in. The satellite joins the network by a line that keeps clear of the furnace.
     */
    @GameTest(template = EMPTY, timeoutTicks = 900)
    public static void aFurnaceIsRunThroughACraftingPipeAndASatellite(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 4), new ItemStack(Items.RAW_IRON, 8), new ItemStack(Items.COAL, 8));
        pipe(helper, at(1, 4), PipeType.PROVIDER);
        pipe(helper, at(2, 4), PipeType.LOGISTICS);
        pipe(helper, at(3, 4), PipeType.REQUEST);
        barrel(helper, at(4, 4));
        pipe(helper, at(2, 3), PipeType.LOGISTICS);
        helper.setBlock(at(2, 2).above(), Blocks.FURNACE);
        LogisticsPipeBlockEntity crafter = logistics(helper, at(2, 2), PipeType.CRAFTING);
        LogisticsPipeBlockEntity satellite = logistics(helper, at(2, 2).above(2), PipeType.SATELLITE);
        pipe(helper, at(2, 3).above(2), PipeType.LOGISTICS);
        pipe(helper, at(2, 4).above(2), PipeType.LOGISTICS);
        pipe(helper, at(2, 4).above(), PipeType.LOGISTICS);
        crafter.setFilter(0, new ItemStack(Items.COAL), 1);
        crafter.setFilter(LogisticsPipeBlockEntity.SATELLITE_INPUTS, new ItemStack(Items.RAW_IRON), 1);
        crafter.setFilter(LogisticsPipeBlockEntity.OUTPUT, new ItemStack(Items.IRON_INGOT), 1);
        crafter.setSatellite(4);
        satellite.setSatellite(4);
        helper.runAfterDelay(3, () -> {
            PipeLogistics.Result result = order(helper, at(3, 4), Items.IRON_INGOT, 2);
            helper.assertTrue(result.ok(), "ingots can be ordered: " + result);
        });
        helper.runAfterDelay(4, () -> helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(4, 4), Items.IRON_INGOT) == 2, "two ingots arrive");
            helper.assertTrue(count(helper, at(0, 4), Items.RAW_IRON) == 6, "for two pieces of ore");
            helper.assertTrue(count(helper, at(0, 4), Items.COAL) == 7, "and one coal, not one for each");
        }));
    }

    /** Fuel is counted by burn time: nine items need two coal, and a recipe of fuel alone is left as it is. */
    @GameTest(template = EMPTY)
    public static void fuelIsOrderedByHowLongItBurns(GameTestHelper helper) {
        helper.setBlock(at(2, 2).above(), Blocks.FURNACE);
        LogisticsPipeBlockEntity crafter = logistics(helper, at(2, 2), PipeType.CRAFTING);
        crafter.setFilter(0, new ItemStack(Items.COAL), 1);
        crafter.setFilter(1, new ItemStack(Items.RAW_IRON), 1);
        ItemStack coal = new ItemStack(Items.COAL);
        helper.assertTrue(crafter.inputCount(coal, 1) == 1 && crafter.inputCount(coal, 8) == 1
                && crafter.inputCount(coal, 9) == 2, "one coal for every eight items");
        helper.assertTrue(crafter.inputCount(new ItemStack(Items.RAW_IRON), 9) == 9, "ore is counted as ever");
        helper.assertTrue(crafter.inputCount(new ItemStack(Items.STICK), 4) == 4, "weak fuel is never more than one a craft");
        crafter.setFilter(1, ItemStack.EMPTY, 1);
        helper.assertTrue(crafter.inputCount(coal, 5) == 5, "with nothing else in the recipe the coal is the ingredient");
        LogisticsPipeBlockEntity plain = logistics(helper, at(5, 2), PipeType.CRAFTING);
        helper.setBlock(at(5, 2).above(), Blocks.BARREL);
        plain.setFilter(0, new ItemStack(Items.COAL), 1);
        plain.setFilter(1, new ItemStack(Items.RAW_IRON), 1);
        helper.assertTrue(plain.inputCount(coal, 5) == 5, "a machine that burns nothing gets every piece");
        helper.succeed();
    }

    /** A crafter's recipe leaves what its ingredients leave: honey bottles give sugar and the bottles back. */
    @GameTest(template = EMPTY)
    public static void aCrafterOffersWhatItsIngredientsLeave(GameTestHelper helper) {
        helper.setBlock(at(2, 2).above(), Blocks.CRAFTER);
        logistics(helper, at(2, 2), PipeType.CRAFTING);
        io.github.cheerslovedani.createpipes.logistics.Machine machine =
                io.github.cheerslovedani.createpipes.logistics.Machine.detect(helper.getLevel(), helper.absolutePos(at(2, 2)));
        helper.assertTrue(machine != null, "the crafter is recognised");
        var matches = machine.matches(helper.getLevel(), java.util.List.of(new ItemStack(Items.HONEY_BOTTLE)));
        helper.assertTrue(!matches.isEmpty() && matches.get(0).result().is(Items.SUGAR) && matches.get(0).result().getCount() == 3,
                "a honey bottle makes three sugar: " + matches);
        helper.assertTrue(matches.get(0).extras().size() == 1 && matches.get(0).extras().get(0).is(Items.GLASS_BOTTLE),
                "and leaves its bottle: " + matches.get(0).extras());
        var plain = machine.matches(helper.getLevel(), java.util.List.of(new ItemStack(Items.OAK_LOG)));
        helper.assertTrue(!plain.isEmpty() && plain.get(0).extras().isEmpty(), "a log leaves nothing: " + plain);
        helper.succeed();
    }

    /** What is pushed into a logistics pipe from outside moves at an extractor's pace, not at a crawl. */
    @GameTest(template = EMPTY)
    public static void aLogisticsPipeCarriesPushedInItemsAtFullPace(GameTestHelper helper) {
        LogisticsPipeBlockEntity logistics = logistics(helper, at(1, 2), PipeType.LOGISTICS);
        pipe(helper, at(4, 2), PipeType.COBBLESTONE);
        var level = helper.getLevel();
        var intoLogistics = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                helper.absolutePos(at(1, 2)), Direction.UP);
        var intoPlain = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                helper.absolutePos(at(4, 2)), Direction.UP);
        helper.assertTrue(intoLogistics != null && intoPlain != null, "both pipes take items from outside");
        helper.assertTrue(intoLogistics.insertItem(0, new ItemStack(Items.SUGAR, 3), false).isEmpty(), "the logistics pipe takes the sugar");
        helper.assertTrue(intoPlain.insertItem(0, new ItemStack(Items.SUGAR, 3), false).isEmpty(), "the plain pipe takes the sugar");
        float fast = logistics.transport().items().get(0).speed;
        float slow = ((io.github.cheerslovedani.createpipes.pipe.PipeHost) helper.getBlockEntity(at(4, 2))).transport().items().get(0).speed;
        helper.assertTrue(fast >= io.github.cheerslovedani.createpipes.logic.SpeedRules.EXTRACTION_SPEED, "full pace in the logistics pipe: " + fast);
        helper.assertTrue(slow < fast, "a plain pipe still starts them slowly: " + slow);
        helper.succeed();
    }
}
