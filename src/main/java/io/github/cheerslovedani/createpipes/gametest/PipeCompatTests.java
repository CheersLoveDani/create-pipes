package io.github.cheerslovedani.createpipes.gametest;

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
import com.simibubi.create.content.logistics.chute.ChuteBlockEntity;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;

import io.github.cheerslovedani.createpipes.CreatePipes;
import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.blockentity.DiamondPipeBlockEntity;
import io.github.cheerslovedani.createpipes.blockentity.ExtractionPipeBlockEntity;
import io.github.cheerslovedani.createpipes.menu.DiamondPipeMenu;
import io.github.cheerslovedani.createpipes.net.GhostSlotPayload;
import io.github.cheerslovedani.createpipes.pipe.PipeHost;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import io.github.cheerslovedani.createpipes.pipe.TravellingItem;
import io.github.cheerslovedani.createpipes.registry.ModBlocks;
import io.github.cheerslovedani.createpipes.registry.ModMenus;
import io.github.cheerslovedani.createpipes.registry.ModTags;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.network.connection.ConnectionType;

/** Working together with Create's own blocks and items, and with what other mods do to blocks. */
@GameTestHolder(CreatePipes.ID)
@PrefixGameTestTemplate(false)
public final class PipeCompatTests {
    private static final String EMPTY = "empty";

    private PipeCompatTests() {
    }

    /** A Create list filter holding the given items. */
    private static ItemStack listFilter(boolean blacklist, ItemStack... items) {
        ItemStack filter = AllItems.FILTER.asStack();
        filter.set(AllDataComponents.FILTER_ITEMS, ItemContainerContents.fromItems(List.of(items)));
        filter.set(AllDataComponents.FILTER_ITEMS_BLACKLIST, blacklist);
        return filter;
    }

    // ------------------------------------------------------------------ Create filter items

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void diamondPipeUnderstandsCreateListFilters(GameTestHelper helper) {
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.DIAMOND);
        barrel(helper, at(3, 2)); // east: a list filter with redstone and coal
        barrel(helper, at(2, 3)); // south: everything except what the east filter lists, and sticks
        barrel(helper, at(2, 1)); // north: plain flint
        DiamondPipeBlockEntity diamond = helper.getBlockEntity(at(2, 2));
        int perSide = DiamondPipeBlockEntity.SLOTS_PER_SIDE;
        diamond.filters().setStackInSlot(Direction.EAST.get3DDataValue() * perSide,
                listFilter(false, new ItemStack(Items.REDSTONE), new ItemStack(Items.COAL)));
        diamond.filters().setStackInSlot(Direction.SOUTH.get3DDataValue() * perSide, listFilter(true,
                new ItemStack(Items.REDSTONE), new ItemStack(Items.COAL), new ItemStack(Items.FLINT)));
        diamond.filters().setStackInSlot(Direction.NORTH.get3DDataValue() * perSide + 3, new ItemStack(Items.FLINT));
        for (int i = 0; i < 4; i++) {
            insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.REDSTONE));
            insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.COAL));
            insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.FLINT));
            insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.STICK));
        }
        helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(3, 2), Items.REDSTONE) == 4 && count(helper, at(3, 2), Items.COAL) == 4,
                    "listed items go east");
            helper.assertTrue(count(helper, at(2, 1), Items.FLINT) == 4, "flint goes north");
            helper.assertTrue(count(helper, at(2, 3), Items.STICK) == 4, "everything else passes the blacklist");
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void emeraldPipeUnderstandsCreateListFilters(GameTestHelper helper) {
        barrel(helper, at(1, 2), new ItemStack(Items.REDSTONE, 6), new ItemStack(Items.COAL, 6),
                new ItemStack(Items.FLINT, 6));
        kineticPipe(helper, at(2, 2), PipeType.EMERALD, Direction.WEST);
        pipe(helper, at(3, 2), PipeType.COBBLESTONE);
        barrel(helper, at(4, 2));
        ExtractionPipeBlockEntity emerald = helper.getBlockEntity(at(2, 2));
        emerald.filters().setStackInSlot(0, listFilter(false, new ItemStack(Items.REDSTONE), new ItemStack(Items.FLINT)));
        power(helper, at(2, 2));
        helper.runAtTickTime(120, () -> {
            helper.assertTrue(count(helper, at(4, 2), Items.REDSTONE) == 6 && count(helper, at(4, 2), Items.FLINT) == 6,
                    "items in the list filter are pulled");
            helper.assertTrue(count(helper, at(1, 2), Items.COAL) == 6, "the rest stays");
            // Changing the filter in the slot must take effect, not a remembered copy of the old one.
            emerald.filters().setStackInSlot(0, listFilter(false, new ItemStack(Items.COAL)));
        });
        helper.succeedWhen(() -> helper.assertTrue(count(helper, at(4, 2), Items.COAL) == 6, "new filter is used"));
    }

    // ------------------------------------------------------------------ Create blocks

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void pipesDeliverToCreateDepotsAndVaults(GameTestHelper helper) {
        floor(helper, 0, 8);
        helper.setBlock(at(3, 2), AllBlocks.ITEM_VAULT.getDefaultState());
        helper.setBlock(at(2, 3), AllBlocks.DEPOT.getDefaultState());
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.DIAMOND);
        helper.assertBlockProperty(at(2, 2), ItemPipeBlock.sideProperty(Direction.EAST), true);
        helper.assertBlockProperty(at(2, 2), ItemPipeBlock.sideProperty(Direction.SOUTH), true);
        DiamondPipeBlockEntity diamond = helper.getBlockEntity(at(2, 2));
        diamond.filters().setStackInSlot(Direction.SOUTH.get3DDataValue() * 9, new ItemStack(Items.COAL));
        diamond.filters().setStackInSlot(Direction.EAST.get3DDataValue() * 9, new ItemStack(Items.REDSTONE));
        insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.REDSTONE, 40));
        insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.COAL, 10));
        helper.succeedWhen(() -> {
            IItemHandler vault = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,
                    helper.absolutePos(at(3, 2)), Direction.WEST);
            int inVault = 0;
            for (int i = 0; i < vault.getSlots(); i++)
                inVault += vault.getStackInSlot(i).is(Items.REDSTONE) ? vault.getStackInSlot(i).getCount() : 0;
            helper.assertTrue(inVault == 40, "redstone in the vault: " + inVault);
            DepotBlockEntity depot = helper.getBlockEntity(at(2, 3));
            helper.assertTrue(depot.getHeldItem().is(Items.COAL) && depot.getHeldItem().getCount() == 10,
                    "coal on the depot: " + depot.getHeldItem());
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void createChutesFeedPipesAndWoodenPipesEmptyVaults(GameTestHelper helper) {
        // A chute drops into a pipe below it.
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        barrel(helper, at(0, 2));
        helper.setBlock(at(1, 2).above(), AllBlocks.CHUTE.getDefaultState());
        helper.<ChuteBlockEntity>getBlockEntity(at(1, 2).above()).setItem(new ItemStack(Items.FLINT, 7));
        // A wooden pipe pulls out of an item vault.
        helper.setBlock(at(4, 2), AllBlocks.ITEM_VAULT.getDefaultState());
        IItemHandler vault = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,
                helper.absolutePos(at(4, 2)), Direction.EAST);
        vault.insertItem(0, new ItemStack(Items.REDSTONE, 32), false);
        kineticPipe(helper, at(5, 2), PipeType.WOODEN, Direction.WEST);
        pipe(helper, at(6, 2), PipeType.COBBLESTONE);
        barrel(helper, at(7, 2));
        kineticPipe(helper, at(5, 2), PipeType.WOODEN, Direction.WEST);
        power(helper, at(5, 2));
        helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(0, 2), Items.FLINT) == 7, "chute items arrive");
            helper.assertTrue(count(helper, at(7, 2), Items.REDSTONE) == 32, "vault is emptied");
        });
    }

    // ------------------------------------------------------------------ being moved by other mods

    /**
     * Create contraptions and Carry On take a block away by saving its data, removing the block
     * entity and then the block. The items must travel with the saved data, not also drop.
     */
    @GameTest(template = EMPTY)
    public static void movingAPipeWithItsDataNeitherDropsNorLosesItems(GameTestHelper helper) {
        floor(helper, 0, 8);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        pipe(helper, at(3, 2), PipeType.COBBLESTONE);
        transport(helper, at(2, 2)).insert(new TravellingItem(new ItemStack(Items.REDSTONE, 9), 0.02f), Direction.WEST, 0f);
        ServerLevel level = helper.getLevel();
        BlockPos from = helper.absolutePos(at(2, 2));
        BlockState state = level.getBlockState(from);
        CompoundTag data = level.getBlockEntity(from).saveWithFullMetadata(level.registryAccess());
        level.removeBlockEntity(from);
        level.setBlock(from, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        helper.assertTrue(helper.getEntities(EntityType.ITEM).isEmpty(), "nothing may drop when a pipe is moved");

        BlockPos to = helper.absolutePos(at(6, 2));
        level.setBlock(to, state, Block.UPDATE_ALL);
        BlockEntity placed = level.getBlockEntity(to);
        placed.loadWithComponents(data, level.registryAccess());
        PipeHost host = (PipeHost) placed;
        helper.assertTrue(host.transport().items().size() == 1
                && host.transport().items().get(0).stack.getCount() == 9, "the items arrive with the pipe");
        helper.assertTrue(host.transport().isActive(), "and start moving again");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void kineticPipesAreOffLimitsToCarryOn(GameTestHelper helper) {
        for (PipeType type : PipeType.values())
            helper.assertTrue(ModBlocks.get(type).getDefaultState().is(ModTags.CARRY_ON_BLACKLIST) == type.isKinetic(),
                    type + " carry tag");
        helper.succeed();
    }

    // ------------------------------------------------------------------ recipe viewers

    @GameTest(template = EMPTY)
    public static void recipeViewerDropsSetFiltersSafely(GameTestHelper helper) {
        pipe(helper, at(2, 2), PipeType.DIAMOND);
        DiamondPipeBlockEntity diamond = helper.getBlockEntity(at(2, 2));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        DiamondPipeMenu menu = new DiamondPipeMenu(ModMenus.DIAMOND_PIPE.get(), 3, player.getInventory(), diamond);
        menu.setGhost(17, new ItemStack(Items.DIAMOND, 64));
        helper.assertTrue(diamond.filters().getStackInSlot(17).getCount() == 1, "a dropped stack becomes one ghost item");
        menu.setGhost(54, new ItemStack(Items.DIAMOND)); // first player inventory slot
        menu.setGhost(-1, new ItemStack(Items.DIAMOND));
        menu.setGhost(9999, new ItemStack(Items.DIAMOND));
        helper.assertTrue(player.getInventory().isEmpty(), "only filter slots can be set this way");
        menu.setGhost(17, ItemStack.EMPTY);
        helper.assertTrue(diamond.filters().getStackInSlot(17).isEmpty(), "an empty stack clears the slot");

        GhostSlotPayload payload = new GhostSlotPayload(3, 17, new ItemStack(Items.EMERALD));
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(),
                helper.getLevel().registryAccess(), ConnectionType.NEOFORGE);
        GhostSlotPayload.STREAM_CODEC.encode(buffer, payload);
        GhostSlotPayload decoded = GhostSlotPayload.STREAM_CODEC.decode(buffer);
        helper.assertTrue(buffer.readableBytes() == 0 && decoded.containerId() == 3 && decoded.slot() == 17
                && decoded.stack().is(Items.EMERALD), "the packet round-trips");
        helper.succeed();
    }
}
