package io.github.cheerslovedani.createpipes.blockentity;

import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;

import io.github.cheerslovedani.createpipes.config.PipesConfig;
import io.github.cheerslovedani.createpipes.pipe.PipeHost;
import io.github.cheerslovedani.createpipes.pipe.TravellingItem;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.Level;

/** What Create's sensors see of a pipe. Shared by plain and kinetic pipes. */
public final class PipeCreateCompat {
    private PipeCreateCompat() {
    }

    /**
     * Shows the items in the pipe to anything that looks at "transported items" (Smart Observers,
     * Display Links). It is read-only: whatever the caller wants done to the items is ignored, so
     * a fan blowing over a pipe does not wash or smelt what is inside.
     */
    public static <T extends SmartBlockEntity & PipeHost> TransportedItemStackHandlerBehaviour items(T pipe) {
        return new TransportedItemStackHandlerBehaviour(pipe, (maxDistanceFromCentre, function) -> {
            Level level = pipe.getLevel();
            if (level == null || level.isClientSide)
                return;
            for (TravellingItem item : pipe.transport().items().toArray(TravellingItem[]::new))
                if (!item.stack.isEmpty() && Math.abs(item.progress - 0.5f) <= maxDistanceFromCentre)
                    function.apply(new TransportedItemStack(item.stack.copy()));
        });
    }

    /** Threshold Switch: stacks inside. */
    public static int stacks(PipeHost pipe) {
        return pipe.transport().items().size();
    }

    public static int maxStacks() {
        return PipesConfig.maxStacksPerPipe;
    }

    public static MutableComponent formatStacks(int value) {
        return Component.translatable("createpipes.gui.threshold_stacks", value);
    }
}
