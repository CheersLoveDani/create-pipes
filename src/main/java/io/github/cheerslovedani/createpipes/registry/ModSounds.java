package io.github.cheerslovedani.createpipes.registry;

import io.github.cheerslovedani.createpipes.CreatePipes;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The mod's sounds. They play vanilla sounds (see {@code sounds.json}) under names of their own,
 * so that subtitles say what happened to a pipe and not what the borrowed sound was recorded for.
 */
public final class ModSounds {
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, CreatePipes.ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> TELEPORT = add("teleport");
    public static final DeferredHolder<SoundEvent, SoundEvent> COVER_FIT = add("cover_fit");
    public static final DeferredHolder<SoundEvent, SoundEvent> COVER_TAKE = add("cover_take");

    private ModSounds() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> add(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(CreatePipes.asResource(name)));
    }

    public static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
    }
}
