package io.github.cheerslovedani.createpipes.client;

import io.github.cheerslovedani.createpipes.pipe.PipeType;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** The dark panels of the logistics screens, drawn without textures. */
public final class TechGui {
    public static final int PANEL = 0xFF20242B;
    public static final int PANEL_EDGE = 0xFF0D0F13;
    public static final int PANEL_LIGHT = 0xFF3A414D;
    public static final int SLOT = 0xFF12151A;
    public static final int SLOT_EDGE = 0xFF454D5A;
    public static final int TEXT = 0xFFE4E9F0;
    public static final int TEXT_DIM = 0xFF8D97A6;

    private TechGui() {
    }

    /** The glow colour of a logistics pipe, as on its texture. */
    public static int accent(PipeType type) {
        return switch (type) {
            case PROVIDER -> 0xFF3FC8E8;
            case SINK -> 0xFFF05AB4;
            case SUPPLIER -> 0xFFF2D24A;
            case CRAFTING -> 0xFFB98CFF;
            default -> 0xFFFF9A3C;
        };
    }

    public static void panel(GuiGraphics graphics, int x, int y, int width, int height, int accent) {
        graphics.fill(x, y, x + width, y + height, PANEL_EDGE);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, PANEL_LIGHT);
        graphics.fill(x + 2, y + 2, x + width - 2, y + height - 2, PANEL);
        // A lit strip under the title and small corner marks.
        graphics.fill(x + 6, y + 14, x + width - 6, y + 15, accent);
        graphics.fill(x + 6, y + 15, x + width - 6, y + 16, (accent & 0x00FFFFFF) | 0x40000000);
        graphics.fill(x + 2, y + 2, x + 6, y + 3, accent);
        graphics.fill(x + 2, y + 2, x + 3, y + 6, accent);
        graphics.fill(x + width - 6, y + height - 3, x + width - 2, y + height - 2, accent);
        graphics.fill(x + width - 3, y + height - 6, x + width - 2, y + height - 2, accent);
    }

    /** An 18x18 slot whose item goes at x+1, y+1. */
    public static void slot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, SLOT_EDGE);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, SLOT);
    }

    public static void slot(GuiGraphics graphics, int x, int y, int edge) {
        graphics.fill(x, y, x + 18, y + 18, edge);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, SLOT);
    }

    /** 950, 1.2k, 34k, 1.5M: at most four characters. */
    public static String compact(int count) {
        if (count < 1000)
            return Integer.toString(count);
        if (count < 10_000)
            return (count / 100) / 10.0 + "k";
        if (count < 1_000_000)
            return count / 1000 + "k";
        return (count / 100_000) / 10.0 + "M";
    }

    /** A small count in the bottom right corner of the item drawn at x, y. */
    public static void count(GuiGraphics graphics, Font font, String text, int x, int y, int colour) {
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 300);
        float scale = text.length() > 2 ? 0.6f : 1f;
        graphics.pose().scale(scale, scale, 1f);
        int width = font.width(text);
        graphics.drawString(font, text, (int) ((x + 17) / scale) - width, (int) ((y + 17) / scale) - 8, colour, true);
        graphics.pose().popPose();
    }
}
