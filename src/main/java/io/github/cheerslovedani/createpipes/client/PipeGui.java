package io.github.cheerslovedani.createpipes.client;

import java.util.function.BooleanSupplier;

import javax.annotation.Nullable;

import io.github.cheerslovedani.createpipes.block.PipeStatus;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/**
 * Everything the mod's screens are drawn with: panels, slots, buttons, lamps and small icons, all
 * painted by code so there are no textures to keep in step. Two themes share the shapes:
 * {@link #BRASS} for the pipes that sort and filter, {@link #TECH} for the logistics pipes.
 */
public final class PipeGui {
    /** The colours of one family of screens. */
    public record Theme(int edge, int frameLight, int frame, int frameDark, int plate, int plateDark, int header,
                        int slot, int slotDark, int slotLight, int text, int textDim, boolean shadow, boolean rivets) {
    }

    public static final Theme TECH = new Theme(0xFF07090C, 0xFF566070, 0xFF303743, 0xFF181C23, 0xFF252A34,
            0xFF1B1F27, 0xFF161920, 0xFF0E1116, 0xFF05070A, 0xFF3D4553, 0xFFE4E9F0, 0xFF8D97A6, false, false);
    public static final Theme BRASS = new Theme(0xFF2A1F12, 0xFFF1D38A, 0xFFC79C4C, 0xFF7E5E2A, 0xFF737A77,
            0xFF5F6663, 0xFF4B514F, 0xFF3A3F3D, 0xFF262A29, 0xFF969D9A, 0xFFFBF2DC, 0xFFD3CCB8, true, true);

    public static final int HEADER = 18;
    public static final int GOOD = 0xFF46FF6E;
    public static final int WORKING = 0xFFD7FFE1;
    public static final int BAD = 0xFFFF3428;

    // 6x6 marks, the same as on the pipes themselves.
    private static final String[] NODE = {"......", "..##..", ".#..#.", ".#..#.", "..##..", "......"};
    private static final String[] ARROW = {"..##..", ".####.", "######", "..##..", "..##..", "..##.."};
    private static final String[] TARGET = {".####.", "#....#", "#.##.#", "#.##.#", "#....#", ".####."};
    private static final String[] FUNNEL = {"#....#", "##..##", ".####.", "..##..", "......", "######"};
    private static final String[] PLUS = {"..##..", "..##..", "######", "######", "..##..", "..##.."};
    private static final String[] GRID = {"##..##", "##..##", "......", "......", "##..##", "##..##"};
    private static final String[] DISH = {"#....#", ".#..#.", "..##..", "..##..", "..##..", ".####."};
    private static final String[] WALL = {"######", "..#...", "######", "....#.", "######", "..#..."};
    private static final String[] FRAME = {"######", "#....#", "#.##.#", "#.##.#", "#....#", "######"};
    private static final String[] EYE = {"..##..", ".#..#.", "#.##.#", "#.##.#", ".#..#.", "..##.."};
    public static final String[] CROSS = {"#....#", ".#..#.", "..##..", "..##..", ".#..#.", "#....#"};
    public static final String[] QUESTION = {".####.", "#...##", "...##.", "..##..", "......", "..##.."};
    public static final String[] CHECK = {"......", ".....#", "....##", "#..##.", "####..", ".##..."};
    public static final String[] FLAME = {"..#...", ".##...", ".###.#", "######", "######", ".####."};
    public static final int WARN = 0xFFFFB84A;
    public static final String[] CYCLE = {".####.", "#....#", "#...##", "##...#", "#....#", ".####."};

    private PipeGui() {
    }

    /** The glow colour of a logistics pipe, as on its texture. */
    public static int accent(PipeType type) {
        return switch (type) {
            case PROVIDER -> 0xFF3FC8E8;
            case SINK -> 0xFFF05AB4;
            case SUPPLIER -> 0xFFF2D24A;
            case CRAFTING -> 0xFF966EFF;
            case SATELLITE -> 0xFF5C8CFF;
            case FIREWALL -> 0xFFFF5548;
            case CHASSIS -> 0xFF8CE05A;
            case LOGISTICS -> 0xFFCDDAEB;
            case TELEPORT -> 0xFF38E0BE;
            case GATE -> 0xFFE0483A;
            default -> 0xFFFF9A3C;
        };
    }

    public static String[] symbol(PipeType type) {
        return switch (type) {
            case PROVIDER -> ARROW;
            case SINK -> FUNNEL;
            case SUPPLIER -> PLUS;
            case CRAFTING -> GRID;
            case SATELLITE -> DISH;
            case FIREWALL -> WALL;
            case CHASSIS -> FRAME;
            case REQUEST -> TARGET;
            case TELEPORT -> EYE;
            default -> NODE;
        };
    }

    public static int alpha(int colour, int alpha) {
        return (colour & 0x00FFFFFF) | (alpha << 24);
    }

    /** Mixes two colours; 0 gives {@code a}, 1 gives {@code b}. */
    public static int mix(int a, int b, float t) {
        int result = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int x = (a >>> shift) & 0xFF;
            int y = (b >>> shift) & 0xFF;
            result |= (Math.round(x + (y - x) * t) & 0xFF) << shift;
        }
        return result;
    }

    // ------------------------------------------------------------------ panels

    /**
     * A whole window: a bevelled frame with clipped corners round a plate, a darker title band and
     * a line of light under it in the accent colour, with a glint running along it.
     */
    public static void panel(GuiGraphics graphics, Theme theme, int x, int y, int width, int height, int accent) {
        int right = x + width;
        int bottom = y + height;
        // Outline with the corner pixels left out.
        graphics.fill(x + 1, y, right - 1, bottom, theme.edge);
        graphics.fill(x, y + 1, right, bottom - 1, theme.edge);
        // Frame: lit from the top left.
        graphics.fill(x + 1, y + 1, right - 1, bottom - 1, theme.frame);
        graphics.fill(x + 1, y + 1, right - 2, y + 2, theme.frameLight);
        graphics.fill(x + 1, y + 1, x + 2, bottom - 2, theme.frameLight);
        graphics.fill(x + 2, bottom - 2, right - 1, bottom - 1, theme.frameDark);
        graphics.fill(right - 2, y + 2, right - 1, bottom - 1, theme.frameDark);
        // Inner lip, then the plate.
        graphics.fill(x + 3, y + 3, right - 3, bottom - 3, theme.frameDark);
        graphics.fillGradient(x + 4, y + 4, right - 4, bottom - 4, theme.plate, theme.plateDark);
        graphics.fill(x + 4, y + 4, right - 4, y + HEADER, theme.header);
        graphics.fill(x + 4, y + HEADER, right - 4, y + HEADER + 1, accent);
        graphics.fill(x + 4, y + HEADER + 1, right - 4, y + HEADER + 2, alpha(accent, 0x38));
        // The glint.
        int span = width - 8;
        int at = (int) ((System.currentTimeMillis() / 18) % (span * 3L));
        if (at < span - 10)
            graphics.fillGradient(x + 4 + at, y + HEADER, x + 14 + at, y + HEADER + 1, 0xFFFFFFFF, 0xFFFFFFFF);
        if (theme.rivets) {
            for (int cx : new int[] {x + 5, right - 7})
                for (int cy : new int[] {y + HEADER + 4, bottom - 7}) {
                    graphics.fill(cx, cy, cx + 2, cy + 2, theme.frameDark);
                    graphics.fill(cx, cy, cx + 1, cy + 1, theme.frameLight);
                }
        } else {
            // Corner brackets in the accent colour.
            graphics.fill(x + 3, y + 3, x + 9, y + 4, accent);
            graphics.fill(x + 3, y + 3, x + 4, y + 9, accent);
            graphics.fill(right - 9, bottom - 4, right - 3, bottom - 3, accent);
            graphics.fill(right - 4, bottom - 9, right - 3, bottom - 3, accent);
        }
    }

    public static void title(GuiGraphics graphics, Font font, Theme theme, Component title, int x, int y) {
        graphics.drawString(font, title, x, y, theme.text, theme.shadow);
    }

    /** A sunken strip, for a line of text or a row of things that belong together. */
    public static void well(GuiGraphics graphics, Theme theme, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, theme.slotDark);
        graphics.fill(x + 1, y + 1, x + width, y + height, theme.slotLight);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, theme.slot);
    }

    /** An 18x18 slot whose item goes at x+1, y+1. */
    public static void slot(GuiGraphics graphics, Theme theme, int x, int y) {
        well(graphics, theme, x, y, 18, 18);
        graphics.fill(x + 1, y + 1, x + 17, y + 2, alpha(0xFF000000, 0x40)); // shade under the top lip
    }

    /** A filter slot: a slot with its corners marked in the accent colour. */
    public static void ghostSlot(GuiGraphics graphics, Theme theme, int x, int y, int accent) {
        slot(graphics, theme, x, y);
        int c = alpha(accent, 0xC0);
        for (int dx : new int[] {0, 14})
            graphics.fill(x + 1 + dx, y + 1, x + 3 + dx, y + 2, c);
        for (int dx : new int[] {0, 14})
            graphics.fill(x + 1 + dx, y + 16, x + 3 + dx, y + 17, c);
        for (int dy : new int[] {0, 14})
            graphics.fill(x + 1, y + 1 + dy, x + 2, y + 3 + dy, c);
        for (int dy : new int[] {0, 14})
            graphics.fill(x + 16, y + 1 + dy, x + 17, y + 3 + dy, c);
    }

    /** A one-pixel outline, inside the given box. */
    public static void outline(GuiGraphics graphics, int x, int y, int width, int height, int colour) {
        graphics.fill(x, y, x + width, y + 1, colour);
        graphics.fill(x, y + height - 1, x + width, y + height, colour);
        graphics.fill(x, y + 1, x + 1, y + height - 1, colour);
        graphics.fill(x + width - 1, y + 1, x + width, y + height - 1, colour);
    }

    // ------------------------------------------------------------------ small things

    /** Draws a mark made of rows of '#' at the given size per dot. */
    public static void icon(GuiGraphics graphics, String[] rows, int x, int y, int scale, int colour) {
        for (int row = 0; row < rows.length; row++) {
            String line = rows[row];
            int start = -1;
            for (int column = 0; column <= line.length(); column++) {
                boolean on = column < line.length() && line.charAt(column) == '#';
                if (on && start < 0)
                    start = column;
                if (!on && start >= 0) {
                    graphics.fill(x + start * scale, y + row * scale, x + column * scale, y + (row + 1) * scale, colour);
                    start = -1;
                }
            }
        }
    }

    /** The badge of a logistics pipe: its mark on a dark plate, as on a closed face of the pipe. */
    public static void badge(GuiGraphics graphics, PipeType type, int x, int y) {
        graphics.fill(x, y, x + 12, y + 12, 0xFF07090C);
        graphics.fill(x + 1, y + 1, x + 11, y + 11, 0xFF1F232C);
        icon(graphics, symbol(type), x + 3, y + 3, 1, accent(type));
    }

    public static int lampColour(PipeStatus status) {
        return switch (status) {
            case OFF -> 0xFF2A2F38;
            case LINKED -> GOOD;
            case ACTIVE -> (System.currentTimeMillis() / 250) % 2 == 0 ? WORKING : 0xFF289648;
            case FAULT -> (System.currentTimeMillis() / 400) % 2 == 0 ? BAD : 0xFF5C0E0A;
        };
    }

    /** A status lamp, five pixels across, with a soft halo when lit. */
    public static void lamp(GuiGraphics graphics, int x, int y, PipeStatus status) {
        int colour = lampColour(status);
        if (status != PipeStatus.OFF)
            graphics.fill(x - 1, y - 1, x + 6, y + 6, alpha(colour, 0x30));
        graphics.fill(x, y, x + 5, y + 5, 0xFF07090C);
        graphics.fill(x + 1, y + 1, x + 4, y + 4, colour);
        if (status != PipeStatus.OFF)
            graphics.fill(x + 1, y + 1, x + 2, y + 2, 0xFFFFFFFF);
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

    /** A small number in the top left corner of the item drawn at x, y. */
    public static void tag(GuiGraphics graphics, Font font, String text, int x, int y, int colour) {
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 300);
        graphics.pose().scale(0.6f, 0.6f, 1f);
        graphics.drawString(font, text, (int) (x / 0.6f), (int) (y / 0.6f), colour, true);
        graphics.pose().popPose();
    }

    /** A vertical scroll bar. {@code position} and {@code thumb} are fractions of the track. */
    public static void scrollBar(GuiGraphics graphics, Theme theme, int x, int y, int width, int height, float position,
                                 float thumb, int accent, boolean grabbed) {
        well(graphics, theme, x, y, width, height);
        int track = height - 2;
        int size = Math.max(10, Math.round(track * Math.min(1f, thumb)));
        int at = y + 1 + Math.round((track - size) * position);
        int colour = grabbed ? 0xFFFFFFFF : accent;
        graphics.fill(x + 1, at, x + width - 1, at + size, mix(colour, 0xFF000000, 0.35f));
        graphics.fill(x + 1, at, x + width - 2, at + size - 1, colour);
        for (int grip = -2; grip <= 2; grip += 2)
            graphics.fill(x + 2, at + size / 2 + grip, x + width - 2, at + size / 2 + grip + 1, alpha(0xFF000000, 0x60));
    }

    /** Takes the vanilla frame off a text box and gives it the theme's colours; draw a {@link #well} behind it. */
    public static void style(EditBox box, Theme theme) {
        box.setBordered(false);
        box.setTextColor(theme.text);
        box.setTextColorUneditable(theme.textDim);
    }

    // ------------------------------------------------------------------ buttons

    /** A themed button with a label, an icon, or both. A supplier can mark it as the chosen one of a set. */
    public static class PipeButton extends Button {
        private final Theme theme;
        private final int accent;
        @Nullable
        private String[] icon;
        @Nullable
        private BooleanSupplier chosen;

        public PipeButton(Theme theme, int accent, int x, int y, int width, int height, Component label, OnPress onPress) {
            super(x, y, width, height, label, onPress, DEFAULT_NARRATION);
            this.theme = theme;
            this.accent = accent;
        }

        public PipeButton icon(String[] rows) {
            this.icon = rows;
            return this;
        }

        public PipeButton chosenWhen(BooleanSupplier chosen) {
            this.chosen = chosen;
            return this;
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            boolean on = chosen != null && chosen.getAsBoolean();
            boolean hot = active && isHoveredOrFocused();
            int x = getX();
            int y = getY();
            int right = x + width;
            int bottom = y + height;
            graphics.fill(x, y, right, bottom, theme.edge);
            if (on) {
                // Pressed in and lit.
                graphics.fill(x + 1, y + 1, right - 1, bottom - 1, mix(theme.slot, accent, 0.28f));
                graphics.fill(x + 1, y + 1, right - 1, y + 2, theme.slotDark);
                graphics.fill(x + 1, bottom - 2, right - 1, bottom - 1, accent);
            } else {
                int face = !active ? theme.plateDark : hot ? mix(theme.frame, 0xFFFFFFFF, 0.18f) : theme.frame;
                graphics.fill(x + 1, y + 1, right - 1, bottom - 1, face);
                graphics.fill(x + 1, y + 1, right - 1, y + 2, active ? theme.frameLight : theme.frame);
                graphics.fill(x + 1, y + 1, x + 2, bottom - 1, active ? theme.frameLight : theme.frame);
                graphics.fill(x + 1, bottom - 2, right - 1, bottom - 1, theme.frameDark);
                graphics.fill(right - 2, y + 1, right - 1, bottom - 1, theme.frameDark);
            }
            if (hot)
                outline(graphics, x, y, width, height, accent);
            Font font = Minecraft.getInstance().font;
            boolean dark = theme.rivets && !on; // brass faces are light: dark lettering reads best
            int colour = !active ? theme.textDim : on ? 0xFFFFFFFF : dark ? 0xFF2A1F12 : hot ? 0xFFFFFFFF : theme.text;
            Component label = getMessage();
            int labelWidth = label.getString().isEmpty() ? 0 : font.width(label);
            int iconWidth = icon == null ? 0 : 6;
            int total = labelWidth + iconWidth + (labelWidth > 0 && iconWidth > 0 ? 3 : 0);
            int at = x + (width - total) / 2;
            if (icon != null) {
                PipeGui.icon(graphics, icon, at, y + (height - 6) / 2, 1, colour);
                at += iconWidth + 3;
            }
            if (labelWidth > 0)
                graphics.drawString(font, label, at, y + (height - 8) / 2, colour, false);
        }
    }
}
