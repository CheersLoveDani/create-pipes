package io.github.cheerslovedani.createpipes.registry;

import java.util.function.BiConsumer;

import io.github.cheerslovedani.createpipes.CreatePipes;
import io.github.cheerslovedani.createpipes.ponder.PipesPonderPlugin;
import net.createmod.ponder.foundation.PonderIndex;

/** Data generation only: runs the Ponder scenes once to collect their English text. */
final class PonderText {
    private PonderText() {
    }

    static void provide(BiConsumer<String, String> consumer) {
        PonderIndex.addPlugin(new PipesPonderPlugin());
        PonderIndex.getLangAccess().provideLang(CreatePipes.ID, consumer);
    }
}
