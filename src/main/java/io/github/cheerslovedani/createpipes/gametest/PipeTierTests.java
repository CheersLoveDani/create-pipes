package io.github.cheerslovedani.createpipes.gametest;

import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.at;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.barrel;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.count;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.floor;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.kineticPipe;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.pipe;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.place;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.power;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.transport;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

import io.github.cheerslovedani.createpipes.CreatePipes;
import io.github.cheerslovedani.createpipes.block.ExtractionPipeBlock;
import io.github.cheerslovedani.createpipes.block.ExtractionTier;
import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.blockentity.BoosterPipeBlockEntity;
import io.github.cheerslovedani.createpipes.blockentity.ExtractionPipeBlockEntity;
import io.github.cheerslovedani.createpipes.logic.SpeedRules;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import io.github.cheerslovedani.createpipes.pipe.TravellingItem;
import io.github.cheerslovedani.createpipes.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Extraction tiers and the booster pipe. Same layout convention as {@link PipeGameTests}. */
@GameTestHolder(CreatePipes.ID)
@PrefixGameTestTemplate(false)
public final class PipeTierTests {
    private static final String EMPTY = "empty";

    private PipeTierTests() {
    }

    /** Barrel of redstone, extraction pipe of the given tier, quartz pipe, barrel; driven at {@code rpm}. */
    private static void line(GameTestHelper helper, ExtractionTier tier, int rpm) {
        barrel(helper, at(1, 2), new ItemStack(Items.REDSTONE, 64), new ItemStack(Items.REDSTONE, 64));
        kineticPipe(helper, at(2, 2), PipeType.WOODEN, Direction.WEST, tier);
        pipe(helper, at(3, 2), PipeType.QUARTZ);
        barrel(helper, at(4, 2));
        power(helper, at(2, 2), rpm);
    }

    private static int moved(GameTestHelper helper) {
        return 128 - count(helper, at(1, 2), Items.REDSTONE);
    }

    // ------------------------------------------------------------------ tiers

    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void basicPipePullsOneItemEveryFiveSeconds(GameTestHelper helper) {
        line(helper, ExtractionTier.BASIC, 16);
        helper.runAtTickTime(320, () -> {
            int moved = moved(helper);
            helper.assertTrue(moved >= 2 && moved <= 4, "about 3 items in 16 seconds, moved " + moved);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void turningFasterDoesNotPullMore(GameTestHelper helper) {
        line(helper, ExtractionTier.BASIC, 256);
        helper.runAtTickTime(250, () -> {
            int moved = moved(helper);
            helper.assertTrue(moved >= 2 && moved <= 3, "still one item every five seconds at 256 RPM, moved " + moved);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void upgradedPipeDoesNothingBelowItsMinimumSpeed(GameTestHelper helper) {
        line(helper, ExtractionTier.BRASS, 32);
        helper.runAtTickTime(150, () -> {
            helper.assertTrue(moved(helper) == 0, "a brass pipe needs 64 RPM, moved " + moved(helper));
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void higherTiersPullFaster(GameTestHelper helper) {
        line(helper, ExtractionTier.BRASS, 256);
        helper.runAtTickTime(200, () -> {
            int moved = moved(helper);
            helper.assertTrue(moved >= 28 && moved <= 34, "3.2 items a second for 10 seconds, moved " + moved);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void precisionMultiplierSetsRateAndStress(GameTestHelper helper) {
        line(helper, ExtractionTier.PRECISION, 128);
        helper.runAfterDelay(1, () -> {
            ExtractionPipeBlockEntity be = helper.getBlockEntity(at(2, 2));
            be.setMultiplier(4);
        });
        helper.runAtTickTime(205, () -> {
            ExtractionPipeBlockEntity be = helper.getBlockEntity(at(2, 2));
            helper.assertTrue(Math.abs(be.itemsPerSecond() - 6.4f) < 0.01f, "x4 is 6.4 a second, is "
                    + be.itemsPerSecond());
            helper.assertTrue(Math.abs(be.calculateStressApplied() - 2f) < 0.01f,
                    "x4 of x16 costs a quarter of 8 SU/RPM, is " + be.calculateStressApplied());
            int moved = moved(helper);
            helper.assertTrue(moved >= 56 && moved <= 68, "6.4 items a second for 10 seconds, moved " + moved);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void everyTierIsItsOwnItemThatPlacesAndDropsThatTier(GameTestHelper helper) {
        floor(helper, 0, 8);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos ground = helper.absolutePos(new BlockPos(2, 0, 2));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(ground).add(0, 0.5, 0), Direction.UP, ground, false);
        ItemStack stack = new ItemStack(ModBlocks.item(PipeType.WOODEN, ExtractionTier.BRASS), 2);
        helper.assertTrue(stack.getDescriptionId().equals("item.createpipes.brass_wooden_pipe"), "has its own name: "
                + stack.getDescriptionId());
        helper.assertTrue(ModBlocks.get(PipeType.WOODEN).asStack().getItem() != stack.getItem(), "not the basic item");
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));

        BlockState placed = helper.getBlockState(at(2, 2));
        helper.assertTrue(placed.is(ModBlocks.get(PipeType.WOODEN).get()), "places the wooden pipe block, is " + placed);
        helper.assertTrue(placed.getValue(ExtractionPipeBlock.TIER) == ExtractionTier.BRASS, "as a brass pipe");
        helper.assertTrue(stack.getCount() == 1, "one used up");
        ItemStack picked = placed.getCloneItemStack(new BlockHitResult(Vec3.atCenterOf(ground), Direction.UP,
                helper.absolutePos(at(2, 2)), false), helper.getLevel(), helper.absolutePos(at(2, 2)), player);
        helper.assertTrue(picked.is(stack.getItem()), "pick block gives the brass item");

        helper.getLevel().destroyBlock(helper.absolutePos(at(2, 2)), true);
        helper.runAfterDelay(5, () -> {
            int dropped = 0;
            for (ItemEntity entity : helper.getEntities(net.minecraft.world.entity.EntityType.ITEM)) {
                helper.assertTrue(entity.getItem().is(stack.getItem()), "only the brass pipe drops, not "
                        + entity.getItem());
                dropped += entity.getItem().getCount();
            }
            helper.assertTrue(dropped == 1, "exactly one drops, was " + dropped);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void upgradedPipesHaveRecipes(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager();
        for (PipeType type : PipeType.values())
            for (ExtractionTier tier : ModBlocks.tiers(type)) {
                if (tier == ExtractionTier.BASIC)
                    continue;
                String id = tier.getSerializedName() + "_" + type.id();
                var recipe = recipes.byKey(CreatePipes.asResource(id));
                helper.assertTrue(recipe.isPresent(), "recipe for " + id);
                ItemStack result = recipe.get().value().getResultItem(helper.getLevel().registryAccess());
                helper.assertTrue(result.is(ModBlocks.item(type, tier).asItem()), id + " makes " + result);
            }
        helper.succeed();
    }

    // ------------------------------------------------------------------ booster

    /** A booster at (3, 2) running east-west between two cobblestone pipes, with a motor on its shaft. */
    private static void booster(GameTestHelper helper, int rpm) {
        booster(helper, rpm, ExtractionTier.BRASS);
    }

    private static void booster(GameTestHelper helper, int rpm, ExtractionTier tier) {
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        place(helper, at(3, 2), ModBlocks.get(PipeType.BOOSTER).getDefaultState()
                .setValue(ItemPipeBlock.FACING, Direction.EAST).setValue(ExtractionPipeBlock.TIER, tier));
        pipe(helper, at(4, 2), PipeType.COBBLESTONE);
        barrel(helper, at(1, 2));
        barrel(helper, at(5, 2));
        BlockPos motor = at(3, 1);
        helper.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.SOUTH));
        helper.runAfterDelay(2, () -> {
            CreativeMotorBlockEntity be = helper.getBlockEntity(motor);
            be.generatedSpeed.setValue(rpm);
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void boosterConnectsAlongItsPipeAndTurnsOnItsShaft(GameTestHelper helper) {
        booster(helper, 128);
        // A cogwheel beside it must not drive it: there are no gears on a booster.
        helper.setBlock(at(3, 3), AllBlocks.COGWHEEL.getDefaultState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
        helper.succeedWhen(() -> {
            BlockState state = helper.getBlockState(at(3, 2));
            helper.assertTrue(ItemPipeBlock.isConnected(state, Direction.EAST)
                    && ItemPipeBlock.isConnected(state, Direction.WEST), "joined at both ends");
            helper.assertTrue(!ItemPipeBlock.isConnected(state, Direction.NORTH), "not joined to the motor");
            BoosterPipeBlockEntity be = helper.getBlockEntity(at(3, 2));
            helper.assertTrue(Math.abs(be.getSpeed()) == 128f, "turns at 128 RPM, is " + be.getSpeed());
            KineticBlockEntity through = helper.getBlockEntity(at(3, 3));
            helper.assertTrue(Math.abs(through.getSpeed()) == 128f, "the shaft passes rotation through to "
                    + "what is on its other end, is " + through.getSpeed());
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void boosterThrowsItemsOnwardAtASpeedSetByRotation(GameTestHelper helper) {
        booster(helper, 256);
        helper.runAtTickTime(10, () -> {
            BoosterPipeBlockEntity be = helper.getBlockEntity(at(3, 2));
            Direction onward = be.throwDirection();
            helper.assertTrue(onward != null && onward.getAxis() == Direction.Axis.X, "throws along the pipe: " + onward);
            TravellingItem item = new TravellingItem(new ItemStack(Items.DIAMOND), SpeedRules.MIN_SPEED);
            be.transport().insert(item, onward.getOpposite(), 0f);
            helper.assertTrue(item.speed == SpeedRules.BOOST_MAX_SPEED, "thrown at full speed, is " + item.speed);
            helper.assertTrue(item.output == onward, "leaves the way the booster throws, not " + item.output);
        });
        helper.succeedWhen(() -> helper.assertTrue(
                count(helper, at(1, 2), Items.DIAMOND) + count(helper, at(5, 2), Items.DIAMOND) == 1, "arrives"));
    }

    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void boosterSendsItemsBackThatArriveAgainstIt(GameTestHelper helper) {
        booster(helper, 64);
        helper.runAtTickTime(10, () -> {
            BoosterPipeBlockEntity be = helper.getBlockEntity(at(3, 2));
            Direction onward = be.throwDirection();
            TravellingItem item = new TravellingItem(new ItemStack(Items.DIAMOND), SpeedRules.MIN_SPEED);
            be.transport().insert(item, onward, 0f); // coming in through the side it throws towards
            helper.assertTrue(item.output == onward, "turned back, leaves through " + item.output);
            helper.assertTrue(item.speed > SpeedRules.MIN_SPEED, "and thrown, speed " + item.speed);
        });
        helper.succeedWhen(() -> helper.assertTrue(transport(helper, at(3, 2)).isEmpty()
                && count(helper, at(1, 2), Items.DIAMOND) + count(helper, at(5, 2), Items.DIAMOND) == 1,
                "ends up in the barrel on the side it came from"));
    }

    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void reversingTheRotationReversesTheThrow(GameTestHelper helper) {
        booster(helper, 64);
        Direction[] first = new Direction[1];
        helper.runAtTickTime(10, () -> {
            BoosterPipeBlockEntity be = helper.getBlockEntity(at(3, 2));
            first[0] = be.throwDirection();
            CreativeMotorBlockEntity motor = helper.getBlockEntity(at(3, 1));
            motor.generatedSpeed.setValue(-64);
        });
        helper.runAtTickTime(30, () -> {
            BoosterPipeBlockEntity be = helper.getBlockEntity(at(3, 2));
            helper.assertTrue(first[0] != null && be.throwDirection() == first[0].getOpposite(),
                    "was " + first[0] + ", now " + be.throwDirection());
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void boosterTierLimitsItsSpeedAndSetsItsMinimum(GameTestHelper helper) {
        booster(helper, 256, ExtractionTier.BASIC);
        helper.runAtTickTime(10, () -> {
            BoosterPipeBlockEntity be = helper.getBlockEntity(at(3, 2));
            float expected = SpeedRules.BOOST_MAX_SPEED * 64 / 256;
            helper.assertTrue(Math.abs(be.boostSpeed() - expected) < 1e-4, "a basic booster gains up to 64 RPM, is "
                    + be.boostSpeed());
            helper.assertTrue(be.calculateStressApplied() == 1f, "1 SU/RPM, is " + be.calculateStressApplied());
            helper.setBlock(at(3, 2), helper.getBlockState(at(3, 2))
                    .setValue(ExtractionPipeBlock.TIER, ExtractionTier.BRASS));
            CreativeMotorBlockEntity motor = helper.getBlockEntity(at(3, 1));
            motor.generatedSpeed.setValue(32);
        });
        helper.runAtTickTime(30, () -> {
            BoosterPipeBlockEntity be = helper.getBlockEntity(at(3, 2));
            helper.assertTrue(Math.abs(be.getSpeed()) == 32f, "turning at 32, is " + be.getSpeed());
            helper.assertTrue(be.boostSpeed() == 0 && be.throwDirection() == null, "a brass booster needs 64 RPM");
            helper.assertTrue(be.calculateStressApplied() == 4f, "4 SU/RPM, is " + be.calculateStressApplied());
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void extractedItemsAlwaysLeaveAtTheSameSpeed(GameTestHelper helper) {
        barrel(helper, at(1, 2), new ItemStack(Items.REDSTONE, 64));
        kineticPipe(helper, at(2, 2), PipeType.WOODEN, Direction.WEST, ExtractionTier.PRECISION);
        pipe(helper, at(3, 2), PipeType.QUARTZ);
        barrel(helper, at(4, 2));
        power(helper, at(2, 2), 256);
        helper.succeedWhen(() -> {
            helper.assertTrue(!transport(helper, at(2, 2)).isEmpty(), "waiting for an item");
            for (TravellingItem item : transport(helper, at(2, 2)).items())
                helper.assertTrue(item.speed == SpeedRules.onEnter(PipeType.WOODEN, SpeedRules.EXTRACTION_SPEED),
                        "launch speed does not depend on rotation, is " + item.speed);
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void stillBoosterIsAPlainPipe(GameTestHelper helper) {
        booster(helper, 0);
        helper.runAtTickTime(5, () -> {
            BoosterPipeBlockEntity be = helper.getBlockEntity(at(3, 2));
            TravellingItem item = new TravellingItem(new ItemStack(Items.DIAMOND), 0.05f);
            be.transport().insert(item, Direction.WEST, 0f);
            helper.assertTrue(item.output == Direction.EAST, "passes straight through");
            helper.assertTrue(item.speed < 0.05f, "and slows down like in any pipe, speed " + item.speed);
        });
        helper.succeedWhen(() -> helper.assertTrue(count(helper, at(5, 2), Items.DIAMOND) == 1, "arrives"));
    }
}
