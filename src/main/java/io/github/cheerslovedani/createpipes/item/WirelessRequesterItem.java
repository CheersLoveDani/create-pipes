package io.github.cheerslovedani.createpipes.item;

import java.util.List;

import javax.annotation.Nullable;

import io.github.cheerslovedani.createpipes.logistics.RequestAccess;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

/**
 * A handheld that opens the request screen of one Logistics Request Pipe from anywhere in its dimension, as
 * long as the pipe's chunk is loaded. Tune it by right-clicking the pipe. What is ordered still
 * arrives at the pipe, not in the player's pocket.
 */
public class WirelessRequesterItem extends Item {
    private static final String POS = "RequestPipe";
    private static final String DIMENSION = "Dimension";

    public WirelessRequesterItem(Properties properties) {
        super(properties);
    }

    public static void tune(ItemStack stack, Level level, BlockPos pos) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putLong(POS, pos.asLong());
            tag.putString(DIMENSION, level.dimension().location().toString());
        });
    }

    /** The pipe this requester is tuned to, if that is in the given level. */
    @Nullable
    public static BlockPos tunedTo(ItemStack stack, Level level) {
        if (!(stack.getItem() instanceof WirelessRequesterItem))
            return null;
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!tag.contains(POS) || !level.dimension().location().toString().equals(tag.getString(DIMENSION)))
            return null;
        return BlockPos.of(tag.getLong(POS));
    }

    public static boolean isTunedTo(ItemStack stack, Level level, BlockPos pos) {
        return pos.equals(tunedTo(stack, level));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide)
            return InteractionResultHolder.success(stack);
        BlockPos pos = tunedTo(stack, level);
        if (pos == null)
            player.displayClientMessage(Component.translatable("createpipes.requester.untuned")
                    .withStyle(ChatFormatting.RED), true);
        else if (!RequestAccess.isRequestPipe(level, pos))
            player.displayClientMessage(Component.translatable("createpipes.requester.unreachable")
                    .withStyle(ChatFormatting.RED), true);
        else if (player instanceof ServerPlayer serverPlayer)
            RequestAccess.sendStock(serverPlayer, pos, true, null);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (tag.contains(POS)) {
            BlockPos pos = BlockPos.of(tag.getLong(POS));
            tooltip.add(Component.translatable("createpipes.requester.tuned", pos.getX(), pos.getY(), pos.getZ())
                    .withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("createpipes.requester.untuned").withStyle(ChatFormatting.GRAY));
        }
    }
}
