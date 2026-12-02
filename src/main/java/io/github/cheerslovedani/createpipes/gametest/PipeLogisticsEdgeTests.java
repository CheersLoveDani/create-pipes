package io.github.cheerslovedani.createpipes.gametest;

import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.assertConnected;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.at;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.barrel;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.count;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.floor;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.fullBarrel;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.insert;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.pipe;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.place;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.transport;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

import io.github.cheerslovedani.createpipes.CreatePipes;
import io.github.cheerslovedani.createpipes.block.ExtractionPipeBlock;
import io.github.cheerslovedani.createpipes.block.ExtractionTier;
import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.block.PipeStatus;
import io.github.cheerslovedani.createpipes.blockentity.LogisticsPipeBlockEntity;
import io.github.cheerslovedani.createpipes.blockentity.LogisticsPipeBlockEntity.Fault;
import io.github.cheerslovedani.createpipes.logistics.PipeLogistics;
import io.github.cheerslovedani.createpipes.logistics.RequestAccess;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import io.github.cheerslovedani.createpipes.pipe.TravellingItem;
import io.github.cheerslovedani.createpipes.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The corners of the logistics pipes: what their lamps show, what happens at junctions with and
 * without a plain logistics pipe, the precision booster, and orders that race, split or fail.
 */
@GameTestHolder(CreatePipes.ID)
@PrefixGameTestTemplate(false)
public final class PipeLogisticsEdgeTests {
    private static final String EMPTY = "empty";

    private PipeLogisticsEdgeTests() {
    }

    private static LogisticsPipeBlockEntity logistics(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockEntity(pos);
    }

    private static void assertStatus(GameTestHelper helper, BlockPos pos, PipeStatus expected) {
        PipeStatus shown = logistics(helper, pos).status();
        helper.assertTrue(shown == expected, "lamps at " + pos + " show " + shown + ", expected " + expected);
    }

    private static void assertFault(GameTestHelper helper, BlockPos pos, Fault expected) {
        assertStatus(helper, pos, PipeStatus.FAULT);
        Fault fault = logistics(helper, pos).fault();
        helper.assertTrue(fault == expected, "fault at " + pos + " is " + fault + ", expected " + expected);
    }

    private static int dropped(GameTestHelper helper) {
        return helper.getEntities(EntityType.ITEM).stream().mapToInt(entity -> entity.getItem().getCount()).sum();
    }

    private static boolean order(GameTestHelper helper, BlockPos request, Item item, int amount) {
        return PipeLogistics.order(helper.getLevel(), helper.absolutePos(request), new ItemStack(item), amount, false).ok();
    }

    /** barrel - provider - pipe - request pipe - barrel along z = 2. */
    private static void line(GameTestHelper helper, ItemStack... stock) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 2), stock);
        pipe(helper, at(1, 2), PipeType.PROVIDER);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        pipe(helper, at(3, 2), PipeType.REQUEST);
        barrel(helper, at(4, 2));
    }

    // ------------------------------------------------------------------ lamps

    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void aLogisticsPipeOnItsOwnStaysDark(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 2), new ItemStack(Items.IRON_INGOT, 8));
        pipe(helper, at(1, 2), PipeType.PROVIDER);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE); // pipes, but no other logistics pipe
        helper.runAfterDelay(50, () -> {
            assertStatus(helper, at(1, 2), PipeStatus.OFF);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void joinedPipesLightUpAndGoDarkWhenCutOff(GameTestHelper helper) {
        line(helper, new ItemStack(Items.IRON_INGOT, 8));
        helper.startSequence()
                .thenWaitUntil(() -> {
                    assertStatus(helper, at(1, 2), PipeStatus.LINKED);
                    assertStatus(helper, at(3, 2), PipeStatus.LINKED);
                })
                .thenExecute(() -> helper.setBlock(at(2, 2), Blocks.AIR))
                .thenWaitUntil(() -> {
                    assertStatus(helper, at(1, 2), PipeStatus.OFF);
                    assertStatus(helper, at(3, 2), PipeStatus.OFF);
                })
                .thenExecute(() -> pipe(helper, at(2, 2), PipeType.LOGISTICS))
                .thenWaitUntil(() -> {
                    assertStatus(helper, at(1, 2), PipeStatus.LINKED);
                    assertStatus(helper, at(2, 2), PipeStatus.LINKED);
                    assertStatus(helper, at(3, 2), PipeStatus.LINKED);
                })
                .thenSucceed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void aProviderWithNothingToOfferFromShowsAFault(GameTestHelper helper) {
        floor(helper, 0, 8);
        pipe(helper, at(1, 2), PipeType.PROVIDER);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        pipe(helper, at(3, 2), PipeType.REQUEST);
        helper.startSequence()
                .thenWaitUntil(() -> assertFault(helper, at(1, 2), Fault.NO_INVENTORY))
                // A request pipe needs no inventory: it hands orders over on the spot.
                .thenExecute(() -> assertStatus(helper, at(3, 2), PipeStatus.LINKED))
                .thenExecute(() -> {
                    helper.setBlock(at(1, 1), Blocks.BARREL);
                    // The pipe is told of its new neighbour the way a placed block would tell it.
                    helper.getLevel().neighborChanged(helper.absolutePos(at(1, 2)), Blocks.BARREL,
                            helper.absolutePos(at(1, 1)));
                })
                .thenWaitUntil(() -> assertStatus(helper, at(1, 2), PipeStatus.LINKED))
                .thenSucceed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void aCraftingPipeShowsAFaultUntilItHasARecipe(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(1, 1));
        pipe(helper, at(1, 2), PipeType.CRAFTING);
        pipe(helper, at(2, 2), PipeType.REQUEST);
        helper.startSequence()
                .thenWaitUntil(() -> assertFault(helper, at(1, 2), Fault.NO_RECIPE))
                .thenExecute(() -> {
                    logistics(helper, at(1, 2)).setFilter(0, new ItemStack(Items.WHEAT), 3);
                    logistics(helper, at(1, 2)).setFilter(LogisticsPipeBlockEntity.OUTPUT, new ItemStack(Items.BREAD), 1);
                })
                .thenWaitUntil(() -> assertStatus(helper, at(1, 2), PipeStatus.LINKED))
                .thenSucceed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void aSinkWithNoRoomShowsAFault(GameTestHelper helper) {
        floor(helper, 0, 8);
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.REQUEST);
        pipe(helper, at(3, 2), PipeType.SINK);
        fullBarrel(helper, at(4, 2), Items.COBBLESTONE);
        helper.startSequence()
                .thenWaitUntil(() -> assertStatus(helper, at(3, 2), PipeStatus.LINKED))
                .thenExecute(() -> insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.STICK, 4)))
                .thenWaitUntil(() -> assertFault(helper, at(3, 2), Fault.FULL))
                .thenSucceed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void anOrderThatCannotBeMetBlinksAtTheRequestPipeForAWhile(GameTestHelper helper) {
        line(helper);
        BlockPos request = helper.absolutePos(at(3, 2));
        helper.startSequence()
                .thenWaitUntil(() -> assertStatus(helper, at(3, 2), PipeStatus.LINKED))
                .thenExecute(() -> {
                    RequestAccess.order(helper.getLevel(), request, new ItemStack(Items.DIAMOND), 1);
                    assertFault(helper, at(3, 2), Fault.UNMET); // at once, not a second later
                })
                .thenWaitUntil(() -> assertStatus(helper, at(3, 2), PipeStatus.LINKED))
                .thenSucceed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 600)
    public static void aSupplierThatCannotBeStockedShowsAFaultUntilItCan(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 2));
        pipe(helper, at(1, 2), PipeType.PROVIDER);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        pipe(helper, at(3, 2), PipeType.SUPPLIER);
        barrel(helper, at(4, 2));
        logistics(helper, at(3, 2)).setFilter(0, new ItemStack(Items.DIAMOND), 4);
        helper.startSequence()
                .thenWaitUntil(() -> assertFault(helper, at(3, 2), Fault.SHORT))
                .thenExecute(() -> {
                    Container stock = helper.getBlockEntity(at(0, 2));
                    stock.setItem(0, new ItemStack(Items.DIAMOND, 10));
                })
                .thenWaitUntil(() -> {
                    helper.assertTrue(count(helper, at(4, 2), Items.DIAMOND) == 4, "stocked to four: "
                            + count(helper, at(4, 2), Items.DIAMOND));
                    assertStatus(helper, at(3, 2), PipeStatus.LINKED);
                })
                .thenSucceed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 900)
    public static void lampsRunWhileAnOrderIsWorkedOnAndSettleAfterwards(GameTestHelper helper) {
        floor(helper, 0, 8);
        fullBarrel(helper, at(0, 2), Items.COBBLESTONE);
        pipe(helper, at(1, 2), PipeType.PROVIDER);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        pipe(helper, at(3, 2), PipeType.REQUEST);
        barrel(helper, at(4, 2));
        helper.startSequence()
                .thenWaitUntil(() -> assertStatus(helper, at(1, 2), PipeStatus.LINKED))
                .thenExecute(() -> RequestAccess.order(helper.getLevel(), helper.absolutePos(at(3, 2)),
                        new ItemStack(Items.COBBLESTONE), 640))
                .thenWaitUntil(() -> {
                    assertStatus(helper, at(1, 2), PipeStatus.ACTIVE);
                    assertStatus(helper, at(3, 2), PipeStatus.ACTIVE);
                })
                .thenWaitUntil(() -> {
                    helper.assertTrue(count(helper, at(4, 2), Items.COBBLESTONE) == 640, "all of it arrived");
                    assertStatus(helper, at(1, 2), PipeStatus.LINKED);
                    assertStatus(helper, at(3, 2), PipeStatus.LINKED);
                })
                .thenSucceed();
    }

    /** A machine that never makes anything: after a minute the crafting pipe says so. */
    @GameTest(template = EMPTY, timeoutTicks = 1500)
    public static void aCraftingPipeWhoseMachineMakesNothingShowsAFault(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 2), new ItemStack(Items.WHEAT, 64));
        pipe(helper, at(1, 2), PipeType.PROVIDER);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        barrel(helper, at(3, 1));
        pipe(helper, at(3, 2), PipeType.CRAFTING);
        pipe(helper, at(4, 2), PipeType.REQUEST);
        logistics(helper, at(3, 2)).setFilter(0, new ItemStack(Items.WHEAT), 3);
        logistics(helper, at(3, 2)).setFilter(LogisticsPipeBlockEntity.OUTPUT, new ItemStack(Items.BREAD), 1);
        helper.runAfterDelay(2, () -> helper.assertTrue(order(helper, at(4, 2), Items.BREAD, 1), "accepted"));
        helper.runAfterDelay(100, () -> {
            assertStatus(helper, at(3, 2), PipeStatus.ACTIVE); // waiting, but not for long enough to worry
            helper.assertTrue(count(helper, at(3, 1), Items.WHEAT) == 3, "the wheat went in");
        });
        helper.runAfterDelay(101, () -> helper.succeedWhen(() -> assertFault(helper, at(3, 2), Fault.STALLED)));
    }

    // ------------------------------------------------------------------ junctions

    private static void junction(GameTestHelper helper, PipeType at) {
        floor(helper, 0, 8);
        fullBarrel(helper, at(0, 2), Items.COBBLESTONE);
        pipe(helper, at(1, 2), PipeType.PROVIDER);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        pipe(helper, at(3, 2), at);
        pipe(helper, at(3, 1), PipeType.COBBLESTONE); // the wrong turn
        barrel(helper, at(3, 0));
        pipe(helper, at(4, 2), PipeType.REQUEST);
        barrel(helper, at(5, 2));
    }

    /** Sixteen stacks past a cobblestone junction: all taking the right side by luck is one in 65,536. */
    @GameTest(template = EMPTY, timeoutTicks = 1200)
    public static void ordersGoAstrayAtAJunctionThatIsNotALogisticsPipe(GameTestHelper helper) {
        junction(helper, PipeType.COBBLESTONE);
        helper.runAfterDelay(2, () -> helper.assertTrue(order(helper, at(4, 2), Items.COBBLESTONE, 1024), "accepted"));
        helper.runAfterDelay(3, () -> helper.succeedWhen(() -> {
            int astray = count(helper, at(3, 0), Items.COBBLESTONE);
            int arrived = count(helper, at(5, 2), Items.COBBLESTONE);
            helper.assertTrue(astray + arrived == 1024, "everything landed somewhere: " + (astray + arrived));
            helper.assertTrue(astray > 0, "some of it took the wrong turn");
        }));
    }

    @GameTest(template = EMPTY, timeoutTicks = 1200)
    public static void aLogisticsPipeAtTheJunctionKeepsEveryOrderOnCourse(GameTestHelper helper) {
        junction(helper, PipeType.LOGISTICS);
        helper.runAfterDelay(2, () -> helper.assertTrue(order(helper, at(4, 2), Items.COBBLESTONE, 1024), "accepted"));
        helper.runAfterDelay(3, () -> helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(5, 2), Items.COBBLESTONE) == 1024, "all of it arrived: "
                    + count(helper, at(5, 2), Items.COBBLESTONE));
            helper.assertTrue(count(helper, at(3, 0), Items.COBBLESTONE) == 0, "none took the wrong turn");
            helper.assertTrue(dropped(helper) == 0, "nothing dropped");
        }));
    }

    /** A wrong turn that ends at a logistics pipe costs time, not items: it sends them back. */
    @GameTest(template = EMPTY, timeoutTicks = 2400)
    public static void anOrderThatWentAstrayIsSentBackByTheNextLogisticsPipe(GameTestHelper helper) {
        floor(helper, 0, 8);
        fullBarrel(helper, at(0, 2), Items.COBBLESTONE);
        pipe(helper, at(1, 2), PipeType.PROVIDER);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE); // junction: west, east and north
        pipe(helper, at(2, 1), PipeType.LOGISTICS);   // a dead end that knows better
        pipe(helper, at(3, 2), PipeType.REQUEST);
        barrel(helper, at(4, 2));
        helper.runAfterDelay(2, () -> helper.assertTrue(order(helper, at(3, 2), Items.COBBLESTONE, 640), "accepted"));
        helper.runAfterDelay(3, () -> helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(4, 2), Items.COBBLESTONE) == 640, "all of it arrived in the end: "
                    + count(helper, at(4, 2), Items.COBBLESTONE));
            helper.assertTrue(dropped(helper) == 0, "nothing dropped");
        }));
    }

    @GameTest(template = EMPTY)
    public static void aPlainLogisticsPipeJoinsPipesButNotInventories(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(1, 2));
        pipe(helper, at(2, 2), PipeType.LOGISTICS);
        pipe(helper, at(3, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 1), PipeType.PROVIDER);
        assertConnected(helper, at(2, 2), Direction.WEST, false);
        assertConnected(helper, at(2, 2), Direction.EAST, true);
        assertConnected(helper, at(2, 2), Direction.NORTH, true);
        helper.succeed();
    }

    /** With no sink to go to, a loose item passes logistics pipes like any other pipe. */
    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void looseItemsWithNoSinkCarryOnThroughLogisticsPipes(GameTestHelper helper) {
        floor(helper, 0, 8);
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.LOGISTICS);
        pipe(helper, at(3, 2), PipeType.LOGISTICS);
        pipe(helper, at(4, 2), PipeType.COBBLESTONE);
        barrel(helper, at(5, 2));
        helper.runAfterDelay(2, () -> insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.STICK, 7)));
        helper.runAfterDelay(3, () -> helper.succeedWhen(() ->
                helper.assertTrue(count(helper, at(5, 2), Items.STICK) == 7, "the sticks came through")));
    }

    // ------------------------------------------------------------------ precision booster

    /**
     * barrel - provider - three logistics pipes - request pipe - barrel, with a booster on a stub
     * off the middle one, turned by a motor.
     */
    private static void boosted(GameTestHelper helper, ExtractionTier tier, int rpm) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 2), new ItemStack(Items.IRON_INGOT, 64));
        pipe(helper, at(1, 2), PipeType.PROVIDER);
        pipe(helper, at(2, 2), PipeType.LOGISTICS);
        pipe(helper, at(3, 2), PipeType.LOGISTICS);
        pipe(helper, at(4, 2), PipeType.LOGISTICS);
        pipe(helper, at(5, 2), PipeType.REQUEST);
        barrel(helper, at(6, 2));
        place(helper, at(3, 1), ModBlocks.get(PipeType.BOOSTER).getDefaultState()
                .setValue(ItemPipeBlock.FACING, Direction.NORTH).setValue(ExtractionPipeBlock.TIER, tier));
        BlockPos motor = at(4, 1);
        helper.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.runAfterDelay(2, () -> {
            CreativeMotorBlockEntity be = helper.getBlockEntity(motor);
            be.generatedSpeed.setValue(rpm);
        });
    }

    private static float fastestIn(GameTestHelper helper, BlockPos pos) {
        float fastest = 0;
        for (TravellingItem item : transport(helper, pos).items())
            fastest = Math.max(fastest, item.speed);
        return fastest;
    }

    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void aPrecisionBoosterSpeedsUpEveryLogisticsPipeJoinedToIt(GameTestHelper helper) {
        boosted(helper, ExtractionTier.PRECISION, 256);
        float[] seen = new float[1];
        helper.onEachTick(() -> seen[0] = Math.max(seen[0], Math.max(fastestIn(helper, at(2, 2)), fastestIn(helper, at(4, 2)))));
        helper.startSequence()
                .thenWaitUntil(() -> {
                    for (int x = 1; x <= 5; x++)
                        helper.assertTrue(logistics(helper, at(x, 2)).boost() > 0.29f, "pipe " + x + " is boosted: "
                                + logistics(helper, at(x, 2)).boost());
                })
                .thenExecute(() -> helper.assertTrue(order(helper, at(5, 2), Items.IRON_INGOT, 64), "accepted"))
                .thenWaitUntil(() -> {
                    helper.assertTrue(count(helper, at(6, 2), Items.IRON_INGOT) == 64, "the order arrived");
                    helper.assertTrue(seen[0] > 0.28f, "and travelled at booster speed: " + seen[0]);
                    helper.assertTrue(dropped(helper) == 0, "none of it strayed into the booster");
                })
                .thenSucceed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void aPrecisionBoosterTurningTooSlowlyGivesNothing(GameTestHelper helper) {
        boosted(helper, ExtractionTier.PRECISION, 64);
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(logistics(helper, at(2, 2)).boost() == 0, "not boosted below 128 RPM");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void aBoosterOfALowerTierDoesNotSpeedUpTheNetwork(GameTestHelper helper) {
        boosted(helper, ExtractionTier.BRASS, 256);
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(logistics(helper, at(2, 2)).boost() == 0, "a brass booster only throws what passes it");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void theBoostEndsWhenTheBoosterStops(GameTestHelper helper) {
        boosted(helper, ExtractionTier.PRECISION, 256);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(logistics(helper, at(4, 2)).boost() > 0.29f, "boosted"))
                .thenExecute(() -> helper.setBlock(at(4, 1), Blocks.AIR))
                .thenWaitUntil(() -> helper.assertTrue(logistics(helper, at(4, 2)).boost() == 0, "no longer boosted"))
                .thenSucceed();
    }

    /** In a line, a precision booster lets items through in both directions. */
    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void itemsPassAPrecisionBoosterBothWays(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 2));
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        place(helper, at(2, 2), ModBlocks.get(PipeType.BOOSTER).getDefaultState()
                .setValue(ItemPipeBlock.FACING, Direction.EAST).setValue(ExtractionPipeBlock.TIER, ExtractionTier.PRECISION));
        pipe(helper, at(3, 2), PipeType.COBBLESTONE);
        barrel(helper, at(4, 2));
        BlockPos motor = at(2, 1);
        helper.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.SOUTH));
        helper.runAfterDelay(2, () -> {
            CreativeMotorBlockEntity be = helper.getBlockEntity(motor);
            be.generatedSpeed.setValue(256);
        });
        helper.runAfterDelay(30, () -> {
            insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.STICK));
            insert(helper, at(3, 2), Direction.EAST, new ItemStack(Items.GOLD_INGOT));
        });
        helper.runAfterDelay(31, () -> helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(4, 2), Items.STICK) == 1, "eastwards");
            helper.assertTrue(count(helper, at(0, 2), Items.GOLD_INGOT) == 1, "and westwards");
        }));
    }

    // ------------------------------------------------------------------ orders

    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void twoProvidersShareOneOrder(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 2), new ItemStack(Items.IRON_INGOT, 40));
        pipe(helper, at(1, 2), PipeType.PROVIDER);
        pipe(helper, at(2, 2), PipeType.REQUEST);
        barrel(helper, at(2, 1));
        pipe(helper, at(3, 2), PipeType.PROVIDER);
        barrel(helper, at(4, 2), new ItemStack(Items.IRON_INGOT, 40));
        helper.runAfterDelay(2, () -> helper.assertTrue(order(helper, at(2, 2), Items.IRON_INGOT, 64), "accepted"));
        helper.runAfterDelay(3, () -> helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(2, 1), Items.IRON_INGOT) == 64, "64 arrived: "
                    + count(helper, at(2, 1), Items.IRON_INGOT));
            helper.assertTrue(count(helper, at(0, 2), Items.IRON_INGOT) + count(helper, at(4, 2), Items.IRON_INGOT) == 16,
                    "16 left between the two");
        }));
    }

    /** What is promised to one order is not offered to the next, even before it has left. */
    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void stockPromisedToOneOrderIsNotPromisedAgain(GameTestHelper helper) {
        line(helper, new ItemStack(Items.IRON_INGOT, 64));
        BlockPos request = helper.absolutePos(at(3, 2));
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(order(helper, at(3, 2), Items.IRON_INGOT, 48), "the first order is accepted");
            helper.assertTrue(!order(helper, at(3, 2), Items.IRON_INGOT, 48), "the second cannot be met");
            helper.assertTrue(PipeLogistics.count(helper.getLevel(), request, new ItemStack(Items.IRON_INGOT)) == 16,
                    "sixteen are still on offer");
            helper.assertTrue(order(helper, at(3, 2), Items.IRON_INGOT, 16), "and can be ordered");
        });
        helper.runAfterDelay(3, () -> helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(4, 2), Items.IRON_INGOT) == 64, "64 arrived, not 96");
            helper.assertTrue(logistics(helper, at(1, 2)).orders().isEmpty(), "nothing left open");
        }));
    }

    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void ordersPlacedTogetherReachTheirOwnRequestPipes(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(2, 1), new ItemStack(Items.IRON_INGOT, 64), new ItemStack(Items.GOLD_INGOT, 64));
        pipe(helper, at(2, 2), PipeType.PROVIDER);
        pipe(helper, at(1, 2), PipeType.REQUEST);
        barrel(helper, at(0, 2));
        pipe(helper, at(3, 2), PipeType.REQUEST);
        barrel(helper, at(4, 2));
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(order(helper, at(1, 2), Items.IRON_INGOT, 10), "iron for the west");
            helper.assertTrue(order(helper, at(3, 2), Items.GOLD_INGOT, 20), "gold for the east");
            helper.assertTrue(order(helper, at(1, 2), Items.GOLD_INGOT, 5), "and a little gold for the west");
        });
        helper.runAfterDelay(3, () -> helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(0, 2), Items.IRON_INGOT) == 10 && count(helper, at(0, 2), Items.GOLD_INGOT) == 5,
                    "west got its own");
            helper.assertTrue(count(helper, at(4, 2), Items.GOLD_INGOT) == 20 && count(helper, at(4, 2), Items.IRON_INGOT) == 0,
                    "east got its own");
        }));
    }

    /** A renamed stick is a different thing from a plain one, to the stock list and to an order. */
    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void itemsThatDifferOnlyInTheirDataAreKeptApart(GameTestHelper helper) {
        ItemStack named = new ItemStack(Items.STICK, 8);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Pointer"));
        line(helper, new ItemStack(Items.STICK, 8), named);
        BlockPos request = helper.absolutePos(at(3, 2));
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(PipeLogistics.available(helper.getLevel(), request).size() == 2, "two kinds on offer");
            helper.assertTrue(!order(helper, at(3, 2), Items.STICK, 9), "only eight plain ones");
            helper.assertTrue(order(helper, at(3, 2), Items.STICK, 8), "eight plain ones ordered");
        });
        helper.runAfterDelay(3, () -> helper.succeedWhen(() -> {
            Container arrived = helper.getBlockEntity(at(4, 2));
            helper.assertTrue(arrived.countItem(Items.STICK) == 8, "eight arrived");
            for (int slot = 0; slot < arrived.getContainerSize(); slot++)
                helper.assertTrue(!arrived.getItem(slot).has(DataComponents.CUSTOM_NAME), "none of them the named ones");
            helper.assertTrue(count(helper, at(0, 2), Items.STICK) == 8, "the named ones stayed");
        }));
    }

    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void thingsThatDoNotStackAreSentOneByOne(GameTestHelper helper) {
        ItemStack[] buckets = new ItemStack[6];
        for (int i = 0; i < buckets.length; i++)
            buckets[i] = new ItemStack(Items.WATER_BUCKET);
        line(helper, buckets);
        helper.runAfterDelay(2, () -> helper.assertTrue(order(helper, at(3, 2), Items.WATER_BUCKET, 5), "accepted"));
        helper.runAfterDelay(3, () -> helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(4, 2), Items.WATER_BUCKET) == 5, "five arrived");
            helper.assertTrue(count(helper, at(0, 2), Items.WATER_BUCKET) == 1, "one stayed");
        }));
    }

    /** Breaking the provider in the middle of a large order loses nothing: what had not left stays. */
    @GameTest(template = EMPTY, timeoutTicks = 600)
    public static void breakingAProviderInTheMiddleOfAnOrderLosesNothing(GameTestHelper helper) {
        floor(helper, 0, 8);
        fullBarrel(helper, at(0, 2), Items.COBBLESTONE);
        pipe(helper, at(1, 2), PipeType.PROVIDER);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        pipe(helper, at(3, 2), PipeType.REQUEST);
        barrel(helper, at(4, 2));
        helper.runAfterDelay(2, () -> helper.assertTrue(order(helper, at(3, 2), Items.COBBLESTONE, 27 * 64), "accepted"));
        helper.runAfterDelay(32, () -> helper.setBlock(at(1, 2), Blocks.AIR));
        helper.runAfterDelay(300, () -> {
            int stayed = count(helper, at(0, 2), Items.COBBLESTONE);
            int arrived = count(helper, at(4, 2), Items.COBBLESTONE);
            helper.assertTrue(arrived > 0 && arrived < 27 * 64, "only part of the order got away: " + arrived);
            helper.assertTrue(stayed + arrived + dropped(helper) == 27 * 64, "every item is accounted for: "
                    + stayed + " + " + arrived + " + " + dropped(helper));
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------ crafting

    /** A machine that makes two loaves from three wheat: the pipe orders whole batches and keeps the spare. */
    @GameTest(template = EMPTY, timeoutTicks = 800)
    public static void craftingOrdersWholeBatchesAndUsesTheSpareNextTime(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 2), new ItemStack(Items.WHEAT, 64));
        pipe(helper, at(1, 2), PipeType.PROVIDER);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        barrel(helper, at(3, 1));
        pipe(helper, at(3, 2), PipeType.CRAFTING);
        pipe(helper, at(4, 2), PipeType.COBBLESTONE);
        pipe(helper, at(5, 2), PipeType.REQUEST);
        barrel(helper, at(6, 2));
        helper.onEachTick(() -> {
            Container machine = helper.getBlockEntity(at(3, 1));
            if (machine.countItem(Items.WHEAT) < 3)
                return;
            int left = 3;
            for (int slot = 0; slot < machine.getContainerSize() && left > 0; slot++)
                if (machine.getItem(slot).is(Items.WHEAT))
                    left -= machine.removeItem(slot, left).getCount();
            for (int slot = 0; slot < machine.getContainerSize(); slot++) {
                ItemStack there = machine.getItem(slot);
                if (there.isEmpty()) {
                    machine.setItem(slot, new ItemStack(Items.BREAD, 2));
                    break;
                }
                if (there.is(Items.BREAD) && there.getCount() <= 62) {
                    there.grow(2);
                    break;
                }
            }
        });
        LogisticsPipeBlockEntity crafter = logistics(helper, at(3, 2));
        crafter.setFilter(0, new ItemStack(Items.WHEAT), 3);
        crafter.setFilter(LogisticsPipeBlockEntity.OUTPUT, new ItemStack(Items.BREAD), 2);
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> helper.assertTrue(order(helper, at(5, 2), Items.BREAD, 3), "three loaves ordered"))
                .thenWaitUntil(() -> {
                    helper.assertTrue(count(helper, at(6, 2), Items.BREAD) == 3, "three arrived: "
                            + count(helper, at(6, 2), Items.BREAD));
                    helper.assertTrue(count(helper, at(0, 2), Items.WHEAT) == 58, "two batches of wheat were used");
                    helper.assertTrue(count(helper, at(3, 1), Items.BREAD) == 1, "the fourth loaf waits in the machine");
                })
                .thenExecute(() -> helper.assertTrue(order(helper, at(5, 2), Items.BREAD, 1), "one more ordered"))
                .thenWaitUntil(() -> {
                    helper.assertTrue(count(helper, at(6, 2), Items.BREAD) == 4, "the spare loaf arrived");
                    helper.assertTrue(count(helper, at(0, 2), Items.WHEAT) == 58, "and no more wheat was used");
                })
                .thenSucceed();
    }

    /** Bread from wheat and wheat from bread, with neither in stock: refused, not followed in circles. */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void recipesThatNeedEachOtherAreRefused(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(1, 1));
        pipe(helper, at(1, 2), PipeType.CRAFTING);
        barrel(helper, at(2, 1));
        pipe(helper, at(2, 2), PipeType.CRAFTING);
        pipe(helper, at(3, 2), PipeType.REQUEST);
        logistics(helper, at(1, 2)).setFilter(0, new ItemStack(Items.WHEAT), 1);
        logistics(helper, at(1, 2)).setFilter(LogisticsPipeBlockEntity.OUTPUT, new ItemStack(Items.BREAD), 1);
        logistics(helper, at(2, 2)).setFilter(0, new ItemStack(Items.BREAD), 1);
        logistics(helper, at(2, 2)).setFilter(LogisticsPipeBlockEntity.OUTPUT, new ItemStack(Items.WHEAT), 1);
        helper.runAfterDelay(2, () -> {
            PipeLogistics.Result result = PipeLogistics.order(helper.getLevel(), helper.absolutePos(at(3, 2)),
                    new ItemStack(Items.BREAD), 4, false);
            helper.assertTrue(!result.ok() && result.sent() == 0, "refused: " + result);
            helper.assertTrue(logistics(helper, at(1, 2)).orders().isEmpty() && logistics(helper, at(2, 2)).orders().isEmpty(),
                    "no orders were left behind");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 500)
    public static void aSupplierOrdersExactlyWhatIsMissingAndThenStops(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 2), new ItemStack(Items.IRON_INGOT, 64));
        pipe(helper, at(1, 2), PipeType.PROVIDER);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        pipe(helper, at(3, 2), PipeType.SUPPLIER);
        barrel(helper, at(4, 2), new ItemStack(Items.IRON_INGOT, 5));
        logistics(helper, at(3, 2)).setFilter(0, new ItemStack(Items.IRON_INGOT), 32);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(count(helper, at(4, 2), Items.IRON_INGOT) == 32, "stocked to 32"))
                .thenIdle(200) // five more rounds of the supplier
                .thenExecute(() -> {
                    helper.assertTrue(count(helper, at(4, 2), Items.IRON_INGOT) == 32, "still 32, not more");
                    helper.assertTrue(count(helper, at(0, 2), Items.IRON_INGOT) == 64 - 27, "27 were taken");
                })
                .thenSucceed();
    }

    // ------------------------------------------------------------------ the blocks themselves

    @GameTest(template = EMPTY)
    public static void everyLogisticsPipeTakesItemsFromOtherBlocks(GameTestHelper helper) {
        floor(helper, 0, 8);
        int x = 0;
        for (PipeType type : PipeType.values()) {
            if (!type.isLogistics())
                continue;
            BlockPos pos = new BlockPos(x, 1, x % 2 == 0 ? 1 : 3); // apart, so none join
            x++;
            pipe(helper, pos, type);
            helper.assertTrue(helper.getBlockEntity(pos) instanceof LogisticsPipeBlockEntity, type + " has its block entity");
            helper.assertTrue(helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(pos),
                    Direction.UP) != null, type + " can be inserted into");
            helper.assertTrue(helper.getBlockState(pos).getValue(ItemPipeBlock.STATUS) == PipeStatus.OFF,
                    type + " starts dark");
        }
        helper.succeed();
    }

    private static ItemStack result(GameTestHelper helper, String recipe) {
        RecipeHolder<?> holder = helper.getLevel().getRecipeManager()
                .byKey(ResourceLocation.fromNamespaceAndPath(CreatePipes.ID, recipe))
                .orElseThrow(() -> new IllegalStateException("no recipe " + recipe));
        return holder.value().getResultItem(helper.getLevel().registryAccess());
    }

    @GameTest(template = EMPTY)
    public static void theSpecialPipesAreMadeFromThePlainOne(GameTestHelper helper) {
        Item plain = ModBlocks.get(PipeType.LOGISTICS).get().asItem();
        ItemStack basic = result(helper, "logistics_pipe");
        helper.assertTrue(basic.is(plain) && basic.getCount() == 8, "eight plain logistics pipes: " + basic);
        for (PipeType type : new PipeType[] {PipeType.PROVIDER, PipeType.REQUEST, PipeType.SINK, PipeType.SUPPLIER,
                PipeType.CRAFTING}) {
            RecipeHolder<?> holder = helper.getLevel().getRecipeManager()
                    .byKey(ResourceLocation.fromNamespaceAndPath(CreatePipes.ID, type.id())).orElseThrow();
            ItemStack made = holder.value().getResultItem(helper.getLevel().registryAccess());
            helper.assertTrue(made.getCount() == 1 && made.is(ModBlocks.get(type).get().asItem()), type + " makes one");
            boolean usesPlain = false;
            for (Ingredient ingredient : holder.value().getIngredients())
                usesPlain |= ingredient.test(new ItemStack(plain));
            helper.assertTrue(usesPlain, type + " is made from a plain logistics pipe");
        }
        ItemStack booster = result(helper, "precision_booster_pipe");
        helper.assertTrue(booster.is(ModBlocks.item(PipeType.BOOSTER, ExtractionTier.PRECISION).asItem()),
                "the precision booster has a recipe");
        helper.succeed();
    }
}
