package io.github.cheerslovedani.createpipes.logistics;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import io.github.cheerslovedani.createpipes.blockentity.LogisticsPipeBlockEntity;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Asking a pipe network for items. Provider pipes offer what is in the inventories next to them,
 * crafting pipes offer what their machine can make, and an order works out which of them have to
 * send what where. Server only.
 */
public final class PipeLogistics {
    /** How many crafting steps deep an order may go. */
    private static final int MAX_DEPTH = 12;

    private PipeLogistics() {
    }

    /** What came of an order: how many are on their way, and what was lacking if none are. */
    public record Result(int sent, List<ItemStack> missing) {
        public boolean ok() {
            return missing.isEmpty();
        }
    }

    // ------------------------------------------------------------------ stock

    private static List<LogisticsPipeBlockEntity> pipes(Level level, BlockPos pos, PipeType type) {
        List<LogisticsPipeBlockEntity> found = new ArrayList<>();
        for (BlockPos other : PipeRoutes.connected(level, pos, type))
            if (level.isLoaded(other) && level.getBlockEntity(other) instanceof LogisticsPipeBlockEntity pipe)
                found.add(pipe);
        return found;
    }

    /** Everything the provider pipes joined to {@code pos} can supply, one stack per kind with the total as its count. */
    public static List<ItemStack> available(Level level, BlockPos pos) {
        List<ItemStack> totals = new ArrayList<>();
        for (LogisticsPipeBlockEntity provider : pipes(level, pos, PipeType.PROVIDER))
            provider.addStock(totals);
        return totals;
    }

    /** What the crafting pipes joined to {@code pos} are set up to make, one of each. */
    public static List<ItemStack> craftable(Level level, BlockPos pos) {
        List<ItemStack> outputs = new ArrayList<>();
        for (LogisticsPipeBlockEntity crafter : pipes(level, pos, PipeType.CRAFTING))
            if (crafter.hasRecipe() && countIn(outputs, crafter.output()) == 0)
                outputs.add(crafter.output().copyWithCount(1));
        return outputs;
    }

    public static int count(Level level, BlockPos pos, ItemStack wanted) {
        return countIn(available(level, pos), wanted);
    }

    private static int countIn(List<ItemStack> totals, ItemStack wanted) {
        for (ItemStack stack : totals)
            if (ItemStack.isSameItemSameComponents(stack, wanted))
                return stack.getCount();
        return 0;
    }

    /** Adds {@code count} of the item to a list of totals. Counts here may go past a stack. */
    public static void add(List<ItemStack> totals, ItemStack stack, int count) {
        for (ItemStack total : totals)
            if (ItemStack.isSameItemSameComponents(total, stack)) {
                total.setCount(total.getCount() + count);
                return;
            }
        totals.add(stack.copyWithCount(count));
    }

    // ------------------------------------------------------------------ asking

    /**
     * Has the providers send up to {@code amount} of {@code wanted} to the pipe at {@code destination}.
     * Stock only: nothing is crafted.
     *
     * @return how many were promised
     */
    public static int request(Level level, BlockPos destination, ItemStack wanted, int amount) {
        int remaining = amount;
        for (LogisticsPipeBlockEntity provider : pipes(level, destination, PipeType.PROVIDER)) {
            if (remaining <= 0)
                break;
            int given = Math.min(remaining, provider.free(wanted));
            if (given <= 0)
                continue;
            provider.addOrder(wanted, given, destination);
            remaining -= given;
        }
        return amount - remaining;
    }

    /**
     * Orders {@code amount} of {@code wanted} for the pipe at {@code destination}, crafting what is
     * not in stock, as many steps deep as it takes. Nothing at all is sent unless everything can be.
     *
     * @param bestEffort if the whole order cannot be met, send what there is in stock
     */
    public static Result order(Level level, BlockPos destination, ItemStack wanted, int amount, boolean bestEffort) {
        Plan plan = new Plan(level, destination);
        plan.resolve(wanted, amount, destination, 0);
        if (plan.missing.isEmpty()) {
            plan.steps.forEach(Runnable::run);
            return new Result(amount, List.of());
        }
        return new Result(bestEffort ? request(level, destination, wanted, amount) : 0, plan.missing);
    }

    private static final class Plan {
        final Level level;
        final List<ItemStack> stock;
        final List<LogisticsPipeBlockEntity> crafters;
        final Map<BlockPos, Integer> surplusUsed = new HashMap<>();
        final Set<BlockPos> making = new HashSet<>();
        final List<Runnable> steps = new ArrayList<>();
        final List<ItemStack> missing = new ArrayList<>();

        Plan(Level level, BlockPos origin) {
            this.level = level;
            this.stock = available(level, origin);
            this.crafters = pipes(level, origin, PipeType.CRAFTING);
        }

        void resolve(ItemStack item, int amount, BlockPos to, int depth) {
            int fromStock = 0;
            for (ItemStack stack : stock)
                if (ItemStack.isSameItemSameComponents(stack, item)) {
                    fromStock = Math.min(amount, stack.getCount());
                    stack.setCount(stack.getCount() - fromStock);
                    break;
                }
            if (fromStock > 0) {
                int count = fromStock;
                steps.add(() -> request(level, to, item, count));
            }
            int rest = amount - fromStock;
            if (rest <= 0)
                return;
            LogisticsPipeBlockEntity crafter = depth < MAX_DEPTH ? crafterFor(item, to) : null;
            if (crafter == null) {
                add(missing, item, rest);
                return;
            }
            BlockPos crafterPos = crafter.getBlockPos();
            int used = surplusUsed.getOrDefault(crafterPos, 0);
            int fromSurplus = Math.min(rest, Math.max(0, crafter.surplus() - used));
            surplusUsed.put(crafterPos, used + fromSurplus);
            int owed = rest;
            steps.add(() -> crafter.addOrder(item, owed, to));
            int toMake = rest - fromSurplus;
            if (toMake <= 0)
                return;
            int perCraft = crafter.amount(LogisticsPipeBlockEntity.OUTPUT);
            int crafts = (toMake + perCraft - 1) / perCraft;
            making.add(crafterPos);
            for (ItemStack input : crafter.inputs())
                resolve(input.copyWithCount(1), input.getCount() * crafts, crafterPos, depth + 1);
            making.remove(crafterPos);
        }

        /** A crafting pipe that makes the item and is not already part of this chain (no loops). */
        @Nullable
        LogisticsPipeBlockEntity crafterFor(ItemStack item, BlockPos to) {
            for (LogisticsPipeBlockEntity crafter : crafters)
                if (crafter.hasRecipe() && ItemStack.isSameItemSameComponents(crafter.output(), item)
                        && !crafter.getBlockPos().equals(to) && !making.contains(crafter.getBlockPos()))
                    return crafter;
            return null;
        }
    }

    // ------------------------------------------------------------------ loose items

    /**
     * Where a loose item that reached the logistics pipe at {@code pos} should go: to whoever is
     * waiting for a crafting pipe to make it, else to a sink that names it, else to a sink that
     * takes anything. Null if nobody wants it.
     */
    @Nullable
    public static BlockPos home(Level level, BlockPos pos, ItemStack stack) {
        for (LogisticsPipeBlockEntity crafter : pipes(level, pos, PipeType.CRAFTING)) {
            BlockPos waiting = crafter.claim(stack);
            if (waiting != null)
                return waiting;
        }
        List<LogisticsPipeBlockEntity> sinks = pipes(level, pos, PipeType.SINK);
        for (LogisticsPipeBlockEntity sink : sinks)
            if (sink.sinkMatches(stack)) {
                if (sink.hasRoomFor(stack))
                    return sink.getBlockPos();
                sink.refused();
            }
        for (LogisticsPipeBlockEntity sink : sinks)
            if (sink.isDefaultSink()) {
                if (sink.hasRoomFor(stack))
                    return sink.getBlockPos();
                sink.refused();
            }
        return null;
    }
}
