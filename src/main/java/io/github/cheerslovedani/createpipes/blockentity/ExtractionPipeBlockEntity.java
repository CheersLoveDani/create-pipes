package io.github.cheerslovedani.createpipes.blockentity;

import java.util.List;

import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.config.PipesConfig;
import io.github.cheerslovedani.createpipes.logic.ExtractionBattery;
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
 * Wooden and emerald pipes: pull items out of the inventory at their working end. Rotation speed
 * sets both how many items come out per pull and how fast they leave.
 */
public class ExtractionPipeBlockEntity extends KineticPipeBlockEntity {
    public static final int FILTER_SLOTS = 9;

    private final ItemStackHandler filters = new ItemStackHandler(FILTER_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }
    };
    private FilterMode mode = FilterMode.WHITELIST;
    private int roundRobinSlot;

    public ExtractionPipeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public boolean hasFilter() {
        return pipeType() == PipeType.EMERALD;
    }

    public ItemStackHandler filters() {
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
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide)
            return;
        float rpm = Math.abs(getSpeed());
        if (rpm == 0)
            return;
        battery.charge(rpm, PipesConfig.energyPerRpm);
        if (!battery.ready() || !transport().canAccept())
            return;
        Direction facing = facing();
        // Pull only when there is an inventory in front and somewhere behind for the items to go.
        if (!ItemPipeBlock.isConnected(getBlockState(), facing)
                || !ItemPipeBlock.isConnected(getBlockState(), facing.getOpposite())
                || level.getBlockEntity(worldPosition.relative(facing)) instanceof PipeHost) {
            battery.onNothingFound();
            return;
        }
        IItemHandler source = transport().inventory(facing);
        if (source == null || !pull(source, facing, rpm))
            battery.onNothingFound();
    }

    /** @return false if the inventory holds nothing this pipe may take */
    private boolean pull(IItemHandler source, Direction facing, float rpm) {
        boolean roundRobin = hasFilter() && mode == FilterMode.ROUND_ROBIN;
        ItemStack wanted = ItemStack.EMPTY;
        if (roundRobin) {
            roundRobinSlot = nextFilterSlot(roundRobinSlot);
            if (roundRobinSlot < 0) {
                roundRobinSlot = 0;
                return false;
            }
            wanted = filters.getStackInSlot(roundRobinSlot);
        }
        for (int slot = 0; slot < source.getSlots(); slot++) {
            ItemStack available = source.extractItem(slot, 64, true);
            if (available.isEmpty())
                continue;
            if (roundRobin ? !ItemStack.isSameItem(available, wanted) : !passesFilter(available))
                continue;
            int amount = battery.itemsToPull(roundRobin ? 1 : available.getCount());
            if (amount <= 0)
                return true; // something to take, but not enough energy yet
            ItemStack taken = source.extractItem(slot, amount, false);
            if (taken.isEmpty())
                continue;
            battery.onPulled();
            if (roundRobin)
                roundRobinSlot = (roundRobinSlot + 1) % FILTER_SLOTS;
            transport().insert(new TravellingItem(taken, SpeedRules.extractionSpeed(rpm)), facing, 0f);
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
        boolean listed = false;
        for (int i = 0; i < FILTER_SLOTS && !listed; i++)
            listed = ItemStack.isSameItem(filters.getStackInSlot(i), stack);
        return (mode == FilterMode.BLACKLIST) != listed;
    }

    @Override
    protected boolean addWorkTooltip(List<Component> tooltip) {
        float rpm = Math.abs(getSpeed());
        float itemsPerSecond = rpm * PipesConfig.energyPerRpm * 20f / ExtractionBattery.COST_PER_ITEM;
        PipeGoggles.lang().translate("goggles.extraction").forGoggles(tooltip);
        PipeGoggles.lang().translate("goggles.extraction_rate", String.format("%.1f", itemsPerSecond))
                .style(ChatFormatting.AQUA).forGoggles(tooltip, 1);
        PipeGoggles.lang()
                .translate("goggles.launch_speed", String.format("%.1f", SpeedRules.extractionSpeed(rpm) * 20f))
                .style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (hasFilter() && !clientPacket) {
            tag.put("Filters", filters.serializeNBT(registries));
            tag.putByte("Mode", (byte) mode.ordinal());
            tag.putByte("RoundRobin", (byte) roundRobinSlot);
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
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
