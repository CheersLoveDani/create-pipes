package io.github.cheerslovedani.createpipes.client;

import org.anti_ad.mc.ipn.api.IPNPlayerSideOnly;
import yalter.mousetweaks.api.MouseTweaksDisableWheelTweak;

import io.github.cheerslovedani.createpipes.menu.DiamondPipeMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Six filter rows on the vanilla large-chest background. A coloured tab at the left of each row
 * matches the colour of the pipe arm on that side.
 */
// Ghost slots: inventory sorters and wheel tweaks must leave the filter slots alone.
@IPNPlayerSideOnly
@MouseTweaksDisableWheelTweak
public class DiamondPipeScreen extends AbstractContainerScreen<DiamondPipeMenu> {
    private static final ResourceLocation BACKGROUND =
            ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");
    /** Down, up, north, south, west, east: the same colours as the arm textures. */
    public static final int[] SIDE_COLOURS = {0xFF1D1D21, 0xFFF9FFFE, 0xFFB02E26, 0xFF3C44AA, 0xFF5E7C16, 0xFFFED83D};
    private static final String[] SIDE_NAMES = {"down", "up", "north", "south", "west", "east"};

    public DiamondPipeScreen(DiamondPipeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 114 + DiamondPipeMenu.ROWS * 18;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        int row = hoveredTab(mouseX, mouseY);
        if (row >= 0) {
            Component side = Component.translatable("createpipes.gui.side." + SIDE_NAMES[row]);
            graphics.renderTooltip(font, Component.translatable("createpipes.gui.side.hint", side), mouseX, mouseY);
        }
    }

    private int hoveredTab(int mouseX, int mouseY) {
        int x = mouseX - leftPos;
        int y = mouseY - topPos - 17;
        if (x < 1 || x > 7 || y < 0 || y >= DiamondPipeMenu.ROWS * 18)
            return -1;
        return y / 18;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int rowsHeight = DiamondPipeMenu.ROWS * 18 + 17;
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, rowsHeight);
        graphics.blit(BACKGROUND, leftPos, topPos + rowsHeight, 0, 126, imageWidth, 96);
        for (int row = 0; row < DiamondPipeMenu.ROWS; row++) {
            int y = topPos + 18 + row * 18;
            graphics.fill(leftPos + 2, y - 1, leftPos + 7, y + 17, 0xFF373737);
            graphics.fill(leftPos + 3, y, leftPos + 6, y + 16, SIDE_COLOURS[row]);
        }
    }
}
