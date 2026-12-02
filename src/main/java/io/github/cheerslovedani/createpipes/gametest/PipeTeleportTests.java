package io.github.cheerslovedani.createpipes.gametest;

import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.at;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.barrel;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.count;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.floor;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.insert;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.pipe;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.transport;

import io.github.cheerslovedani.createpipes.CreatePipes;
import io.github.cheerslovedani.createpipes.blockentity.TeleportPipeBlockEntity;
import io.github.cheerslovedani.createpipes.blockentity.TeleportPipeBlockEntity.Mode;
import io.github.cheerslovedani.createpipes.logistics.PipeLogistics;
import io.github.cheerslovedani.createpipes.logistics.PipeRoutes;
import io.github.cheerslovedani.createpipes.menu.TeleportPipeMenu;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import io.github.cheerslovedani.createpipes.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Teleport pipes. Every test server shares one set of channels, so each test uses numbers of its
 * own; pipes placed by a test have no owner and are therefore public.
 */
@GameTestHolder(CreatePipes.ID)
@PrefixGameTestTemplate(false)
public final class PipeTeleportTests {
    private static final String EMPTY = "empty";

    private PipeTeleportTests() {
    }

    private static TeleportPipeBlockEntity teleport(GameTestHelper helper, BlockPos pos, int channel) {
        pipe(helper, pos, PipeType.TELEPORT);
        TeleportPipeBlockEntity be = helper.getBlockEntity(pos);
        be.setChannel(channel);
        return be;
    }

    /** teleport ... gap ... teleport - barrel: what enters the first comes out of the second. */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void itemsCrossAGapOnTheSameChannel(GameTestHelper helper) {
        floor(helper, 0, 8);
        TeleportPipeBlockEntity near = teleport(helper, at(1, 2), 101);
        teleport(helper, at(5, 2), 101);
        barrel(helper, at(6, 2));
        helper.assertTrue(near.receivers() == 1, "one pipe to send to, found " + near.receivers());
        insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.DIAMOND, 7));
        helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(6, 2), Items.DIAMOND) == 7, "the diamonds arrive at the far end");
            helper.assertTrue(transport(helper, at(1, 2)).isEmpty() && transport(helper, at(5, 2)).isEmpty(),
                    "and both pipes are empty again");
        });
    }

    /** With nobody on its channel a pipe holds what it is given, and lets it go once there is someone. */
    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void itemsWaitUntilThereIsAPipeToSendTo(GameTestHelper helper) {
        floor(helper, 0, 8);
        TeleportPipeBlockEntity near = teleport(helper, at(1, 2), 102);
        TeleportPipeBlockEntity far = teleport(helper, at(5, 2), 103);
        barrel(helper, at(6, 2));
        helper.assertTrue(near.receivers() == 0, "another channel is not a link");
        insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.EMERALD, 3));
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(transport(helper, at(1, 2)).items().size() == 1, "the item is still in the pipe");
            helper.assertTrue(count(helper, at(6, 2), Items.EMERALD) == 0, "nothing arrived");
            helper.assertItemEntityNotPresent(Items.EMERALD, at(1, 2), 4);
            far.setChannel(102);
        });
        helper.runAfterDelay(61, () -> helper.succeedWhen(() ->
                helper.assertTrue(count(helper, at(6, 2), Items.EMERALD) == 3, "it went as soon as it could")));
    }

    @GameTest(template = EMPTY)
    public static void aPrivateChannelBelongsToItsOwner(GameTestHelper helper) {
        TeleportPipeBlockEntity mine = teleport(helper, at(1, 2), 104);
        TeleportPipeBlockEntity theirs = teleport(helper, at(4, 2), 104);
        Player me = helper.makeMockPlayer(GameType.SURVIVAL);
        Player them = helper.makeMockPlayer(GameType.SURVIVAL);
        me.setUUID(java.util.UUID.randomUUID());
        them.setUUID(java.util.UUID.randomUUID());
        helper.assertTrue(mine.receivers() == 1, "ownerless pipes are public");
        mine.setOwner(me);
        theirs.setOwner(them);
        helper.assertTrue(mine.receivers() == 0 && theirs.receivers() == 0, "two owners, two channels");
        helper.assertTrue(!mine.isPublic() && mine.mayEdit(me) && !mine.mayEdit(them), "only the owner may change it");
        mine.setPublic(true);
        helper.assertTrue(mine.receivers() == 0, "one public pipe alone is not a link");
        theirs.setPublic(true);
        helper.assertTrue(mine.receivers() == 1 && theirs.receivers() == 1, "public pipes of anyone are linked");
        theirs.setOwner(me);
        theirs.setPublic(false);
        mine.setPublic(false);
        helper.assertTrue(mine.receivers() == 1, "and so are one owner's private pipes");
        helper.succeed();
    }

    /** A pipe that only receives is an ordinary pipe to what enters it; one that only sends lets nothing out. */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void sendingAndReceivingCanBeSwitchedOff(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 2));
        TeleportPipeBlockEntity receiver = teleport(helper, at(1, 2), 105);
        TeleportPipeBlockEntity sender = teleport(helper, at(5, 2), 105);
        barrel(helper, at(6, 2));
        receiver.setMode(Mode.RECEIVE);
        sender.setMode(Mode.SEND);
        helper.assertTrue(receiver.receivers() == 0 && sender.receivers() == 1, "one way only");
        // Into the receiver: it passes through to the barrel next to it, as in any pipe.
        insert(helper, at(1, 2), Direction.EAST, new ItemStack(Items.GOLD_INGOT, 2));
        // Into the sender: it comes out of the receiver.
        insert(helper, at(5, 2), Direction.WEST, new ItemStack(Items.IRON_INGOT, 5));
        helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(0, 2), Items.GOLD_INGOT) == 2, "gold went straight through");
            helper.assertTrue(count(helper, at(0, 2), Items.IRON_INGOT) == 5, "iron came out of the receiver");
            helper.assertTrue(count(helper, at(6, 2), Items.IRON_INGOT) + count(helper, at(6, 2), Items.GOLD_INGOT) == 0,
                    "nothing ever leaves through the sender");
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void severalReceiversTakeTurns(GameTestHelper helper) {
        floor(helper, 0, 8);
        teleport(helper, at(1, 2), 106).setMode(Mode.SEND);
        teleport(helper, at(4, 1), 106).setMode(Mode.RECEIVE);
        barrel(helper, at(5, 1));
        teleport(helper, at(4, 3), 106).setMode(Mode.RECEIVE);
        barrel(helper, at(5, 3));
        for (int i = 0; i < 6; i++) {
            int delay = 1 + i * 8;
            helper.runAfterDelay(delay, () -> insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.COAL)));
        }
        helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(5, 1), Items.COAL) == 3, "three to one");
            helper.assertTrue(count(helper, at(5, 3), Items.COAL) == 3, "three to the other");
        });
    }

    /** A full pipe at the far end is skipped; with nowhere at all to go the item waits. */
    @GameTest(template = EMPTY)
    public static void breakingAPipeTakesItOffItsChannel(GameTestHelper helper) {
        TeleportPipeBlockEntity near = teleport(helper, at(1, 2), 107);
        teleport(helper, at(4, 2), 107);
        helper.assertTrue(near.receivers() == 1, "linked");
        helper.setBlock(at(4, 2), Blocks.AIR);
        helper.assertTrue(near.receivers() == 0, "the broken pipe is gone from the channel");
        teleport(helper, at(4, 2), 107);
        helper.assertTrue(near.receivers() == 1, "and a new one joins it");
        helper.succeed();
    }

    /** barrel - provider - teleport ... teleport - request - barrel: an order crosses the link and so do the items. */
    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void ordersAndTheirItemsCrossALink(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 1), new ItemStack(Items.REDSTONE, 40));
        pipe(helper, at(1, 1), PipeType.PROVIDER);
        teleport(helper, at(2, 1), 108);
        teleport(helper, at(5, 3), 108);
        pipe(helper, at(6, 3), PipeType.REQUEST);
        barrel(helper, at(7, 3));
        BlockPos request = helper.absolutePos(at(6, 3));
        helper.runAfterDelay(2, () -> {
            var level = helper.getLevel();
            helper.assertTrue(PipeLogistics.count(level, request, new ItemStack(Items.REDSTONE)) == 40,
                    "the stock beyond the link is seen: " + PipeLogistics.count(level, request, new ItemStack(Items.REDSTONE)));
            helper.assertTrue(helper.absolutePos(at(5, 3)).equals(PipeRoutes.jump(level, helper.absolutePos(at(2, 1)), request)),
                    "the way from the near pipe is through the link");
            PipeLogistics.Result result = PipeLogistics.order(level, request, new ItemStack(Items.REDSTONE), 24, false);
            helper.assertTrue(result.ok() && result.sent() == 24, "the order is accepted: " + result);
        });
        helper.runAfterDelay(3, () -> helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(7, 3), Items.REDSTONE) == 24, "what was ordered arrives: "
                    + count(helper, at(7, 3), Items.REDSTONE));
            helper.assertTrue(count(helper, at(0, 1), Items.REDSTONE) == 16, "and the rest stays");
        }));
    }

    @GameTest(template = EMPTY)
    public static void theScreenSetsChannelModeAndPrivacy(GameTestHelper helper) {
        TeleportPipeBlockEntity pipe = teleport(helper, at(2, 2), 0);
        Player owner = helper.makeMockPlayer(GameType.SURVIVAL);
        owner.setUUID(java.util.UUID.randomUUID());
        Player stranger = helper.makeMockPlayer(GameType.SURVIVAL);
        stranger.setUUID(java.util.UUID.randomUUID());
        pipe.setOwner(owner);
        TeleportPipeMenu menu = new TeleportPipeMenu(ModMenus.TELEPORT_PIPE.get(), 3, owner.getInventory(), pipe);
        helper.assertTrue(menu.editable() && !menu.isPublic(), "the owner may edit their private pipe");
        menu.clickMenuButton(owner, TeleportPipeMenu.BUTTON_CHANNEL + 4); // +100
        menu.clickMenuButton(owner, TeleportPipeMenu.BUTTON_CHANNEL + 2); // +10
        menu.clickMenuButton(owner, TeleportPipeMenu.BUTTON_CHANNEL + 1); // -1
        helper.assertTrue(pipe.channel() == 109 && menu.channel() == 109, "channel 109, is " + pipe.channel());
        for (int i = 0; i < 3; i++)
            menu.clickMenuButton(owner, TeleportPipeMenu.BUTTON_CHANNEL + 5); // -100, three times
        helper.assertTrue(pipe.channel() == 0, "never below zero");
        menu.clickMenuButton(owner, TeleportPipeMenu.BUTTON_MODE + Mode.SEND.ordinal());
        helper.assertTrue(pipe.mode() == Mode.SEND && menu.mode() == Mode.SEND, "send only");
        menu.clickMenuButton(owner, TeleportPipeMenu.BUTTON_PUBLIC);
        helper.assertTrue(pipe.isPublic() && menu.isPublic(), "made public");
        helper.assertTrue(!menu.clickMenuButton(owner, 99), "unknown buttons do nothing");
        TeleportPipeMenu theirs = new TeleportPipeMenu(ModMenus.TELEPORT_PIPE.get(), 4, stranger.getInventory(), pipe);
        helper.assertTrue(!theirs.editable(), "a stranger may look");
        helper.assertTrue(!theirs.clickMenuButton(stranger, TeleportPipeMenu.BUTTON_CHANNEL), "but not touch");
        helper.assertTrue(pipe.channel() == 0, "and nothing changed");
        // Settings survive saving and loading.
        pipe.setChannel(110);
        CompoundTag saved = pipe.saveWithFullMetadata(helper.getLevel().registryAccess());
        pipe(helper, at(4, 2), PipeType.TELEPORT);
        TeleportPipeBlockEntity copy = helper.getBlockEntity(at(4, 2));
        saved.putInt("x", copy.getBlockPos().getX());
        saved.putInt("y", copy.getBlockPos().getY());
        saved.putInt("z", copy.getBlockPos().getZ());
        copy.loadWithComponents(saved, helper.getLevel().registryAccess());
        helper.assertTrue(copy.channel() == 110 && copy.mode() == Mode.SEND && copy.isPublic()
                && copy.mayEdit(owner) && !copy.mayEdit(stranger), "channel, mode, privacy and owner are kept");
        helper.assertTrue(copy.receivers() == 0 && pipe.receivers() == 0, "two senders do not send to each other");
        copy.setMode(Mode.BOTH);
        helper.assertTrue(pipe.receivers() == 1, "the loaded copy is on its saved channel: " + pipe.key() + " " + copy.key() + " " + pipe.mode() + " " + copy.mode() + " " + pipe.isRemoved() + copy.isRemoved());
        helper.succeed();
    }

    /** A sender here, a receiver and a barrel high in the Nether: the items arrive there. */
    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void itemsCrossToAnotherDimension(GameTestHelper helper) {
        floor(helper, 0, 8);
        TeleportPipeBlockEntity near = teleport(helper, at(1, 2), 112);
        near.setMode(Mode.SEND);
        net.minecraft.server.level.ServerLevel nether = helper.getLevel().getServer().getLevel(net.minecraft.world.level.Level.NETHER);
        helper.assertTrue(nether != null && nether != helper.getLevel(), "there is a Nether to send to");
        BlockPos far = new BlockPos(8, 200, 8);
        nether.setChunkForced(0, 0, true);
        nether.setBlock(far.east(), Blocks.BARREL.defaultBlockState(), 3);
        var block = io.github.cheerslovedani.createpipes.registry.ModBlocks.get(PipeType.TELEPORT);
        nether.setBlock(far, net.minecraft.world.level.block.Block.updateFromNeighbourShapes(block.getDefaultState(), nether, far), 3);
        TeleportPipeBlockEntity receiver = (TeleportPipeBlockEntity) nether.getBlockEntity(far);
        receiver.setChannel(112);
        receiver.setMode(Mode.RECEIVE);
        helper.assertTrue(near.receivers() == 1, "the pipe in the Nether is on the channel: " + near.receivers());
        insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.QUARTZ, 5));
        helper.succeedWhen(() -> {
            net.minecraft.world.Container barrel = (net.minecraft.world.Container) nether.getBlockEntity(far.east());
            helper.assertTrue(barrel.countItem(Items.QUARTZ) == 5, "the quartz is in the barrel in the Nether");
            helper.assertTrue(transport(helper, at(1, 2)).isEmpty(), "and gone from the pipe here");
            barrel.clearContent();
            nether.setBlock(far, Blocks.AIR.defaultBlockState(), 3);
            nether.setBlock(far.east(), Blocks.AIR.defaultBlockState(), 3);
            nether.setChunkForced(0, 0, false);
            helper.assertTrue(near.receivers() == 0, "taking the far pipe away ends the link");
        });
    }

    /** A pipe whose chunk is unloaded leaves its channel, and comes back when the chunk does. */
    @GameTest(template = EMPTY)
    public static void anUnloadedPipeIsNotOnItsChannel(GameTestHelper helper) {
        TeleportPipeBlockEntity near = teleport(helper, at(1, 2), 113);
        TeleportPipeBlockEntity far = teleport(helper, at(4, 2), 113);
        helper.assertTrue(near.receivers() == 1, "linked");
        far.onChunkUnloaded();
        helper.assertTrue(near.receivers() == 0, "unloading takes it off the channel");
        far.clearRemoved();
        far.onLoad();
        helper.assertTrue(near.receivers() == 1, "loading puts it back");
        helper.succeed();
    }

    /** A schematic keeps channel and mode but not the owner, or printing it would open a private channel. */
    @GameTest(template = EMPTY)
    public static void aSchematicDoesNotCarryTheOwner(GameTestHelper helper) {
        TeleportPipeBlockEntity mine = teleport(helper, at(1, 2), 131);
        Player me = helper.makeMockPlayer(GameType.SURVIVAL);
        me.setUUID(java.util.UUID.randomUUID());
        mine.setOwner(me);
        mine.setMode(Mode.RECEIVE);
        CompoundTag safe = new CompoundTag();
        mine.writeSafe(safe, helper.getLevel().registryAccess());
        helper.assertTrue(!safe.contains("Owner") && !safe.contains("OwnerName"), "no owner in a schematic");

        pipe(helper, at(4, 2), PipeType.TELEPORT);
        TeleportPipeBlockEntity printed = helper.getBlockEntity(at(4, 2));
        printed.loadWithComponents(safe, helper.getLevel().registryAccess());
        helper.assertTrue(printed.channel() == 131 && printed.mode() == Mode.RECEIVE, "channel and mode are kept");
        helper.assertTrue(printed.isPublic() && printed.receivers() == 0 && mine.receivers() == 0,
                "the printed pipe is public, so not on the private channel");
        CompoundTag full = mine.saveWithoutMetadata(helper.getLevel().registryAccess());
        helper.assertTrue(full.hasUUID("Owner"), "the world save still has the owner");
        helper.succeed();
    }
}
