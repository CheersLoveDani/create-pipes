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
 * also take a Create cogwheel above the glass. No new materials are added. Logistics pipes start
 * from sturdy sheets, and the special ones are made from the plain one.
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
        if (type == PipeType.TELEPORT) {
            // Late game: netherite to hold the rift open, pearls either side of the glass.
            ShapedRecipeBuilder.shaped(RecipeCategory.TRANSPORTATION, context.get(), 4)
                    .pattern(" N ").pattern("EGE")
                    .define('N', Tags.Items.INGOTS_NETHERITE)
                    .define('E', Tags.Items.ENDER_PEARLS)
                    .define('G', Tags.Items.GLASS_BLOCKS_COLORLESS)
                    .unlockedBy("has_netherite", RegistrateRecipeProvider.has(Tags.Items.INGOTS_NETHERITE))
                    .save(provider);
            return;
        }
        if (type == PipeType.LOGISTICS) {
            // The plain logistics pipe, which every other logistics pipe is made from.
            ShapedRecipeBuilder.shaped(RecipeCategory.TRANSPORTATION, context.get(), 8)
                    .pattern(" T ").pattern("SGS")
                    .define('T', AllItems.ELECTRON_TUBE.get())
                    .define('S', AllItems.STURDY_SHEET.get())
                    .define('G', Tags.Items.GLASS_BLOCKS_COLORLESS)
                    .unlockedBy("has_sturdy_sheet", RegistrateRecipeProvider.has(AllItems.STURDY_SHEET.get()))
                    .save(provider);
            return;
        }
        Ingredient left = left(type);
        Ingredient right = right(type);
        // A logistics pipe is a plain logistics pipe between brass and the part that makes it special.
        ShapedRecipeBuilder builder = ShapedRecipeBuilder.shaped(RecipeCategory.TRANSPORTATION, context.get(),
                type.isLogistics() ? 1 : 8);
        if (type.isKinetic())
            builder.pattern(" C ").define('C', AllBlocks.COGWHEEL.get());
        builder.pattern("LGR")
                .define('L', left)
                .define('G', type.isLogistics() ? Ingredient.of(ModBlocks.get(PipeType.LOGISTICS).get())
                        : Ingredient.of(Tags.Items.GLASS_BLOCKS_COLORLESS))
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
            case STRIPES -> Ingredient.of(Tags.Items.DYES_YELLOW);
            case GATE -> Ingredient.of(Items.REDSTONE_TORCH);
            case LAPIS, DAIZULI -> Ingredient.of(Tags.Items.STORAGE_BLOCKS_LAPIS);
            case BOOSTER, LOGISTICS, TELEPORT -> Ingredient.EMPTY; // have their own recipes above
            case PROVIDER, REQUEST, SINK, SUPPLIER, CRAFTING, SATELLITE, FIREWALL, CHASSIS -> Ingredient.of(AllItems.BRASS_SHEET.get());
        };
    }

    private static Ingredient right(PipeType type) {
        return switch (type) {
            case VOID -> Ingredient.of(Tags.Items.DUSTS_REDSTONE);
            case DAIZULI -> Ingredient.of(Tags.Items.GEMS_DIAMOND);
            case STRIPES -> Ingredient.of(Items.PISTON);
            case GATE -> Ingredient.of(Items.COMPARATOR);
            case PROVIDER -> Ingredient.of(AllItems.ELECTRON_TUBE.get());
            case REQUEST, SUPPLIER -> Ingredient.of(AllItems.PRECISION_MECHANISM.get());
            case SINK -> Ingredient.of(AllBlocks.BRASS_FUNNEL.get());
            case CRAFTING -> Ingredient.of(AllBlocks.MECHANICAL_CRAFTER.get());
            case SATELLITE -> Ingredient.of(AllItems.TRANSMITTER.get());
            case FIREWALL -> Ingredient.of(Items.IRON_BARS);
            case CHASSIS -> Ingredient.of(AllBlocks.BRASS_CASING.get());
            default -> left(type);
        };
    }
}
