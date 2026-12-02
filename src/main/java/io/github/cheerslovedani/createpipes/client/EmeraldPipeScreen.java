package io.github.cheerslovedani.createpipes.client;

import org.anti_ad.mc.ipn.api.IPNIgnore;
import yalter.mousetweaks.api.MouseTweaksDisableWheelTweak;

import java.util.List;
import java.util.Locale;

import io.github.cheerslovedani.createpipes.client.PipeGui.PipeButton;
import io.github.cheerslovedani.createpipes.logic.FilterMode;
import io.github.cheerslovedani.createpipes.menu.EmeraldPipeMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;

/**
 * Nine filters and the three modes side by side, the one in use lit. A strip below says in a
 * sentence what that mode does.
 */
// Ghost slots: inventory sorters and wheel tweaks must leave the filter slots alone.
@IPNIgnore
@MouseTweaksDisableWheelTweak
public class EmeraldPipeScreen extends AbstractContainerScreen<EmeraldPipeMenu> {
    private static final PipeGui.Theme THEME = PipeGui.BRASS;
    private static final int ACCENT = 0xFF34D07A;
    private static final int STRIP_Y = 79;

    public EmeraldPipeScreen(EmeraldPipeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = EmeraldPipeMenu.INVENTORY_Y + 83;
        inventoryLabelY = EmeraldPipeMenu.INVENTORY_Y - 11;
    }

    private static String key(FilterMode mode) {
        return "createpipes.gui.mode." + mode.name().toLowerCase(Locale.ROOT);
    }

    @Override
    protected void init() {
        super.init();
        for (FilterMode mode : FilterMode.values()) {
            String[] icon = switch (mode) {
                case WHITELIST -> PipeGui.CHECK;
                case BLACKLIST -> PipeGui.CROSS;
                default -> PipeGui.CYCLE;
            };
            addRenderableWidget(new PipeButton(THEME, ACCENT, leftPos + 90, topPos + 23 + mode.ordinal() * 18, 78, 16,
                    Component.translatable(key(mode)), button -> {
                        if (minecraft != null && minecraft.gameMode != null)
                            minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                                    EmeraldPipeMenu.BUTTON_SET_MODE + mode.ordinal());
                    }).icon(icon).chosenWhen(() -> menu.mode() == mode));
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        PipeGui.panel(graphics, THEME, leftPos, topPos, imageWidth, imageHeight, ACCENT);
        for (int i = 0; i < menu.slots.size(); i++) {
            var slot = menu.slots.get(i);
            if (i < menu.ghostSlotCount())
                PipeGui.ghostSlot(graphics, THEME, leftPos + slot.x - 1, topPos + slot.y - 1, ACCENT);
            else
                PipeGui.slot(graphics, THEME, leftPos + slot.x - 1, topPos + slot.y - 1);
        }
        PipeGui.well(graphics, THEME, leftPos + 8, topPos + STRIP_Y, imageWidth - 16, 22);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        PipeGui.title(graphics, font, THEME, title, 8, 6);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, THEME.textDim(), THEME.shadow());
        List<FormattedCharSequence> lines = font.split(Component.translatable(key(menu.mode()) + ".description"),
                imageWidth - 24);
        int y = STRIP_Y + (lines.size() > 1 ? 2 : 7);
        for (int i = 0; i < Math.min(2, lines.size()); i++)
            graphics.drawString(font, lines.get(i), 12, y + i * 9, THEME.text(), false);
    }
}
