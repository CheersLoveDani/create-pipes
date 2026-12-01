package io.github.cheerslovedani.createpipes.client;

import org.anti_ad.mc.ipn.api.IPNPlayerSideOnly;
import yalter.mousetweaks.api.MouseTweaksDisableWheelTweak;

import java.util.Locale;

import io.github.cheerslovedani.createpipes.logic.FilterMode;
import io.github.cheerslovedani.createpipes.menu.EmeraldPipeMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Nine filters on the vanilla 3x3 background, plus a button that steps through the modes. */
// Ghost slots: inventory sorters and wheel tweaks must leave the filter slots alone.
@IPNPlayerSideOnly
@MouseTweaksDisableWheelTweak
public class EmeraldPipeScreen extends AbstractContainerScreen<EmeraldPipeMenu> {
    private static final ResourceLocation BACKGROUND =
            ResourceLocation.withDefaultNamespace("textures/gui/container/dispenser.png");

    private Button modeButton;
    private FilterMode shownMode;

    public EmeraldPipeScreen(EmeraldPipeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        titleLabelX = (imageWidth - font.width(title)) / 2;
        modeButton = addRenderableWidget(Button.builder(Component.empty(), button -> {
            if (minecraft != null && minecraft.gameMode != null)
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, EmeraldPipeMenu.BUTTON_NEXT_MODE);
        }).bounds(leftPos + 120, topPos + 34, 52, 20).build());
        shownMode = null;
        updateModeButton();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateModeButton();
    }

    private void updateModeButton() {
        FilterMode mode = menu.mode();
        if (mode == shownMode)
            return;
        shownMode = mode;
        String key = "createpipes.gui.mode." + mode.name().toLowerCase(Locale.ROOT);
        modeButton.setMessage(Component.translatable(key));
        modeButton.setTooltip(Tooltip.create(Component.translatable(key + ".description")));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }
}
