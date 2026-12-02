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
                menu.setGhost(0, new ItemStack(Items.WHEAT));
                menu.setGhost(1, new ItemStack(Items.SUGAR));
                menu.setGhost(4, new ItemStack(Items.EGG));
                if (menu.ghostSlotCount() > LogisticsPipeBlockEntity.OUTPUT)
                    menu.setGhost(LogisticsPipeBlockEntity.OUTPUT, new ItemStack(Items.CAKE));
                menu.setData(0, 3);
                menu.setData(1, 2);
                menu.setData(4, 128);
                minecraft.setScreen(new LogisticsPipeScreen(menu, minecraft.player.getInventory(),
                        minecraft.level.getBlockState(pos).getBlock().getName()));
            }
            case "shot" -> Screenshot.grab(minecraft.gameDirectory, args[2] + ".png", minecraft.getMainRenderTarget(),
                    message -> {
                    });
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
