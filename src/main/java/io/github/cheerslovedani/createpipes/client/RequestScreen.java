package io.github.cheerslovedani.createpipes.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import io.github.cheerslovedani.createpipes.net.OrderPayload;
import io.github.cheerslovedani.createpipes.net.StockPayload;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The list of everything a request pipe's network has or can make. Click an item, set how many,
 * press Request. Shift-click asks for a stack at once.
 */
public class RequestScreen extends Screen {
    private static final int COLUMNS = 9;
    private static final int ROWS = 6;
    private static final int WIDTH = 182;
    private static final int HEIGHT = 196;
    private static final int GRID_X = 10;
    private static final int GRID_Y = 36;
    private static final int ACCENT = TechGui.accent(PipeType.REQUEST);
    private static final int CRAFT = TechGui.accent(PipeType.CRAFTING);

    private final BlockPos pos;
    private List<StockPayload.Entry> entries = List.of();
    private final List<StockPayload.Entry> shown = new ArrayList<>();
    @Nullable
    private ItemStack selected;
    private Component message = Component.empty();
    private int messageTicks;
    private int scroll;
    private int age;
    private int left;
    private int top;
    private EditBox search;
    private EditBox amount;
    private Button requestButton;

    public RequestScreen(BlockPos pos) {
        super(Component.translatable("createpipes.gui.request.title"));
        this.pos = pos;
    }

    /** A stock list arrived from the server. */
    public static void receive(StockPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        RequestScreen screen = minecraft.screen instanceof RequestScreen open && open.pos.equals(payload.pos())
                ? open : null;
        if (screen == null) {
            if (!payload.open())
                return;
            screen = new RequestScreen(payload.pos());
            minecraft.setScreen(screen);
        }
        screen.entries = payload.entries();
        if (payload.message().isPresent()) {
            screen.message = payload.message().get();
            screen.messageTicks = 100;
        }
        screen.refresh();
    }

    public BlockPos pos() {
        return pos;
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        String oldSearch = search == null ? "" : search.getValue();
        String oldAmount = amount == null ? "1" : amount.getValue();
        search = addRenderableWidget(new EditBox(font, left + GRID_X + 1, top + 20, COLUMNS * 18 - 2, 12,
                Component.translatable("createpipes.gui.request.search")));
        search.setHint(Component.translatable("createpipes.gui.request.search"));
        search.setValue(oldSearch);
        search.setResponder(text -> {
            scroll = 0;
            refresh();
        });
        int row = top + GRID_Y + ROWS * 18 + 6;
        addRenderableWidget(Button.builder(Component.literal("-"), button -> step(-1)).bounds(left + 32, row, 14, 16)
                .build());
        amount = addRenderableWidget(new EditBox(font, left + 48, row + 1, 34, 14,
                Component.translatable("createpipes.gui.request.amount")));
        amount.setFilter(text -> text.matches("\\d{0,4}"));
        amount.setValue(oldAmount);
        addRenderableWidget(Button.builder(Component.literal("+"), button -> step(1)).bounds(left + 84, row, 14, 16)
                .build());
        requestButton = addRenderableWidget(Button.builder(Component.translatable("createpipes.gui.request.button"),
                button -> order(amountValue())).bounds(left + 102, row, 70, 16).build());
        setInitialFocus(search);
        refresh();
    }

    private void step(int direction) {
        int by = hasShiftDown() ? 16 : 1;
        amount.setValue(Integer.toString(Math.max(1, Math.min(9999, amountValue() + direction * by))));
    }

    private int amountValue() {
        try {
            return Math.max(1, Integer.parseInt(amount.getValue()));
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    private void order(int count) {
        if (selected != null)
            PacketDistributor.sendToServer(new OrderPayload(pos, selected, count));
    }

    private void refresh() {
        shown.clear();
        String filter = search == null ? "" : search.getValue().toLowerCase(Locale.ROOT).trim();
        for (StockPayload.Entry entry : entries)
            if (filter.isEmpty() || entry.stack().getHoverName().getString().toLowerCase(Locale.ROOT).contains(filter))
                shown.add(entry);
        shown.sort(Comparator.comparingInt((StockPayload.Entry entry) -> -entry.count())
                .thenComparing(entry -> entry.stack().getHoverName().getString()));
        scroll = Math.max(0, Math.min(scroll, maxScroll()));
        if (requestButton != null)
            requestButton.active = selected != null;
    }

    private int maxScroll() {
        return Math.max(0, (shown.size() + COLUMNS - 1) / COLUMNS - ROWS);
    }

    @Override
    public void tick() {
        super.tick();
        if (messageTicks > 0)
            messageTicks--;
        // Keep the counts fresh while the screen is open.
        if (++age % 20 == 0)
            PacketDistributor.sendToServer(new OrderPayload(pos, ItemStack.EMPTY, 0));
    }

    @Nullable
    private StockPayload.Entry entryAt(double mouseX, double mouseY) {
        int column = (int) Math.floor((mouseX - left - GRID_X) / 18);
        int row = (int) Math.floor((mouseY - top - GRID_Y) / 18);
        if (column < 0 || column >= COLUMNS || row < 0 || row >= ROWS)
            return null;
        int index = (row + scroll) * COLUMNS + column;
        return index < shown.size() ? shown.get(index) : null;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        StockPayload.Entry entry = entryAt(mouseX, mouseY);
        if (entry != null) {
            selected = entry.stack();
            requestButton.active = true;
            if (hasShiftDown())
                order(entry.stack().getMaxStackSize());
            else if (button == 1)
                order(1);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0) {
            scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.signum(scrollY)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Enter in the amount box places the order.
        if ((keyCode == 257 || keyCode == 335) && amount.isFocused()) {
            order(amountValue());
            return true;
        }
        if (super.keyPressed(keyCode, scanCode, modifiers))
            return true;
        // E closes, as in an inventory, unless it is being typed.
        if (minecraft != null && minecraft.options.keyInventory.matches(keyCode, scanCode) && !search.isFocused()
                && !amount.isFocused()) {
            onClose();
            return true;
        }
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        TechGui.panel(graphics, left, top, WIDTH, HEIGHT, ACCENT);
        graphics.drawString(font, title, left + 8, top + 5, TechGui.TEXT, false);
        String kinds = Integer.toString(entries.size());
        graphics.drawString(font, kinds, left + WIDTH - 8 - font.width(kinds), top + 5, TechGui.TEXT_DIM, false);
        for (int row = 0; row < ROWS; row++)
            for (int column = 0; column < COLUMNS; column++)
                TechGui.slot(graphics, left + GRID_X + column * 18, top + GRID_Y + row * 18);
        // Scroll bar.
        int barX = left + GRID_X + COLUMNS * 18 + 2;
        int barY = top + GRID_Y;
        int barHeight = ROWS * 18;
        graphics.fill(barX, barY, barX + 3, barY + barHeight, TechGui.SLOT);
        int max = maxScroll();
        int thumb = max == 0 ? barHeight : Math.max(8, barHeight * ROWS / (ROWS + max));
        int thumbY = max == 0 ? 0 : (barHeight - thumb) * scroll / max;
        graphics.fill(barX, barY + thumbY, barX + 3, barY + thumbY + thumb, ACCENT);
        TechGui.slot(graphics, left + GRID_X, top + GRID_Y + ROWS * 18 + 5, selected == null ? TechGui.SLOT_EDGE : ACCENT);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        for (int row = 0; row < ROWS; row++)
            for (int column = 0; column < COLUMNS; column++) {
                int index = (row + scroll) * COLUMNS + column;
                if (index >= shown.size())
                    break;
                StockPayload.Entry entry = shown.get(index);
                int x = left + GRID_X + column * 18 + 1;
                int y = top + GRID_Y + row * 18 + 1;
                if (selected != null && ItemStack.isSameItemSameComponents(selected, entry.stack()))
                    graphics.fill(x, y, x + 16, y + 16, (ACCENT & 0x00FFFFFF) | 0x50000000);
                graphics.renderItem(entry.stack(), x, y);
                if (entry.count() > 0)
                    TechGui.count(graphics, font, TechGui.compact(entry.count()), x, y, 0xFFFFFFFF);
                else
                    TechGui.count(graphics, font, "+", x, y, CRAFT);
                if (entry.craftable() && entry.count() > 0)
                    graphics.fill(x, y, x + 3, y + 3, CRAFT);
            }
        if (selected != null)
            graphics.renderItem(selected, left + GRID_X + 1, top + GRID_Y + ROWS * 18 + 6);
        int lineY = top + HEIGHT - 14;
        if (messageTicks > 0)
            graphics.drawString(font, message, left + 8, lineY, 0xFFFFFFFF, false);
        else
            graphics.drawString(font, Component.translatable(shown.isEmpty() ? "createpipes.request.empty"
                    : "createpipes.gui.request.hint"), left + 8, lineY, TechGui.TEXT_DIM, false);
        StockPayload.Entry hovered = entryAt(mouseX, mouseY);
        if (hovered != null) {
            List<Component> lines = new ArrayList<>(getTooltipFromItem(Minecraft.getInstance(), hovered.stack()));
            lines.add(1, Component.translatable(hovered.count() > 0 ? "createpipes.gui.request.in_stock"
                    : "createpipes.gui.request.craftable", hovered.count()).withStyle(style -> style.withColor(
                    hovered.count() > 0 ? ACCENT & 0xFFFFFF : CRAFT & 0xFFFFFF)));
            graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
