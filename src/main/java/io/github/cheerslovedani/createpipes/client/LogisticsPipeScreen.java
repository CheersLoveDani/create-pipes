package io.github.cheerslovedani.createpipes.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import org.anti_ad.mc.ipn.api.IPNIgnore;

import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.content.processing.recipe.HeatCondition;

import io.github.cheerslovedani.createpipes.block.PipeStatus;
import io.github.cheerslovedani.createpipes.blockentity.LogisticsPipeBlockEntity;
import io.github.cheerslovedani.createpipes.blockentity.LogisticsPipeBlockEntity.Fault;
import io.github.cheerslovedani.createpipes.client.PipeGui.PipeButton;
import io.github.cheerslovedani.createpipes.item.ModuleItem;
import io.github.cheerslovedani.createpipes.logistics.Machine;
import io.github.cheerslovedani.createpipes.menu.LogisticsPipeMenu;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import yalter.mousetweaks.api.MouseTweaksDisableWheelTweak;

/**
 * Settings of a sink, supplier or crafting pipe. The header carries the pipe's own mark, and a
 * strip under the filters shows what its lamps show, in words. The mouse wheel over a slot
 * changes its amount.
 *
 * <p>A crafting pipe also has a line about the machine it stands against: what that machine
 * does, whether it has a recipe for what is set, and what else the recipe needs. With the
 * output still empty, what the machine would make is shown faintly in the output slot; a click
 * takes it.
 */
@IPNIgnore
@MouseTweaksDisableWheelTweak
public class LogisticsPipeScreen extends AbstractContainerScreen<LogisticsPipeMenu> {
    private static final PipeGui.Theme THEME = PipeGui.TECH;
    private static final int BAR_Y = 20;
    private static final int BAR_HEIGHT = 22;
    private final int accent;
    /** How far the crafting pipe's machine line moves everything down. */
    private final int top;
    private final int stripY;

    @Nullable
    private Machine machine;
    private List<Machine.Match> matches = List.of();
    /** The recipe that makes the output set, or the first that fits. */
    @Nullable
    private Machine.Match match;
    private String checked = "";
    private Component barTitle = Component.empty();
    private Component barLine = Component.empty();
    private int barColour;

    public LogisticsPipeScreen(LogisticsPipeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        accent = PipeGui.accent(menu.kind());
        top = menu.top();
        stripY = 81 + top;
        imageHeight = 191 + top;
        inventoryLabelY = 98 + top;
    }

    @Override
    protected void init() {
        super.init();
        // What this pipe is for, in the words of its item tooltip.
        String help = Component.translatable("block.createpipes." + menu.kind().id() + ".tooltip.summary").getString()
                .replace("_", "");
        PipeButton helpButton = new PipeButton(THEME, accent, leftPos + imageWidth - 19, topPos + 4, 12, 12,
                Component.empty(), button -> {
                }).icon(PipeGui.QUESTION);
        helpButton.setTooltip(Tooltip.create(Component.literal(help)));
        addRenderableWidget(helpButton);
        PipeButton clear = new PipeButton(THEME, accent, leftPos + imageWidth - 33, topPos + 4, 12, 12,
                Component.empty(), button -> {
                    if (minecraft != null && minecraft.gameMode != null)
                        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, LogisticsPipeMenu.BUTTON_CLEAR);
                }).icon(PipeGui.CROSS);
        clear.setTooltip(Tooltip.create(Component.translatable("createpipes.gui.clear_filters")));
        if (menu.kind() != PipeType.SATELLITE)
            addRenderableWidget(clear);
        if (menu.kind() == PipeType.SINK || menu.kind() == PipeType.FIREWALL) {
            PipeButton mode = new PipeButton(THEME, accent, leftPos + 78, topPos + 42, 90, 16, Component.empty(),
                    button -> press(LogisticsPipeMenu.BUTTON_MODE)) {
                @Override
                public Component getMessage() {
                    return Component.translatable(modeKey());
                }

                @Override
                protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
                    setTooltip(Tooltip.create(Component.translatable(modeKey() + ".tooltip")));
                    super.renderWidget(graphics, mouseX, mouseY, partialTick);
                }
            }.icon(PipeGui.CYCLE);
            addRenderableWidget(mode);
        }
        if (menu.kind() == PipeType.SATELLITE) {
            addRenderableWidget(new PipeButton(THEME, accent, leftPos + 44, topPos + 27, 22, 20, Component.literal("-"),
                    button -> press(LogisticsPipeMenu.BUTTON_SATELLITE_DOWN)));
            addRenderableWidget(new PipeButton(THEME, accent, leftPos + imageWidth - 66, topPos + 27, 22, 20,
                    Component.literal("+"), button -> press(LogisticsPipeMenu.BUTTON_SATELLITE_UP)));
        }
        if (menu.kind() == PipeType.CRAFTING) {
            PipeButton satellite = new PipeButton(THEME, accent, leftPos + 147, topPos + top + 24, 21, 14, Component.empty(),
                    button -> press(hasShiftDown() ? LogisticsPipeMenu.BUTTON_SATELLITE_DOWN
                            : LogisticsPipeMenu.BUTTON_SATELLITE_UP)) {
                @Override
                public Component getMessage() {
                    // "#", not "S": in the game's font an S beside a digit reads as a 5.
                    return Component.literal(menu.satellite() == 0 ? "#-" : "#" + menu.satellite());
                }

                @Override
                protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
                    setTooltip(Tooltip.create(menu.satellite() == 0
                            ? Component.translatable("createpipes.gui.satellite.crafting.off")
                            : Component.translatable("createpipes.gui.satellite.crafting", menu.satellite())));
                    super.renderWidget(graphics, mouseX, mouseY, partialTick);
                }
            }.chosenWhen(() -> menu.satellite() > 0);
            addRenderableWidget(satellite);
        }
        lookAtMachine();
    }

    private void press(int id) {
        if (minecraft != null && minecraft.gameMode != null)
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    private String modeKey() {
        return menu.kind() == PipeType.SINK
                ? "createpipes.gui.sink.mode." + LogisticsPipeBlockEntity.SinkMode.byId(menu.mode()).key()
                : "createpipes.gui.firewall.mode." + (menu.mode() & 1);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        lookAtMachine();
    }

    // ------------------------------------------------------------------ the machine

    private Slot outputSlot() {
        return menu.slots.get(LogisticsPipeBlockEntity.OUTPUT);
    }

    /** Finds the machine and its recipes again; the recipes only when something changed. */
    private void lookAtMachine() {
        if (menu.kind() != PipeType.CRAFTING || minecraft == null || minecraft.level == null)
            return;
        machine = menu.machine();
        List<ItemStack> inputs = menu.inputs();
        StringBuilder state = new StringBuilder(machine == null ? "none" : machine.process().name() + machine.icon());
        for (ItemStack input : inputs)
            state.append('|').append(input);
        if (!state.toString().equals(checked)) {
            checked = state.toString();
            matches = machine == null ? List.of() : machine.matches(minecraft.level, inputs);
        }
        ItemStack output = outputSlot().getItem();
        match = Machine.pick(matches, output);
        if (machine == null) {
            say("createpipes.gui.machine.none", Component.translatable("createpipes.gui.machine.none.hint"),
                    THEME.textDim());
            return;
        }
        if (machine.process() == Machine.Process.OTHER) {
            barTitle = machine.icon().isEmpty() ? Component.translatable("createpipes.gui.machine.none")
                    : machine.icon().getHoverName();
            barLine = Component.translatable("createpipes.gui.machine.other");
            barColour = THEME.textDim();
            return;
        }
        String title = machine.process().key();
        if (inputs.isEmpty())
            say(title, Component.translatable("createpipes.gui.machine.inputs"), THEME.textDim());
        else if (match == null)
            say(title, Component.translatable("createpipes.gui.machine.no_recipe"), PipeGui.WARN);
        else if (output.isEmpty())
            say(title, Component.translatable("createpipes.gui.machine.makes", named(match.result())), THEME.text());
        else if (!ItemStack.isSameItemSameComponents(match.result(), output))
            say(title, Component.translatable("createpipes.gui.machine.makes_other", named(match.result())), PipeGui.WARN);
        else if (!machine.hotEnough(match))
            say(title, Component.translatable("createpipes.gui.machine.heat."
                    + match.heat().name().toLowerCase(Locale.ROOT)), PipeGui.BAD);
        else if (match.fluid() != null)
            say(title, Component.translatable("createpipes.gui.machine.fluid", match.fluid()), THEME.text());
        else
            say(title, Component.translatable("createpipes.gui.machine.ok"), PipeGui.GOOD);
    }

    private void say(String titleKey, Component line, int colour) {
        barTitle = Component.translatable(titleKey);
        barLine = line;
        barColour = colour;
    }

    private static Component named(ItemStack stack) {
        return stack.getCount() > 1 ? Component.literal(stack.getCount() + " ").append(stack.getHoverName())
                : stack.getHoverName();
    }

    /** The output slot is empty and the machine would make something of the inputs. */
    private boolean offersOutput() {
        return menu.kind() == PipeType.CRAFTING && match != null && !outputSlot().hasItem();
    }

    private boolean overBar(double mouseX, double mouseY) {
        return menu.kind() == PipeType.CRAFTING && mouseX >= leftPos + 8 && mouseX < leftPos + imageWidth - 8
                && mouseY >= topPos + BAR_Y && mouseY < topPos + BAR_Y + BAR_HEIGHT;
    }

    private int flameColour() {
        if (machine == null)
            return 0;
        boolean needsHeat = match != null && match.heat() != HeatCondition.NONE;
        if (needsHeat && !machine.hotEnough(match))
            return PipeGui.BAD;
        if (machine.heat() == HeatLevel.SEETHING)
            return 0xFF5CC8FF;
        if (machine.process().burnsFuel() || machine.heat().isAtLeast(HeatLevel.FADING))
            return 0xFFFF9A2E;
        return 0;
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (menu.hasAmounts())
            for (int i = 0; i < menu.ghostSlotCount(); i++) {
                Slot slot = menu.slots.get(i);
                if (slot.hasItem())
                    PipeGui.count(graphics, font, PipeGui.compact(menu.amount(i)), leftPos + slot.x, topPos + slot.y,
                            0xFFFFFFFF);
            }
        if (offersOutput()) {
            // What the machine would make, faint until it is taken as the output.
            Slot slot = outputSlot();
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            graphics.renderItem(match.result(), x, y);
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 250);
            graphics.fill(x, y, x + 16, y + 16, PipeGui.alpha(THEME.slot(), 0xA0));
            graphics.pose().popPose();
            if (match.result().getCount() > 1)
                PipeGui.count(graphics, font, String.valueOf(match.result().getCount()), x, y, THEME.textDim());
        }
        renderTooltip(graphics, mouseX, mouseY);
        if (offersOutput() && hoveredSlot == outputSlot() && menu.getCarried().isEmpty())
            graphics.renderComponentTooltip(font, List.of(named(match.result()),
                    Component.translatable("createpipes.gui.machine.set_output").withStyle(ChatFormatting.DARK_GRAY)),
                    mouseX, mouseY);
        else if (overBar(mouseX, mouseY) && machine != null && menu.getCarried().isEmpty())
            graphics.renderComponentTooltip(font, barTooltip(), mouseX, mouseY);
        else if (menu.kind() == PipeType.CRAFTING && hoveredSlot != null && !hoveredSlot.hasItem()
                && hoveredSlot.index >= LogisticsPipeBlockEntity.BYPRODUCT && hoveredSlot.index < menu.ghostSlotCount()
                && menu.getCarried().isEmpty())
            graphics.renderTooltip(font, Component.translatable("createpipes.gui.byproduct"), mouseX, mouseY);
    }

    private List<Component> barTooltip() {
        List<Component> lines = new ArrayList<>();
        lines.add(machine.icon().getHoverName());
        if (!machine.holder().isEmpty()) {
            lines.add(Component.translatable("createpipes.gui.machine.on", machine.holder().getHoverName())
                    .withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("createpipes.gui.machine.burner."
                    + machine.heat().name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.GRAY));
        }
        if (machine.process() != Machine.Process.OTHER)
            lines.add(barLine.copy().withStyle(ChatFormatting.DARK_GRAY));
        return lines;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        PipeGui.panel(graphics, THEME, leftPos, topPos, imageWidth, imageHeight, accent);
        PipeGui.badge(graphics, menu.kind(), leftPos + 6, topPos + 4);
        for (int i = 0; i < menu.slots.size(); i++) {
            Slot slot = menu.slots.get(i);
            if (i < menu.ghostSlotCount())
                PipeGui.ghostSlot(graphics, THEME, leftPos + slot.x - 1, topPos + slot.y - 1, accent);
            else
                PipeGui.slot(graphics, THEME, leftPos + slot.x - 1, topPos + slot.y - 1);
        }
        if (menu.kind() == PipeType.CRAFTING) {
            machineBar(graphics);
            // Chevrons running from what goes in to what comes out.
            int phase = (int) ((System.currentTimeMillis() / 120) % 3);
            for (int i = 0; i < 3; i++) {
                int x = leftPos + 93 + i * 8;
                int colour = i == phase ? 0xFFFFFFFF : PipeGui.alpha(accent, i < phase ? 0xFF : 0x80);
                for (int step = 0; step < 4; step++) {
                    graphics.fill(x + step, topPos + top + 47 + step, x + step + 2, topPos + top + 48 + step, colour);
                    graphics.fill(x + step, topPos + top + 54 - step, x + step + 2, topPos + top + 55 - step, colour);
                }
            }
            int flame = flameColour();
            if (flame != 0)
                PipeGui.icon(graphics, PipeGui.FLAME, leftPos + 101, topPos + top + 64, 1, flame);
            if (menu.satellite() > 0) {
                // The row that goes to the satellite, marked in its colour.
                int mark = PipeGui.accent(PipeType.SATELLITE);
                int y = topPos + top + 59;
                graphics.fill(leftPos + 26, y, leftPos + 28, y + 18, mark);
                graphics.fill(leftPos + 84, y, leftPos + 86, y + 18, mark);
                PipeGui.icon(graphics, PipeGui.symbol(PipeType.SATELLITE), leftPos + 16, y + 6, 1, mark);
            }
        }
        if (menu.kind() == PipeType.SATELLITE) {
            PipeGui.well(graphics, THEME, leftPos + 40, topPos + 22, imageWidth - 80, 30);
        }
        if (menu.kind() == PipeType.CHASSIS) {
            PipeGui.well(graphics, THEME, leftPos + 78, topPos + 22, 90, 58);
            for (int i = 0; i < LogisticsPipeBlockEntity.MODULES; i++) {
                Slot slot = menu.slots.get(menu.moduleStart() + i);
                PipeGui.slot(graphics, THEME, leftPos + slot.x - 1, topPos + slot.y - 1);
            }
        }
        PipeGui.well(graphics, THEME, leftPos + 8, topPos + stripY, imageWidth - 16, 13);
        PipeGui.lamp(graphics, leftPos + 12, topPos + stripY + 4, menu.status());
    }

    /** The machine's own item, with the block it works on small in its corner. */
    private void machineBar(GuiGraphics graphics) {
        int x = leftPos + 8;
        int y = topPos + BAR_Y;
        PipeGui.well(graphics, THEME, x, y, imageWidth - 16, BAR_HEIGHT);
        graphics.fill(x + 1, y + 1, x + 21, y + BAR_HEIGHT - 1, PipeGui.alpha(accent, 0x30));
        graphics.fill(x + 21, y + 1, x + 22, y + BAR_HEIGHT - 1, PipeGui.alpha(accent, 0x90));
        if (machine == null || machine.icon().isEmpty()) {
            PipeGui.icon(graphics, PipeGui.QUESTION, x + 8, y + 8, 1, THEME.textDim());
            return;
        }
        graphics.renderItem(machine.icon(), x + 3, y + 3);
        if (!machine.holder().isEmpty()) {
            graphics.pose().pushPose();
            graphics.pose().translate(x + 12, y + 12, 160);
            graphics.pose().scale(0.5f, 0.5f, 1f);
            graphics.renderItem(machine.holder(), 0, 0);
            graphics.pose().popPose();
        }
        if (machine.process() == Machine.Process.OTHER)
            return;
        // On the right: does the recipe hold?
        String[] mark = match == null ? PipeGui.QUESTION : barColour == PipeGui.GOOD ? PipeGui.CHECK
                : barColour == PipeGui.BAD ? PipeGui.FLAME : null;
        if (mark != null && !menu.inputs().isEmpty())
            PipeGui.icon(graphics, mark, leftPos + imageWidth - 19, y + 8, 1, barColour);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        PipeGui.title(graphics, font, THEME, title, 22, 6);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, THEME.textDim(), false);
        if (menu.kind() == PipeType.CRAFTING) {
            int room = imageWidth - 16 - 26 - (barColour == PipeGui.GOOD || barColour == PipeGui.BAD || match == null ? 14 : 2);
            graphics.drawString(font, font.plainSubstrByWidth(barTitle.getString(), room), 34, BAR_Y + 3,
                    machine == null ? THEME.textDim() : THEME.text(), false);
            graphics.drawString(font, font.plainSubstrByWidth(barLine.getString(), room), 34, BAR_Y + 12, barColour, false);
        }
        if (menu.kind() == PipeType.SATELLITE) {
            String number = menu.satellite() == 0 ? "-" : String.valueOf(menu.satellite());
            graphics.pose().pushPose();
            graphics.pose().translate(imageWidth / 2f, 30, 0);
            graphics.pose().scale(2f, 2f, 1f);
            graphics.drawString(font, number, -font.width(number) / 2, 0, accent, false);
            graphics.pose().popPose();
            int y = 55;
            for (var line : font.split(Component.translatable("createpipes.gui.satellite.hint"), imageWidth - 24)) {
                graphics.drawString(font, line, 12, y, THEME.textDim(), false);
                y += 8;
            }
        }
        if (menu.kind() == PipeType.CHASSIS) {
            Component label = Component.translatable("createpipes.gui.modules");
            graphics.drawString(font, label, 123 - font.width(label) / 2, 25, THEME.textDim(), false);
        }
        PipeStatus status = menu.status();
        Fault fault = menu.fault();
        boolean wrong = status == PipeStatus.FAULT && fault != Fault.NONE;
        Component text = wrong ? Component.translatable("createpipes.goggles.fault." + fault.key())
                : Component.translatable("createpipes.gui.status." + status.getSerializedName());
        graphics.drawString(font, text, 21, stripY + 3, wrong ? PipeGui.BAD : status == PipeStatus.OFF
                ? THEME.textDim() : THEME.text(), false);
        if (wrong)
            return;
        Component hint = menu.hasAmounts() ? Component.translatable("createpipes.gui.scroll_amount")
                : menu.kind() == PipeType.SINK ? sinkHint()
                : menu.kind() == PipeType.FIREWALL ? Component.translatable("createpipes.gui.firewall."
                        + (menu.hasNoFilters() ? (menu.mode() == 0 ? "none" : "all") : menu.mode() == 0 ? "some" : "rest"))
                : menu.kind() == PipeType.SATELLITE ? Component.translatable(menu.satellite() == 0
                        ? "createpipes.gui.satellite.off" : "createpipes.gui.satellite.number", menu.satellite())
                : menu.kind() == PipeType.CHASSIS && menu.hasModule(ModuleItem.Kind.SINK) && menu.hasNoFilters()
                        ? Component.translatable("createpipes.gui.sink_default")
                : null;
        if (hint != null)
            graphics.drawString(font, hint, imageWidth - 12 - font.width(hint), stripY + 3, THEME.textDim(), false);
    }

    @Nullable
    private Component sinkHint() {
        return switch (LogisticsPipeBlockEntity.SinkMode.byId(menu.mode())) {
            case ITEMS -> menu.hasNoFilters() ? Component.translatable("createpipes.gui.sink_default") : null;
            case CONTENTS -> Component.translatable("createpipes.gui.sink.contents");
            case MODS -> Component.translatable("createpipes.gui.sink.mods");
        };
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && offersOutput() && menu.getCarried().isEmpty() && isHovering(outputSlot().x, outputSlot().y,
                16, 16, mouseX, mouseY) && minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, LogisticsPipeMenu.BUTTON_RECIPE);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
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
