package io.github.cheerslovedani.createpipes.datagen;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateRecipeProvider;

import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import io.github.cheerslovedani.createpipes.registry.ModBlocks;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.Tags;

/**
 * BuildCraft's recipes: material, glass, material in a row gives eight pipes. Pipes with a gear
 * also take a Create cogwheel above the glass. No new materials are added.
 */
public final class PipeRecipes {
    private PipeRecipes() {
    }

    public static void build(PipeType type, DataGenContext<Block, ItemPipeBlock> context,
                             RegistrateRecipeProvider provider) {
        if (type == PipeType.BOOSTER) {
            // A shaft through a golden housing round a pipe.
            ShapedRecipeBuilder.shaped(RecipeCategory.TRANSPORTATION, context.get(), 2)
                    .pattern(" S ").pattern("CPC").pattern(" S ")
                    .define('S', AllBlocks.SHAFT.get())
                    .define('C', AllItems.GOLDEN_SHEET.get())
                    .define('P', ModBlocks.get(PipeType.COBBLESTONE).get())
                    .unlockedBy("has_golden_sheet", RegistrateRecipeProvider.has(AllItems.GOLDEN_SHEET.get()))
                    .save(provider);
            return;
        }
        Ingredient left = left(type);
        Ingredient right = right(type);
        ShapedRecipeBuilder builder = ShapedRecipeBuilder.shaped(RecipeCategory.TRANSPORTATION, context.get(), 8);
        if (type.isKinetic())
            builder.pattern(" C ").define('C', AllBlocks.COGWHEEL.get());
        builder.pattern("LGR")
                .define('L', left)
                .define('G', Tags.Items.GLASS_BLOCKS_COLORLESS)
                .define('R', right)
                .unlockedBy("has_glass", RegistrateRecipeProvider.has(Tags.Items.GLASS_BLOCKS_COLORLESS))
                .save(provider);
    }

    private static Ingredient left(PipeType type) {
        return switch (type) {
            case WOODEN -> Ingredient.of(ItemTags.PLANKS);
            case EMERALD -> Ingredient.of(Tags.Items.GEMS_EMERALD);
            case OBSIDIAN -> Ingredient.of(Tags.Items.OBSIDIANS);
            case COBBLESTONE -> Ingredient.of(Tags.Items.COBBLESTONES);
            case STONE -> Ingredient.of(Tags.Items.STONES);
            case SANDSTONE -> Ingredient.of(Tags.Items.SANDSTONE_BLOCKS);
            case QUARTZ -> Ingredient.of(Items.QUARTZ_BLOCK);
            case COPPER -> Ingredient.of(AllItems.COPPER_SHEET.get());
            case IRON -> Ingredient.of(Tags.Items.INGOTS_IRON);
            case DIAMOND -> Ingredient.of(Tags.Items.GEMS_DIAMOND);
            case CLAY -> Ingredient.of(Items.CLAY);
            case VOID -> Ingredient.of(Tags.Items.DYES_BLACK);
            case LAPIS, DAIZULI -> Ingredient.of(Tags.Items.STORAGE_BLOCKS_LAPIS);
            case BOOSTER -> Ingredient.EMPTY; // has its own recipe above
        };
    }

    private static Ingredient right(PipeType type) {
        return switch (type) {
            case VOID -> Ingredient.of(Tags.Items.DUSTS_REDSTONE);
            case DAIZULI -> Ingredient.of(Tags.Items.GEMS_DIAMOND);
            default -> left(type);
        };
    }
}
