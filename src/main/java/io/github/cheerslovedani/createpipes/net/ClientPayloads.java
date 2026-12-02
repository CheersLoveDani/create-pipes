package io.github.cheerslovedani.createpipes.net;

import io.github.cheerslovedani.createpipes.pipe.PipeHost;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client-side packet handling. Only ever loaded on a client. */
public final class ClientPayloads {
    private ClientPayloads() {
    }

    public static void handle(StockPayload payload, IPayloadContext context) {
        io.github.cheerslovedani.createpipes.client.RequestScreen.receive(payload);
    }

    public static void handle(PipeItemsPayload payload, IPayloadContext context) {
        Level level = Minecraft.getInstance().level;
        if (level == null)
            return;
        for (PipeItemsPayload.Entry entry : payload.entries()) {
            if (level.isLoaded(entry.pos()) && level.getBlockEntity(entry.pos()) instanceof PipeHost host)
                host.transport().clientAdd(entry.toItem());
        }
    }
}
