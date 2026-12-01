package io.github.cheerslovedani.createpipes.net;

import io.github.cheerslovedani.createpipes.CreatePipes;
import io.github.cheerslovedani.createpipes.menu.GhostFilterMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client to server: put this item into a filter slot of the open pipe screen. Sent when an item
 * is dragged in from a recipe viewer, which has no real stack to click with.
 */
public record GhostSlotPayload(int containerId, int slot, ItemStack stack) implements CustomPacketPayload {
    public static final Type<GhostSlotPayload> TYPE = new Type<>(CreatePipes.asResource("ghost_slot"));
    public static final StreamCodec<RegistryFriendlyByteBuf, GhostSlotPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, GhostSlotPayload::containerId,
            ByteBufCodecs.VAR_INT, GhostSlotPayload::slot,
            ItemStack.OPTIONAL_STREAM_CODEC, GhostSlotPayload::stack,
            GhostSlotPayload::new);

    public static void handle(GhostSlotPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player().containerMenu instanceof GhostFilterMenu menu
                    && menu.containerId == payload.containerId && menu.stillValid(context.player()))
                menu.setGhost(payload.slot, payload.stack);
        });
    }

    @Override
    public Type<GhostSlotPayload> type() {
        return TYPE;
    }
}
