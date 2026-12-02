package io.github.cheerslovedani.createpipes.blockentity;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import javax.annotation.Nullable;

import io.github.cheerslovedani.createpipes.logistics.PipeRoutes;
import io.github.cheerslovedani.createpipes.logistics.TeleportLinks;
import io.github.cheerslovedani.createpipes.menu.TeleportPipeMenu;
import io.github.cheerslovedani.createpipes.pipe.TravellingItem;
import io.github.cheerslovedani.createpipes.registry.ModMenus;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import io.github.cheerslovedani.createpipes.registry.ModSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A pipe whose items come out of another teleport pipe on the same channel, however far away and
 * in whatever dimension, as long as that pipe is loaded. With no pipe to send to, items wait at
 * the centre until there is one.
 *
 * <p>A channel belongs to whoever placed the pipe unless it is made public, so two players can use
 * the same number without their lines meeting.
 */
public class TeleportPipeBlockEntity extends PipeBlockEntity implements MenuProvider {
    public static final int MAX_CHANNEL = 9999;

    public enum Mode {
        BOTH, SEND, RECEIVE;

        public boolean sends() {
            return this != RECEIVE;
        }

        public boolean receives() {
            return this != SEND;
        }

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static Mode byId(int id) {
            return values()[Math.floorMod(id, values().length)];
        }
    }

    private int channel;
    private Mode mode = Mode.BOTH;
    @Nullable
    private UUID owner;
    private String ownerName = "";
    private boolean open;
    /** The key this pipe is listed under, or null while it is not listed. */
    @Nullable
    private TeleportLinks.Key listed;
    /** How many pipes this one can send to, for the client and the screen. */
    private int receivers;
    private int next;
    private long effectsAt;

    public TeleportPipeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    // ------------------------------------------------------------------ settings

    public int channel() {
        return channel;
    }

    public Mode mode() {
        return mode;
    }

    /** Whether everyone's public pipes on this channel are linked, instead of only the owner's. */
    public boolean isPublic() {
        return open || owner == null;
    }

    public String ownerName() {
        return ownerName;
    }

    public int receivers() {
        return receivers;
    }

    public TeleportLinks.Key key() {
        return new TeleportLinks.Key(isPublic() ? null : owner, channel);
    }

    /** Only the owner changes a pipe that has one; operators and creative players may too. */
    public boolean mayEdit(Player player) {
        return owner == null || owner.equals(player.getUUID()) || player.hasPermissions(2) || player.isCreative();
    }

    public void setOwner(Player player) {
        relink(() -> {
            owner = player.getUUID();
            ownerName = player.getGameProfile().getName();
        });
    }

    public void setChannel(int value) {
        relink(() -> channel = Math.max(0, Math.min(value, MAX_CHANNEL)));
    }

    public void setMode(Mode value) {
        if (value == mode)
            return;
        mode = value;
        setChanged();
        if (listed != null)
            TeleportLinks.changed(listed);
        sendData();
    }

    public void setPublic(boolean value) {
        relink(() -> open = value);
    }

    /** Changes something a channel depends on: off the old channel, on to the new one. */
    private void relink(Runnable change) {
        unlist();
        change.run();
        setChanged();
        list();
        sendData();
    }

    private void list() {
        if (level == null || level.isClientSide || isRemoved())
            return;
        listed = key();
        TeleportLinks.add(this, listed);
    }

    private void unlist() {
        if (listed == null)
            return;
        TeleportLinks.Key key = listed;
        listed = null;
        TeleportLinks.remove(this, key);
    }

    /** Called when any pipe joins or leaves this pipe's channel. */
    public void linksChanged() {
        int count = TeleportLinks.receivers(this).size();
        if (count != receivers) {
            receivers = count;
            sendData();
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        list();
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        unlist();
    }

    /** Runs when the pipe is broken and when its chunk is unloaded. */
    @Override
    public void invalidate() {
        super.invalidate();
        unlist();
    }

    // ------------------------------------------------------------------ sending

    @Override
    public Centre atCentre(TravellingItem item) {
        if (level == null)
            return Centre.PASS;
        if (level.isClientSide) {
            // A guess at what the server does; it corrects the picture with its next message.
            if (item.output != null)
                return Centre.PASS;
            return receivers > 0 ? Centre.TAKEN : Centre.HOLD;
        }
        TeleportPipeBlockEntity target;
        if (item.destination != null) {
            BlockPos jump = PipeRoutes.jump(level, worldPosition, item.destination);
            if (jump == null)
                return Centre.PASS; // the way on is through a side
            target = level.isLoaded(jump) && level.getBlockEntity(jump) instanceof TeleportPipeBlockEntity pipe
                    ? pipe : null;
        } else {
            if (!mode.sends())
                return Centre.PASS;
            target = nextReceiver();
        }
        if (target == null || !target.transport().canAccept())
            return Centre.HOLD;
        target.transport().insertAtCentre(item);
        effects();
        target.effects();
        return Centre.TAKEN;
    }

    @Override
    public boolean takesAtCentre(TravellingItem item) {
        return item.destination == null && mode.sends();
    }

    /** The receivers in turn, skipping any that are full. */
    @Nullable
    private TeleportPipeBlockEntity nextReceiver() {
        List<TeleportPipeBlockEntity> found = TeleportLinks.receivers(this);
        for (int i = 0; i < found.size(); i++) {
            TeleportPipeBlockEntity pipe = found.get(Math.floorMod(next + i, found.size()));
            if (pipe.transport().canAccept()) {
                next = Math.floorMod(next + i + 1, found.size());
                return pipe;
            }
        }
        return null;
    }

    /** A puff and a faint sound, at most twice a second however many items pass. */
    private void effects() {
        if (!(level instanceof ServerLevel server) || server.getGameTime() < effectsAt)
            return;
        effectsAt = server.getGameTime() + 10;
        double x = worldPosition.getX() + 0.5;
        double y = worldPosition.getY() + 0.5;
        double z = worldPosition.getZ() + 0.5;
        server.sendParticles(ParticleTypes.PORTAL, x, y, z, 8, 0.12, 0.12, 0.12, 0.35);
        server.playSound(null, x, y, z, ModSounds.TELEPORT.get(), SoundSource.BLOCKS, 0.12f, 1.7f);
    }

    // ------------------------------------------------------------------ goggles

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        PipeGoggles.lang().translate("goggles.teleport").forGoggles(tooltip);
        PipeGoggles.lang().translate("goggles.teleport.channel", channel)
                .style(ChatFormatting.AQUA).forGoggles(tooltip, 1);
        PipeGoggles.lang().translate(isPublic() ? "goggles.teleport.public" : "goggles.teleport.private", ownerName)
                .style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        PipeGoggles.lang().translate(receivers > 0 || !mode.sends() ? "goggles.teleport.linked" : "goggles.teleport.alone",
                receivers).style(receivers > 0 || !mode.sends() ? ChatFormatting.GREEN : ChatFormatting.RED)
                .forGoggles(tooltip, 1);
        return true;
    }

    // ------------------------------------------------------------------ saving

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        writeSettings(tag, true);
        if (clientPacket)
            tag.putInt("Receivers", receivers);
    }

    private void writeSettings(CompoundTag tag, boolean withOwner) {
        tag.putInt("Channel", channel);
        tag.putByte("Mode", (byte) mode.ordinal());
        tag.putBoolean("Public", open);
        if (owner != null && withOwner) {
            tag.putUUID("Owner", owner);
            tag.putString("OwnerName", ownerName);
        }
    }

    /**
     * What a schematic keeps: the settings, never the items and never the owner. A printed pipe
     * with the owner in it would be on that player's private channel, whoever printed it.
     */
    @Override
    public void writeSafe(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeSafe(tag, registries);
        writeSettings(tag, false);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        unlist();
        channel = Math.max(0, Math.min(tag.getInt("Channel"), MAX_CHANNEL));
        mode = Mode.byId(tag.getByte("Mode"));
        open = tag.getBoolean("Public");
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        ownerName = tag.getString("OwnerName");
        if (clientPacket)
            receivers = tag.getInt("Receivers");
        list(); // does nothing before the pipe is in a level; onLoad lists it then
    }

    // ------------------------------------------------------------------ menu

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new TeleportPipeMenu(ModMenus.TELEPORT_PIPE.get(), id, inventory, this);
    }
}
