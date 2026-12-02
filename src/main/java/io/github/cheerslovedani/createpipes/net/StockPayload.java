package io.github.cheerslovedani.createpipes.net;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import io.github.cheerslovedani.createpipes.CreatePipes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/**
 * Server to client: what the network behind a request pipe has and can make.
 *
 * @param open    open the request screen if it is not open yet
 * @param message what came of the last order, if this answers one
 */
public record StockPayload(BlockPos pos, boolean open, List<Entry> entries, Optional<Component> message)
        implements CustomPacketPayload {
    public static final Type<StockPayload> TYPE = new Type<>(CreatePipes.asResource("stock"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StockPayload> STREAM_CODEC =
            StreamCodec.of(StockPayload::write, StockPayload::read);
    private static final int MAX_ENTRIES = 4096;

    /** One kind of item: how many are in stock, and whether a crafting pipe makes it. */
    public record Entry(ItemStack stack, int count, boolean craftable) {
    }

    private static void write(RegistryFriendlyByteBuf buf, StockPayload payload) {
        buf.writeBlockPos(payload.pos);
        buf.writeBoolean(payload.open);
        int size = Math.min(payload.entries.size(), MAX_ENTRIES);
        buf.writeVarInt(size);
        for (int i = 0; i < size; i++) {
            Entry entry = payload.entries.get(i);
            ItemStack.STREAM_CODEC.encode(buf, entry.stack);
            buf.writeVarInt(entry.count);
            buf.writeBoolean(entry.craftable);
        }
        buf.writeBoolean(payload.message.isPresent());
        if (payload.message.isPresent())
            ComponentSerialization.STREAM_CODEC.encode(buf, payload.message.get());
    }

    private static StockPayload read(RegistryFriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        boolean open = buf.readBoolean();
        int size = Math.min(buf.readVarInt(), MAX_ENTRIES);
        List<Entry> entries = new ArrayList<>(size);
        for (int i = 0; i < size; i++)
            entries.add(new Entry(ItemStack.STREAM_CODEC.decode(buf), buf.readVarInt(), buf.readBoolean()));
        Optional<Component> message = buf.readBoolean()
                ? Optional.of(ComponentSerialization.STREAM_CODEC.decode(buf)) : Optional.empty();
        return new StockPayload(pos, open, entries, message);
    }

    @Override
    public Type<StockPayload> type() {
        return TYPE;
    }
}
