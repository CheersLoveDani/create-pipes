package io.github.cheerslovedani.createpipes.block;

import io.github.cheerslovedani.createpipes.item.FacadeItem;
import io.github.cheerslovedani.createpipes.pipe.PipeCovers;
import io.github.cheerslovedani.createpipes.pipe.PipeHost;
import io.github.cheerslovedani.createpipes.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import io.github.cheerslovedani.createpipes.registry.ModSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Fitting plugs and facades to a pipe, taking them off again, and dropping them when it breaks. */
public final class PipeCoverActions {
    private PipeCoverActions() {
    }

    public static boolean isCover(ItemStack stack) {
        return stack.is(ModItems.PIPE_PLUG.get()) || stack.is(ModItems.PIPE_FACADE.get());
    }

    /** Right-click on a pipe with a plug or a facade in hand. */
    public static ItemInteractionResult fit(ItemStack stack, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        PipeCovers covers = level.getBlockEntity(pos) instanceof PipeHost host ? host.covers() : null;
        if (covers == null)
            return say(level, player, "createpipes.cover.not_here");
        if (!player.mayBuild())
            return say(level, player, "createpipes.cover.no_building");
        Direction side = PipeCovers.sideAt(hit.getLocation(), pos, hit.getDirection());
        if (stack.is(ModItems.PIPE_PLUG.get())) {
            if (covers.plugged(side))
                return ItemInteractionResult.FAIL;
            if (!level.isClientSide)
                covers.setPlug(side, true);
        } else {
            BlockState look = FacadeItem.look(stack);
            if (look == null)
                return say(level, player, "createpipes.facade.blank");
            if (covers.facade(side) != null)
                return ItemInteractionResult.FAIL;
            if (!level.isClientSide)
                covers.setFacade(side, look);
        }
        if (!level.isClientSide) {
            stack.consume(1, player);
            level.playSound(null, pos, ModSounds.COVER_FIT.get(), SoundSource.BLOCKS, 0.8f, 0.9f);
            changed(level, pos);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    private static ItemInteractionResult say(Level level, Player player, String key) {
        if (level.isClientSide)
            player.displayClientMessage(Component.translatable(key), true);
        return ItemInteractionResult.FAIL;
    }

    /** Sneak-right-click with an empty hand: takes the facade off that side, or else the plug. */
    public static InteractionResult take(Level level, BlockPos pos, Player player, BlockHitResult hit) {
        PipeCovers covers = level.getBlockEntity(pos) instanceof PipeHost host ? host.covers() : null;
        if (covers == null || covers.isEmpty() || !player.mayBuild())
            return InteractionResult.PASS;
        Direction side = PipeCovers.sideAt(hit.getLocation(), pos, hit.getDirection());
        ItemStack taken;
        if (covers.facade(side) != null) {
            taken = FacadeItem.of(ModItems.PIPE_FACADE.get(), covers.facade(side));
            if (!level.isClientSide)
                covers.setFacade(side, null);
        } else if (covers.plugged(side)) {
            taken = ModItems.PIPE_PLUG.asStack();
            if (!level.isClientSide)
                covers.setPlug(side, false);
        } else {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            if (!player.isCreative())
                player.getInventory().placeItemBackInInventory(taken);
            level.playSound(null, pos, ModSounds.COVER_TAKE.get(), SoundSource.BLOCKS, 0.8f, 0.9f);
            changed(level, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Saves, tells the clients, and joins or parts the pipe from its neighbours as the plugs now say. */
    public static void changed(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof PipeHost host)
            host.coversChanged();
        if (level.getBlockState(pos).getBlock() instanceof ItemPipeBlock pipe)
            pipe.refreshConnections(level, pos);
    }

    /** For when the pipe is broken. */
    public static void drop(Level level, BlockPos pos, PipeCovers covers) {
        for (Direction side : Direction.values()) {
            if (covers.plugged(side))
                Block.popResource(level, pos, ModItems.PIPE_PLUG.asStack());
            if (covers.facade(side) != null)
                Block.popResource(level, pos, FacadeItem.of(ModItems.PIPE_FACADE.get(), covers.facade(side)));
            covers.setPlug(side, false);
            covers.setFacade(side, null);
        }
    }
}
