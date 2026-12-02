package io.github.cheerslovedani.createpipes.gametest;

import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.assertConnected;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.at;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.barrel;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.count;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.floor;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.insert;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.kineticPipe;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.pipe;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.power;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.transport;

import java.util.List;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.packagePort.PackagePortBlockEntity;
import com.simibubi.create.content.logistics.packager.PackagerBlock;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.stockTicker.StockTickerBlockEntity;

import io.github.cheerslovedani.createpipes.CreatePipes;
import io.github.cheerslovedani.createpipes.blockentity.DiamondPipeBlockEntity;
import io.github.cheerslovedani.createpipes.logistics.PipeLogistics;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Pipes next to Create's package logistics: packagers, package ports and stock tickers. Packages
 * are ordinary items to a pipe; these tests pin down what the logistics blocks do with them.
 */
@GameTestHolder(CreatePipes.ID)
@PrefixGameTestTemplate(false)
public final class PipeLogisticsTests {
    private static final String EMPTY = "empty";

    private PipeLogisticsTests() {
    }

    private static ItemStack box(String address, ItemStack... contents) {
        ItemStack box = PackageItem.containing(List.of(contents));
        if (address != null)
            PackageItem.addAddress(box, address);
        return box;
    }

    private static int packagesIn(GameTestHelper helper, BlockPos pos) {
        Container container = helper.getBlockEntity(pos);
        int packages = 0;
        for (int slot = 0; slot < container.getContainerSize(); slot++)
            if (PackageItem.isPackage(container.getItem(slot)))
                packages++;
        return packages;
    }

    /** barrel - packager - extractor - pipe - packager - barrel: packed, piped, unpacked. */
    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void aPackageGoesFromOnePackagerToAnotherThroughPipes(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(1, 2), new ItemStack(Items.IRON_INGOT, 40), new ItemStack(Items.STICK, 7));
        helper.setBlock(at(2, 2), AllBlocks.PACKAGER.getDefaultState().setValue(PackagerBlock.FACING, Direction.EAST));
        kineticPipe(helper, at(3, 2), PipeType.WOODEN, Direction.WEST);
        pipe(helper, at(4, 2), PipeType.COBBLESTONE);
        helper.setBlock(at(5, 2), AllBlocks.PACKAGER.getDefaultState().setValue(PackagerBlock.FACING, Direction.WEST));
        barrel(helper, at(6, 2));
        power(helper, at(3, 2));
        helper.runAfterDelay(10, () -> {
            assertConnected(helper, at(3, 2), Direction.WEST, true);
            assertConnected(helper, at(4, 2), Direction.EAST, true);
            helper.<PackagerBlockEntity>getBlockEntity(at(2, 2)).attemptToSend(null);
        });
        helper.runAfterDelay(11, () -> helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(6, 2), Items.IRON_INGOT) == 40, "ingots unpacked at the far end: "
                    + count(helper, at(6, 2), Items.IRON_INGOT));
            helper.assertTrue(count(helper, at(6, 2), Items.STICK) == 7, "sticks unpacked at the far end");
            helper.assertTrue(count(helper, at(1, 2), Items.IRON_INGOT) == 0, "source emptied");
            helper.assertTrue(helper.getEntities(EntityType.ITEM).isEmpty(), "nothing dropped");
        }));
    }

    /** A packager that already holds a package takes no second one: it goes back, it is not dropped. */
    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void aBusyPackagerSendsThePackageBack(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(1, 2));
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        pipe(helper, at(3, 2), PipeType.COBBLESTONE);
        helper.setBlock(at(4, 2), AllBlocks.PACKAGER.getDefaultState().setValue(PackagerBlock.FACING, Direction.WEST));
        barrel(helper, at(5, 2));
        helper.runAfterDelay(5, () -> {
            helper.<PackagerBlockEntity>getBlockEntity(at(4, 2)).heldBox = box("held", new ItemStack(Items.DIRT));
            insert(helper, at(2, 2), Direction.WEST, box("late", new ItemStack(Items.STICK, 3)));
        });
        helper.runAfterDelay(6, () -> helper.succeedWhen(() -> {
            helper.assertTrue(packagesIn(helper, at(1, 2)) == 1, "the package came back to the barrel");
            helper.assertTrue(helper.getEntities(EntityType.ITEM).isEmpty(), "nothing dropped");
            helper.assertTrue(count(helper, at(5, 2), Items.STICK) == 0, "and was not unpacked");
        }));
    }

    /** A diamond pipe with Package Filters sorts packages by address. */
    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void diamondPipeSortsPackagesByAddress(GameTestHelper helper) {
        floor(helper, 0, 8);
        pipe(helper, at(2, 2), PipeType.DIAMOND);
        barrel(helper, at(3, 2));
        barrel(helper, at(2, 3));
        DiamondPipeBlockEntity diamond = helper.getBlockEntity(at(2, 2));
        ItemStack toEast = AllItems.PACKAGE_FILTER.asStack();
        toEast.set(AllDataComponents.PACKAGE_ADDRESS, "east");
        ItemStack toSouth = AllItems.PACKAGE_FILTER.asStack();
        toSouth.set(AllDataComponents.PACKAGE_ADDRESS, "south*");
        diamond.filters().setStackInSlot(Direction.EAST.get3DDataValue() * 9, toEast);
        diamond.filters().setStackInSlot(Direction.SOUTH.get3DDataValue() * 9, toSouth);
        for (int i = 0; i < 4; i++) {
            insert(helper, at(2, 2), Direction.WEST, box("east", new ItemStack(Items.STICK)));
            insert(helper, at(2, 2), Direction.WEST, box("south depot", new ItemStack(Items.STONE)));
        }
        helper.succeedWhen(() -> {
            helper.assertTrue(packagesIn(helper, at(3, 2)) == 4, "four packages east: " + packagesIn(helper, at(3, 2)));
            helper.assertTrue(packagesIn(helper, at(2, 3)) == 4, "four packages south: " + packagesIn(helper, at(2, 3)));
            Container east = helper.getBlockEntity(at(3, 2));
            for (int slot = 0; slot < 4; slot++)
                helper.assertTrue(PackageItem.matchAddress(east.getItem(slot), "east"), "only 'east' packages east");
        });
    }

    /**
     * A postbox (a frogport uses the same inventory) takes outgoing packages from a pipe, refuses
     * ones addressed to itself, and gives an extractor only the ones that arrived for it.
     */
    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void packagePortsTakeOutgoingMailAndGiveUpArrivals(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 2));
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        helper.setBlock(at(2, 2), AllBlocks.PACKAGE_POSTBOXES.get(DyeColor.WHITE).getDefaultState());
        kineticPipe(helper, at(3, 2), PipeType.WOODEN, Direction.WEST);
        pipe(helper, at(4, 2), PipeType.COBBLESTONE);
        barrel(helper, at(5, 2));
        PackagePortBlockEntity port = helper.getBlockEntity(at(2, 2));
        port.addressFilter = "home";
        helper.runAfterDelay(5, () -> {
            assertConnected(helper, at(1, 2), Direction.EAST, true);
            assertConnected(helper, at(3, 2), Direction.WEST, true);
            port.inventory.setStackInSlot(0, box("home", new ItemStack(Items.DIAMOND)));
            insert(helper, at(1, 2), Direction.WEST, box("away", new ItemStack(Items.STICK)));
            insert(helper, at(1, 2), Direction.WEST, box("home", new ItemStack(Items.STONE)));
            power(helper, at(3, 2));
        });
        helper.runAfterDelay(6, () -> helper.succeedWhen(() -> {
            int away = 0;
            for (int slot = 0; slot < port.inventory.getSlots(); slot++) {
                ItemStack stack = port.inventory.getStackInSlot(slot);
                helper.assertTrue(stack.isEmpty() || PackageItem.matchAddress(stack, "away"),
                        "only outgoing mail is left in the postbox, found " + PackageItem.getAddress(stack));
                if (!stack.isEmpty())
                    away++;
            }
            helper.assertTrue(away == 1, "the outgoing package was posted");
            helper.assertTrue(packagesIn(helper, at(5, 2)) == 1, "the arrival was pulled out");
            helper.assertTrue(packagesIn(helper, at(0, 2)) == 1, "the package for 'home' was refused and went back");
            helper.assertTrue(helper.getEntities(EntityType.ITEM).isEmpty(), "nothing dropped");
        }));
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void frogportsHaveTheSameInventory(GameTestHelper helper) {
        floor(helper, 0, 8);
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        helper.setBlock(at(2, 2), AllBlocks.PACKAGE_FROGPORT.getDefaultState());
        helper.runAfterDelay(5, () -> {
            assertConnected(helper, at(1, 2), Direction.EAST, true);
            insert(helper, at(1, 2), Direction.WEST, box("away", new ItemStack(Items.STICK)));
        });
        helper.runAfterDelay(6, () -> helper.succeedWhen(() -> {
            PackagePortBlockEntity port = helper.getBlockEntity(at(2, 2));
            helper.assertTrue(PackageItem.isPackage(port.inventory.getStackInSlot(0)), "the frogport took the package");
            helper.assertTrue(helper.getEntities(EntityType.ITEM).isEmpty(), "nothing dropped");
        }));
    }

    /** A stock ticker's inventory holds the payments from its shop: an extractor empties it. */
    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void extractorCollectsPaymentsFromAStockTicker(GameTestHelper helper) {
        floor(helper, 0, 8);
        helper.setBlock(at(1, 2), AllBlocks.STOCK_TICKER.getDefaultState());
        kineticPipe(helper, at(2, 2), PipeType.WOODEN, Direction.WEST);
        pipe(helper, at(3, 2), PipeType.COBBLESTONE);
        barrel(helper, at(4, 2));
        helper.runAfterDelay(5, () -> {
            assertConnected(helper, at(2, 2), Direction.WEST, true);
            StockTickerBlockEntity ticker = helper.getBlockEntity(at(1, 2));
            IItemHandler payments = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,
                    helper.absolutePos(at(1, 2)), Direction.EAST);
            helper.assertTrue(payments != null, "ticker has a payment inventory: " + ticker);
            payments.insertItem(0, new ItemStack(Items.EMERALD, 12), false);
            power(helper, at(2, 2));
        });
        helper.runAfterDelay(6, () -> helper.succeedWhen(() ->
                helper.assertTrue(count(helper, at(4, 2), Items.EMERALD) == 12, "payments collected")));
    }

    /** Packages are single items: each one takes a stack slot of the pipe and keeps what is in it. */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void packagesKeepTheirContentsAndAddressThroughPipes(GameTestHelper helper) {
        floor(helper, 0, 8);
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.LAPIS);
        pipe(helper, at(3, 2), PipeType.COBBLESTONE);
        barrel(helper, at(4, 2));
        insert(helper, at(1, 2), Direction.WEST, box("workshop", new ItemStack(Items.IRON_INGOT, 64),
                new ItemStack(Items.DIAMOND_SWORD)));
        helper.assertTrue(transport(helper, at(1, 2)).items().size() == 1, "one slot of the pipe");
        helper.succeedWhen(() -> {
            Container container = helper.getBlockEntity(at(4, 2));
            ItemStack arrived = container.getItem(0);
            helper.assertTrue(PackageItem.isPackage(arrived), "package arrived");
            helper.assertTrue("workshop".equals(PackageItem.getAddress(arrived)), "address kept");
            var contents = PackageItem.getContents(arrived);
            helper.assertTrue(contents.getStackInSlot(0).getCount() == 64 && contents.getStackInSlot(1)
                    .is(Items.DIAMOND_SWORD), "contents kept");
        });
    }

    // ------------------------------------------------------------------ requests

    /**
     * barrel - provider - pipe - junction - request pipe - barrel, with a second barrel on a
     * branch off the junction. Everything asked for must reach the request pipe's barrel.
     */
    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void requestedItemsFindTheirWayPastAJunction(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(1, 2), new ItemStack(Items.IRON_INGOT, 64), new ItemStack(Items.STICK, 30));
        pipe(helper, at(2, 2), PipeType.PROVIDER);
        pipe(helper, at(3, 2), PipeType.COBBLESTONE);
        pipe(helper, at(4, 2), PipeType.LOGISTICS);
        pipe(helper, at(4, 1), PipeType.COBBLESTONE);
        barrel(helper, at(4, 0));
        pipe(helper, at(5, 2), PipeType.REQUEST);
        barrel(helper, at(6, 2));
        BlockPos request = helper.absolutePos(at(5, 2));
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(PipeLogistics.count(helper.getLevel(), request, new ItemStack(Items.IRON_INGOT)) == 64,
                    "the network reports 64 ingots");
            helper.assertTrue(PipeLogistics.available(helper.getLevel(), request).size() == 2, "two kinds in stock");
            int sent = 0;
            for (int i = 0; i < 20; i++)
                sent += PipeLogistics.request(helper.getLevel(), request, new ItemStack(Items.IRON_INGOT), 2);
            helper.assertTrue(sent == 40, "40 ingots sent, was " + sent);
            helper.assertTrue(PipeLogistics.request(helper.getLevel(), request, new ItemStack(Items.STICK), 64) == 30,
                    "only the 30 sticks there are");
            helper.assertTrue(PipeLogistics.request(helper.getLevel(), request, new ItemStack(Items.DIAMOND), 1) == 0,
                    "nothing for an item the network lacks");
        });
        helper.runAfterDelay(3, () -> helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(6, 2), Items.IRON_INGOT) == 40, "all ingots arrived: "
                    + count(helper, at(6, 2), Items.IRON_INGOT));
            helper.assertTrue(count(helper, at(6, 2), Items.STICK) == 30, "all sticks arrived");
            helper.assertTrue(count(helper, at(4, 0), Items.IRON_INGOT) + count(helper, at(4, 0), Items.STICK) == 0,
                    "none took the branch");
            helper.assertTrue(count(helper, at(1, 2), Items.IRON_INGOT) == 24, "24 ingots left in stock");
            helper.assertTrue(helper.getEntities(EntityType.ITEM).isEmpty(), "nothing dropped");
        }));
    }

    /** Items that pass a provider pipe on their own business do not end up in its stock. */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void passingItemsDoNotEnterAProvidersInventory(GameTestHelper helper) {
        floor(helper, 0, 8);
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.PROVIDER);
        barrel(helper, at(2, 1));
        pipe(helper, at(3, 2), PipeType.COBBLESTONE);
        barrel(helper, at(4, 2));
        for (int i = 0; i < 12; i++)
            insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.STICK));
        helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(4, 2), Items.STICK) == 12, "all went on down the line");
            helper.assertTrue(count(helper, at(2, 1), Items.STICK) == 0, "none into the provider's barrel");
        });
    }

    /** A request pipe on another, unconnected line sees nothing and gets nothing. */
    @GameTest(template = EMPTY)
    public static void requestsOnlyReachProvidersOnTheSamePipes(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(1, 1), new ItemStack(Items.IRON_INGOT, 64));
        pipe(helper, at(2, 1), PipeType.PROVIDER);
        pipe(helper, at(2, 3), PipeType.REQUEST);
        barrel(helper, at(3, 3));
        BlockPos request = helper.absolutePos(at(2, 3));
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(PipeLogistics.available(helper.getLevel(), request).isEmpty(), "sees no stock");
            helper.assertTrue(PipeLogistics.request(helper.getLevel(), request, new ItemStack(Items.IRON_INGOT), 8) == 0,
                    "gets nothing");
            // Join the two lines and it works.
            pipe(helper, at(2, 2), PipeType.COBBLESTONE);
            helper.assertTrue(PipeLogistics.request(helper.getLevel(), request, new ItemStack(Items.IRON_INGOT), 8) == 8,
                    "once joined, the request goes through");
            helper.succeed();
        });
    }

    /** A request pipe against a Create machine delivers straight onto it: here a depot. */
    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void requestPipeDeliversOntoADepot(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(1, 2), new ItemStack(Items.IRON_INGOT, 64));
        pipe(helper, at(2, 2), PipeType.PROVIDER);
        pipe(helper, at(3, 2), PipeType.COBBLESTONE);
        pipe(helper, at(4, 2), PipeType.REQUEST);
        helper.setBlock(at(5, 2), AllBlocks.DEPOT.getDefaultState());
        BlockPos request = helper.absolutePos(at(4, 2));
        helper.runAfterDelay(5, () -> {
            assertConnected(helper, at(4, 2), Direction.EAST, true);
            helper.assertTrue(PipeLogistics.request(helper.getLevel(), request, new ItemStack(Items.IRON_INGOT), 1) == 1,
                    "one ingot sent");
        });
        helper.runAfterDelay(6, () -> helper.succeedWhen(() -> {
            IItemHandler depot = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,
                    helper.absolutePos(at(5, 2)), Direction.UP);
            int onDepot = 0;
            for (int slot = 0; slot < depot.getSlots(); slot++)
                onDepot += depot.getStackInSlot(slot).getCount();
            helper.assertTrue(onDepot == 1, "the ingot is on the depot");
            helper.assertTrue(count(helper, at(1, 2), Items.IRON_INGOT) == 63, "63 left in stock");
            helper.assertTrue(helper.getEntities(EntityType.ITEM).isEmpty(), "nothing dropped");
        }));
    }

    /** Break the only way while an item is travelling: it loses its address and behaves as a plain item. */
    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void anItemWhoseWayIsCutIsNotLost(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 2), new ItemStack(Items.IRON_INGOT, 16));
        pipe(helper, at(1, 2), PipeType.PROVIDER);
        pipe(helper, at(2, 2), PipeType.STONE);
        pipe(helper, at(3, 2), PipeType.STONE);
        pipe(helper, at(4, 2), PipeType.STONE);
        pipe(helper, at(5, 2), PipeType.REQUEST);
        barrel(helper, at(6, 2));
        BlockPos request = helper.absolutePos(at(5, 2));
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(PipeLogistics.request(helper.getLevel(), request, new ItemStack(Items.IRON_INGOT), 16) == 16,
                    "16 sent");
            helper.setBlock(at(4, 2), net.minecraft.world.level.block.Blocks.AIR);
        });
        helper.runAfterDelay(3, () -> helper.succeedWhen(() -> {
            int dropped = helper.getEntities(EntityType.ITEM).stream().mapToInt(e -> e.getItem().getCount()).sum();
            int total = count(helper, at(0, 2), Items.IRON_INGOT) + count(helper, at(6, 2), Items.IRON_INGOT) + dropped;
            helper.assertTrue(total == 16, "all 16 accounted for, found " + total);
            helper.assertTrue(count(helper, at(6, 2), Items.IRON_INGOT) == 0, "none can have arrived");
        }));
    }
}
