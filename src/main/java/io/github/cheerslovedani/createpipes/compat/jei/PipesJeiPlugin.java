package io.github.cheerslovedani.createpipes.compat.jei;

import java.util.ArrayList;
import java.util.List;

import io.github.cheerslovedani.createpipes.CreatePipes;
import io.github.cheerslovedani.createpipes.client.DiamondPipeScreen;
import io.github.cheerslovedani.createpipes.client.EmeraldPipeScreen;
import io.github.cheerslovedani.createpipes.menu.GhostFilterMenu;
import io.github.cheerslovedani.createpipes.net.GhostSlotPayload;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** JEI: items can be dragged from the item list straight into a pipe's filter slots. */
@JeiPlugin
public class PipesJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID = CreatePipes.asResource("jei");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGhostIngredientHandler(DiamondPipeScreen.class, new GhostSlots<>());
        registration.addGhostIngredientHandler(EmeraldPipeScreen.class, new GhostSlots<>());
        registration.addGhostIngredientHandler(io.github.cheerslovedani.createpipes.client.LogisticsPipeScreen.class,
                new GhostSlots<>());
        registration.addGhostIngredientHandler(io.github.cheerslovedani.createpipes.client.GatePipeScreen.class,
                new GhostSlots<>());
    }

    private static final class GhostSlots<S extends AbstractContainerScreen<? extends GhostFilterMenu>>
            implements IGhostIngredientHandler<S> {
        @Override
        public <I> List<Target<I>> getTargetsTyped(S screen, ITypedIngredient<I> ingredient, boolean doStart) {
            List<Target<I>> targets = new ArrayList<>();
            ItemStack stack = ingredient.getItemStack().orElse(ItemStack.EMPTY);
            if (stack.isEmpty())
                return targets;
            GhostFilterMenu menu = screen.getMenu();
            for (int index = 0; index < menu.ghostSlotCount(); index++) {
                Slot slot = menu.getSlot(index);
                Rect2i area = new Rect2i(screen.getGuiLeft() + slot.x, screen.getGuiTop() + slot.y, 16, 16);
                int slotIndex = index;
                targets.add(new Target<>() {
                    @Override
                    public Rect2i getArea() {
                        return area;
                    }

                    @Override
                    public void accept(I dropped) {
                        ItemStack ghost = stack.copyWithCount(1);
                        menu.setGhost(slotIndex, ghost); // shown at once; the server confirms it
                        PacketDistributor.sendToServer(new GhostSlotPayload(menu.containerId, slotIndex, ghost));
                    }
                });
            }
            return targets;
        }

        @Override
        public void onComplete() {
        }
    }
}
