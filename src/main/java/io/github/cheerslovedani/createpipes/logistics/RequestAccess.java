package io.github.cheerslovedani.createpipes.logistics;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import io.github.cheerslovedani.createpipes.item.WirelessRequesterItem;
import io.github.cheerslovedani.createpipes.net.StockPayload;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import io.github.cheerslovedani.createpipes.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/** What a player may do at a request pipe, and the answers sent back to their screen. */
public final class RequestAccess {
    /** The most one order may ask for. */
    public static final int MAX_ORDER = 6400;

    private RequestAccess() {
    }

    public static boolean isRequestPipe(Level level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockState(pos).is(ModBlocks.get(PipeType.REQUEST).get());
    }

    /** Standing at the pipe, or holding a Wireless Requester tuned to it. */
    public static boolean canUse(Player player, BlockPos pos) {
        Level level = player.level();
        if (!isRequestPipe(level, pos))
            return false;
        if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64)
            return true;
        return WirelessRequesterItem.isTunedTo(player.getMainHandItem(), level, pos)
                || WirelessRequesterItem.isTunedTo(player.getOffhandItem(), level, pos);
    }

    /** One entry per kind of item: what is in stock, and what could be made. */
    public static List<StockPayload.Entry> stock(Level level, BlockPos pos) {
        List<ItemStack> craftable = PipeLogistics.craftable(level, pos);
        List<StockPayload.Entry> entries = new ArrayList<>();
        for (ItemStack stack : PipeLogistics.available(level, pos)) {
            boolean made = craftable.removeIf(other -> ItemStack.isSameItemSameComponents(other, stack));
            entries.add(new StockPayload.Entry(stack.copyWithCount(1), stack.getCount(), made));
        }
        for (ItemStack stack : craftable)
            entries.add(new StockPayload.Entry(stack.copyWithCount(1), 0, true));
        return entries;
    }

    public static void sendStock(ServerPlayer player, BlockPos pos, boolean open, @Nullable Component message) {
        PacketDistributor.sendToPlayer(player,
                new StockPayload(pos, open, stock(player.level(), pos), Optional.ofNullable(message)));
    }

    /** Places an order and tells the player what came of it. */
    public static Component order(Level level, BlockPos pos, ItemStack stack, int amount) {
        return order(level, pos, stack, amount, true);
    }

    /** @param craft whether what is not in stock may be made */
    public static Component order(Level level, BlockPos pos, ItemStack stack, int amount, boolean craft) {
        amount = Math.max(1, Math.min(amount, MAX_ORDER));
        PipeLogistics.Result result = PipeLogistics.order(level, pos, stack, amount, false, craft);
        if (level.getBlockEntity(pos) instanceof io.github.cheerslovedani.createpipes.blockentity.LogisticsPipeBlockEntity pipe)
            pipe.ordered(amount, result.ok());
        if (result.ok())
            return Component.translatable("createpipes.request.sent", amount, stack.getHoverName())
                    .withStyle(ChatFormatting.GREEN);
        MutableComponent missing = Component.empty();
        for (int i = 0; i < Math.min(3, result.missing().size()); i++) {
            ItemStack lacking = result.missing().get(i);
            if (i > 0)
                missing.append(", ");
            missing.append(lacking.getCount() + " x ").append(lacking.getHoverName());
        }
        if (result.missing().size() > 3)
            missing.append(", ...");
        return Component.translatable("createpipes.request.missing", missing).withStyle(ChatFormatting.RED);
    }

    public static void order(ServerPlayer player, BlockPos pos, ItemStack stack, int amount, boolean craft) {
        sendStock(player, pos, false, order(player.level(), pos, stack, amount, craft));
    }
}
