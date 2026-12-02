package io.github.cheerslovedani.createpipes.blockentity;

import java.util.List;

import javax.annotation.Nullable;

import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.config.PipesConfig;
import io.github.cheerslovedani.createpipes.logic.SpeedRules;
import io.github.cheerslovedani.createpipes.net.PipeSync;
import io.github.cheerslovedani.createpipes.pipe.TravellingItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * The end of a line that works on the world. A block item that reaches it is placed in front of
 * it; anything else drops out there, as from any open pipe. A redstone pulse makes it break the
 * block in front and send what that drops back down the line.
 *
 * <p>It only does this as a dead end: with a second pipe joined to it, it is an ordinary pipe.
 */
public class StripesPipeBlockEntity extends PipeBlockEntity {
    public StripesPipeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** The side this pipe works on: opposite its only connection. Null unless it has exactly one. */
    @Nullable
    public Direction front() {
        Direction only = null;
        for (Direction side : Direction.values())
            if (ItemPipeBlock.isConnected(getBlockState(), side)) {
                if (only != null)
                    return null;
                only = side;
            }
        return only == null ? null : only.getOpposite();
    }

    @Override
    public boolean takesAtCentre(TravellingItem item) {
        Direction front = front();
        return front != null && item.input == front.getOpposite();
    }

    @Override
    public Centre atCentre(TravellingItem item) {
        if (!(level instanceof ServerLevel server) || item.output != null)
            return Centre.PASS;
        Direction front = front();
        if (front == null || item.input != front.getOpposite() || !(item.stack.getItem() instanceof BlockItem block))
            return Centre.PASS; // drops out in front
        BlockPos target = worldPosition.relative(front);
        ItemStack stack = item.stack;
        if (NeoForge.EVENT_BUS.post(new BlockEvent.EntityPlaceEvent(
                net.neoforged.neoforge.common.util.BlockSnapshot.create(server.dimension(), server, target),
                getBlockState(), FakePlayerFactory.getMinecraft(server))).isCanceled())
            return Centre.PASS; // not allowed here: it drops out instead
        if (!block.place(new DirectionalPlaceContext(server, target, front, stack, front.getOpposite())).consumesAction())
            return Centre.PASS; // no room for it: it drops out instead
        if (stack.isEmpty())
            return Centre.TAKEN;
        // One block a visit: the rest of the stack goes back the way it came.
        item.output = item.input;
        PipeSync.queue(server, worldPosition, item);
        return Centre.PASS;
    }

    /** A redstone pulse: break the block in front and take in what it drops. */
    public void pulse() {
        if (!(level instanceof ServerLevel server) || !PipesConfig.stripesBreakBlocks)
            return;
        Direction front = front();
        if (front == null)
            return;
        BlockPos target = worldPosition.relative(front);
        BlockState state = server.getBlockState(target);
        // Not air, not bedrock, not a liquid, and nothing with contents of its own.
        if (state.isAir() || state.getDestroySpeed(server, target) < 0 || state.getBlock() instanceof LiquidBlock
                || state.hasBlockEntity())
            return;
        FakePlayer player = FakePlayerFactory.getMinecraft(server);
        if (NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(server, target, state, player)).isCanceled())
            return;
        List<ItemStack> drops = Block.getDrops(state, server, target, null, player, new ItemStack(Items.NETHERITE_PICKAXE));
        server.destroyBlock(target, false);
        for (ItemStack drop : drops) {
            if (drop.isEmpty())
                continue;
            if (transport().canAccept())
                transport().insert(new TravellingItem(drop, SpeedRules.EXTRACTION_SPEED), front, 0f);
            else
                Block.popResource(server, target, drop);
        }
    }
}
