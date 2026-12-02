package io.github.cheerslovedani.createpipes.registry;

import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.tterrag.registrate.providers.RegistrateRecipeProvider;
import com.tterrag.registrate.util.entry.ItemEntry;

import io.github.cheerslovedani.createpipes.CreatePipes;
import io.github.cheerslovedani.createpipes.item.WirelessRequesterItem;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;

public final class ModItems {
    private static final CreateRegistrate REGISTRATE = CreatePipes.registrate();

    public static final ItemEntry<WirelessRequesterItem> WIRELESS_REQUESTER = REGISTRATE
            .item("wireless_requester", WirelessRequesterItem::new)
            .properties(p -> p.stacksTo(1))
            .recipe((context, provider) -> ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, context.get())
                    .pattern(" T ").pattern("SRS").pattern(" M ")
                    .define('T', AllItems.TRANSMITTER.get())
                    .define('S', AllItems.BRASS_SHEET.get())
                    .define('R', ModBlocks.get(PipeType.REQUEST).get())
                    .define('M', AllItems.PRECISION_MECHANISM.get())
                    .unlockedBy("has_request_pipe", RegistrateRecipeProvider.has(ModBlocks.get(PipeType.REQUEST).get()))
                    .save(provider))
            .register();

    private ModItems() {
    }

    public static void register() {
        // Loads the class.
    }
}
