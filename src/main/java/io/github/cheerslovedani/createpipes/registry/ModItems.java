package io.github.cheerslovedani.createpipes.registry;

import java.util.EnumMap;
import java.util.Map;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import io.github.cheerslovedani.createpipes.item.FacadeItem;
import io.github.cheerslovedani.createpipes.item.ModuleItem;
import net.minecraft.world.item.Item;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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

    public static final ItemEntry<Item> PIPE_PLUG = REGISTRATE.item("pipe_plug", Item::new)
            .recipe((context, provider) -> ShapedRecipeBuilder.shaped(RecipeCategory.MISC, context.get(), 8)
                    .pattern("A").pattern("P")
                    .define('A', AllItems.ANDESITE_ALLOY.get())
                    .define('P', net.minecraft.tags.ItemTags.PLANKS)
                    .unlockedBy("has_alloy", RegistrateRecipeProvider.has(AllItems.ANDESITE_ALLOY.get()))
                    .save(provider))
            .register();

    public static final ItemEntry<FacadeItem> PIPE_FACADE = REGISTRATE.item("pipe_facade", FacadeItem::new)
            .recipe((context, provider) -> ShapedRecipeBuilder.shaped(RecipeCategory.MISC, context.get(), 6)
                    .pattern("PAP")
                    .define('A', AllItems.ANDESITE_ALLOY.get())
                    .define('P', Items.PAPER)
                    .unlockedBy("has_alloy", RegistrateRecipeProvider.has(AllItems.ANDESITE_ALLOY.get()))
                    .save(provider))
            .register();

    /** The module cards of the chassis pipe, by kind. */
    public static final Map<ModuleItem.Kind, ItemEntry<ModuleItem>> MODULES = new EnumMap<>(ModuleItem.Kind.class);

    static {
        for (ModuleItem.Kind kind : ModuleItem.Kind.values())
            MODULES.put(kind, REGISTRATE.item(kind.id(), p -> new ModuleItem(kind, p))
                    .properties(p -> p.stacksTo(16))
                    .lang(switch (kind) {
                        case POLYMORPHIC -> "Polymorphic Sink Module";
                        case MOD -> "Mod Sink Module";
                        case PROVIDER -> "Provider Module";
                        case SINK -> "Sink Module";
                        case EXTRACTOR -> "Extractor Module";
                    })
                    .recipe((context, provider) -> {
                        ShapelessRecipeBuilder recipe = ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, context.get())
                                .requires(AllItems.BRASS_SHEET.get())
                                .requires(Items.PAPER);
                        switch (kind) {
                            case PROVIDER -> recipe.requires(AllItems.ELECTRON_TUBE.get());
                            case SINK -> recipe.requires(AllBlocks.BRASS_FUNNEL.get());
                            case POLYMORPHIC -> recipe.requires(AllBlocks.BRASS_FUNNEL.get()).requires(Items.COMPARATOR);
                            case MOD -> recipe.requires(AllBlocks.BRASS_FUNNEL.get()).requires(Items.BOOK);
                            case EXTRACTOR -> recipe.requires(AllItems.ELECTRON_TUBE.get()).requires(Items.HOPPER);
                        }
                        recipe.unlockedBy("has_chassis", RegistrateRecipeProvider.has(ModBlocks.get(PipeType.CHASSIS).get()))
                                .save(provider);
                    })
                    .register());
    }

    public static ItemStack module(ModuleItem.Kind kind) {
        return MODULES.get(kind).asStack();
    }

    private ModItems() {
    }

    public static void register() {
        // Loads the class.
    }
}
