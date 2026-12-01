package io.github.cheerslovedani.createpipes.blockentity;

import java.util.List;

import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.config.PipesConfig;
import io.github.cheerslovedani.createpipes.logic.ExtractionBattery;
import io.github.cheerslovedani.createpipes.logic.SpeedRules;
import io.github.cheerslovedani.createpipes.pipe.PipeTransport;
import io.github.cheerslovedani.createpipes.pipe.TravellingItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Vacuum pipe. Items lying at its mouth are always taken in. With rotation it also reaches further
 * out, as in BuildCraft: a one block thick slab at each distance that widens with the distance,
 * costing energy per item and per block of distance.
 */
public class ObsidianPipeBlockEntity extends KineticPipeBlockEntity {
    /** Entity searches are comparatively expensive, so the pipe looks only this often. */
    private static final int SCAN_INTERVAL = 5;
    /** Items a pipe dropped are ignored this long, so a pipe does not eat its own overflow. */
    private static final int IGNORE_DROPPED_TICKS = 200;

    private int scanCooldown;

    public ObsidianPipeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        scanCooldown = Math.floorMod(pos.hashCode(), SCAN_INTERVAL); // spread the scans across ticks
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide)
            return;
        float rpm = Math.abs(getSpeed());
        if (rpm > 0)
            battery.charge(rpm, PipesConfig.energyPerRpm);
        if (++scanCooldown < SCAN_INTERVAL)
            return;
        scanCooldown = 0;
        Direction facing = facing();
        // With nothing behind it the pipe would only spit the items straight back out.
        if (!transport().canAccept() || !ItemPipeBlock.isConnected(getBlockState(), facing.getOpposite()))
            return;
        // Free: the half block in front of the mouth.
        AABB mouth = new AABB(worldPosition).move(facing.getStepX() * 0.5, facing.getStepY() * 0.5,
                facing.getStepZ() * 0.5);
        if (suck(mouth, 0, facing, rpm) || rpm == 0)
            return;
        for (int distance = 1; distance <= PipesConfig.obsidianRange; distance++) {
            if (battery.energy() < ExtractionBattery.COST_PER_ITEM * distance)
                break;
            double spread = distance;
            AABB slab = new AABB(worldPosition.relative(facing, distance)).inflate(
                    facing.getStepX() == 0 ? spread : 0,
                    facing.getStepY() == 0 ? spread : 0,
                    facing.getStepZ() == 0 ? spread : 0);
            if (suck(slab, distance, facing, rpm))
                return;
        }
    }

    private boolean suck(AABB box, int distance, Direction facing, float rpm) {
        long now = level.getGameTime();
        List<ItemEntity> found = level.getEntitiesOfClass(ItemEntity.class, box, entity -> entity.isAlive()
                && !entity.getItem().isEmpty() && !recentlyDropped(entity, now));
        for (ItemEntity entity : found) {
            ItemStack stack = entity.getItem();
            float costPerItem = ExtractionBattery.COST_PER_ITEM * distance;
            int amount = battery.affordable(stack.getCount(), costPerItem);
            if (amount <= 0)
                continue;
            ItemStack taken = stack.split(amount);
            if (stack.isEmpty())
                entity.discard();
            else
                entity.setItem(stack);
            battery.spend(costPerItem * amount);
            transport().insert(new TravellingItem(taken, SpeedRules.extractionSpeed(rpm)), facing, 0f);
            return true;
        }
        return false;
    }

    private static boolean recentlyDropped(ItemEntity entity, long now) {
        if (!entity.getPersistentData().contains(PipeTransport.DROPPED_TAG))
            return false;
        return now - entity.getPersistentData().getLong(PipeTransport.DROPPED_TAG) < IGNORE_DROPPED_TICKS;
    }

    @Override
    protected boolean addWorkTooltip(List<Component> tooltip) {
        float rpm = Math.abs(getSpeed());
        int reach = 0;
        if (rpm > 0)
            for (int d = 1; d <= PipesConfig.obsidianRange; d++)
                if (ExtractionBattery.CAPACITY >= ExtractionBattery.COST_PER_ITEM * d)
                    reach = d;
        PipeGoggles.lang().translate("goggles.vacuum").forGoggles(tooltip);
        PipeGoggles.lang().translate("goggles.vacuum_reach", reach).style(ChatFormatting.AQUA)
                .forGoggles(tooltip, 1);
        return true;
    }
}
