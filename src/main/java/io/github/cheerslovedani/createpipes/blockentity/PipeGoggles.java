package io.github.cheerslovedani.createpipes.blockentity;

import java.util.List;

import io.github.cheerslovedani.createpipes.CreatePipes;
import io.github.cheerslovedani.createpipes.pipe.PipeTransport;
import io.github.cheerslovedani.createpipes.pipe.TravellingItem;
import net.createmod.catnip.lang.LangBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Lines pipes add to the Engineer's Goggles overlay. */
public final class PipeGoggles {
    private PipeGoggles() {
    }

    public static LangBuilder lang() {
        return new LangBuilder(CreatePipes.ID);
    }

    /** "Pipe contents" header plus stack count and the speed of the fastest item. */
    public static boolean addContents(List<Component> tooltip, PipeTransport transport) {
        if (transport.isEmpty())
            return false;
        int items = 0;
        float fastest = 0;
        for (TravellingItem item : transport.items()) {
            items += item.stack.getCount();
            fastest = Math.max(fastest, item.speed);
        }
        lang().translate("goggles.pipe_contents").forGoggles(tooltip);
        lang().translate("goggles.items", items).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        lang().translate("goggles.speed", String.format("%.1f", fastest * 20)).style(ChatFormatting.GRAY)
                .forGoggles(tooltip, 1);
        return true;
    }
}
