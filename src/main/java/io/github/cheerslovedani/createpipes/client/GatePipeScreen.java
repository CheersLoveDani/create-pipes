package io.github.cheerslovedani.createpipes.client;

import org.anti_ad.mc.ipn.api.IPNIgnore;

import io.github.cheerslovedani.createpipes.block.PipeStatus;
import io.github.cheerslovedani.createpipes.blockentity.GatePipeBlockEntity.Hold;
import io.github.cheerslovedani.createpipes.blockentity.GatePipeBlockEntity.Sense;
import io.github.cheerslovedani.createpipes.client.PipeGui.PipeButton;
import io.github.cheerslovedani.createpipes.menu.GatePipeMenu;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Two rows of choices: what the gate gives a redstone signal for, and when it holds items back.
 * The slot beside the second row is the item the "has item" signal looks for. The strip at the
 * bottom says what the gate is doing now.
 */
@IPNIgnore
public class GatePipeScreen extends AbstractContainerScreen<GatePipeMenu> {
    private static final PipeGui.Theme THEME = PipeGui.BRASS;
    private static final int ACCENT = PipeGui.accent(PipeType.GATE);
    private static final int SENSE_Y = 31;
    private static final int HOLD_Y = 61;
    private static final int STRIP_Y = 83;

    public GatePipeScreen(GatePipeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 191;
        inventoryLabelY = 98;
    }

    private void press(int id) {
        if (minecraft != null && minecraft.gameMode != null)
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override
    protected void init() {
        super.init();
        int[] senseWidths = {26, 30, 28, 40, 28};
        int senseX = leftPos + 8;
        for (Sense sense : Sense.values()) {
            PipeButton button = new PipeButton(THEME, ACCENT, senseX, topPos + SENSE_Y, senseWidths[sense.ordinal()], 16,
                    Component.translatable("createpipes.gui.gate.sense." + sense.key()),
                    pressed -> press(GatePipeMenu.BUTTON_SENSE + sense.ordinal()))
                    .chosenWhen(() -> menu.sense() == sense);
            button.setTooltip(Tooltip.create(Component.translatable("createpipes.gui.gate.sense." + sense.key()
                    + ".tooltip")));
            addRenderableWidget(button);
            senseX += senseWidths[sense.ordinal()] + 2;
        }
        int[] widths = {36, 48, 54};
        int x = leftPos + 8;
        for (Hold hold : Hold.values()) {
            PipeButton button = new PipeButton(THEME, ACCENT, x, topPos + HOLD_Y, widths[hold.ordinal()], 16,
                    Component.translatable("createpipes.gui.gate.hold." + hold.key()),
                    pressed -> press(GatePipeMenu.BUTTON_HOLD + hold.ordinal()))
                    .chosenWhen(() -> menu.hold() == hold);
            button.setTooltip(Tooltip.create(Component.translatable("createpipes.gui.gate.hold." + hold.key()
                    + ".tooltip")));
            addRenderableWidget(button);
            x += widths[hold.ordinal()] + 1;
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        if (hoveredSlot != null && hoveredSlot.index == 0 && !hoveredSlot.hasItem() && menu.getCarried().isEmpty())
            graphics.renderTooltip(font, Component.translatable("createpipes.gui.gate.item"), mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        PipeGui.panel(graphics, THEME, leftPos, topPos, imageWidth, imageHeight, ACCENT);
        for (int i = 0; i < menu.slots.size(); i++) {
            Slot slot = menu.slots.get(i);
            if (i == 0)
                PipeGui.ghostSlot(graphics, THEME, leftPos + slot.x - 1, topPos + slot.y - 1,
                        menu.sense() == Sense.HAS ? ACCENT : THEME.textDim());
            else
                PipeGui.slot(graphics, THEME, leftPos + slot.x - 1, topPos + slot.y - 1);
        }
        PipeGui.well(graphics, THEME, leftPos + 8, topPos + STRIP_Y, imageWidth - 16, 13);
        PipeGui.lamp(graphics, leftPos + 12, topPos + STRIP_Y + 4, menu.emitting() ? PipeStatus.FAULT : PipeStatus.OFF);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        PipeGui.title(graphics, font, THEME, title, 8, 6);
        graphics.drawString(font, Component.translatable("createpipes.gui.gate.sense"), 12, SENSE_Y - 10, THEME.textDim(), false);
        graphics.drawString(font, Component.translatable("createpipes.gui.gate.hold"), 12, HOLD_Y - 10, THEME.textDim(), false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, THEME.textDim(), false);
        graphics.drawString(font, Component.translatable(menu.emitting() ? "createpipes.gui.gate.signal"
                : "createpipes.gui.gate.quiet"), 21, STRIP_Y + 3, menu.emitting() ? THEME.text() : THEME.textDim(), false);
        if (menu.hold() != Hold.NEVER) {
            Component state = Component.translatable(menu.holding() ? "createpipes.gui.gate.holding"
                    : "createpipes.gui.gate.open");
            graphics.drawString(font, state, imageWidth - 12 - font.width(state), STRIP_Y + 3,
                    menu.holding() ? PipeGui.WARN : PipeGui.GOOD, false);
        }
    }
}
