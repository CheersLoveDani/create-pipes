package io.github.cheerslovedani.createpipes.logistics;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;

import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.pipe.PipeHost;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a crafting pipe stands against: the block, what it does there, and which recipes that
 * means. Works on both sides, so the settings screen can show it and the server can act on it.
 *
 * @param process what the machine does
 * @param pos     where it is
 * @param icon    the block doing the work: the mixer over a basin, not the basin
 * @param holder  the block the pipe touches, when that is not the one doing the work
 * @param heat    what is under a basin; NONE elsewhere
 */
public record Machine(Process process, BlockPos pos, ItemStack icon, ItemStack holder, HeatLevel heat) {

    public enum Process {
        CRAFTING, SMELTING, BLASTING, SMOKING, MIXING, COMPACTING, PRESSING, MILLING, CRUSHING, CUTTING, FILLING,
        EMPTYING,
        /** An inventory this pipe knows no recipes for. */
        OTHER;

        public String key() {
            return "createpipes.gui.process." + name().toLowerCase(Locale.ROOT);
        }

        /** Burns fuel: fuel among the inputs is not part of the recipe. */
        public boolean burnsFuel() {
            return this == SMELTING || this == BLASTING || this == SMOKING;
        }
    }

    /**
     * A recipe of the machine that the inputs fit.
     *
     * @param result what one round of the inputs makes
     * @param heat   the heat it needs
     * @param fluid  a fluid it needs besides the items, or null
     */
    public record Match(ItemStack result, HeatCondition heat, @Nullable String fluid, List<ItemStack> extras) {
        public Match(ItemStack result, HeatCondition heat, @Nullable String fluid) {
            this(result, heat, fluid, List.of());
        }
    }

    /** The machine next to the pipe at that position, or null when it touches none. */
    @Nullable
    public static Machine detect(Level level, BlockPos pipe) {
        BlockState state = level.getBlockState(pipe);
        if (!(state.getBlock() instanceof ItemPipeBlock))
            return null;
        for (Direction side : Direction.values()) {
            if (!ItemPipeBlock.isConnected(state, side))
                continue;
            BlockPos pos = pipe.relative(side);
            BlockState found = level.getBlockState(pos);
            if (found.isAir() || level.getBlockEntity(pos) instanceof PipeHost)
                continue;
            return classify(level, pos, found);
        }
        return null;
    }

    private static Machine classify(Level level, BlockPos pos, BlockState state) {
        ItemStack self = new ItemStack(state.getBlock());
        BlockState over = level.getBlockState(pos.above(2));
        if (state.is(Blocks.CRAFTER))
            return plain(Process.CRAFTING, pos, self);
        if (state.is(Blocks.FURNACE))
            return plain(Process.SMELTING, pos, self);
        if (state.is(Blocks.BLAST_FURNACE))
            return plain(Process.BLASTING, pos, self);
        if (state.is(Blocks.SMOKER))
            return plain(Process.SMOKING, pos, self);
        if (AllBlocks.BASIN.has(state)) {
            HeatLevel heat = BlazeBurnerBlock.getHeatLevelOf(level.getBlockState(pos.below()));
            if (AllBlocks.MECHANICAL_MIXER.has(over))
                return new Machine(Process.MIXING, pos, AllBlocks.MECHANICAL_MIXER.asStack(), self, heat);
            if (AllBlocks.MECHANICAL_PRESS.has(over))
                return new Machine(Process.COMPACTING, pos, AllBlocks.MECHANICAL_PRESS.asStack(), self, heat);
            return new Machine(Process.OTHER, pos, self, ItemStack.EMPTY, heat);
        }
        if (AllBlocks.DEPOT.has(state)) {
            if (AllBlocks.MECHANICAL_PRESS.has(over))
                return new Machine(Process.PRESSING, pos, AllBlocks.MECHANICAL_PRESS.asStack(), self, HeatLevel.NONE);
            if (AllBlocks.SPOUT.has(over))
                return new Machine(Process.FILLING, pos, AllBlocks.SPOUT.asStack(), self, HeatLevel.NONE);
        }
        if (AllBlocks.MILLSTONE.has(state))
            return plain(Process.MILLING, pos, self);
        if (AllBlocks.MECHANICAL_SAW.has(state))
            return plain(Process.CUTTING, pos, self);
        if (AllBlocks.CRUSHING_WHEEL_CONTROLLER.has(state))
            return plain(Process.CRUSHING, pos, AllBlocks.CRUSHING_WHEEL.asStack());
        if (AllBlocks.ITEM_DRAIN.has(state))
            return plain(Process.EMPTYING, pos, self);
        return plain(Process.OTHER, pos, self);
    }

    private static Machine plain(Process process, BlockPos pos, ItemStack icon) {
        return new Machine(process, pos, icon, ItemStack.EMPTY, HeatLevel.NONE);
    }

    /** Whether what is under the machine is hot enough for the recipe. */
    public boolean hotEnough(Match match) {
        return match.heat().testBlazeBurner(heat);
    }

    // ------------------------------------------------------------------ recipes

    private List<RecipeType<?>> recipeTypes() {
        return switch (process) {
            case CRAFTING -> List.of(RecipeType.CRAFTING);
            case SMELTING -> List.of(RecipeType.SMELTING);
            case BLASTING -> List.of(RecipeType.BLASTING);
            case SMOKING -> List.of(RecipeType.SMOKING);
            case MIXING -> List.of(AllRecipeTypes.MIXING.getType(), RecipeType.CRAFTING);
            case COMPACTING -> List.of(AllRecipeTypes.COMPACTING.getType(), RecipeType.CRAFTING);
            case PRESSING -> List.of(AllRecipeTypes.PRESSING.getType());
            case MILLING -> List.of(AllRecipeTypes.MILLING.getType());
            case CRUSHING -> List.of(AllRecipeTypes.CRUSHING.getType(), AllRecipeTypes.MILLING.getType());
            case CUTTING -> List.of(AllRecipeTypes.CUTTING.getType(), RecipeType.STONECUTTING);
            case FILLING -> List.of(AllRecipeTypes.FILLING.getType());
            case EMPTYING -> List.of(AllRecipeTypes.EMPTYING.getType());
            case OTHER -> List.of();
        };
    }

    /** A basin takes shapeless crafting under a mixer and square packing recipes under a press. */
    private boolean allows(Recipe<?> recipe) {
        // Create marks all its own recipes special; only crafting recipes without fixed ingredients are meant.
        if (recipe.getType() != RecipeType.CRAFTING)
            return true;
        if (recipe.isSpecial())
            return false;
        if (process == Process.CRAFTING)
            return true;
        int used = 0;
        for (Ingredient ingredient : recipe.getIngredients())
            if (!ingredient.isEmpty())
                used++;
        if (process == Process.MIXING)
            return recipe instanceof ShapelessRecipe && used > 1;
        return recipe instanceof ShapedRecipe shaped && shaped.getWidth() == shaped.getHeight()
                && used == shaped.getWidth() * shaped.getHeight() && (used == 4 || used == 9);
    }

    /**
     * Every recipe of this machine that the inputs fit, the likeliest first. The inputs may be
     * several rounds of a recipe at once (eight ore for eight ingots).
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public List<Match> matches(Level level, List<ItemStack> inputs) {
        List<Match> found = new ArrayList<>();
        List<ItemStack> items = new ArrayList<>();
        for (ItemStack stack : inputs)
            if (!stack.isEmpty())
                items.add(stack);
        if (process.burnsFuel() && items.size() > 1)
            items.removeIf(stack -> stack.getBurnTime(null) > 0);
        if (items.isEmpty())
            return found;
        int rounds = 0;
        for (ItemStack stack : items)
            rounds = gcd(rounds, stack.getCount());
        for (RecipeType<?> type : recipeTypes())
            for (Object entry : level.getRecipeManager().getAllRecipesFor((RecipeType) type)) {
                Recipe<?> recipe = ((RecipeHolder<?>) entry).value();
                if (!allows(recipe))
                    continue;
                int times = fits(recipe, items, 1) ? 1 : rounds > 1 && fits(recipe, items, rounds) ? rounds : 0;
                if (times == 0)
                    continue;
                ItemStack result = result(level, recipe);
                if (result.isEmpty())
                    continue;
                result = result.copyWithCount(Math.min(64, result.getCount() * times));
                HeatCondition heat = HeatCondition.NONE;
                String fluid = null;
                if (recipe instanceof ProcessingRecipe<?, ?> processing) {
                    heat = processing.getRequiredHeat();
                    if (!processing.getFluidIngredients().isEmpty()) {
                        var fluids = processing.getFluidIngredients().get(0).getFluids();
                        fluid = fluids.length == 0 ? "?" : fluids[0].getHoverName().getString();
                    }
                }
                found.add(new Match(result, heat, fluid, extras(recipe, result, times)));
            }
        return found;
    }

    /** What the recipe always leaves besides its result. */
    private static List<ItemStack> extras(Recipe<?> recipe, ItemStack result, int times) {
        List<ItemStack> extras = new ArrayList<>();
        if (recipe instanceof ProcessingRecipe<?, ?> processing)
            for (ProcessingOutput output : processing.getRollableResults()) {
                ItemStack stack = output.getStack();
                if (output.getChance() >= 1 && !stack.isEmpty() && !ItemStack.isSameItemSameComponents(stack, result))
                    extras.add(stack.copyWithCount(Math.min(64, stack.getCount() * times)));
            }
        // A crafting recipe leaves what its ingredients leave: the bottle of a honey bottle, the bucket of milk.
        if (recipe instanceof net.minecraft.world.item.crafting.CraftingRecipe)
            for (net.minecraft.world.item.crafting.Ingredient ingredient : recipe.getIngredients()) {
                ItemStack[] items = ingredient.getItems();
                if (items.length == 0 || !items[0].hasCraftingRemainingItem())
                    continue;
                ItemStack left = items[0].getCraftingRemainingItem();
                if (left.isEmpty() || ItemStack.isSameItemSameComponents(left, result))
                    continue;
                boolean merged = false;
                for (ItemStack extra : extras)
                    if (ItemStack.isSameItemSameComponents(extra, left)) {
                        extra.setCount(Math.min(64, extra.getCount() + left.getCount() * times));
                        merged = true;
                    }
                if (!merged)
                    extras.add(left.copyWithCount(Math.min(64, left.getCount() * times)));
            }
        return extras;
    }

    private static ItemStack result(Level level, Recipe<?> recipe) {
        if (recipe instanceof ProcessingRecipe<?, ?> processing) {
            ItemStack first = ItemStack.EMPTY;
            for (ProcessingOutput output : processing.getRollableResults()) {
                if (output.getChance() >= 1)
                    return output.getStack();
                if (first.isEmpty())
                    first = output.getStack();
            }
            return first;
        }
        return recipe.getResultItem(level.registryAccess());
    }

    /** Whether the items are exactly the recipe's ingredients, {@code times} over. */
    private static boolean fits(Recipe<?> recipe, List<ItemStack> items, int times) {
        int[] left = new int[items.size()];
        int total = 0;
        for (int i = 0; i < left.length; i++) {
            if (items.get(i).getCount() % times != 0)
                return false;
            left[i] = items.get(i).getCount() / times;
            total += left[i];
        }
        int needed = 0;
        for (Ingredient ingredient : recipe.getIngredients()) {
            if (ingredient.isEmpty())
                continue;
            if (++needed > total)
                return false;
            boolean taken = false;
            for (int i = 0; i < left.length && !taken; i++)
                if (left[i] > 0 && ingredient.test(items.get(i))) {
                    left[i]--;
                    taken = true;
                }
            if (!taken)
                return false;
        }
        return needed == total && needed > 0;
    }

    private static int gcd(int a, int b) {
        return b == 0 ? a : gcd(b, a % b);
    }

    /** The match that makes this item, or the first one when none does or nothing is asked for. */
    @Nullable
    public static Match pick(List<Match> matches, ItemStack wanted) {
        if (!wanted.isEmpty())
            for (Match match : matches)
                if (ItemStack.isSameItemSameComponents(match.result(), wanted))
                    return match;
        return matches.isEmpty() ? null : matches.get(0);
    }
}
