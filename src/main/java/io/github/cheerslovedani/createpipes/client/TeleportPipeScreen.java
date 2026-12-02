package io.github.cheerslovedani.createpipes.client;

import io.github.cheerslovedani.createpipes.block.PipeStatus;
import io.github.cheerslovedani.createpipes.blockentity.TeleportPipeBlockEntity;
import io.github.cheerslovedani.createpipes.blockentity.TeleportPipeBlockEntity.Mode;
import io.github.cheerslovedani.createpipes.client.PipeGui.PipeButton;
import io.github.cheerslovedani.createpipes.menu.TeleportPipeMenu;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * The channel of a teleport pipe in large figures between a minus and a plus, the three modes side
 * by side, and a switch between the owner's own channels and everyone's. A strip at the bottom says
 * how many pipes this one sends to.
 */
public class TeleportPipeScreen extends AbstractContainerScreen<TeleportPipeMenu> {
    private static final PipeGui.Theme THEME = PipeGui.TECH;
    private static final int ACCENT = PipeGui.accent(PipeType.TELEPORT);
    private static final int WELL_Y = 24;
    private static final int MODE_Y = 66;
    private static final int OWNER_Y = 86;
    private static final int STRIP_Y = 106;
    /** The controls only the owner may use. */
    private final java.util.List<PipeButton> owned = new java.util.ArrayList<>();

    public TeleportPipeScreen(TeleportPipeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 127;
    }

    private void press(int id) {
        if (minecraft != null && minecraft.gameMode != null && menu.editable())
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    /** Which channel step a click means: one, ten with Shift, a hundred with Ctrl. */
    private static int step(boolean up) {
        return (hasControlDown() ? 4 : hasShiftDown() ? 2 : 0) + (up ? 0 : 1);
    }

    @Override
    protected void init() {
        super.init();
        Tooltip steps = Tooltip.create(Component.translatable("createpipes.gui.teleport.steps"));
        PipeButton minus = new PipeButton(THEME, ACCENT, leftPos + 12, topPos + WELL_Y + 5, 22, 20,
                Component.literal("-"), button -> press(TeleportPipeMenu.BUTTON_CHANNEL + step(false)));
        PipeButton plus = new PipeButton(THEME, ACCENT, leftPos + imageWidth - 34, topPos + WELL_Y + 5, 22, 20,
                Component.literal("+"), button -> press(TeleportPipeMenu.BUTTON_CHANNEL + step(true)));
        minus.setTooltip(steps);
        plus.setTooltip(steps);
        owned.clear();
        owned.add(addRenderableWidget(minus));
        owned.add(addRenderableWidget(plus));
        for (Mode mode : Mode.values()) {
            PipeButton button = new PipeButton(THEME, ACCENT, leftPos + 8 + mode.ordinal() * 54, topPos + MODE_Y, 52, 16,
                    Component.translatable("createpipes.gui.teleport.mode." + mode.key()),
                    pressed -> press(TeleportPipeMenu.BUTTON_MODE + mode.ordinal()))
                    .chosenWhen(() -> menu.mode() == mode);
            owned.add(button);
            button.setTooltip(Tooltip.create(Component.translatable("createpipes.gui.teleport.mode." + mode.key()
                    + ".tooltip")));
            addRenderableWidget(button);
        }
        PipeButton open = new PipeButton(THEME, ACCENT, leftPos + 8, topPos + OWNER_Y, 52, 16, Component.empty(),
                pressed -> press(TeleportPipeMenu.BUTTON_PUBLIC)) {
            @Override
            public Component getMessage() {
                return Component.translatable(menu.isPublic() ? "createpipes.gui.teleport.public"
                        : "createpipes.gui.teleport.private");
            }
        }.chosenWhen(menu::isPublic);
        open.setTooltip(Tooltip.create(Component.translatable("createpipes.gui.teleport.public.tooltip")));
        owned.add(addRenderableWidget(open));
        containerTick();
    }

    /** Whether this player may change anything arrives a moment after the screen opens. */
    @Override
    protected void containerTick() {
        super.containerTick();
        for (PipeButton button : owned)
            button.active = menu.editable();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        PipeGui.panel(graphics, THEME, leftPos, topPos, imageWidth, imageHeight, ACCENT);
        PipeGui.badge(graphics, PipeType.TELEPORT, leftPos + 6, topPos + 4);
        PipeGui.well(graphics, THEME, leftPos + 8, topPos + WELL_Y, imageWidth - 16, 30);
        PipeGui.well(graphics, THEME, leftPos + 8, topPos + STRIP_Y, imageWidth - 16, 13);
        boolean sends = menu.mode().sends();
        PipeGui.lamp(graphics, leftPos + 12, topPos + STRIP_Y + 4,
                !sends || menu.receivers() > 0 ? PipeStatus.LINKED : PipeStatus.FAULT);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        PipeGui.title(graphics, font, THEME, title, 22, 6);
        // The channel, twice the size of anything else on the screen.
        String number = String.format("%04d", menu.channel());
        graphics.pose().pushPose();
        graphics.pose().translate(imageWidth / 2f, WELL_Y + 8, 0);
        graphics.pose().scale(2f, 2f, 1f);
        graphics.drawString(font, number, -font.width(number) / 2, 0, ACCENT, false);
        graphics.pose().popPose();
        Component channel = Component.translatable("createpipes.gui.teleport.channel");
        graphics.drawString(font, channel, imageWidth / 2 - font.width(channel) / 2, WELL_Y + 33, THEME.textDim(), false);
        Component owner = menu.isPublic() ? Component.translatable("createpipes.gui.teleport.shared")
                : Component.translatable("createpipes.gui.teleport.owned", ownerName());
        graphics.drawString(font, font.plainSubstrByWidth(owner.getString(), imageWidth - 74), 66, OWNER_Y + 4,
                menu.editable() ? THEME.text() : THEME.textDim(), false);
        boolean sends = menu.mode().sends();
        Component status = !sends ? Component.translatable("createpipes.gui.teleport.receiving")
                : menu.receivers() == 0 ? Component.translatable("createpipes.gui.teleport.alone")
                : Component.translatable("createpipes.gui.teleport.linked", menu.receivers());
        graphics.drawString(font, status, 21, STRIP_Y + 3, sends && menu.receivers() == 0 ? PipeGui.BAD : THEME.text(),
                false);
    }

    private String ownerName() {
        if (minecraft != null && minecraft.level != null
                && minecraft.level.getBlockEntity(menu.pos()) instanceof TeleportPipeBlockEntity pipe
                && !pipe.ownerName().isEmpty())
            return pipe.ownerName();
        return "?";
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0 && isHovering(8, WELL_Y, imageWidth - 16, 30, mouseX, mouseY)) {
            press(TeleportPipeMenu.BUTTON_CHANNEL + step(scrollY > 0));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
}
