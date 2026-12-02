package io.github.cheerslovedani.createpipes.client;

import org.anti_ad.mc.ipn.api.IPNIgnore;

import io.github.cheerslovedani.createpipes.menu.LogisticsPipeMenu;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import yalter.mousetweaks.api.MouseTweaksDisableWheelTweak;

/** Settings of a sink, supplier or crafting pipe. The mouse wheel over a slot changes its amount. */
@IPNIgnore
@MouseTweaksDisableWheelTweak
public class LogisticsPipeScreen extends AbstractContainerScreen<LogisticsPipeMenu> {
    private final int accent;

    public LogisticsPipeScreen(LogisticsPipeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        accent = TechGui.accent(menu.kind());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (menu.hasAmounts())
            for (int i = 0; i < menu.ghostSlotCount(); i++) {
                Slot slot = menu.slots.get(i);
                if (slot.hasItem())
                    TechGui.count(graphics, font, TechGui.compact(menu.amount(i)), leftPos + slot.x, topPos + slot.y,
                            0xFFFFFFFF);
            }
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        TechGui.panel(graphics, leftPos, topPos, imageWidth, imageHeight, accent);
        for (int i = 0; i < menu.slots.size(); i++) {
            Slot slot = menu.slots.get(i);
            if (i < menu.ghostSlotCount())
                TechGui.slot(graphics, leftPos + slot.x - 1, topPos + slot.y - 1, accent);
            else
                TechGui.slot(graphics, leftPos + slot.x - 1, topPos + slot.y - 1);
        }
        if (menu.kind() == PipeType.CRAFTING) {
            // An arrow from what goes in to what comes out.
            int x = leftPos + 92;
            int y = topPos + 42;
            graphics.fill(x, y, x + 18, y + 2, accent);
            for (int i = 0; i < 5; i++)
                graphics.fill(x + 18 + i, y - 4 + i, x + 19 + i, y + 6 - i, accent);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 5, TechGui.TEXT, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TechGui.TEXT_DIM, false);
        if (menu.hasAmounts()) {
            Component hint = Component.translatable("createpipes.gui.scroll_amount");
            graphics.drawString(font, hint, imageWidth - 8 - font.width(hint), inventoryLabelY, TechGui.TEXT_DIM, false);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (menu.hasAmounts() && hoveredSlot != null && hoveredSlot.index < menu.ghostSlotCount()
                && hoveredSlot.hasItem() && scrollY != 0 && minecraft != null && minecraft.gameMode != null) {
            int step = (scrollY > 0 ? 0 : 1) + (hasShiftDown() ? 2 : 0);
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, hoveredSlot.index * 4 + step);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
}
