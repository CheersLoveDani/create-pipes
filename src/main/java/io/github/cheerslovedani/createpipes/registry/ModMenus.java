package io.github.cheerslovedani.createpipes.registry;

import com.simibubi.create.foundation.data.CreateRegistrate;
import com.tterrag.registrate.util.entry.MenuEntry;

import io.github.cheerslovedani.createpipes.CreatePipes;
import io.github.cheerslovedani.createpipes.client.DiamondPipeScreen;
import io.github.cheerslovedani.createpipes.client.EmeraldPipeScreen;
import io.github.cheerslovedani.createpipes.menu.DiamondPipeMenu;
import io.github.cheerslovedani.createpipes.menu.EmeraldPipeMenu;
import io.github.cheerslovedani.createpipes.menu.LogisticsPipeMenu;

public final class ModMenus {
    private static final CreateRegistrate REGISTRATE = CreatePipes.registrate();

    public static final MenuEntry<DiamondPipeMenu> DIAMOND_PIPE = REGISTRATE
            .menu("diamond_pipe", DiamondPipeMenu::new, () -> DiamondPipeScreen::new)
            .register();

    public static final MenuEntry<EmeraldPipeMenu> EMERALD_PIPE = REGISTRATE
            .menu("emerald_pipe", EmeraldPipeMenu::new, () -> EmeraldPipeScreen::new)
            .register();

    public static final MenuEntry<LogisticsPipeMenu> LOGISTICS_PIPE = REGISTRATE
            .menu("logistics_pipe", LogisticsPipeMenu::new,
                    () -> io.github.cheerslovedani.createpipes.client.LogisticsPipeScreen::new)
            .register();

    public static final MenuEntry<io.github.cheerslovedani.createpipes.menu.TeleportPipeMenu> TELEPORT_PIPE = REGISTRATE
            .menu("teleport_pipe", io.github.cheerslovedani.createpipes.menu.TeleportPipeMenu::new,
                    () -> io.github.cheerslovedani.createpipes.client.TeleportPipeScreen::new)
            .register();

    public static final MenuEntry<io.github.cheerslovedani.createpipes.menu.GatePipeMenu> GATE_PIPE = REGISTRATE
            .menu("gate_pipe", io.github.cheerslovedani.createpipes.menu.GatePipeMenu::new, () -> io.github.cheerslovedani.createpipes.client.GatePipeScreen::new)
            .register();

    private ModMenus() {
    }

    public static void register() {
        // Loads the class.
    }
}
