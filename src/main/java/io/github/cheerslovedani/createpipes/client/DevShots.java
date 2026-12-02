package io.github.cheerslovedani.createpipes.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import io.github.cheerslovedani.createpipes.blockentity.LogisticsPipeBlockEntity;
import io.github.cheerslovedani.createpipes.menu.LogisticsPipeMenu;
import io.github.cheerslovedani.createpipes.net.StockPayload;
import io.github.cheerslovedani.createpipes.registry.ModMenus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.network.connection.ConnectionType;

/**
 * Development only, never registered in a built mod: lets a test server put the mod's screens up
 * and save a picture of the game window, by sending the player a system message.
 *
 * <pre>
 * tellraw Dev "pipes-dev request"            the request screen with sample stock
 * tellraw Dev "pipes-dev settings x y z"     the settings screen of the logistics pipe there
 * tellraw Dev "pipes-dev shot name"          saves screenshots/name.png
 * tellraw Dev "pipes-dev diamond" / "emerald [mode]"   the filter screens with sample filters
 * tellraw Dev "pipes-dev click dx dy [r]"    clicks the open screen, offsets from its centre
 * tellraw Dev "pipes-dev use x y z [face] [sneak]"   right-clicks that block for real
 * tellraw Dev "pipes-dev button id"       presses a menu button of the open screen
 * tellraw Dev "pipes-dev close"
 * tellraw Dev "pipes-dev ponder mod:item"     opens the first Ponder scene of that item
 * tellraw Dev "pipes-dev hud off"            hides hotbar, hand and crosshair ("on" brings them back)
 * </pre>
 */
final class DevShots {
    private DevShots() {
    }

    static void onMessage(ClientChatReceivedEvent.System event) {
        String text = event.getMessage().getString();
        if (!text.startsWith("pipes-dev "))
            return;
        event.setCanceled(true);
        String[] args = text.split(" ");
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null)
            return;
        switch (args[1]) {
            case "request" -> RequestScreen.receive(new StockPayload(minecraft.player.blockPosition(), true, sample(),
                    Optional.empty()));
            case "settings" -> {
                BlockPos pos = new BlockPos(Integer.parseInt(args[2]), Integer.parseInt(args[3]), Integer.parseInt(args[4]));
                RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),
                        minecraft.player.registryAccess(), ConnectionType.NEOFORGE);
                buffer.writeBlockPos(pos);
                LogisticsPipeMenu menu = new LogisticsPipeMenu(ModMenus.LOGISTICS_PIPE.get(), 0,
                        minecraft.player.getInventory(), buffer);
                if (args.length > 5) {
                    // item*count for each input in turn, =item*count for the output
                    int next = 0;
                    for (int i = 5; i < args.length; i++) {
                        boolean out = args[i].startsWith("=");
                        String[] parts = args[i].substring(out ? 1 : 0).split("\\*");
                        int slot = out ? LogisticsPipeBlockEntity.OUTPUT : next++;
                        menu.setGhost(slot, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                                net.minecraft.resources.ResourceLocation.parse(parts[0]))));
                        menu.setData(slot, parts.length > 1 ? Integer.parseInt(parts[1]) : 1);
                    }
                } else {
                    menu.setGhost(0, new ItemStack(Items.WHEAT));
                    menu.setGhost(1, new ItemStack(Items.SUGAR));
                    menu.setGhost(4, new ItemStack(Items.EGG));
                    if (menu.ghostSlotCount() > LogisticsPipeBlockEntity.OUTPUT)
                        menu.setGhost(LogisticsPipeBlockEntity.OUTPUT, new ItemStack(Items.CAKE));
                    menu.setData(0, 3);
                    menu.setData(1, 2);
                    menu.setData(4, 128);
                }
                minecraft.setScreen(new LogisticsPipeScreen(menu, minecraft.player.getInventory(),
                        minecraft.level.getBlockState(pos).getBlock().getName()));
            }
            case "diamond", "emerald" -> {
                RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),
                        minecraft.player.registryAccess(), ConnectionType.NEOFORGE);
                buffer.writeBlockPos(minecraft.player.blockPosition());
                if (args[1].equals("diamond")) {
                    var menu = new io.github.cheerslovedani.createpipes.menu.DiamondPipeMenu(ModMenus.DIAMOND_PIPE.get(), 0,
                            minecraft.player.getInventory(), buffer);
                    menu.setGhost(0, new ItemStack(Items.COBBLESTONE));
                    menu.setGhost(1, new ItemStack(Items.ANDESITE));
                    menu.setGhost(18, new ItemStack(Items.IRON_INGOT));
                    menu.setGhost(19, new ItemStack(Items.GOLD_INGOT));
                    menu.setGhost(20, new ItemStack(Items.COPPER_INGOT));
                    menu.setGhost(36, new ItemStack(Items.WHEAT));
                    menu.setGhost(45, new ItemStack(Items.REDSTONE));
                    minecraft.setScreen(new DiamondPipeScreen(menu, minecraft.player.getInventory(),
                            net.minecraft.network.chat.Component.literal("Diamond Pipe")));
                } else {
                    var menu = new io.github.cheerslovedani.createpipes.menu.EmeraldPipeMenu(ModMenus.EMERALD_PIPE.get(), 0,
                            minecraft.player.getInventory(), buffer);
                    menu.setGhost(0, new ItemStack(Items.IRON_INGOT));
                    menu.setGhost(1, new ItemStack(Items.GOLD_INGOT));
                    menu.setGhost(3, new ItemStack(Items.DIAMOND));
                    if (args.length > 2)
                        menu.setData(0, Integer.parseInt(args[2]));
                    minecraft.setScreen(new EmeraldPipeScreen(menu, minecraft.player.getInventory(),
                            net.minecraft.network.chat.Component.literal("Emerald Pipe")));
                }
            }
            case "click" -> {
                if (minecraft.screen != null)
                    minecraft.screen.mouseClicked(minecraft.screen.width / 2.0 + Integer.parseInt(args[2]),
                            minecraft.screen.height / 2.0 + Integer.parseInt(args[3]),
                            args.length <= 4 ? 0 : args[4].equals("m") ? 2 : 1);
            }
            case "shot" -> Screenshot.grab(minecraft.gameDirectory, args[2] + ".png", minecraft.getMainRenderTarget(),
                    message -> {
                    });
            case "use" -> {
                // use x y z [face] [sneak]: a real right-click on that block, so the server opens the real screen
                BlockPos pos = new BlockPos(Integer.parseInt(args[2]), Integer.parseInt(args[3]), Integer.parseInt(args[4]));
                net.minecraft.core.Direction face = args.length > 5 ? net.minecraft.core.Direction.byName(args[5])
                        : net.minecraft.core.Direction.UP;
                boolean sneak = args.length > 6;
                minecraft.player.setShiftKeyDown(sneak);
                if (sneak)
                    minecraft.player.connection.send(new net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket(
                            minecraft.player, net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.PRESS_SHIFT_KEY));
                net.minecraft.world.phys.Vec3 at = net.minecraft.world.phys.Vec3.atCenterOf(pos)
                        .add(face.getStepX() * 0.25, face.getStepY() * 0.25, face.getStepZ() * 0.25);
                minecraft.gameMode.useItemOn(minecraft.player, net.minecraft.world.InteractionHand.MAIN_HAND,
                        new net.minecraft.world.phys.BlockHitResult(at, face, pos, false));
                if (sneak)
                    minecraft.player.connection.send(new net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket(
                            minecraft.player, net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.RELEASE_SHIFT_KEY));
            }
            case "button" -> {
                // button id: presses a menu button of the open screen
                if (minecraft.player.containerMenu != null)
                    minecraft.gameMode.handleInventoryButtonClick(minecraft.player.containerMenu.containerId,
                            Integer.parseInt(args[2]));
            }
            case "order" -> {
                // order x y z item count [nocraft]: what the request screen sends for one line
                BlockPos pos = new BlockPos(Integer.parseInt(args[2]), Integer.parseInt(args[3]), Integer.parseInt(args[4]));
                ItemStack stack = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM
                        .get(net.minecraft.resources.ResourceLocation.parse(args[5])));
                net.neoforged.neoforge.network.PacketDistributor.sendToServer(
                        new io.github.cheerslovedani.createpipes.net.OrderPayload(pos, stack, Integer.parseInt(args[6]),
                                args.length <= 7));
            }
            case "ghost" -> {
                // ghost slot item: what a recipe viewer sends when an item is dropped on a filter slot
                ItemStack stack = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM
                        .get(net.minecraft.resources.ResourceLocation.parse(args[3])));
                net.neoforged.neoforge.network.PacketDistributor.sendToServer(
                        new io.github.cheerslovedani.createpipes.net.GhostSlotPayload(
                                minecraft.player.containerMenu.containerId, Integer.parseInt(args[2]), stack));
            }
            case "mouse" -> {
                // mouse down|move|up x y: the screen's own mouse events, as the game hands them to mods such as
                // JEI (screen coordinates). Sent one at a time so that real time passes during a drag.
                if (minecraft.screen != null) {
                    var screen = minecraft.screen;
                    double x = Double.parseDouble(args[3]), y = Double.parseDouble(args[4]);
                    switch (args[2]) {
                        case "down" -> {
                            if (!net.neoforged.neoforge.client.ClientHooks.onScreenMouseClickedPre(screen, x, y, 0)
                                    && !screen.mouseClicked(x, y, 0))
                                net.neoforged.neoforge.client.ClientHooks.onScreenMouseClickedPost(screen, x, y, 0, false);
                        }
                        case "move" -> {
                            if (!net.neoforged.neoforge.client.ClientHooks.onScreenMouseDragPre(screen, x, y, 0, 4, 4))
                                screen.mouseDragged(x, y, 0, 4, 4);
                        }
                        default -> {
                            if (!net.neoforged.neoforge.client.ClientHooks.onScreenMouseReleasedPre(screen, x, y, 0)
                                    && !screen.mouseReleased(x, y, 0))
                                net.neoforged.neoforge.client.ClientHooks.onScreenMouseReleasedPost(screen, x, y, 0, false);
                        }
                    }
                }
            }
            case "reload" -> minecraft.reloadResourcePacks();
            case "close" -> minecraft.setScreen(null);
            case "ponder" -> minecraft.setScreen(net.createmod.ponder.foundation.ui.PonderUI.of(new ItemStack(
                    net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(args[2])))));
            case "hud" -> minecraft.options.hideGui = args[2].equals("off");
            default -> {
            }
        }
    }

    private static List<StockPayload.Entry> sample() {
        List<StockPayload.Entry> entries = new ArrayList<>();
        Object[] stock = {Items.IRON_INGOT, 1280, Items.REDSTONE, 512, Items.COBBLESTONE, 23456, Items.OAK_PLANKS, 96,
                Items.WHEAT, 64, Items.COAL, 7, Items.GOLD_INGOT, 33, Items.DIAMOND, 4, Items.STICK, 250,
                Items.COPPER_INGOT, 1_500_000, Items.GLASS, 18, Items.BRICK, 640};
        for (int i = 0; i < stock.length; i += 2)
            entries.add(new StockPayload.Entry(new ItemStack((net.minecraft.world.item.Item) stock[i]), (Integer) stock[i + 1],
                    stock[i] == Items.WHEAT));
        entries.add(new StockPayload.Entry(new ItemStack(Items.BREAD), 0, true));
        entries.add(new StockPayload.Entry(new ItemStack(Items.CAKE), 0, true));
        return entries;
    }
}
