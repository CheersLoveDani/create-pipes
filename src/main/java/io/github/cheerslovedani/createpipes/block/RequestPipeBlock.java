package io.github.cheerslovedani.createpipes.block;

import io.github.cheerslovedani.createpipes.item.WirelessRequesterItem;
import io.github.cheerslovedani.createpipes.logistics.RequestAccess;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.Tags;

/**
 * Where items are asked for. What arrives goes into the inventory next to it, or drops out if
 * there is none.
 *
 * <p>Right-click with an empty hand for the list of everything the network has or can make;
 * with an item in hand to ask for a stack of that item straight away; with a Wireless Requester
 * to tune it to this pipe.
 */
public class RequestPipeBlock extends LogisticsPipeBlock {
    public RequestPipeBlock(Properties properties) {
        super(PipeType.REQUEST, properties);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        // Pipes and wrenches keep doing what they always do against a pipe.
        if (stack.isEmpty() || stack.is(Tags.Items.TOOLS_WRENCH)
                || stack.getItem() instanceof BlockItem item && item.getBlock() instanceof ItemPipeBlock)
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide)
            return ItemInteractionResult.SUCCESS;
        if (stack.getItem() instanceof WirelessRequesterItem) {
            WirelessRequesterItem.tune(stack, level, pos);
            player.displayClientMessage(Component.translatable("createpipes.requester.tuned", pos.getX(), pos.getY(),
                    pos.getZ()).withStyle(ChatFormatting.GREEN), true);
            return ItemInteractionResult.SUCCESS;
        }
        player.displayClientMessage(RequestAccess.order(level, pos, stack, stack.getMaxStackSize()), true);
        return ItemInteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer)
            RequestAccess.sendStock(serverPlayer, pos, true, null);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
