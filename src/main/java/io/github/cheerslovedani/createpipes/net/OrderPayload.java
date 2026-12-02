package io.github.cheerslovedani.createpipes.net;

import io.github.cheerslovedani.createpipes.CreatePipes;
import io.github.cheerslovedani.createpipes.logistics.RequestAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client to server, from the request screen: order this many of an item at the request pipe, or
 * with an empty stack just send the stock list again. {@code craft} says whether what is not in
 * stock may be made; without it the order is met from stock or not at all.
 */
public record OrderPayload(BlockPos pos, ItemStack stack, int amount, boolean craft) implements CustomPacketPayload {
    public OrderPayload(BlockPos pos, ItemStack stack, int amount) {
        this(pos, stack, amount, true);
    }

    public static final Type<OrderPayload> TYPE = new Type<>(CreatePipes.asResource("order"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OrderPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, OrderPayload::pos,
            ItemStack.OPTIONAL_STREAM_CODEC, OrderPayload::stack,
            ByteBufCodecs.VAR_INT, OrderPayload::amount,
            ByteBufCodecs.BOOL, OrderPayload::craft,
            OrderPayload::new);

    public static void handle(OrderPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || !RequestAccess.canUse(player, payload.pos))
                return;
            if (payload.stack.isEmpty())
                RequestAccess.sendStock(player, payload.pos, false, null);
            else
                RequestAccess.order(player, payload.pos, payload.stack, payload.amount, payload.craft);
        });
    }

    @Override
    public Type<OrderPayload> type() {
        return TYPE;
    }
}
