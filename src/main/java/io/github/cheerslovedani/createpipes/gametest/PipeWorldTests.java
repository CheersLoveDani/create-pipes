package io.github.cheerslovedani.createpipes.gametest;

import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.at;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.barrel;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.count;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.floor;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.fullBarrel;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.insert;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.pipe;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.transport;

import io.github.cheerslovedani.createpipes.CreatePipes;
import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.blockentity.GatePipeBlockEntity;
import io.github.cheerslovedani.createpipes.blockentity.GatePipeBlockEntity.Hold;
import io.github.cheerslovedani.createpipes.blockentity.GatePipeBlockEntity.Sense;
import io.github.cheerslovedani.createpipes.blockentity.StripesPipeBlockEntity;
import io.github.cheerslovedani.createpipes.config.PipesConfig;
import io.github.cheerslovedani.createpipes.menu.GatePipeMenu;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import io.github.cheerslovedani.createpipes.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The pipes that deal with the world outside the line: stripes pipes and gates. */
@GameTestHolder(CreatePipes.ID)
@PrefixGameTestTemplate(false)
public final class PipeWorldTests {
    private static final String EMPTY = "empty";

    private PipeWorldTests() {
    }

    // ------------------------------------------------------------------ stripes

    /** barrel - pipe - stripes, open end: one block is placed and the rest of the stack comes back. */
    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void aStripesPipePlacesBlocks(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 2));
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.STRIPES);
        StripesPipeBlockEntity stripes = helper.getBlockEntity(at(2, 2));
        helper.assertTrue(stripes.front() != null, "one pipe joined: it has a working end");
        insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.OAK_PLANKS, 3));
        helper.succeedWhen(() -> {
            helper.assertBlockPresent(Blocks.OAK_PLANKS, at(3, 2));
            helper.assertTrue(count(helper, at(0, 2), Items.OAK_PLANKS) == 2, "the other two came back");
            helper.assertItemEntityNotPresent(Items.OAK_PLANKS, at(3, 2), 4);
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void aStripesPipeDropsWhatItCannotPlace(GameTestHelper helper) {
        floor(helper, 0, 8);
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.STRIPES);
        helper.setBlock(at(3, 1), Blocks.STONE);
        // A diamond is no block; and where the planks would go there is already glass.
        insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.DIAMOND, 2));
        helper.runAfterDelay(40, () -> {
            helper.assertItemEntityPresent(Items.DIAMOND, at(3, 2), 2);
            helper.assertBlockPresent(Blocks.AIR, at(3, 2));
            helper.setBlock(at(3, 2), Blocks.GLASS);
            insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.OAK_PLANKS, 1));
        });
        helper.runAfterDelay(41, () -> helper.succeedWhen(() -> {
            helper.assertBlockPresent(Blocks.GLASS, at(3, 2));
            helper.assertItemEntityPresent(Items.OAK_PLANKS, at(2, 2), 3);
        }));
    }

    /** barrel - pipe - stripes - stone: a pulse breaks the stone and its cobblestone comes down the line. */
    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void aPulsedStripesPipeBreaksTheBlockInFront(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 2));
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.STRIPES);
        helper.setBlock(at(3, 2), Blocks.STONE);
        helper.runAfterDelay(2, () -> helper.setBlock(at(2, 2).above(), Blocks.REDSTONE_BLOCK));
        helper.runAfterDelay(3, () -> helper.succeedWhen(() -> {
            helper.assertBlockPresent(Blocks.AIR, at(3, 2));
            helper.assertTrue(count(helper, at(0, 2), Items.COBBLESTONE) == 1, "the cobblestone reached the barrel");
            helper.assertItemEntityNotPresent(Items.COBBLESTONE, at(3, 2), 4);
        }));
    }

    @GameTest(template = EMPTY)
    public static void aStripesPipeLeavesSomeBlocksAlone(GameTestHelper helper) {
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.STRIPES);
        barrel(helper, at(3, 2), new ItemStack(Items.DIAMOND, 5));
        helper.assertTrue(!ItemPipeBlock.isConnected(helper.getBlockState(at(2, 2)), Direction.EAST)
                || helper.getTestRotation() != net.minecraft.world.level.block.Rotation.NONE,
                "it does not join the barrel");
        StripesPipeBlockEntity stripes = helper.getBlockEntity(at(2, 2));
        stripes.pulse();
        helper.assertBlockPresent(Blocks.BARREL, at(3, 2));
        helper.setBlock(at(3, 2), Blocks.BEDROCK);
        stripes.pulse();
        helper.assertBlockPresent(Blocks.BEDROCK, at(3, 2));
        helper.setBlock(at(3, 2), Blocks.STONE);
        PipesConfig.stripesBreakBlocks = false;
        stripes.pulse();
        PipesConfig.stripesBreakBlocks = true;
        helper.assertBlockPresent(Blocks.STONE, at(3, 2));
        // Between two pipes it has no working end at all.
        helper.setBlock(at(3, 2), Blocks.AIR);
        pipe(helper, at(3, 2), PipeType.COBBLESTONE);
        helper.assertTrue(stripes.front() == null, "with two pipes joined it is an ordinary pipe");
        helper.succeed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void aStripesPipeInTheMiddleOfALineIsAnOrdinaryPipe(GameTestHelper helper) {
        floor(helper, 0, 8);
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.STRIPES);
        pipe(helper, at(3, 2), PipeType.COBBLESTONE);
        barrel(helper, at(4, 2));
        insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.OAK_PLANKS, 3));
        helper.succeedWhen(() -> helper.assertTrue(count(helper, at(4, 2), Items.OAK_PLANKS) == 3,
                "the planks passed straight through"));
    }

    // ------------------------------------------------------------------ gates

    private static GatePipeBlockEntity gate(GameTestHelper helper, BlockPos pos) {
        pipe(helper, pos, PipeType.GATE);
        return helper.getBlockEntity(pos);
    }

    private static boolean lit(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockState(pos).getValue(RedstoneLampBlock.LIT);
    }

    /** pipe - gate - pipe - barrel, a lamp on the gate: it is lit while the item is on its way through. */
    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void aGateSignalsWhileItemsPass(GameTestHelper helper) {
        floor(helper, 0, 8);
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        GatePipeBlockEntity gate = gate(helper, at(2, 2));
        pipe(helper, at(3, 2), PipeType.COBBLESTONE);
        barrel(helper, at(4, 2));
        helper.setBlock(at(2, 2).above(), Blocks.REDSTONE_LAMP);
        helper.assertTrue(gate.sense() == Sense.PASSING && !gate.emitting(), "quiet to begin with");
        boolean[] seen = {false};
        helper.onEachTick(() -> seen[0] |= lit(helper, at(2, 2).above()));
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(!lit(helper, at(2, 2).above()), "the lamp is off before anything passes");
            insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.DIAMOND));
        });
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(seen[0], "the lamp came on as the diamond passed");
            helper.assertTrue(!gate.emitting() && !lit(helper, at(2, 2).above()), "and went off again afterwards");
            helper.assertTrue(count(helper, at(4, 2), Items.DIAMOND) == 1, "the diamond arrived");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void aGateReadsTheInventoryNextToIt(GameTestHelper helper) {
        GatePipeBlockEntity gate = gate(helper, at(2, 2));
        barrel(helper, at(3, 2));
        Container barrel = helper.getBlockEntity(at(3, 2));
        gate.setSense(Sense.EMPTY);
        helper.assertTrue(gate.emitting(), "empty: signal");
        barrel.setItem(0, new ItemStack(Items.STICK));
        gate.update();
        helper.assertTrue(!gate.emitting(), "one stick: no longer empty");
        gate.setSense(Sense.HAS);
        helper.assertTrue(!gate.emitting(), "no item chosen: no signal");
        gate.filters().setStackInSlot(0, new ItemStack(Items.DIAMOND));
        gate.update();
        helper.assertTrue(!gate.emitting(), "no diamond in it");
        barrel.setItem(5, new ItemStack(Items.DIAMOND, 3));
        gate.update();
        helper.assertTrue(gate.emitting(), "a diamond in it: signal");
        gate.setSense(Sense.FULL);
        helper.assertTrue(!gate.emitting(), "far from full");
        fullBarrel(helper, at(3, 2), Items.STONE);
        gate.update();
        helper.assertTrue(gate.emitting(), "every slot full: signal");
        gate.setSense(Sense.OFF);
        helper.assertTrue(!gate.emitting(), "switched off");
        helper.setBlock(at(3, 2), Blocks.AIR);
        gate.setSense(Sense.EMPTY);
        helper.assertTrue(!gate.emitting(), "no inventory is not an empty inventory");
        helper.succeed();
    }

    /** pipe - gate - barrel with a redstone block on the gate: items wait until the block is gone. */
    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void aGateHoldsItemsWhilePowered(GameTestHelper helper) {
        floor(helper, 0, 8);
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        GatePipeBlockEntity gate = gate(helper, at(2, 2));
        barrel(helper, at(3, 2));
        gate.setSense(Sense.OFF);
        gate.setHold(Hold.POWERED);
        helper.assertTrue(!gate.holding(), "open without power");
        helper.setBlock(at(2, 2).above(), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(gate.holding(), "held once powered");
            insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.EMERALD, 4));
        });
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(transport(helper, at(2, 2)).items().size() == 1, "the emeralds wait in the gate");
            helper.assertTrue(count(helper, at(3, 2), Items.EMERALD) == 0, "none got through");
            helper.assertItemEntityNotPresent(Items.EMERALD, at(2, 2), 4);
            helper.setBlock(at(2, 2).above(), Blocks.AIR);
        });
        helper.runAfterDelay(81, () -> helper.succeedWhen(() -> {
            helper.assertTrue(!gate.holding(), "open again");
            helper.assertTrue(count(helper, at(3, 2), Items.EMERALD) == 4, "and the emeralds went on");
        }));
    }

    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void aGateCanWaitForPower(GameTestHelper helper) {
        floor(helper, 0, 8);
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        GatePipeBlockEntity gate = gate(helper, at(2, 2));
        barrel(helper, at(3, 2));
        gate.setSense(Sense.OFF);
        gate.setHold(Hold.UNPOWERED);
        helper.assertTrue(gate.holding(), "held until powered");
        insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.EMERALD, 4));
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(count(helper, at(3, 2), Items.EMERALD) == 0, "nothing got through");
            helper.setBlock(at(2, 2).above(), Blocks.REDSTONE_BLOCK);
        });
        helper.runAfterDelay(61, () -> helper.succeedWhen(() ->
                helper.assertTrue(count(helper, at(3, 2), Items.EMERALD) == 4, "power lets them through")));
    }

    /**
     * A gate that signals when its barrel is full and holds while powered stops the line by
     * itself: its own signal counts. Make room and it lets the items go.
     */
    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void aGateCanStopTheLineWhenTheChestIsFull(GameTestHelper helper) {
        floor(helper, 0, 8);
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        GatePipeBlockEntity gate = gate(helper, at(2, 2));
        fullBarrel(helper, at(3, 2), Items.STONE);
        gate.setSense(Sense.FULL);
        gate.setHold(Hold.POWERED);
        helper.assertTrue(gate.emitting() && gate.holding(), "full: it signals and holds");
        insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.STONE, 10));
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(transport(helper, at(2, 2)).items().size() == 1, "the stone waits in the gate");
            helper.assertItemEntityNotPresent(Items.STONE, at(2, 2), 4);
            Container barrel = helper.getBlockEntity(at(3, 2));
            barrel.setItem(0, ItemStack.EMPTY);
        });
        helper.runAfterDelay(61, () -> helper.succeedWhen(() -> {
            Container barrel = helper.getBlockEntity(at(3, 2));
            helper.assertTrue(barrel.getItem(0).getCount() == 10, "room was made and the stone went in");
            helper.assertTrue(!gate.holding(), "and the gate is open");
        }));
    }

    @GameTest(template = EMPTY)
    public static void theGateScreenSetsItUp(GameTestHelper helper) {
        GatePipeBlockEntity gate = gate(helper, at(2, 2));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        GatePipeMenu menu = new GatePipeMenu(ModMenus.GATE_PIPE.get(), 1, player.getInventory(), gate);
        helper.assertTrue(menu.ghostSlotCount() == 1 && menu.sense() == Sense.PASSING && menu.hold() == Hold.NEVER,
                "one item slot; signals on flow and never holds, to begin with");
        menu.clickMenuButton(player, GatePipeMenu.BUTTON_SENSE + Sense.HAS.ordinal());
        menu.clickMenuButton(player, GatePipeMenu.BUTTON_HOLD + Hold.UNPOWERED.ordinal());
        helper.assertTrue(gate.sense() == Sense.HAS && gate.hold() == Hold.UNPOWERED && menu.sense() == Sense.HAS
                && menu.hold() == Hold.UNPOWERED && menu.holding(), "both rows set, and it holds at once");
        helper.assertTrue(!menu.clickMenuButton(player, 7) && !menu.clickMenuButton(player, 13), "unknown buttons do nothing");
        menu.setCarried(new ItemStack(Items.DIAMOND, 9));
        menu.clicked(0, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
        helper.assertTrue(gate.filters().getStackInSlot(0).is(Items.DIAMOND) && menu.getCarried().getCount() == 9,
                "the item is chosen, not taken");
        CompoundTag saved = gate.saveWithFullMetadata(helper.getLevel().registryAccess());
        GatePipeBlockEntity copy = gate(helper, at(4, 2));
        saved.putInt("x", copy.getBlockPos().getX());
        saved.putInt("y", copy.getBlockPos().getY());
        saved.putInt("z", copy.getBlockPos().getZ());
        copy.loadWithComponents(saved, helper.getLevel().registryAccess());
        helper.assertTrue(copy.sense() == Sense.HAS && copy.hold() == Hold.UNPOWERED
                && copy.filters().getStackInSlot(0).is(Items.DIAMOND), "all of it is saved");
        helper.succeed();
    }

    /** What a recipe viewer sends when an item is dropped on the gate's slot ends up as the chosen item. */
    @GameTest(template = EMPTY)
    public static void anItemDroppedFromARecipeViewerIsChosen(GameTestHelper helper) {
        GatePipeBlockEntity gate = gate(helper, at(2, 2));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        GatePipeMenu menu = new GatePipeMenu(ModMenus.GATE_PIPE.get(), 7, player.getInventory(), gate);
        var sent = new io.github.cheerslovedani.createpipes.net.GhostSlotPayload(menu.containerId, 0, new ItemStack(Items.EMERALD, 9));
        var buffer = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),
                helper.getLevel().registryAccess(), net.neoforged.neoforge.network.connection.ConnectionType.NEOFORGE);
        io.github.cheerslovedani.createpipes.net.GhostSlotPayload.STREAM_CODEC.encode(buffer, sent);
        var got = io.github.cheerslovedani.createpipes.net.GhostSlotPayload.STREAM_CODEC.decode(buffer);
        helper.assertTrue(got.containerId() == 7 && got.slot() == 0 && got.stack().is(Items.EMERALD), "the message arrives whole");
        menu.setGhost(got.slot(), got.stack());
        helper.assertTrue(gate.filters().getStackInSlot(0).is(Items.EMERALD) && gate.filters().getStackInSlot(0).getCount() == 1,
                "one emerald is the chosen item");
        menu.setGhost(5, new ItemStack(Items.STONE));
        helper.assertTrue(gate.filters().getStackInSlot(0).is(Items.EMERALD), "a slot that does not exist changes nothing");
        menu.setGhost(0, ItemStack.EMPTY);
        helper.assertTrue(gate.filters().getStackInSlot(0).isEmpty(), "and an empty one clears it");
        helper.succeed();
    }

    /** Placing asks first, as any player's placing does, so a protected area stays as it is. */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void aStripesPipeAsksBeforePlacing(GameTestHelper helper) {
        floor(helper, 0, 8);
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.STRIPES);
        BlockPos target = helper.absolutePos(at(3, 2));
        java.util.function.Consumer<net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent> deny = event -> {
            if (event.getPos().equals(target))
                event.setCanceled(true);
        };
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.NORMAL, false,
                net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent.class, deny);
        insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.STONE));
        helper.succeedWhen(() -> {
            helper.assertTrue(!helper.getEntities(net.minecraft.world.entity.EntityType.ITEM).isEmpty(), "it drops out instead");
            helper.assertTrue(helper.getBlockState(at(3, 2)).isAir(), "nothing was placed");
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(deny);
        });
    }

    /**
     * An inventory that appears without telling its neighbours, as a storage proxy does when its
     * network comes up: the pipe's second look joins it.
     */
    @GameTest(template = EMPTY)
    public static void aPipeLooksAgainAtAnInventoryThatWasNotReady(GameTestHelper helper) {
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        BlockPos pipe = helper.absolutePos(at(1, 2));
        BlockPos chest = pipe.above();
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        level.setBlock(chest, Blocks.BARREL.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        helper.assertTrue(!ItemPipeBlock.isConnected(level.getBlockState(pipe), Direction.UP), "nobody told the pipe");
        level.getBlockState(pipe).tick(level, pipe, level.random);
        helper.assertTrue(ItemPipeBlock.isConnected(level.getBlockState(pipe), Direction.UP), "its second look joins them");
        helper.succeed();
    }
}
