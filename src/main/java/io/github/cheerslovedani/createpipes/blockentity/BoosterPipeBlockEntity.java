package io.github.cheerslovedani.createpipes.blockentity;

import java.util.List;

import javax.annotation.Nullable;

import io.github.cheerslovedani.createpipes.block.BoosterPipeBlock;
import io.github.cheerslovedani.createpipes.block.ExtractionTier;
import io.github.cheerslovedani.createpipes.block.UpgradablePipeBlock;
import io.github.cheerslovedani.createpipes.config.PipesConfig;
import io.github.cheerslovedani.createpipes.logic.SpeedRules;
import io.github.cheerslovedani.createpipes.pipe.TravellingItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Booster pipe: while its shaft turns, every item that enters is thrown the way it turns, at a
 * speed set by how fast it turns. Items that arrive against the throw are sent back. Its tier
 * sets the slowest rotation it works at and the fastest it gains from.
 */
public class BoosterPipeBlockEntity extends KineticPipeBlockEntity {
    public BoosterPipeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public ExtractionTier tier() {
        BlockState state = getBlockState();
        return state.hasProperty(UpgradablePipeBlock.TIER) ? state.getValue(UpgradablePipeBlock.TIER)
                : ExtractionTier.BASIC;
    }

    /** Blocks per tick items are thrown at; 0 when the shaft is too slow for this tier, or still. */
    public float boostSpeed() {
        ExtractionTier tier = tier();
        return SpeedRules.boostSpeed(getSpeed(), tier.minRpm(), tier.maxRpm());
    }

    /** The way items are thrown right now, or null when the booster is not working. */
    @Nullable
    public Direction throwDirection() {
        return boostSpeed() == 0 ? null : BoosterPipeBlock.throwDirection(getBlockState(), getSpeed());
    }

    /** Never slower than the item already was. */
    @Override
    public float entrySpeed(TravellingItem item, float speed) {
        return Math.max(speed, boostSpeed());
    }

    @Override
    public int filterOutputs(TravellingItem item, int candidates, int inventories) {
        // A precision booster speeds items up whichever way they pass.
        if (tier() == ExtractionTier.PRECISION)
            return candidates;
        // Entered through the side the booster throws towards: no way forward, so it turns back.
        return item.input == throwDirection() ? 0 : candidates;
    }

    @Override
    public float calculateStressApplied() {
        float impact = (float) (tier().stress() * PipesConfig.extractionStress);
        lastStressApplied = impact;
        return impact;
    }

    @Override
    protected boolean addWorkTooltip(List<Component> tooltip) {
        float rpm = Math.abs(getSpeed());
        if (rpm == 0)
            return false;
        ExtractionTier tier = tier();
        PipeGoggles.lang().translate("goggles.booster").forGoggles(tooltip);
        Direction direction = throwDirection();
        if (direction == null) {
            PipeGoggles.lang().translate("goggles.too_slow", tier.minRpm())
                    .style(ChatFormatting.RED).forGoggles(tooltip, 1);
            return true;
        }
        if (tier == ExtractionTier.PRECISION) {
            PipeGoggles.lang().translate("goggles.booster_network", String.format("%.1f", boostSpeed() * 20f))
                    .style(ChatFormatting.AQUA).forGoggles(tooltip, 1);
            return true;
        }
        PipeGoggles.lang()
                .translate("goggles.booster_throw", Component.translatable("createpipes.gui.side." + direction.getName()),
                        String.format("%.1f", boostSpeed() * 20f))
                .style(ChatFormatting.AQUA).forGoggles(tooltip, 1);
        if (rpm > tier.maxRpm())
            PipeGoggles.lang().translate("goggles.at_limit", tier.maxRpm())
                    .style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        return true;
    }
}
