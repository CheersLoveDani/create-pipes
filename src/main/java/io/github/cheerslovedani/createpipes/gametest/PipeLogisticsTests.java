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
}
