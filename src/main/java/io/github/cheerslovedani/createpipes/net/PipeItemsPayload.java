package io.github.cheerslovedani.createpipes.net;

import java.util.ArrayList;
import java.util.List;

import io.github.cheerslovedani.createpipes.CreatePipes;
import io.github.cheerslovedani.createpipes.pipe.TravellingItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/** Server to client: items that entered pipes in one chunk during one tick. */
public record PipeItemsPayload(List<Entry> entries) implements CustomPacketPayload {
    public static final Type<PipeItemsPayload> TYPE = new Type<>(CreatePipes.asResource("pipe_items"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PipeItemsPayload> STREAM_CODEC =
            StreamCodec.of(PipeItemsPayload::write, PipeItemsPayload::read);

    /**
     * An immutable copy of a {@link TravellingItem}. The live object must never be put in a packet:
     * packets are encoded later on the network thread, and in single player the very same object
     * would be handed to the client.
     */
    public record Entry(BlockPos pos, ItemStack stack, byte colour, float speed, float progress, byte input,
                        byte output) {
        public static Entry of(BlockPos pos, TravellingItem item) {
            return new Entry(pos.immutable(), item.stack.copy(), item.colour, item.speed, item.progress,
                    (byte) item.input.get3DDataValue(),
                    (byte) (item.output == null ? -1 : item.output.get3DDataValue()));
        }

        public TravellingItem toItem() {
            TravellingItem item = new TravellingItem(stack.copy(), speed);
            item.colour = colour;
            item.progress = progress;
            item.centreDone = progress >= 0.5f; // it appeared at the centre
            item.input = TravellingItem.side(input, net.minecraft.core.Direction.NORTH);
            item.output = TravellingItem.side(output, null);
            return item;
        }
    }

    private static void write(RegistryFriendlyByteBuf buf, PipeItemsPayload payload) {
        buf.writeVarInt(payload.entries.size());
        for (Entry entry : payload.entries) {
            buf.writeBlockPos(entry.pos);
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, entry.stack);
            buf.writeByte(entry.colour);
            buf.writeFloat(entry.speed);
            buf.writeFloat(entry.progress);
            buf.writeByte(entry.input);
            buf.writeByte(entry.output);
        }
    }

    private static PipeItemsPayload read(RegistryFriendlyByteBuf buf) {
        int size = buf.readVarInt();
        List<Entry> entries = new ArrayList<>(Math.min(size, 256));
        for (int i = 0; i < size; i++)
            entries.add(new Entry(buf.readBlockPos(), ItemStack.OPTIONAL_STREAM_CODEC.decode(buf), buf.readByte(),
                    buf.readFloat(), buf.readFloat(), buf.readByte(), buf.readByte()));
        return new PipeItemsPayload(entries);
    }

    @Override
    public Type<PipeItemsPayload> type() {
        return TYPE;
    }
}
