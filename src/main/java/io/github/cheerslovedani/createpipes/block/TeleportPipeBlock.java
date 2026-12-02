package io.github.cheerslovedani.createpipes.block;

import javax.annotation.Nullable;

import io.github.cheerslovedani.createpipes.blockentity.TeleportPipeBlockEntity;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** See {@link TeleportPipeBlockEntity}. Whoever places the pipe owns its channel. */
public class TeleportPipeBlock extends ItemPipeBlock {
    public TeleportPipeBlock(Properties properties) {
        super(PipeType.TELEPORT, properties);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && placer instanceof Player player
                && level.getBlockEntity(pos) instanceof TeleportPipeBlockEntity pipe)
            pipe.setOwner(player);
    }
}
