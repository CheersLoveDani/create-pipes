package io.github.cheerslovedani.createpipes.client;

import org.anti_ad.mc.ipn.api.IPNIgnore;
import yalter.mousetweaks.api.MouseTweaksDisableWheelTweak;

import java.util.List;

import io.github.cheerslovedani.createpipes.blockentity.DiamondPipeBlockEntity;
import io.github.cheerslovedani.createpipes.menu.DiamondPipeMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Six filter rows, one per side. Each row starts with a plate in the colour of the pipe arm on
 * that side, lettered with the side, and is tinted to match. A row with nothing in it says what
 * that means: everything not listed elsewhere may leave that way.
 */
// Ghost slots: inventory sorters and wheel tweaks must leave the filter slots alone.
@IPNIgnore
@MouseTweaksDisableWheelTweak
public class DiamondPipeScreen extends AbstractContainerScreen<DiamondPipeMenu> {
    private static final PipeGui.Theme THEME = PipeGui.BRASS;
    private static final int ACCENT = 0xFF68E0DA;
    /** Down, up, north, south, west, east: the same colours as the arm textures. */
    public static final int[] SIDE_COLOURS = {0xFF1D1D21, 0xFFF9FFFE, 0xFFB02E26, 0xFF3C44AA, 0xFF5E7C16, 0xFFFED83D};
    private static final String[] SIDE_NAMES = {"down", "up", "north", "south", "west", "east"};

    public DiamondPipeScreen(DiamondPipeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = DiamondPipeMenu.WIDTH;
        imageHeight = DiamondPipeMenu.INVENTORY_Y + 83;
        inventoryLabelX = DiamondPipeMenu.INVENTORY_X;
        inventoryLabelY = DiamondPipeMenu.INVENTORY_Y - 11;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        int row = hoveredPlate(mouseX, mouseY);
        if (row >= 0) {
            Component side = Component.translatable("createpipes.gui.side." + SIDE_NAMES[row]);
            graphics.renderComponentTooltip(font, List.of(
                    Component.translatable("createpipes.gui.side.hint", side),
                    Component.translatable(rowIsEmpty(row) ? "createpipes.gui.diamond.unlisted"
                            : "createpipes.gui.side.clear").withStyle(ChatFormatting.DARK_GRAY)),
                    mouseX, mouseY);
        }
    }

    private int hoveredPlate(double mouseX, double mouseY) {
        double x = mouseX - leftPos;
        double y = mouseY - topPos - DiamondPipeMenu.ROWS_Y;
        if (x < 8 || x >= 26 || y < 0 || y >= DiamondPipeMenu.ROWS * 18)
            return -1;
        return (int) (y / 18);
    }

    private boolean rowIsEmpty(int row) {
        for (int column = 0; column < DiamondPipeBlockEntity.SLOTS_PER_SIDE; column++)
            if (menu.slots.get(row * DiamondPipeBlockEntity.SLOTS_PER_SIDE + column).hasItem())
                return false;
        return true;
    }

    /** Black or white, whichever shows on the colour. */
    private static int inkOn(int colour) {
        int light = ((colour >> 16 & 0xFF) * 3 + (colour >> 8 & 0xFF) * 6 + (colour & 0xFF)) / 10;
        return light > 140 ? 0xFF1D1D21 : 0xFFFFFFFF;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int row = hoveredPlate(mouseX, mouseY);
        if (row >= 0 && button == 1 && minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, row);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        PipeGui.panel(graphics, THEME, leftPos, topPos, imageWidth, imageHeight, ACCENT);
        int hot = hoveredPlate(mouseX, mouseY);
        for (int row = 0; row < DiamondPipeMenu.ROWS; row++) {
            int y = topPos + DiamondPipeMenu.ROWS_Y + row * 18;
            int colour = SIDE_COLOURS[row];
            // The row, tinted with the colour of its side.
            graphics.fill(leftPos + 27, y, leftPos + imageWidth - 6, y + 18, PipeGui.alpha(colour, 0x70));
            // The lettered plate.
            graphics.fill(leftPos + 8, y + 1, leftPos + 25, y + 17, THEME.edge());
            graphics.fill(leftPos + 9, y + 2, leftPos + 24, y + 16, colour);
            graphics.fill(leftPos + 9, y + 2, leftPos + 24, y + 3, PipeGui.mix(colour, 0xFFFFFFFF, 0.35f));
            graphics.fill(leftPos + 9, y + 15, leftPos + 24, y + 16, PipeGui.mix(colour, 0xFF000000, 0.35f));
            if (row == hot)
                PipeGui.outline(graphics, leftPos + 8, y + 1, 17, 16, 0xFFFFFFFF);
            String letter = Component.translatable("createpipes.gui.side." + SIDE_NAMES[row]).getString().substring(0, 1);
            graphics.drawString(font, letter, leftPos + 17 - font.width(letter) / 2, y + 5, inkOn(colour), false);
        }
        for (int i = 0; i < menu.slots.size(); i++) {
            var slot = menu.slots.get(i);
            if (i < menu.ghostSlotCount())
                PipeGui.ghostSlot(graphics, THEME, leftPos + slot.x - 1, topPos + slot.y - 1,
                        SIDE_COLOURS[i / DiamondPipeBlockEntity.SLOTS_PER_SIDE]);
            else
                PipeGui.slot(graphics, THEME, leftPos + slot.x - 1, topPos + slot.y - 1);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        PipeGui.title(graphics, font, THEME, title, 8, 6);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, THEME.textDim(), THEME.shadow());
    }
}
