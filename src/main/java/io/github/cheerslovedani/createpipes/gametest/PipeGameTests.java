package io.github.cheerslovedani.createpipes.gametest;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

import io.github.cheerslovedani.createpipes.CreatePipes;
import io.github.cheerslovedani.createpipes.block.ExtractionPipeBlock;
import io.github.cheerslovedani.createpipes.block.ExtractionTier;
import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.blockentity.DiamondPipeBlockEntity;
import io.github.cheerslovedani.createpipes.blockentity.ExtractionPipeBlockEntity;
import io.github.cheerslovedani.createpipes.logic.FilterMode;
import io.github.cheerslovedani.createpipes.menu.DiamondPipeMenu;
import io.github.cheerslovedani.createpipes.menu.EmeraldPipeMenu;
import io.github.cheerslovedani.createpipes.logic.SpeedRules;
import io.github.cheerslovedani.createpipes.pipe.PipeHost;
import io.github.cheerslovedani.createpipes.pipe.PipeTicker;
import io.github.cheerslovedani.createpipes.pipe.PipeTransport;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import io.github.cheerslovedani.createpipes.pipe.TravellingItem;
import io.github.cheerslovedani.createpipes.registry.ModBlocks;
import io.github.cheerslovedani.createpipes.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * In-game tests. They run on a real server with Create loaded ({@code gradlew runGameTestServer})
 * and build small pipe set-ups inside empty structure templates.
 *
 * <p>Layout convention: everything sits at y = 1 and lines run along x, so a kinetic pipe can be
 * driven by a cogwheel above it and a creative motor west of that cogwheel.
 */
@GameTestHolder(CreatePipes.ID)
@PrefixGameTestTemplate(false)
public final class PipeGameTests {
    private static final Logger LOGGER = LoggerFactory.getLogger("createpipes/gametest");
    private static final String EMPTY = "empty";

    private PipeGameTests() {
    }

    // ------------------------------------------------------------------ helpers

    static BlockPos at(int x, int z) {
        return new BlockPos(x, 1, z);
    }

    /** Places a block the way a player would, so it works out its own connections. */
    static void place(GameTestHelper helper, BlockPos pos, BlockState state) {
        BlockPos absolute = helper.absolutePos(pos);
        helper.getLevel().setBlock(absolute, Block.updateFromNeighbourShapes(state, helper.getLevel(), absolute),
                Block.UPDATE_ALL);
    }

    static void pipe(GameTestHelper helper, BlockPos pos, PipeType type) {
        place(helper, pos, ModBlocks.get(type).getDefaultState());
    }

    /** Extracting pipes get the top tier, so tests about transport do not wait for slow pulls. */
    static void kineticPipe(GameTestHelper helper, BlockPos pos, PipeType type, Direction facing) {
        kineticPipe(helper, pos, type, facing, ExtractionTier.PRECISION);
    }

    static void kineticPipe(GameTestHelper helper, BlockPos pos, PipeType type, Direction facing,
                            ExtractionTier tier) {
        BlockState state = ModBlocks.get(type).getDefaultState().setValue(ItemPipeBlock.FACING, facing);
        if (state.hasProperty(ExtractionPipeBlock.TIER))
            state = state.setValue(ExtractionPipeBlock.TIER, tier);
        place(helper, pos, state);
    }

    static void barrel(GameTestHelper helper, BlockPos pos, ItemStack... contents) {
        helper.setBlock(pos, Blocks.BARREL);
        Container container = helper.getBlockEntity(pos);
        for (int i = 0; i < contents.length; i++)
            container.setItem(i, contents[i]);
    }

    static void fullBarrel(GameTestHelper helper, BlockPos pos, Item item) {
        helper.setBlock(pos, Blocks.BARREL);
        Container container = helper.getBlockEntity(pos);
        for (int i = 0; i < container.getContainerSize(); i++)
            container.setItem(i, new ItemStack(item, item.getDefaultMaxStackSize()));
    }

    /** A stone floor under the given area, so dropped items stay inside the test. */
    static void floor(GameTestHelper helper, int fromX, int toX) {
        for (int x = fromX; x <= toX; x++)
            for (int z = 0; z <= 4; z++)
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
    }

    static int count(GameTestHelper helper, BlockPos pos, Item item) {
        Container container = helper.getBlockEntity(pos);
        return container.countItem(item);
    }

    static PipeTransport transport(GameTestHelper helper, BlockPos pos) {
        BlockEntity be = helper.getBlockEntity(pos);
        if (!(be instanceof PipeHost host))
            throw new IllegalStateException("No pipe at " + pos);
        return host.transport();
    }

    static void insert(GameTestHelper helper, BlockPos pos, Direction from, ItemStack stack) {
        transport(helper, pos).insert(new TravellingItem(stack, SpeedRules.MAX_SPEED), from, 0f);
    }

    /** Drives the kinetic pipe at {@code pipePos} (rotation axis x) at 256 RPM. */
    static void power(GameTestHelper helper, BlockPos pipePos) {
        power(helper, pipePos, 256);
    }

    /** Drives the kinetic pipe at {@code pipePos} (rotation axis x) at the given motor speed. */
    static void power(GameTestHelper helper, BlockPos pipePos, int rpm) {
        BlockPos cog = pipePos.above();
        BlockPos motor = cog.west();
        helper.setBlock(cog, AllBlocks.COGWHEEL.getDefaultState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        helper.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.runAfterDelay(2, () -> {
            CreativeMotorBlockEntity be = helper.getBlockEntity(motor);
            be.generatedSpeed.setValue(rpm);
        });
    }

    static void assertConnected(GameTestHelper helper, BlockPos pos, Direction side, boolean expected) {
        helper.assertBlockProperty(pos, ItemPipeBlock.sideProperty(side), expected);
    }

    // ------------------------------------------------------------------ connections

    @GameTest(template = EMPTY)
    public static void pipesFollowBuildCraftConnectionRules(GameTestHelper helper) {
        pipe(helper, at(1, 1), PipeType.COBBLESTONE);
        pipe(helper, at(2, 1), PipeType.STONE);
        pipe(helper, at(3, 1), PipeType.STONE);
        pipe(helper, at(4, 1), PipeType.QUARTZ);
        pipe(helper, at(5, 1), PipeType.IRON);
        assertConnected(helper, at(1, 1), Direction.EAST, false); // cobblestone | stone
        assertConnected(helper, at(2, 1), Direction.WEST, false);
        assertConnected(helper, at(2, 1), Direction.EAST, true); // stone - stone
        assertConnected(helper, at(3, 1), Direction.EAST, false); // stone | quartz
        assertConnected(helper, at(4, 1), Direction.EAST, true); // quartz - iron
        assertConnected(helper, at(5, 1), Direction.WEST, true);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void sandstoneIgnoresInventoriesOtherPipesDoNot(GameTestHelper helper) {
        barrel(helper, at(2, 2));
        pipe(helper, at(1, 2), PipeType.SANDSTONE);
        pipe(helper, at(3, 2), PipeType.COBBLESTONE);
        assertConnected(helper, at(1, 2), Direction.EAST, false);
        assertConnected(helper, at(3, 2), Direction.WEST, true);
        // A pipe placed first notices an inventory placed later, and its removal.
        pipe(helper, at(5, 2), PipeType.COBBLESTONE);
        barrel(helper, at(6, 2));
        assertConnected(helper, at(5, 2), Direction.EAST, true);
        helper.setBlock(at(6, 2), Blocks.AIR);
        assertConnected(helper, at(5, 2), Direction.EAST, false);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void extractingPipesAreStraightAndDoNotJoinEachOther(GameTestHelper helper) {
        kineticPipe(helper, at(2, 2), PipeType.WOODEN, Direction.EAST);
        kineticPipe(helper, at(1, 2), PipeType.EMERALD, Direction.EAST);
        pipe(helper, at(2, 1), PipeType.COBBLESTONE); // beside it, off its axis
        pipe(helper, at(3, 2), PipeType.COBBLESTONE); // on its axis
        assertConnected(helper, at(2, 2), Direction.WEST, false); // wooden | emerald
        assertConnected(helper, at(2, 2), Direction.NORTH, false);
        assertConnected(helper, at(2, 1), Direction.SOUTH, false);
        assertConnected(helper, at(2, 2), Direction.EAST, true);
        helper.succeed();
    }

    // ------------------------------------------------------------------ extraction

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void poweredWoodenPipeMovesItemsToTheNextInventory(GameTestHelper helper) {
        barrel(helper, at(4, 2), new ItemStack(Items.COBBLESTONE, 16));
        kineticPipe(helper, at(3, 2), PipeType.WOODEN, Direction.EAST);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        barrel(helper, at(0, 2));
        power(helper, at(3, 2));
        helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(0, 2), Items.COBBLESTONE) == 16, "all 16 items should arrive");
            helper.assertTrue(count(helper, at(4, 2), Items.COBBLESTONE) == 0, "source should be empty");
        });
    }

    @GameTest(template = EMPTY)
    public static void woodenPipeDoesNothingWithoutRotation(GameTestHelper helper) {
        barrel(helper, at(4, 2), new ItemStack(Items.COBBLESTONE, 16));
        kineticPipe(helper, at(3, 2), PipeType.WOODEN, Direction.EAST);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        barrel(helper, at(1, 2));
        helper.runAtTickTime(60, () -> {
            helper.assertTrue(count(helper, at(4, 2), Items.COBBLESTONE) == 16, "nothing should be pulled");
            helper.assertTrue(transport(helper, at(3, 2)).isEmpty(), "pipe should be empty");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void gearMeshesWithCreateCogwheels(GameTestHelper helper) {
        kineticPipe(helper, at(3, 2), PipeType.WOODEN, Direction.EAST);
        power(helper, at(3, 2));
        helper.succeedWhen(() -> {
            KineticBlockEntity pipe = helper.getBlockEntity(at(3, 2));
            helper.assertTrue(Math.abs(pipe.getSpeed()) == 256f, "pipe should turn at 256 RPM, is " + pipe.getSpeed());
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void emeraldPipeWhitelistPullsOnlyListedItems(GameTestHelper helper) {
        barrel(helper, at(4, 2), new ItemStack(Items.DIRT, 8), new ItemStack(Items.COBBLESTONE, 8));
        kineticPipe(helper, at(3, 2), PipeType.EMERALD, Direction.EAST);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        barrel(helper, at(1, 2));
        ExtractionPipeBlockEntity emerald = helper.getBlockEntity(at(3, 2));
        emerald.filters().setStackInSlot(4, new ItemStack(Items.COBBLESTONE));
        power(helper, at(3, 2));
        helper.runAtTickTime(120, () -> {
            helper.assertTrue(count(helper, at(1, 2), Items.COBBLESTONE) == 8, "cobblestone should arrive");
            helper.assertTrue(count(helper, at(4, 2), Items.DIRT) == 8, "dirt should stay");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void emeraldPipeRoundRobinAlternates(GameTestHelper helper) {
        barrel(helper, at(4, 2), new ItemStack(Items.DIRT, 32), new ItemStack(Items.COBBLESTONE, 32));
        kineticPipe(helper, at(3, 2), PipeType.EMERALD, Direction.EAST);
        barrel(helper, at(2, 2));
        ExtractionPipeBlockEntity emerald = helper.getBlockEntity(at(3, 2));
        emerald.filters().setStackInSlot(0, new ItemStack(Items.DIRT));
        emerald.filters().setStackInSlot(1, new ItemStack(Items.COBBLESTONE));
        emerald.setMode(FilterMode.ROUND_ROBIN);
        power(helper, at(3, 2));
        helper.succeedWhen(() -> {
            int dirt = count(helper, at(2, 2), Items.DIRT);
            int cobblestone = count(helper, at(2, 2), Items.COBBLESTONE);
            helper.assertTrue(dirt >= 3 && cobblestone >= 3, "both items should be pulled");
            helper.assertTrue(Math.abs(dirt - cobblestone) <= 1, "one of each in turn: " + dirt + " / " + cobblestone);
        });
    }

    // ------------------------------------------------------------------ transport and routing

    @GameTest(template = EMPTY)
    public static void pipesSlowItemsDown(GameTestHelper helper) {
        pipe(helper, at(1, 2), PipeType.QUARTZ);
        pipe(helper, at(3, 2), PipeType.COBBLESTONE);
        TravellingItem smooth = new TravellingItem(new ItemStack(Items.STICK), 0.10f);
        transport(helper, at(1, 2)).insert(smooth, Direction.WEST, 0f);
        helper.assertTrue(Math.abs(smooth.speed - 0.0975f) < 1e-6f, "quartz: 0.10 -> 0.0975, got " + smooth.speed);
        TravellingItem fast = new TravellingItem(new ItemStack(Items.STICK), 0.10f);
        transport(helper, at(3, 2)).insert(fast, Direction.WEST, 0f);
        helper.assertTrue(Math.abs(fast.speed - 0.09f) < 1e-6f, "cobblestone: 0.10 -> 0.09, got " + fast.speed);
        helper.succeed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void ironPipeSendsEverythingOutOfItsOutput(GameTestHelper helper) {
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.IRON);
        barrel(helper, at(3, 2));
        barrel(helper, at(2, 3));
        helper.setBlock(at(2, 2), helper.getBlockState(at(2, 2)).setValue(ItemPipeBlock.FACING, Direction.SOUTH));
        for (int i = 0; i < 12; i++)
            insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.COBBLESTONE));
        helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(2, 3), Items.COBBLESTONE) == 12, "all items go south");
            helper.assertTrue(count(helper, at(3, 2), Items.COBBLESTONE) == 0, "none go east");
        });
    }

    @GameTest(template = EMPTY)
    public static void ironPipeOutputFollowsRedstoneAndConnections(GameTestHelper helper) {
        pipe(helper, at(2, 2), PipeType.IRON);
        barrel(helper, at(3, 2));
        helper.assertBlockProperty(at(2, 2), ItemPipeBlock.FACING, Direction.EAST); // the only connection
        barrel(helper, at(2, 3));
        helper.assertBlockProperty(at(2, 2), ItemPipeBlock.FACING, Direction.EAST); // unchanged
        helper.setBlock(at(2, 1), Blocks.REDSTONE_BLOCK);
        helper.assertBlockProperty(at(2, 2), ItemPipeBlock.FACING, Direction.SOUTH); // pulse: next side
        helper.setBlock(at(2, 1), Blocks.AIR);
        helper.assertBlockProperty(at(2, 2), ItemPipeBlock.FACING, Direction.EAST); // and back round
        helper.succeed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void diamondPipeSortsByFilter(GameTestHelper helper) {
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.DIAMOND);
        barrel(helper, at(3, 2)); // east: cobblestone
        barrel(helper, at(2, 3)); // south: dirt
        barrel(helper, at(2, 1)); // north: no filter, takes the rest
        DiamondPipeBlockEntity diamond = helper.getBlockEntity(at(2, 2));
        int perSide = DiamondPipeBlockEntity.SLOTS_PER_SIDE;
        diamond.filters().setStackInSlot(Direction.EAST.get3DDataValue() * perSide, new ItemStack(Items.COBBLESTONE));
        diamond.filters().setStackInSlot(Direction.SOUTH.get3DDataValue() * perSide + 5, new ItemStack(Items.DIRT));
        for (int i = 0; i < 6; i++) {
            insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.COBBLESTONE));
            insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.DIRT));
            insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.STICK));
        }
        helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(3, 2), Items.COBBLESTONE) == 6, "cobblestone east");
            helper.assertTrue(count(helper, at(2, 3), Items.DIRT) == 6, "dirt south");
            helper.assertTrue(count(helper, at(2, 1), Items.STICK) == 6, "unlisted items to the unfiltered side");
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void clayPipeFillsTheInventoryBeforeThePipe(GameTestHelper helper) {
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.CLAY);
        barrel(helper, at(2, 3));
        pipe(helper, at(3, 2), PipeType.COBBLESTONE);
        barrel(helper, at(4, 2));
        for (int i = 0; i < 12; i++)
            insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.COBBLESTONE));
        helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(2, 3), Items.COBBLESTONE) == 12, "all into the adjacent barrel");
            helper.assertTrue(count(helper, at(4, 2), Items.COBBLESTONE) == 0, "none down the line");
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void voidPipeDestroysItems(GameTestHelper helper) {
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.VOID);
        insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.COBBLESTONE, 64));
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(transport(helper, at(1, 2)).isEmpty(), "first pipe empty");
            helper.assertTrue(transport(helper, at(2, 2)).isEmpty(), "void pipe empty");
            helper.assertItemEntityNotPresent(Items.COBBLESTONE);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void lapisPaintsAndDaizuliRoutesByColour(GameTestHelper helper) {
        pipe(helper, at(1, 2), PipeType.LAPIS);
        pipe(helper, at(2, 2), PipeType.DAIZULI);
        barrel(helper, at(2, 3)); // daizuli output: painted items
        barrel(helper, at(3, 2)); // everything else
        helper.setBlock(at(1, 2), helper.getBlockState(at(1, 2)).setValue(ItemPipeBlock.COLOR, DyeColor.RED));
        helper.setBlock(at(2, 2), helper.getBlockState(at(2, 2))
                .setValue(ItemPipeBlock.COLOR, DyeColor.RED).setValue(ItemPipeBlock.FACING, Direction.SOUTH));
        // Through the lapis pipe: painted red. Straight into the daizuli pipe: unpainted.
        insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.COBBLESTONE, 4));
        insert(helper, at(2, 2), Direction.WEST, new ItemStack(Items.DIRT, 4));
        helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(2, 3), Items.COBBLESTONE) == 4, "painted items to the output");
            helper.assertTrue(count(helper, at(3, 2), Items.DIRT) == 4, "unpainted items elsewhere");
        });
    }

    // ------------------------------------------------------------------ dead ends

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void bouncingPipeReturnsItemsFromAFullInventory(GameTestHelper helper) {
        barrel(helper, at(0, 2));
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.IRON);
        fullBarrel(helper, at(3, 2), Items.DIRT);
        insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.COBBLESTONE, 5));
        helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(0, 2), Items.COBBLESTONE) == 5, "items should come back");
            helper.assertItemEntityNotPresent(Items.COBBLESTONE);
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void itemsWithNowhereToGoDropOutInsteadOfVanishing(GameTestHelper helper) {
        floor(helper, 0, 4);
        pipe(helper, at(1, 2), PipeType.COBBLESTONE);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        fullBarrel(helper, at(3, 2), Items.DIRT);
        insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.COBBLESTONE, 5));
        helper.succeedWhen(() -> {
            int dropped = helper.getEntities(EntityType.ITEM).stream()
                    .filter(entity -> entity.getItem().is(Items.COBBLESTONE))
                    .mapToInt(entity -> entity.getItem().getCount()).sum();
            helper.assertTrue(dropped == 5, "all 5 items should be on the ground, found " + dropped);
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void breakingAPipeDropsItsContents(GameTestHelper helper) {
        floor(helper, 0, 4);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        pipe(helper, at(3, 2), PipeType.COBBLESTONE);
        TravellingItem item = new TravellingItem(new ItemStack(Items.DIAMOND, 3), SpeedRules.MIN_SPEED);
        transport(helper, at(2, 2)).insert(item, Direction.WEST, 0f);
        helper.setBlock(at(2, 2), Blocks.AIR);
        helper.succeedWhen(() -> helper.assertItemEntityCountIs(Items.DIAMOND, at(2, 2), 2.0, 3));
    }

    // ------------------------------------------------------------------ vacuum

    // Unpowered items crawl at the minimum speed (five seconds per pipe), hence the long timeout.
    @GameTest(template = EMPTY, timeoutTicks = 500)
    public static void obsidianPipeTakesItemsAtItsMouthWithoutPower(GameTestHelper helper) {
        floor(helper, 3, 6);
        kineticPipe(helper, at(3, 2), PipeType.OBSIDIAN, Direction.EAST);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        barrel(helper, at(1, 2));
        helper.spawnItem(Items.DIAMOND, 4.2f, 1.1f, 2.5f);
        helper.succeedWhen(() -> helper.assertContainerContains(at(1, 2), Items.DIAMOND));
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void poweredObsidianPipeReachesFurther(GameTestHelper helper) {
        floor(helper, 3, 8);
        kineticPipe(helper, at(3, 2), PipeType.OBSIDIAN, Direction.EAST);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        barrel(helper, at(1, 2));
        power(helper, at(3, 2));
        ItemEntity far = helper.spawnItem(Items.EMERALD, 6.5f, 1.1f, 2.5f);
        far.setDeltaMovement(0, 0, 0);
        helper.succeedWhen(() -> helper.assertContainerContains(at(1, 2), Items.EMERALD));
    }

    @GameTest(template = EMPTY)
    public static void unpoweredObsidianPipeDoesNotReach(GameTestHelper helper) {
        floor(helper, 3, 8);
        kineticPipe(helper, at(3, 2), PipeType.OBSIDIAN, Direction.EAST);
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        barrel(helper, at(1, 2));
        ItemEntity far = helper.spawnItem(Items.EMERALD, 6.5f, 1.1f, 2.5f);
        far.setDeltaMovement(0, 0, 0);
        helper.runAtTickTime(60, () -> {
            helper.assertItemEntityPresent(Items.EMERALD);
            helper.assertContainerEmpty(at(1, 2));
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------ integration and persistence

    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void hoppersCanFeedPipes(GameTestHelper helper) {
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        barrel(helper, at(1, 2));
        helper.setBlock(at(2, 2).above(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
        Container hopper = helper.getBlockEntity(at(2, 2).above());
        hopper.setItem(0, new ItemStack(Items.COBBLESTONE, 4));
        helper.succeedWhen(() -> helper.assertTrue(count(helper, at(1, 2), Items.COBBLESTONE) == 4,
                "hopper items should travel down the pipe"));
    }

    @GameTest(template = EMPTY)
    public static void itemsInPipesSurviveSavingAndLoading(GameTestHelper helper) {
        pipe(helper, at(2, 2), PipeType.COBBLESTONE);
        pipe(helper, at(3, 2), PipeType.COBBLESTONE);
        TravellingItem item = new TravellingItem(new ItemStack(Items.DIAMOND, 7), 0.05f);
        item.colour = (byte) DyeColor.LIME.getId();
        transport(helper, at(2, 2)).insert(item, Direction.WEST, 0f);

        BlockEntity original = helper.getBlockEntity(at(2, 2));
        CompoundTag saved = original.saveWithFullMetadata(helper.getLevel().registryAccess());
        BlockEntity copy = BlockEntity.loadStatic(original.getBlockPos(), original.getBlockState(), saved,
                helper.getLevel().registryAccess());
        helper.assertTrue(copy instanceof PipeHost, "loaded block entity should be a pipe");
        PipeTransport loaded = ((PipeHost) copy).transport();
        helper.assertTrue(loaded.items().size() == 1, "one stack should be loaded");
        TravellingItem restored = loaded.items().get(0);
        helper.assertTrue(ItemStack.matches(restored.stack, item.stack), "same stack");
        helper.assertTrue(restored.colour == item.colour, "same colour");
        helper.assertTrue(restored.input == Direction.WEST && restored.output == Direction.EAST, "same route");
        helper.assertTrue(restored.speed == item.speed, "same speed");
        helper.succeed();
    }

    // ------------------------------------------------------------------ filter screens

    @GameTest(template = EMPTY)
    public static void diamondPipeFilterMenuUsesGhostItems(GameTestHelper helper) {
        pipe(helper, at(2, 2), PipeType.DIAMOND);
        // A stand-in player that is not added to the level (Create cannot send packets to mock players).
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        DiamondPipeMenu menu = new DiamondPipeMenu(ModMenus.DIAMOND_PIPE.get(), 1, player.getInventory(),
                helper.<DiamondPipeBlockEntity>getBlockEntity(at(2, 2)));
        DiamondPipeBlockEntity diamond = helper.getBlockEntity(at(2, 2));

        menu.setCarried(new ItemStack(Items.DIAMOND, 32));
        menu.clicked(10, 0, ClickType.PICKUP, player);
        helper.assertTrue(diamond.filters().getStackInSlot(10).is(Items.DIAMOND), "clicking sets the filter");
        helper.assertTrue(diamond.filters().getStackInSlot(10).getCount() == 1, "filters hold a single ghost item");
        helper.assertTrue(menu.getCarried().getCount() == 32, "the held stack is not consumed");

        menu.setCarried(ItemStack.EMPTY);
        menu.clicked(10, 0, ClickType.PICKUP, player);
        helper.assertTrue(diamond.filters().getStackInSlot(10).isEmpty(), "clicking empty-handed clears it");
        helper.assertTrue(menu.getCarried().isEmpty(), "nothing can be taken out of a filter");

        player.getInventory().setItem(9, new ItemStack(Items.EMERALD, 5));
        menu.quickMoveStack(player, 54); // first player inventory slot after the 54 filters
        helper.assertTrue(diamond.filters().getStackInSlot(0).is(Items.EMERALD), "shift-click adds a filter");
        helper.assertTrue(player.getInventory().getItem(9).getCount() == 5, "and keeps the items");
        // Right-clicking a side's plate clears that row and no other.
        menu.setGhost(1, new ItemStack(Items.GOLD_INGOT));
        menu.setGhost(DiamondPipeBlockEntity.SLOTS_PER_SIDE * 2, new ItemStack(Items.IRON_INGOT));
        helper.assertTrue(menu.clickMenuButton(player, 0), "the button of the first row");
        helper.assertTrue(diamond.filters().getStackInSlot(0).isEmpty() && diamond.filters().getStackInSlot(1).isEmpty(),
                "the row is cleared");
        helper.assertTrue(diamond.filters().getStackInSlot(DiamondPipeBlockEntity.SLOTS_PER_SIDE * 2).is(Items.IRON_INGOT),
                "other rows are left alone");
        helper.assertTrue(!menu.clickMenuButton(player, DiamondPipeMenu.ROWS), "there is no seventh row");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void emeraldPipeMenuCyclesModesAndWoodenPipeHasNoMenu(GameTestHelper helper) {
        kineticPipe(helper, at(2, 2), PipeType.EMERALD, Direction.EAST);
        kineticPipe(helper, at(5, 2), PipeType.WOODEN, Direction.EAST);
        ExtractionPipeBlockEntity wooden = helper.getBlockEntity(at(5, 2));
        ExtractionPipeBlockEntity emerald = helper.getBlockEntity(at(2, 2));
        helper.assertTrue(!wooden.hasFilter(), "wooden pipes have no filter screen");
        helper.assertTrue(emerald.hasFilter(), "emerald pipes do");
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        EmeraldPipeMenu menu = (EmeraldPipeMenu) emerald.menuProvider().createMenu(1, player.getInventory(), player);
        helper.assertTrue(menu.mode() == FilterMode.WHITELIST, "default mode");
        menu.clickMenuButton(player, EmeraldPipeMenu.BUTTON_NEXT_MODE);
        helper.assertTrue(emerald.mode() == FilterMode.BLACKLIST && menu.mode() == FilterMode.BLACKLIST, "blacklist");
        menu.clickMenuButton(player, EmeraldPipeMenu.BUTTON_NEXT_MODE);
        menu.clickMenuButton(player, EmeraldPipeMenu.BUTTON_NEXT_MODE);
        helper.assertTrue(emerald.mode() == FilterMode.WHITELIST, "modes wrap round");
        // The screen's three buttons each choose a mode outright.
        menu.clickMenuButton(player, EmeraldPipeMenu.BUTTON_SET_MODE + FilterMode.ROUND_ROBIN.ordinal());
        helper.assertTrue(emerald.mode() == FilterMode.ROUND_ROBIN && menu.mode() == FilterMode.ROUND_ROBIN,
                "a mode button sets that mode");
        menu.clickMenuButton(player, EmeraldPipeMenu.BUTTON_SET_MODE + FilterMode.ROUND_ROBIN.ordinal());
        helper.assertTrue(emerald.mode() == FilterMode.ROUND_ROBIN, "pressing it again changes nothing");
        helper.assertTrue(!menu.clickMenuButton(player, 99), "unknown buttons do nothing");
        helper.succeed();
    }

    // ------------------------------------------------------------------ performance

    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void idlePipesAreNotTicked(GameTestHelper helper) {
        for (int x = 1; x <= 7; x++)
            pipe(helper, at(x, 2), PipeType.COBBLESTONE);
        pipe(helper, at(8, 2), PipeType.VOID);
        for (int x = 1; x <= 8; x++)
            helper.assertTrue(!transport(helper, at(x, 2)).isActive(), "a new pipe must not tick");
        insert(helper, at(1, 2), Direction.WEST, new ItemStack(Items.COBBLESTONE));
        helper.assertTrue(transport(helper, at(1, 2)).isActive(), "a pipe holding an item ticks");
        helper.assertTrue(!transport(helper, at(2, 2)).isActive(), "its neighbour does not, yet");
        helper.runAtTickTime(80, () -> {
            for (int x = 1; x <= 8; x++)
                helper.assertTrue(!transport(helper, at(x, 2)).isActive(), "pipes stop ticking once empty");
            helper.succeed();
        });
    }

    /**
     * 480 pipes carrying well over a thousand stacks at once. Logs the average cost per tick and
     * fails if it is far beyond what a server can afford.
     */
    @GameTest(template = "empty_large", timeoutTicks = 400, batch = "stress")
    public static void stressManyMovingItems(GameTestHelper helper) {
        final int lines = 16;
        final int length = 30;
        for (int line = 0; line < lines; line++) {
            int z = 1 + line * 2;
            for (int x = 1; x <= length; x++)
                pipe(helper, at(x, z), x % 6 == 1 ? PipeType.QUARTZ : PipeType.QUARTZ);
            pipe(helper, at(length + 1, z), PipeType.VOID);
        }
        helper.onEachTick(() -> {
            long tick = helper.getTick();
            if (tick < 200 && tick % 2 == 0)
                for (int line = 0; line < lines; line++)
                    insert(helper, at(1, 1 + line * 2), Direction.WEST, new ItemStack(Items.COBBLESTONE, 64));
        });
        helper.runAtTickTime(100, () -> {
            PipeTicker.profiledNanos = 0;
            PipeTicker.profiling = true;
        });
        helper.runAtTickTime(200, () -> {
            PipeTicker.profiling = false;
            int stacks = 0;
            for (PipeTransport transport : PipeTicker.active(helper.getLevel()))
                stacks += transport.items().size();
            double microsPerTick = PipeTicker.profiledNanos / 100 / 1000.0;
            LOGGER.info("Stress test: {} pipes, {} stacks in flight, {} microseconds per tick ({} ns per stack)",
                    lines * (length + 1), stacks, String.format("%.1f", microsPerTick),
                    stacks == 0 ? 0 : (long) (microsPerTick * 1000 / stacks));
            helper.assertTrue(stacks > 500, "the test should have many stacks in flight, has " + stacks);
            helper.assertTrue(microsPerTick < 10_000, "pipes took " + microsPerTick + " microseconds per tick");
            helper.succeed();
        });
    }
}
