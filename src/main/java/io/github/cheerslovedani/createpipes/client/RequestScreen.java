package io.github.cheerslovedani.createpipes.client;

import io.github.cheerslovedani.createpipes.logic.Favourites;
import net.neoforged.fml.loading.FMLPaths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import io.github.cheerslovedani.createpipes.block.PipeStatus;
import io.github.cheerslovedani.createpipes.client.PipeGui.PipeButton;
import io.github.cheerslovedani.createpipes.net.OrderPayload;
import io.github.cheerslovedani.createpipes.net.StockPayload;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Everything a request pipe's network has or can make, to search, sort and order from.
 *
 * <p>Clicking an item puts it on the order below the list: one per click, a stack with Shift, ten
 * with Ctrl; right-click takes one off again. The order can hold several kinds at once and is sent
 * with one press of Request.
 */
public class RequestScreen extends Screen {
    private static final PipeGui.Theme THEME = PipeGui.TECH;
    private static final int COLUMNS = 9;
    private static final int ROWS = 6;
    private static final int WIDTH = 190;
    private static final int HEIGHT = 220;
    private static final int GRID_X = 8;
    private static final int GRID_Y = 41;
    private static final int BAR_X = GRID_X + COLUMNS * 18 + 3;
    private static final int CART_Y = 163;
    private static final int CONTROLS_Y = 186;
    private static final int MAX_LINES = COLUMNS;
    /** The most of one kind an order may ask for; the server allows no more either. */
    private static final int MAX_AMOUNT = 6400;
    private static final int ACCENT = PipeGui.accent(PipeType.REQUEST);
    private static final int CRAFT = PipeGui.accent(PipeType.CRAFTING);
    private static final int STAR = 0xFFFFD23C;

    private enum Sort {
        AMOUNT, NAME, MOD
    }

    private enum View {
        ALL, STOCK, CRAFTABLE, FAVOURITES
    }

    /** One kind of item on the order. */
    private static final class Line {
        final ItemStack stack;
        int count;

        Line(ItemStack stack) {
            this.stack = stack;
        }
    }

    // Remembered between openings, like the search modes of any good terminal.
    private static Sort sort = Sort.AMOUNT;
    private static View view = View.ALL;
    /** Whether an order may have made what is not in stock. */
    private static boolean craft = true;
    @Nullable
    private static Favourites favourites;

    private final BlockPos pos;
    private List<StockPayload.Entry> entries = List.of();
    private final List<StockPayload.Entry> shown = new ArrayList<>();
    private final List<Line> cart = new ArrayList<>();
    private int focus = -1;
    private Component message = Component.empty();
    private int messageTicks;
    private int busyTicks;
    private int scroll;
    private boolean dragging;
    private boolean settingAmount;
    private int age;
    private int left;
    private int top;
    private EditBox search;
    private EditBox amount;
    private PipeButton sortButton;
    private PipeButton viewButton;
    private PipeButton requestButton;
    private PipeButton clearButton;
    private PipeButton craftButton;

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
            // Several answers may come back for one order: a refusal is not hidden by a later success.
            boolean refusal = payload.message().get().getStyle().getColor() != null
                    && payload.message().get().getStyle().getColor().getValue() == ChatFormatting.RED.getColor();
            if (refusal || !screen.messageIsRefusal()) {
                screen.message = payload.message().get();
                screen.messageTicks = 120;
            }
        }
        screen.refresh();
    }

    private boolean messageIsRefusal() {
        return messageTicks > 0 && message.getStyle().getColor() != null
                && message.getStyle().getColor().getValue() == ChatFormatting.RED.getColor();
    }

    public BlockPos pos() {
        return pos;
    }

    private static Favourites favourites() {
        if (favourites == null)
            favourites = new Favourites(FMLPaths.CONFIGDIR.get().resolve("createpipes-favourites.txt"));
        return favourites;
    }

    private static boolean starred(ItemStack stack) {
        return favourites().contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
    }

    // ------------------------------------------------------------------ setting up

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        String oldSearch = search == null ? "" : search.getValue();
        search = addRenderableWidget(new EditBox(font, left + 12, top + 26, 94, 10,
                Component.translatable("createpipes.gui.request.search")));
        PipeGui.style(search, THEME);
        search.setHint(Component.translatable("createpipes.gui.request.search").withStyle(ChatFormatting.DARK_GRAY));
        search.setValue(oldSearch);
        search.setResponder(text -> {
            scroll = 0;
            refresh();
        });
        sortButton = addRenderableWidget(new PipeButton(THEME, ACCENT, left + 111, top + 23, 34, 14, Component.empty(),
                button -> {
                    sort = Sort.values()[(sort.ordinal() + 1) % Sort.values().length];
                    refresh();
                }));
        viewButton = addRenderableWidget(new PipeButton(THEME, ACCENT, left + 147, top + 23, 35, 14, Component.empty(),
                button -> {
                    view = View.values()[(view.ordinal() + 1) % View.values().length];
                    scroll = 0;
                    refresh();
                }));
        int row = top + CONTROLS_Y;
        addRenderableWidget(new PipeButton(THEME, ACCENT, left + 8, row, 14, 16, Component.literal("-"),
                button -> step(-1)));
        amount = addRenderableWidget(new EditBox(font, left + 28, row + 4, 34, 10,
                Component.translatable("createpipes.gui.request.amount")));
        PipeGui.style(amount, THEME);
        amount.setFilter(text -> text.matches("\\d{0,4}"));
        amount.setResponder(text -> {
            if (settingAmount || focus < 0 || focus >= cart.size() || text.isEmpty())
                return;
            Line line = cart.get(focus);
            line.count = Math.max(1, Math.min(limit(line.stack), Integer.parseInt(text)));
        });
        addRenderableWidget(new PipeButton(THEME, ACCENT, left + 66, row, 14, 16, Component.literal("+"),
                button -> step(1)));
        clearButton = addRenderableWidget(new PipeButton(THEME, ACCENT, left + 84, row, 18, 16,
                Component.empty(), button -> {
                    cart.clear();
                    focus = -1;
                    refresh();
                }).icon(PipeGui.CROSS));
        clearButton.setTooltip(Tooltip.create(Component.translatable("createpipes.gui.request.clear")));
        craftButton = addRenderableWidget(new PipeButton(THEME, CRAFT, left + 104, row, 18, 16,
                Component.empty(), button -> {
                    craft = !craft;
                    // What can no longer be made is cut back to what there is.
                    cart.removeIf(line -> (line.count = Math.min(line.count, limit(line.stack))) <= 0 || entryOf(line.stack) == null
                            || !craft && entryOf(line.stack).count() <= 0);
                    refresh();
                }).icon(PipeGui.symbol(PipeType.CRAFTING)).chosenWhen(() -> craft));
        requestButton = addRenderableWidget(new PipeButton(THEME, ACCENT, left + 124, row, 58, 16,
                Component.translatable("createpipes.gui.request.button"), button -> send()));
        setInitialFocus(search);
        refresh();
    }

    private void refresh() {
        shown.clear();
        String[] words = search == null ? new String[0] : search.getValue().toLowerCase(Locale.ROOT).trim().split("\\s+");
        for (StockPayload.Entry entry : entries) {
            if (view == View.STOCK && entry.count() <= 0 || view == View.CRAFTABLE && !entry.craftable()
                    || view == View.FAVOURITES && !starred(entry.stack()))
                continue;
            if (matches(entry.stack(), words))
                shown.add(entry);
        }
        Comparator<StockPayload.Entry> byName = Comparator.comparing(entry -> entry.stack().getHoverName().getString());
        Comparator<StockPayload.Entry> order = switch (sort) {
            case AMOUNT -> Comparator.comparingInt((StockPayload.Entry entry) -> -entry.count()).thenComparing(byName);
            case NAME -> byName;
            case MOD -> Comparator.comparing((StockPayload.Entry entry) -> namespace(entry.stack())).thenComparing(byName);
        };
        // Favourites first, whatever the order of the rest.
        shown.sort(Comparator.comparing((StockPayload.Entry entry) -> !starred(entry.stack())).thenComparing(order));
        scroll = Math.max(0, Math.min(scroll, maxScroll()));
        if (sortButton == null)
            return;
        String sortKey = "createpipes.gui.request.sort." + sort.name().toLowerCase(Locale.ROOT);
        sortButton.setMessage(Component.translatable(sortKey));
        sortButton.setTooltip(Tooltip.create(Component.translatable(sortKey + ".tooltip")));
        String viewKey = "createpipes.gui.request.view." + view.name().toLowerCase(Locale.ROOT);
        viewButton.setMessage(Component.translatable(viewKey));
        viewButton.setTooltip(Tooltip.create(Component.translatable(viewKey + ".tooltip")));
        requestButton.active = !cart.isEmpty();
        clearButton.active = !cart.isEmpty();
        craftButton.setTooltip(Tooltip.create(Component.translatable(craft ? "createpipes.gui.request.craft.on"
                : "createpipes.gui.request.craft.off")));
        focus = cart.isEmpty() ? -1 : Math.max(0, Math.min(focus, cart.size() - 1));
        amount.setEditable(focus >= 0);
        settingAmount = true;
        String text = focus >= 0 ? Integer.toString(cart.get(focus).count) : "";
        if (!amount.getValue().equals(text))
            amount.setValue(text);
        settingAmount = false;
    }

    private static String namespace(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace();
    }

    /** Every word must be in the name; a word starting with @ must be in the mod's id instead. */
    private static boolean matches(ItemStack stack, String[] words) {
        String name = null;
        for (String word : words) {
            if (word.isEmpty())
                continue;
            if (word.startsWith("@")) {
                if (!namespace(stack).contains(word.substring(1)))
                    return false;
                continue;
            }
            if (name == null)
                name = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
            if (!name.contains(word))
                return false;
        }
        return true;
    }

    // ------------------------------------------------------------------ the order

    @Nullable
    private StockPayload.Entry entryOf(ItemStack stack) {
        for (StockPayload.Entry entry : entries)
            if (ItemStack.isSameItemSameComponents(entry.stack(), stack))
                return entry;
        return null;
    }

    /** The most of this item that can be asked for: what is in stock, or plenty if it can be made. */
    private int limit(ItemStack stack) {
        StockPayload.Entry entry = entryOf(stack);
        if (entry == null)
            return 1;
        return entry.craftable() && craft ? MAX_AMOUNT : Math.min(MAX_AMOUNT, entry.count());
    }

    private int lineOf(ItemStack stack) {
        for (int i = 0; i < cart.size(); i++)
            if (ItemStack.isSameItemSameComponents(cart.get(i).stack, stack))
                return i;
        return -1;
    }

    private void add(ItemStack stack, int delta) {
        int index = lineOf(stack);
        if (index < 0) {
            if (delta <= 0)
                return;
            if (cart.size() >= MAX_LINES) {
                say(Component.translatable("createpipes.gui.request.order_full").withStyle(ChatFormatting.RED));
                return;
            }
            if (limit(stack) <= 0) {
                say(Component.translatable("createpipes.gui.request.craft.needed").withStyle(ChatFormatting.RED));
                return;
            }
            cart.add(new Line(stack.copyWithCount(1)));
            index = cart.size() - 1;
        }
        Line line = cart.get(index);
        line.count = Math.min(limit(stack), line.count + delta);
        focus = index;
        if (line.count <= 0)
            cart.remove(index);
        refresh();
    }

    private void step(int direction) {
        if (focus >= 0 && focus < cart.size())
            add(cart.get(focus).stack, direction * (hasShiftDown() ? 16 : 1));
    }

    private void send() {
        if (cart.isEmpty())
            return;
        for (Line line : cart)
            PacketDistributor.sendToServer(new OrderPayload(pos, line.stack, line.count, craft));
        cart.clear();
        focus = -1;
        busyTicks = 60;
        messageTicks = 0;
        refresh();
    }

    private void say(Component text) {
        message = text;
        messageTicks = 80;
    }

    // ------------------------------------------------------------------ input

    private int maxScroll() {
        return Math.max(0, (shown.size() + COLUMNS - 1) / COLUMNS - ROWS);
    }

    @Override
    public void tick() {
        super.tick();
        if (messageTicks > 0)
            messageTicks--;
        if (busyTicks > 0)
            busyTicks--;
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

    private int cartAt(double mouseX, double mouseY) {
        int column = (int) Math.floor((mouseX - left - GRID_X) / 18);
        if (column < 0 || column >= MAX_LINES || mouseY < top + CART_Y || mouseY >= top + CART_Y + 18)
            return -1;
        return column < cart.size() ? column : -1;
    }

    private boolean overBar(double mouseX, double mouseY) {
        return mouseX >= left + BAR_X && mouseX < left + BAR_X + 9 && mouseY >= top + GRID_Y
                && mouseY < top + GRID_Y + ROWS * 18;
    }

    private void dragTo(double mouseY) {
        float fraction = (float) ((mouseY - top - GRID_Y - 6) / (ROWS * 18 - 12));
        scroll = Math.round(Math.max(0f, Math.min(1f, fraction)) * maxScroll());
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        StockPayload.Entry entry = entryAt(mouseX, mouseY);
        if (entry != null) {
            if (button == 2) {
                favourites().toggle(BuiltInRegistries.ITEM.getKey(entry.stack().getItem()).toString());
                refresh();
            } else if (button == 1)
                add(entry.stack(), hasShiftDown() ? -MAX_AMOUNT : -1);
            else
                add(entry.stack(), hasShiftDown() ? entry.stack().getMaxStackSize() : hasControlDown() ? 10 : 1);
            return true;
        }
        int line = cartAt(mouseX, mouseY);
        if (line >= 0) {
            if (button == 1)
                add(cart.get(line).stack, -MAX_AMOUNT);
            else
                focus = line;
            refresh();
            return true;
        }
        if (overBar(mouseX, mouseY) && maxScroll() > 0) {
            dragging = true;
            dragTo(mouseY);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragging) {
            dragTo(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY == 0)
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        int line = cartAt(mouseX, mouseY);
        if (line >= 0) {
            add(cart.get(line).stack, (int) Math.signum(scrollY) * (hasShiftDown() ? 16 : 1));
            return true;
        }
        scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.signum(scrollY)));
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Enter sends the order from anywhere on the screen.
        if ((keyCode == 257 || keyCode == 335) && !cart.isEmpty()) {
            send();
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

    // ------------------------------------------------------------------ drawing

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        PipeGui.panel(graphics, THEME, left, top, WIDTH, HEIGHT, ACCENT);
        PipeGui.badge(graphics, PipeType.REQUEST, left + 6, top + 4);
        PipeGui.title(graphics, font, THEME, title, left + 22, top + 6);
        Component kinds = Component.translatable("createpipes.gui.request.kinds", entries.size());
        int kindsX = left + WIDTH - 8 - font.width(kinds);
        graphics.drawString(font, kinds, kindsX, top + 6, THEME.textDim(), false);
        PipeGui.lamp(graphics, kindsX - 9, top + 7, busyTicks > 0 ? PipeStatus.ACTIVE
                : messageIsRefusal() ? PipeStatus.FAULT : entries.isEmpty() ? PipeStatus.OFF : PipeStatus.LINKED);

        PipeGui.well(graphics, THEME, left + 8, top + 23, 100, 14);
        for (int row = 0; row < ROWS; row++)
            for (int column = 0; column < COLUMNS; column++)
                PipeGui.slot(graphics, THEME, left + GRID_X + column * 18, top + GRID_Y + row * 18);
        int max = maxScroll();
        PipeGui.scrollBar(graphics, THEME, left + BAR_X, top + GRID_Y, 9, ROWS * 18, max == 0 ? 0 : scroll / (float) max,
                ROWS / (float) (ROWS + max), max == 0 ? THEME.slotLight() : ACCENT, dragging);

        graphics.drawString(font, Component.translatable("createpipes.gui.request.order"), left + 8, top + 153,
                THEME.textDim(), false);
        if (!cart.isEmpty()) {
            int total = 0;
            for (Line line : cart)
                total += line.count;
            Component items = Component.translatable("createpipes.gui.request.items", String.format("%,d", total));
            graphics.drawString(font, items, left + GRID_X + COLUMNS * 18 - font.width(items), top + 153, ACCENT, false);
        }
        for (int column = 0; column < MAX_LINES; column++) {
            int x = left + GRID_X + column * 18;
            if (column < cart.size())
                PipeGui.ghostSlot(graphics, THEME, x, top + CART_Y, ACCENT);
            else
                PipeGui.slot(graphics, THEME, x, top + CART_Y);
            if (column == focus)
                PipeGui.outline(graphics, x, top + CART_Y, 18, 18, ACCENT);
        }
        PipeGui.well(graphics, THEME, left + 24, top + CONTROLS_Y, 40, 16);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        StockPayload.Entry hovered = entryAt(mouseX, mouseY);
        for (int row = 0; row < ROWS; row++)
            for (int column = 0; column < COLUMNS; column++) {
                int index = (row + scroll) * COLUMNS + column;
                if (index >= shown.size())
                    break;
                StockPayload.Entry entry = shown.get(index);
                int x = left + GRID_X + column * 18 + 1;
                int y = top + GRID_Y + row * 18 + 1;
                int line = lineOf(entry.stack());
                if (line >= 0)
                    graphics.fill(x, y, x + 16, y + 16, PipeGui.alpha(ACCENT, 0x48));
                if (entry == hovered)
                    graphics.fill(x, y, x + 16, y + 16, 0x30FFFFFF);
                graphics.renderItem(entry.stack(), x, y);
                if (entry.count() > 0)
                    PipeGui.count(graphics, font, PipeGui.compact(entry.count()), x, y, 0xFFFFFFFF);
                else
                    PipeGui.count(graphics, font, "+", x, y, craft ? CRAFT : THEME.textDim());
                if (starred(entry.stack())) {
                    // A gold star in the corner.
                    graphics.pose().pushPose();
                    graphics.pose().translate(0, 0, 300);
                    graphics.fill(x + 1, y, x + 2, y + 3, STAR);
                    graphics.fill(x, y + 1, x + 3, y + 2, STAR);
                    graphics.pose().popPose();
                }
                if (entry.craftable() && entry.count() > 0) {
                    // A violet corner: there is stock, and more can be made.
                    graphics.pose().pushPose();
                    graphics.pose().translate(0, 0, 300);
                    graphics.fill(x + 12, y, x + 16, y + 1, CRAFT);
                    graphics.fill(x + 14, y + 1, x + 16, y + 2, CRAFT);
                    graphics.fill(x + 15, y + 2, x + 16, y + 4, CRAFT);
                    graphics.pose().popPose();
                }
                if (line >= 0)
                    PipeGui.tag(graphics, font, PipeGui.compact(cart.get(line).count), x, y, ACCENT);
            }
        if (shown.isEmpty()) {
            Component none = Component.translatable(entries.isEmpty() ? "createpipes.request.empty"
                    : "createpipes.gui.request.no_match");
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 300);
            graphics.drawCenteredString(font, none, left + GRID_X + COLUMNS * 9, top + GRID_Y + ROWS * 9 - 4,
                    THEME.textDim());
            graphics.pose().popPose();
        }
        for (int i = 0; i < cart.size(); i++) {
            Line line = cart.get(i);
            int x = left + GRID_X + i * 18 + 1;
            graphics.renderItem(line.stack, x, top + CART_Y + 1);
            PipeGui.count(graphics, font, PipeGui.compact(line.count), x, top + CART_Y + 1, 0xFFFFFFFF);
        }
        if (cart.isEmpty())
            graphics.drawString(font, Component.translatable("createpipes.gui.request.order_hint"), left + GRID_X + 5,
                    top + CART_Y + 5, PipeGui.alpha(THEME.textDim(), 0xA0), false);

        int lineY = top + HEIGHT - 13;
        if (messageTicks > 0)
            graphics.drawString(font, message, left + 8, lineY, 0xFFFFFFFF, false);
        else
            graphics.drawString(font, Component.translatable("createpipes.gui.request.hint"), left + 8, lineY,
                    THEME.textDim(), false);

        if (hovered != null) {
            graphics.renderComponentTooltip(font, tooltip(hovered), mouseX, mouseY);
            return;
        }
        int line = cartAt(mouseX, mouseY);
        if (line >= 0) {
            List<Component> lines = new ArrayList<>();
            lines.add(cart.get(line).stack.getHoverName());
            lines.add(Component.translatable("createpipes.gui.request.ordering", String.format("%,d", cart.get(line).count))
                    .withStyle(style -> style.withColor(ACCENT & 0xFFFFFF)));
            lines.add(Component.translatable("createpipes.gui.request.line_hint").withStyle(ChatFormatting.DARK_GRAY));
            graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
        }
    }

    private List<Component> tooltip(StockPayload.Entry entry) {
        List<Component> lines = new ArrayList<>(getTooltipFromItem(Minecraft.getInstance(), entry.stack()));
        int at = 1;
        if (entry.count() > 0)
            lines.add(at++, Component.translatable("createpipes.gui.request.in_stock", String.format("%,d", entry.count()))
                    .withStyle(style -> style.withColor(ACCENT & 0xFFFFFF)));
        if (entry.craftable())
            lines.add(at++, Component.translatable("createpipes.gui.request.craftable")
                    .withStyle(style -> style.withColor(CRAFT & 0xFFFFFF)));
        int line = lineOf(entry.stack());
        if (line >= 0)
            lines.add(at, Component.translatable("createpipes.gui.request.ordering",
                    String.format("%,d", cart.get(line).count)).withStyle(ChatFormatting.WHITE));
        if (starred(entry.stack()))
            lines.add(at, Component.translatable("createpipes.gui.request.favourite")
                    .withStyle(style -> style.withColor(STAR & 0xFFFFFF)));
        lines.add(Component.translatable("createpipes.gui.request.click_hint").withStyle(ChatFormatting.DARK_GRAY));
        lines.add(Component.translatable("createpipes.gui.request.click_hint2").withStyle(ChatFormatting.DARK_GRAY));
        lines.add(Component.translatable("createpipes.gui.request.click_hint3").withStyle(ChatFormatting.DARK_GRAY));
        return lines;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
