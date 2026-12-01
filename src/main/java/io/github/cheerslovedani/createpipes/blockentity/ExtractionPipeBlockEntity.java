package io.github.cheerslovedani.createpipes.blockentity;

import java.util.List;

import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;

import io.github.cheerslovedani.createpipes.block.ExtractionPipeBlock;
import io.github.cheerslovedani.createpipes.block.ExtractionTier;
import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.config.PipesConfig;
import io.github.cheerslovedani.createpipes.logic.ExtractionRate;
import io.github.cheerslovedani.createpipes.logic.FilterMode;
import io.github.cheerslovedani.createpipes.logic.SpeedRules;
import io.github.cheerslovedani.createpipes.menu.EmeraldPipeMenu;
import io.github.cheerslovedani.createpipes.pipe.PipeHost;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import io.github.cheerslovedani.createpipes.pipe.TravellingItem;
import io.github.cheerslovedani.createpipes.registry.ModMenus;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import com.simibubi.create.content.equipment.clipboard.ClipboardCloneable;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Wooden and emerald pipes: pull items out of the inventory at their working end. Rotation
 * switches them on and the {@link ExtractionTier} sets how many items come out. They always leave at the same slow
 * speed; a booster pipe is what makes them fast.
 */
public class ExtractionPipeBlockEntity extends KineticPipeBlockEntity implements ClipboardCloneable {
    public static final int FILTER_SLOTS = 9;

    private final PipeFilters filters = new PipeFilters(FILTER_SLOTS, this::setChanged);
    private FilterMode mode = FilterMode.WHITELIST;
    private int roundRobinSlot;
    private final ExtractionRate rate = new ExtractionRate();
    /** The multiplier chosen on a precision pipe. Other tiers ignore it. */
    private ScrollValueBehaviour multiplier;

    public ExtractionPipeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public boolean hasFilter() {
        return pipeType() == PipeType.EMERALD;
    }

    public PipeFilters filters() {
        return filters;
    }

    public FilterMode mode() {
        return mode;
    }

    public void setMode(FilterMode mode) {
        this.mode = mode;
        setChanged();
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        multiplier = new ScrollValueBehaviour(Component.translatable("createpipes.gui.multiplier"), this,
                new PipeValueBox());
        multiplier.between(1, ExtractionTier.PRECISION.multiplier());
        multiplier.value = ExtractionTier.PRECISION.multiplier();
        multiplier.withFormatter(value -> "x" + value);
        multiplier.onlyActiveWhen(() -> tier().isAdjustable());
        multiplier.withCallback(value -> refreshStress());
        behaviours.add(multiplier);
    }

    public ExtractionTier tier() {
        BlockState state = getBlockState();
        return state.hasProperty(ExtractionPipeBlock.TIER) ? state.getValue(ExtractionPipeBlock.TIER)
                : ExtractionTier.BASIC;
    }

    /** The multiplier in effect: fixed by the tier, or chosen on a precision pipe. */
    public int multiplier() {
        ExtractionTier tier = tier();
        return tier.isAdjustable() && multiplier != null ? multiplier.getValue() : tier.multiplier();
    }

    public void setMultiplier(int value) {
        multiplier.setValue(value);
    }

    public float itemsPerSecond() {
        ExtractionTier tier = tier();
        return ExtractionRate.itemsPerSecond(getSpeed(), tier.minRpm(), tier.itemsPerSecond() * multiplier());
    }

    /** Stress grows with the tier, and on a precision pipe with the chosen multiplier. */
    @Override
    public float calculateStressApplied() {
        ExtractionTier tier = tier();
        float impact = (float) (tier.stress() * multiplier() / tier.multiplier() * PipesConfig.extractionStress);
        lastStressApplied = impact;
        return impact;
    }

    private void refreshStress() {
        if (level != null && !level.isClientSide && hasNetwork())
            getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide)
            return;
        float perSecond = itemsPerSecond();
        if (perSecond <= 0)
            return;
        rate.tick(perSecond);
        if (!rate.ready())
            return;
        Direction facing = facing();
        // Pull whenever there is an inventory in front. With nothing behind, the items simply
        // come out of the open end.
        if (!transport().canAccept()
                || !ItemPipeBlock.isConnected(getBlockState(), facing)
                || level.getBlockEntity(worldPosition.relative(facing)) instanceof PipeHost) {
            rate.onNothingFound();
            return;
        }
        IItemHandler source = transport().inventory(facing);
        if (source == null || !pull(source, facing))
            rate.onNothingFound();
    }

    /** @return false if the inventory holds nothing this pipe may take */
    private boolean pull(IItemHandler source, Direction facing) {
        boolean roundRobin = hasFilter() && mode == FilterMode.ROUND_ROBIN;
        if (roundRobin) {
            roundRobinSlot = nextFilterSlot(roundRobinSlot);
            if (roundRobinSlot < 0) {
                roundRobinSlot = 0;
                return false;
            }
        }
        for (int slot = 0; slot < source.getSlots(); slot++) {
            ItemStack available = source.extractItem(slot, 64, true);
            if (available.isEmpty())
                continue;
            if (roundRobin ? !filters.matches(roundRobinSlot, available, level) : !passesFilter(available))
                continue;
            int amount = rate.itemsToPull(roundRobin ? 1 : available.getCount());
            if (amount <= 0)
                return true;
            ItemStack taken = source.extractItem(slot, amount, false);
            if (taken.isEmpty())
                continue;
            rate.onPulled(taken.getCount());
            if (roundRobin)
                roundRobinSlot = (roundRobinSlot + 1) % FILTER_SLOTS;
            transport().insert(new TravellingItem(taken, SpeedRules.EXTRACTION_SPEED), facing, 0f);
            return true;
        }
        if (roundRobin) // none of this item left: move on to the next filter
            roundRobinSlot = (roundRobinSlot + 1) % FILTER_SLOTS;
        return false;
    }

    /** First non-empty filter slot at or after {@code from}, wrapping round; -1 if all are empty. */
    private int nextFilterSlot(int from) {
        for (int i = 0; i < FILTER_SLOTS; i++) {
            int slot = (from + i) % FILTER_SLOTS;
            if (!filters.getStackInSlot(slot).isEmpty())
                return slot;
        }
        return -1;
    }

    private boolean passesFilter(ItemStack stack) {
        if (!hasFilter())
            return true;
        boolean listed = filters.anyMatches(0, FILTER_SLOTS, stack, level);
        return (mode == FilterMode.BLACKLIST) != listed;
    }

    @Override
    protected boolean addWorkTooltip(List<Component> tooltip) {
        float rpm = Math.abs(getSpeed());
        ExtractionTier tier = tier();
        PipeGoggles.lang().translate("goggles.extraction").forGoggles(tooltip);
        if (rpm > 0 && rpm < tier.minRpm()) {
            PipeGoggles.lang().translate("goggles.too_slow", tier.minRpm())
                    .style(ChatFormatting.RED).forGoggles(tooltip, 1);
            return true;
        }
        PipeGoggles.lang().translate("goggles.extraction_rate", String.format("%.1f", itemsPerSecond()))
                .style(ChatFormatting.AQUA).forGoggles(tooltip, 1);
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (!clientPacket)
            tag.putFloat("Earned", rate.earned());
        if (hasFilter() && !clientPacket) {
            tag.put("Filters", filters.serializeNBT(registries));
            tag.putByte("Mode", (byte) mode.ordinal());
            tag.putByte("RoundRobin", (byte) roundRobinSlot);
        }
    }

    /** What a schematic keeps: the filter and its mode, never the items inside. */
    @Override
    public void writeSafe(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeSafe(tag, registries);
        if (hasFilter()) {
            tag.put("Filters", filters.serializeNBT(registries));
            tag.putByte("Mode", (byte) mode.ordinal());
        }
    }

    // ------------------------------------------------------------------ clipboard

    @Override
    public String getClipboardKey() {
        return "CreatePipesEmeraldFilters";
    }

    @Override
    public boolean writeToClipboard(HolderLookup.Provider registries, CompoundTag tag, Direction side) {
        if (!hasFilter())
            return false;
        tag.put("Filters", filters.serializeNBT(registries));
        tag.putByte("Mode", (byte) mode.ordinal());
        return true;
    }

    @Override
    public boolean readFromClipboard(HolderLookup.Provider registries, CompoundTag tag, Player player, Direction side,
                                     boolean simulate) {
        if (!hasFilter() || !tag.contains("Filters"))
            return false;
        if (simulate)
            return true;
        filters.deserializeNBT(registries, tag.getCompound("Filters"));
        mode = FilterMode.byId(tag.getByte("Mode"));
        setChanged();
        sendData();
        return true;
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (!clientPacket)
            rate.setEarned(tag.getFloat("Earned"));
        if (hasFilter() && !clientPacket) {
            if (tag.contains("Filters"))
                filters.deserializeNBT(registries, tag.getCompound("Filters"));
            mode = FilterMode.byId(tag.getByte("Mode"));
            roundRobinSlot = Math.floorMod(tag.getByte("RoundRobin"), FILTER_SLOTS);
        }
    }

    /** Only emerald pipes have a screen; the block checks {@link #hasFilter()} before opening it. */
    public MenuProvider menuProvider() {
        return new MenuProvider() {
            @Override
            public Component getDisplayName() {
                return getBlockState().getBlock().getName();
            }

            @Override
            public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
                return new EmeraldPipeMenu(ModMenus.EMERALD_PIPE.get(), id, inventory,
                        ExtractionPipeBlockEntity.this);
            }
        };
    }
}
