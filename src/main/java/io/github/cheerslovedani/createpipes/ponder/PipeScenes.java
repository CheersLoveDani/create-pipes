package io.github.cheerslovedani.createpipes.ponder;

import io.github.cheerslovedani.createpipes.blockentity.PipeBlockEntity;
import io.github.cheerslovedani.createpipes.item.ModuleItem;
import io.github.cheerslovedani.createpipes.registry.ModItems;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import io.github.cheerslovedani.createpipes.block.ExtractionPipeBlock;
import io.github.cheerslovedani.createpipes.block.ExtractionTier;
import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import io.github.cheerslovedani.createpipes.registry.ModBlocks;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * The Ponder scenes. Every scene has a schematic of the same name under
 * {@code assets/createpipes/ponder}, written by {@code tools/gen_ponder.py}.
 *
 * <p>Layout shared by most scenes: a line of pipes along x at y = 1, z = 2, with the source barrel
 * and a wooden pipe at the high-x end and a cogwheel on top of the wooden pipe.
 */
public final class PipeScenes {
    private static final ItemStack DIAMOND = new ItemStack(Items.DIAMOND);
    private static final ItemStack COBBLE = new ItemStack(Items.COBBLESTONE);
    private static final ItemStack LOG = new ItemStack(Items.OAK_LOG);
    private static final ItemStack REDSTONE = new ItemStack(Items.REDSTONE);
    /** Slow enough to follow by eye. */
    private static final float SLOW = 0.05f;

    private PipeScenes() {
    }

    // ------------------------------------------------------------------ helpers

    private static Vec3 centre(int x, int y, int z) {
        return new Vec3(x + 0.5, y + 0.5, z + 0.5);
    }

    /** Sends an item along the given points at one speed. */
    private static void flow(SceneBuilder scene, ItemStack stack, float speed, Vec3... path) {
        flow(scene, stack, new float[] {speed}, path);
    }

    /** Sends an item along the given points with a speed for each leg. */
    private static void flow(SceneBuilder scene, ItemStack stack, float[] speeds, Vec3... path) {
        scene.addInstruction(ponderScene -> ponderScene.addElement(new PipeItemElement(stack, speeds, path)));
    }

    /** Shows the blocks from (x1, 1, z) to (x2, 1, z) one after another. */
    private static void showLine(SceneBuilder scene, SceneBuildingUtil util, int fromX, int toX, int z) {
        int step = fromX <= toX ? 1 : -1;
        for (int x = fromX; x != toX + step; x += step) {
            scene.world().showSection(util.select().position(x, 1, z), Direction.DOWN);
            scene.idle(3);
        }
    }

    /** Shows the cogwheel above the pipe at (x, 1, z) and starts both turning. */
    private static void power(CreateSceneBuilder scene, SceneBuildingUtil util, int x, int z, float rpm) {
        scene.world().showSection(util.select().position(x, 2, z), Direction.DOWN);
        scene.idle(10);
        setSpeed(scene, util, x, z, rpm);
        scene.effects().rotationSpeedIndicator(new BlockPos(x, 2, z));
    }

    private static void setSpeed(CreateSceneBuilder scene, SceneBuildingUtil util, int x, int z, float rpm) {
        scene.world().setKineticSpeed(util.select().position(x, 2, z), rpm);
        scene.world().setKineticSpeed(util.select().position(x, 1, z), -rpm);
    }

    private static void text(SceneBuilder scene, int ticks, String text, Vec3 at) {
        scene.overlay().showText(ticks).text(text).pointAt(at).placeNearTarget().attachKeyFrame();
        scene.idle(ticks + 10);
    }

    // ------------------------------------------------------------------ wooden and emerald

    public static void extraction(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("wooden_pipe_extraction", "Extracting Items using Extractor Pipes");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);
        showLine(scene, util, 4, 0, 2);
        scene.idle(10);

        text(scene, 70, "Extractor Pipes pull items out of the inventory at their banded end",
                util.vector().blockSurface(new BlockPos(3, 1, 2), Direction.EAST));
        scene.overlay().showText(60).text("To do so, they need Rotational Force on their cog")
                .pointAt(util.vector().topOf(3, 1, 2)).placeNearTarget().attachKeyFrame();
        scene.idle(20);
        power(scene, util, 3, 2, 16);
        scene.idle(40);

        Vec3 start = centre(4, 1, 2);
        Vec3 end = new Vec3(0.9, 1.5, 2.5);
        for (int i = 0; i < 4; i++) {
            flow(scene, i % 2 == 0 ? DIAMOND : COBBLE, SLOW, start, end);
            scene.idle(25);
        }
        text(scene, 60, "Items travel along the connected pipes into the next inventory",
                util.vector().topOf(1, 1, 2));

        scene.overlay().showText(80).text("How fast it turns does not matter: it always pulls and launches at the same pace")
                .pointAt(util.vector().topOf(3, 2, 2)).placeNearTarget().attachKeyFrame();
        setSpeed(scene, util, 3, 2, 96);
        scene.effects().rotationSpeedIndicator(new BlockPos(3, 2, 2));
        for (int i = 0; i < 4; i++) {
            flow(scene, i % 2 == 0 ? DIAMOND : COBBLE, SLOW, start, end);
            scene.idle(25);
        }
        scene.idle(30);

        scene.overlay().showControls(util.vector().topOf(3, 1, 2), Pointing.DOWN, 50).rightClick()
                .withItem(AllItems.WRENCH.asStack());
        text(scene, 60, "A Wrench swaps which end is the working end", util.vector().centerOf(3, 1, 2));
        scene.markAsFinished();
    }

    public static void emeraldFilter(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("emerald_pipe_filter", "Choosing what to extract with Emerald Pipes");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);
        showLine(scene, util, 4, 0, 2);
        power(scene, util, 3, 2, 32);
        scene.idle(10);

        text(scene, 70, "Emerald Pipes extract like Extractor Pipes, but only what you tell them to",
                util.vector().topOf(3, 1, 2));
        scene.overlay().showControls(util.vector().topOf(3, 1, 2), Pointing.DOWN, 60).rightClick();
        text(scene, 70, "Right-click to open the filter and place up to nine items in it",
                util.vector().centerOf(3, 1, 2));

        Vec3 start = centre(4, 1, 2);
        Vec3 end = new Vec3(0.9, 1.5, 2.5);
        scene.overlay().showText(70).colored(PonderPalette.GREEN).text("Whitelist: only the listed items are pulled")
                .pointAt(util.vector().topOf(3, 1, 2)).placeNearTarget().attachKeyFrame();
        for (int i = 0; i < 4; i++) {
            flow(scene, DIAMOND, 0.08f, start, end);
            scene.idle(20);
        }
        scene.overlay().showText(70).colored(PonderPalette.RED).text("Blacklist: everything except the listed items")
                .pointAt(util.vector().topOf(3, 1, 2)).placeNearTarget().attachKeyFrame();
        for (int i = 0; i < 4; i++) {
            flow(scene, i % 2 == 0 ? COBBLE : LOG, 0.08f, start, end);
            scene.idle(20);
        }
        scene.overlay().showText(80).colored(PonderPalette.BLUE)
                .text("Round Robin: one of each listed item in turn")
                .pointAt(util.vector().topOf(3, 1, 2)).placeNearTarget().attachKeyFrame();
        ItemStack[] turn = {DIAMOND, REDSTONE, LOG};
        for (int i = 0; i < 6; i++) {
            flow(scene, turn[i % 3], 0.08f, start, end);
            scene.idle(20);
        }
        scene.overlay().showControls(util.vector().topOf(3, 1, 2), Pointing.DOWN, 60)
                .withItem(AllItems.FILTER.asStack());
        text(scene, 70, "Filters from Create work in the slots too", util.vector().centerOf(3, 1, 2));
        scene.markAsFinished();
    }

    public static void tiers(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("wooden_pipe_tiers", "Better Extractor and Emerald Pipes");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);
        showLine(scene, util, 4, 0, 2);
        power(scene, util, 3, 2, 64);
        scene.idle(10);

        BlockPos pipe = new BlockPos(3, 1, 2);
        Vec3 start = centre(4, 1, 2);
        Vec3 end = new Vec3(0.9, 1.5, 2.5);
        scene.overlay().showText(90).text("A Extractor Pipe pulls one item every five seconds, however fast it turns")
                .pointAt(util.vector().topOf(pipe)).placeNearTarget().attachKeyFrame();
        for (int i = 0; i < 4; i++) {
            flow(scene, DIAMOND, SLOW, start, end);
            scene.idle(25);
        }
        scene.idle(10);

        upgrade(scene, util, pipe, PipeType.WOODEN, ExtractionTier.ANDESITE);
        scene.overlay().showText(90).colored(PonderPalette.GREEN)
                .text("The Andesite Extractor Pipe pulls four times as much: 0.8 items a second")
                .pointAt(util.vector().topOf(pipe)).placeNearTarget().attachKeyFrame();
        setSpeed(scene, util, 3, 2, 128);
        scene.effects().rotationSpeedIndicator(new BlockPos(3, 2, 2));
        for (int i = 0; i < 6; i++) {
            flow(scene, DIAMOND, SLOW, start, end);
            scene.idle(15);
        }
        scene.idle(10);
        text(scene, 70, "Better pipes need a minimum speed. This one does nothing below 32 RPM",
                util.vector().topOf(3, 2, 2));

        upgrade(scene, util, pipe, PipeType.WOODEN, ExtractionTier.BRASS);
        scene.overlay().showText(90).colored(PonderPalette.GREEN)
                .text("The Brass Extractor Pipe pulls 3.2 items a second and needs 64 RPM")
                .pointAt(util.vector().topOf(pipe)).placeNearTarget().attachKeyFrame();
        setSpeed(scene, util, 3, 2, 256);
        scene.effects().rotationSpeedIndicator(new BlockPos(3, 2, 2));
        for (int i = 0; i < 10; i++) {
            flow(scene, DIAMOND, SLOW, start, end);
            scene.idle(9);
        }
        scene.idle(10);

        upgrade(scene, util, pipe, PipeType.WOODEN, ExtractionTier.PRECISION);
        text(scene, 80, "The Precision Extractor Pipe needs 128 RPM", util.vector().topOf(pipe));
        Vec3 box = new Vec3(2.16, 1.77, 2.5);
        scene.overlay().showFilterSlotInput(box, Direction.UP, 80);
        scene.overlay().showText(90).text("Its value box sets the rate, from 1.6 to 25.6 items a second")
                .pointAt(box).placeNearTarget().attachKeyFrame();
        for (int i = 0; i < 16; i++) {
            flow(scene, i % 2 == 0 ? DIAMOND : COBBLE, SLOW, start, end);
            scene.idle(5);
        }
        scene.idle(20);
        text(scene, 80, "Every tier draws more stress, and so does a higher multiplier",
                util.vector().topOf(3, 2, 2));
        text(scene, 80, "Each is crafted from the one before: at a crafting table, with a Deployer, "
                + "then with Mechanical Crafters", util.vector().centerOf(pipe));
        text(scene, 80, "Items still leave slowly whatever the tier. A Booster Pipe speeds them up",
                util.vector().topOf(1, 1, 2));
        scene.markAsFinished();
    }

    /** Swaps the pipe for the next tier, showing its item. */
    private static void upgrade(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos pipe, PipeType type,
                                ExtractionTier tier) {
        scene.overlay().showControls(util.vector().topOf(pipe), Pointing.DOWN, 40)
                .withItem(new ItemStack(ModBlocks.item(type, tier)));
        scene.idle(15);
        scene.world().modifyBlock(pipe, state -> state.setValue(ExtractionPipeBlock.TIER, tier), true);
        scene.idle(10);
    }

    // ------------------------------------------------------------------ booster

    public static void booster(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("booster_pipe_boost", "Throwing Items with Booster Pipes");
        scene.configureBasePlate(0, 0, 7);
        scene.scaleSceneView(0.85f);
        scene.showBasePlate();
        scene.idle(5);
        showLine(scene, util, 6, 0, 3);
        power(scene, util, 5, 3, 16);
        scene.idle(10);

        BlockPos booster = new BlockPos(3, 1, 3);
        Selection shaft = util.select().fromTo(3, 1, 1, 3, 1, 3);
        Vec3 start = centre(6, 1, 3);
        Vec3 before = new Vec3(4, 1.5, 3.5);
        Vec3 middle = centre(3, 1, 3);
        Vec3 end = new Vec3(0.9, 1.5, 3.5);

        scene.overlay().showText(80).text("A Booster Pipe runs through a small gearbox")
                .pointAt(util.vector().topOf(booster)).placeNearTarget().attachKeyFrame();
        for (int i = 0; i < 3; i++) {
            flow(scene, DIAMOND, 0.03f, start, end);
            scene.idle(30);
        }
        scene.idle(20);

        scene.world().showSection(util.select().fromTo(3, 1, 1, 3, 1, 2), Direction.SOUTH);
        scene.idle(10);
        scene.world().setKineticSpeed(shaft, 128);
        scene.effects().rotationSpeedIndicator(new BlockPos(3, 1, 2));
        text(scene, 70, "Turn it with a shaft on either side of the box", util.vector().topOf(3, 1, 2));

        scene.overlay().showText(90).colored(PonderPalette.FAST)
                .text("It throws every item onward. The faster the shaft turns, the faster the item leaves")
                .pointAt(util.vector().topOf(booster)).placeNearTarget().attachKeyFrame();
        float[] thrown = {0.03f, 0.03f, 0.14f};
        for (int i = 0; i < 5; i++) {
            flow(scene, DIAMOND, thrown, start, before, middle, end);
            scene.idle(30);
        }
        scene.idle(30);

        scene.world().setKineticSpeed(shaft, -128);
        scene.effects().rotationDirectionIndicator(new BlockPos(3, 1, 2));
        scene.overlay().showText(100).colored(PonderPalette.RED)
                .text("Turning the other way, it throws items back the way they came")
                .pointAt(util.vector().topOf(booster)).placeNearTarget().attachKeyFrame();
        float[] returned = {0.03f, 0.03f, 0.14f};
        for (int i = 0; i < 4; i++) {
            flow(scene, COBBLE, returned, start, before, middle, start);
            scene.idle(35);
        }
        scene.idle(40);
        scene.world().setKineticSpeed(shaft, 128);
        upgrade(scene, util, booster, PipeType.BOOSTER, ExtractionTier.ANDESITE);
        text(scene, 90, "A Booster gains from up to 64 RPM. Andesite and Brass Boosters gain from up to "
                + "128 and 256 RPM, and need at least 32 and 64", util.vector().topOf(booster));
        text(scene, 70, "Without rotation it is a plain pipe", util.vector().centerOf(booster));
        scene.markAsFinished();
    }

    // ------------------------------------------------------------------ plain transport

    public static void transport(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("pipe_transport", "Moving Items through Pipes");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);
        showLine(scene, util, 4, 0, 2);
        scene.world().showSection(util.select().fromTo(2, 1, 0, 2, 1, 1), Direction.SOUTH);
        power(scene, util, 3, 2, 32);
        scene.idle(10);

        text(scene, 60, "Pipes connect to each other and to anything that holds items",
                util.vector().topOf(1, 1, 2));

        Vec3 start = centre(4, 1, 2);
        Vec3 junction = centre(2, 1, 2);
        Vec3 west = new Vec3(0.9, 1.5, 2.5);
        Vec3 north = new Vec3(2.5, 1.5, 0.9);
        scene.overlay().showText(90).text("At a junction, every item picks a random side that can take it")
                .pointAt(util.vector().topOf(2, 1, 2)).placeNearTarget().attachKeyFrame();
        boolean[] goesNorth = {false, true, true, false, true, false};
        for (boolean toNorth : goesNorth) {
            flow(scene, toNorth ? COBBLE : DIAMOND, 0.07f, start, junction, toNorth ? north : west);
            scene.idle(18);
        }
        scene.idle(30);
        text(scene, 60, "Items never turn back the way they came", util.vector().centerOf(2, 1, 2));

        scene.world().hideSection(util.select().position(2, 1, 0), Direction.UP);
        scene.idle(20);
        scene.world().modifyBlock(new BlockPos(2, 1, 1),
                state -> state.setValue(ItemPipeBlock.sideProperty(Direction.NORTH), false), false);
        scene.world().modifyBlock(new BlockPos(2, 1, 2),
                state -> state.setValue(ItemPipeBlock.sideProperty(Direction.NORTH), false), false);
        scene.world().hideSection(util.select().position(2, 1, 1), Direction.UP);
        scene.idle(15);
        scene.world().hideSection(util.select().position(0, 1, 2), Direction.UP);
        scene.idle(20);
        scene.world().modifyBlock(new BlockPos(1, 1, 2),
                state -> state.setValue(ItemPipeBlock.sideProperty(Direction.WEST), false), false);
        scene.overlay().showText(90).colored(PonderPalette.RED)
                .text("An item that enters a pipe with no way forward drops out of it")
                .pointAt(util.vector().centerOf(1, 1, 2)).placeNearTarget().attachKeyFrame();
        for (int i = 0; i < 3; i++) {
            flow(scene, DIAMOND, 0.07f, start, centre(1, 1, 2));
            scene.idle(50);
            scene.world().createItemEntity(centre(1, 1, 2), new Vec3(-0.08, 0, 0), DIAMOND);
        }
        scene.idle(30);
        scene.markAsFinished();
    }

    public static void speed(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("pipe_speed", "Item Speed and Pipe Materials");
        scene.configureBasePlate(0, 0, 7);
        scene.scaleSceneView(0.85f);
        scene.showBasePlate();
        scene.idle(5);
        showLine(scene, util, 6, 0, 2);
        power(scene, util, 5, 2, 64);
        scene.idle(10);

        Vec3 startBack = centre(6, 1, 2);
        Vec3 endBack = new Vec3(0.9, 1.5, 2.5);
        scene.overlay().showText(90).text("Items lose a little speed in every pipe they enter")
                .pointAt(util.vector().topOf(3, 1, 2)).placeNearTarget().attachKeyFrame();
        float[] slowing = {0.10f, 0.10f, 0.08f, 0.06f, 0.04f, 0.03f, 0.02f};
        Vec3[] cobblePath = new Vec3[8];
        cobblePath[0] = startBack;
        for (int i = 1; i <= 6; i++)
            cobblePath[i] = new Vec3(6.5 - i, 1.5, 2.5).add(0.5, 0, 0);
        cobblePath[7] = endBack;
        for (int i = 0; i < 3; i++) {
            flow(scene, COBBLE, slowing, cobblePath);
            scene.idle(30);
        }
        scene.idle(60);

        text(scene, 70, "Stone Pipes lose half as much as Cobblestone Pipes, Quartz Pipes only a quarter",
                util.vector().topOf(2, 1, 2));

        showLine(scene, util, 6, 0, 5);
        power(scene, util, 5, 5, 64);
        scene.overlay().showText(90).colored(PonderPalette.FAST)
                .text("Quartz Pipes keep a line moving longest. To make items faster, add a Booster Pipe")
                .pointAt(util.vector().topOf(3, 1, 5)).placeNearTarget().attachKeyFrame();
        float[] boosted = {0.05f, 0.05f, 0.04f, 0.0375f, 0.035f, 0.0325f, 0.03f};
        Vec3[] goldPath = new Vec3[8];
        for (int i = 0; i < 8; i++)
            goldPath[i] = new Vec3(cobblePath[i].x, 1.5, 5.5);
        for (int i = 0; i < 4; i++) {
            flow(scene, DIAMOND, boosted, goldPath);
            scene.idle(25);
        }
        scene.idle(40);

        Selection both = util.select().fromTo(1, 1, 2, 4, 1, 2).add(util.select().fromTo(1, 1, 3, 4, 1, 3));
        scene.world().showSection(util.select().fromTo(0, 1, 3, 6, 1, 3), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showOutline(PonderPalette.BLUE, "lines", both, 80);
        text(scene, 80, "Cobblestone, Stone and Quartz Pipes do not connect to each other, "
                + "so separate lines can run side by side", util.vector().topOf(3, 1, 3));
        scene.markAsFinished();
    }

    public static void sandstone(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("sandstone_pipe_pipes_only", "Passing Inventories with Sandstone Pipes");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);
        showLine(scene, util, 4, 0, 2);
        power(scene, util, 3, 2, 32);
        scene.world().showSection(util.select().position(0, 2, 2), Direction.DOWN);
        scene.world().showSection(util.select().position(1, 1, 1), Direction.SOUTH);
        scene.world().showSection(util.select().position(1, 1, 3), Direction.NORTH);
        scene.idle(15);

        scene.overlay().showOutline(PonderPalette.RED, "chests", util.select().position(1, 1, 1)
                .add(util.select().position(1, 1, 3)), 70);
        text(scene, 70, "Sandstone Pipes connect to other pipes only, never to inventories",
                util.vector().topOf(1, 1, 2));
        Vec3 start = centre(4, 1, 2);
        Vec3 corner = centre(0, 1, 2);
        Vec3 end = new Vec3(0.5, 1.9, 2.5);
        for (int i = 0; i < 4; i++) {
            flow(scene, i % 2 == 0 ? DIAMOND : COBBLE, 0.07f, start, corner, end);
            scene.idle(20);
        }
        text(scene, 60, "Use them to run a line past chests and machines without filling them",
                util.vector().centerOf(1, 1, 2));
        scene.markAsFinished();
    }

    // ------------------------------------------------------------------ routing pipes

    public static void diamond(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("diamond_pipe_sorting", "Sorting Items with Diamond Pipes");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);
        showLine(scene, util, 4, 1, 2);
        scene.world().showSection(util.select().position(2, 1, 1), Direction.SOUTH);
        scene.world().showSection(util.select().position(2, 1, 3), Direction.NORTH);
        power(scene, util, 3, 2, 32);
        scene.idle(10);

        text(scene, 60, "Diamond Pipes decide which side an item leaves through",
                util.vector().topOf(2, 1, 2));
        scene.overlay().showControls(util.vector().topOf(2, 1, 2), Pointing.DOWN, 70).rightClick();
        text(scene, 80, "Right-click to open the filter. Each row has a colour, "
                + "and so does each side of the pipe", util.vector().centerOf(2, 1, 2));

        Vec3 start = centre(4, 1, 2);
        Vec3 middle = centre(2, 1, 2);
        Vec3 west = new Vec3(1.9, 1.5, 2.5).add(-0.5, 0, 0);
        Vec3 north = new Vec3(2.5, 1.5, 1.4);
        Vec3 south = new Vec3(2.5, 1.5, 3.6);
        scene.overlay().showText(100).colored(PonderPalette.GREEN)
                .text("An item listed in a row leaves through the side of that colour")
                .pointAt(util.vector().blockSurface(new BlockPos(2, 1, 2), Direction.NORTH)).placeNearTarget()
                .attachKeyFrame();
        for (int i = 0; i < 6; i++) {
            boolean diamondItem = i % 2 == 0;
            flow(scene, diamondItem ? DIAMOND : LOG, 0.07f, start, middle, diamondItem ? north : south);
            scene.idle(18);
        }
        scene.idle(30);
        scene.overlay().showText(90).text("Items that are not listed anywhere leave through sides with an empty row")
                .pointAt(util.vector().blockSurface(new BlockPos(2, 1, 2), Direction.WEST)).placeNearTarget()
                .attachKeyFrame();
        for (int i = 0; i < 4; i++) {
            flow(scene, COBBLE, 0.07f, start, middle, west);
            scene.idle(18);
        }
        scene.idle(40);
        scene.markAsFinished();
    }

    public static void iron(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("iron_pipe_output", "Directing Items with Iron Pipes");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);
        showLine(scene, util, 4, 1, 2);
        scene.world().showSection(util.select().position(2, 1, 1), Direction.SOUTH);
        scene.world().showSection(util.select().position(2, 1, 3), Direction.NORTH);
        power(scene, util, 3, 2, 32);
        scene.idle(10);

        BlockPos pipe = new BlockPos(2, 1, 2);
        Vec3 start = centre(4, 1, 2);
        Vec3 middle = centre(2, 1, 2);
        Vec3 west = new Vec3(1.4, 1.5, 2.5);
        Vec3 north = new Vec3(2.5, 1.5, 1.4);
        Vec3 south = new Vec3(2.5, 1.5, 3.6);

        scene.overlay().showText(80).text("Iron Pipes let items out through one side only: the open one")
                .pointAt(util.vector().blockSurface(pipe, Direction.WEST)).placeNearTarget().attachKeyFrame();
        for (int i = 0; i < 4; i++) {
            flow(scene, DIAMOND, 0.07f, start, middle, west);
            scene.idle(18);
        }
        scene.idle(30);

        scene.overlay().showControls(util.vector().blockSurface(pipe, Direction.NORTH), Pointing.RIGHT, 40).rightClick()
                .withItem(AllItems.WRENCH.asStack());
        scene.idle(10);
        scene.world().modifyBlock(pipe, state -> state.setValue(ItemPipeBlock.FACING, Direction.NORTH), false);
        scene.overlay().showText(80).text("Click a side with a Wrench to make it the output")
                .pointAt(util.vector().blockSurface(pipe, Direction.NORTH)).placeNearTarget().attachKeyFrame();
        for (int i = 0; i < 4; i++) {
            flow(scene, DIAMOND, 0.07f, start, middle, north);
            scene.idle(18);
        }
        scene.idle(30);

        scene.world().showSection(util.select().position(2, 2, 1), Direction.DOWN);
        scene.idle(15);
        scene.world().toggleRedstonePower(util.select().position(2, 2, 1));
        scene.world().modifyBlock(pipe, state -> state.setValue(ItemPipeBlock.FACING, Direction.SOUTH), false);
        scene.overlay().showText(80).colored(PonderPalette.RED)
                .text("Every change in redstone power moves the output to the next side")
                .pointAt(util.vector().centerOf(2, 2, 1)).placeNearTarget().attachKeyFrame();
        for (int i = 0; i < 4; i++) {
            flow(scene, DIAMOND, 0.07f, start, middle, south);
            scene.idle(18);
        }
        scene.idle(30);
        text(scene, 70, "Items that find the output blocked travel back and try again, they never drop",
                util.vector().centerOf(2, 1, 2));
        scene.markAsFinished();
    }

    public static void clay(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("clay_pipe_priority", "Filling Inventories first with Clay Pipes");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);
        showLine(scene, util, 4, 0, 2);
        scene.world().showSection(util.select().position(2, 1, 1), Direction.SOUTH);
        power(scene, util, 3, 2, 32);
        scene.idle(10);

        Vec3 start = centre(4, 1, 2);
        Vec3 middle = centre(2, 1, 2);
        Vec3 north = new Vec3(2.5, 1.5, 1.4);
        Vec3 west = new Vec3(0.9, 1.5, 2.5);
        scene.overlay().showText(90).text("Clay Pipes send items into an inventory next to them whenever it has room")
                .pointAt(util.vector().topOf(2, 1, 1)).placeNearTarget().attachKeyFrame();
        for (int i = 0; i < 5; i++) {
            flow(scene, DIAMOND, 0.07f, start, middle, north);
            scene.idle(18);
        }
        scene.idle(30);
        scene.overlay().showOutline(PonderPalette.RED, "full", util.select().position(2, 1, 1), 80);
        scene.overlay().showText(90).colored(PonderPalette.RED)
                .text("Only once it is full do items carry on down the line")
                .pointAt(util.vector().topOf(1, 1, 2)).placeNearTarget().attachKeyFrame();
        for (int i = 0; i < 5; i++) {
            flow(scene, DIAMOND, 0.07f, start, middle, west);
            scene.idle(18);
        }
        scene.idle(40);
        scene.markAsFinished();
    }

    public static void voidPipe(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("void_pipe_disposal", "Destroying Items with Void Pipes");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);
        showLine(scene, util, 4, 1, 2);
        power(scene, util, 3, 2, 32);
        scene.idle(10);

        scene.overlay().showText(90).colored(PonderPalette.RED)
                .text("Everything that reaches the middle of a Void Pipe is destroyed")
                .pointAt(util.vector().topOf(1, 1, 2)).placeNearTarget().attachKeyFrame();
        Vec3 start = centre(4, 1, 2);
        for (int i = 0; i < 6; i++) {
            flow(scene, i % 2 == 0 ? COBBLE : LOG, 0.07f, start, centre(1, 1, 2));
            scene.idle(18);
        }
        scene.idle(40);
        text(scene, 70, "Put one behind a Diamond Pipe to throw away what you do not want",
                util.vector().centerOf(1, 1, 2));
        scene.markAsFinished();
    }

    // ------------------------------------------------------------------ obsidian

    public static void obsidian(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("obsidian_pipe_vacuum", "Collecting dropped Items with Obsidian Pipes");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);
        showLine(scene, util, 2, 0, 2);
        scene.idle(10);

        Vec3 mouth = util.vector().blockSurface(new BlockPos(2, 1, 2), Direction.EAST);
        Vec3 end = new Vec3(0.9, 1.5, 2.5);
        text(scene, 60, "Obsidian Pipes have an open end", mouth);

        ElementLink<EntityElement> near = scene.world().createItemEntity(new Vec3(3.2, 3, 2.5), Vec3.ZERO, DIAMOND);
        scene.idle(25);
        scene.overlay().showText(70).text("Items lying right at it are picked up, with or without power")
                .pointAt(mouth).placeNearTarget().attachKeyFrame();
        scene.idle(20);
        scene.world().modifyEntity(near, Entity::discard);
        flow(scene, DIAMOND, 0.03f, new Vec3(3.2, 1.2, 2.5), centre(2, 1, 2), end);
        scene.idle(80);

        ElementLink<EntityElement> far = scene.world().createItemEntity(new Vec3(4.5, 3, 2.5), Vec3.ZERO, COBBLE);
        ElementLink<EntityElement> side = scene.world().createItemEntity(new Vec3(4.4, 3, 3.6), Vec3.ZERO, LOG);
        scene.idle(30);
        text(scene, 60, "Items further away are out of reach...", new Vec3(4.5, 1.2, 2.5));

        scene.overlay().showText(90).colored(PonderPalette.GREEN)
                .text("...until the pipe is given Rotational Force. Then it reaches up to four blocks")
                .pointAt(util.vector().topOf(2, 1, 2)).placeNearTarget().attachKeyFrame();
        power(scene, util, 2, 2, 64);
        scene.idle(15);
        scene.world().modifyEntity(far, Entity::discard);
        flow(scene, COBBLE, 0.09f, new Vec3(4.5, 1.2, 2.5), centre(2, 1, 2), end);
        scene.idle(20);
        scene.world().modifyEntity(side, Entity::discard);
        flow(scene, LOG, 0.09f, new Vec3(4.4, 1.2, 3.6), centre(2, 1, 2), end);
        scene.idle(80);
        scene.markAsFinished();
    }

    // ------------------------------------------------------------------ lapis and daizuli

    public static void colours(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("lapis_pipe_colours", "Sorting by Colour with Lapis and Daizuli Pipes");
        scene.configureBasePlate(0, 0, 7);
        scene.scaleSceneView(0.85f);
        scene.showBasePlate();
        scene.idle(5);
        showLine(scene, util, 6, 0, 3);
        scene.world().showSection(util.select().position(2, 1, 2), Direction.SOUTH);
        power(scene, util, 5, 3, 32);
        scene.idle(10);

        BlockPos lapis = new BlockPos(4, 1, 3);
        BlockPos daizuli = new BlockPos(2, 1, 3);
        Vec3 start = centre(6, 1, 3);
        Vec3 middle = centre(2, 1, 3);
        Vec3 north = new Vec3(2.5, 1.5, 2.4);
        Vec3 west = new Vec3(0.9, 1.5, 3.5);

        text(scene, 70, "Lapis Pipes paint every item that passes through with their colour",
                util.vector().topOf(lapis));
        scene.overlay().showOutline(PonderPalette.BLUE, "daizuli", util.select().position(daizuli), 90);
        scene.overlay().showText(90).colored(PonderPalette.BLUE)
                .text("Daizuli Pipes send items painted in their own colour out of their chosen side")
                .pointAt(util.vector().blockSurface(daizuli, Direction.NORTH)).placeNearTarget().attachKeyFrame();
        for (int i = 0; i < 5; i++) {
            flow(scene, DIAMOND, 0.07f, start, middle, north);
            scene.idle(18);
        }
        scene.idle(40);

        scene.overlay().showControls(util.vector().topOf(lapis), Pointing.DOWN, 50).rightClick()
                .withItem(new ItemStack(Items.RED_DYE));
        scene.idle(10);
        scene.world().modifyBlock(lapis, state -> state.setValue(ItemPipeBlock.COLOR, DyeColor.RED), false);
        text(scene, 60, "Right-click either pipe with a dye to change its colour", util.vector().centerOf(lapis));

        scene.overlay().showText(90).colored(PonderPalette.RED)
                .text("Items of any other colour, or none, leave through every side except the chosen one")
                .pointAt(util.vector().blockSurface(daizuli, Direction.WEST)).placeNearTarget().attachKeyFrame();
        for (int i = 0; i < 5; i++) {
            flow(scene, DIAMOND, 0.07f, start, middle, west);
            scene.idle(18);
        }
        scene.idle(40);
        text(scene, 70, "Items stay painted until they leave the pipes", util.vector().topOf(1, 1, 3));
        scene.markAsFinished();
    }

    // ------------------------------------------------------------------ logistics

    public static void ordering(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("request_pipe_ordering", "Ordering Items with Logistics Pipes");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        scene.idle(5);
        showLine(scene, util, 6, 0, 3);
        scene.idle(10);

        text(scene, 70, "A Logistics Provider Pipe offers everything in the inventory next to it",
                util.vector().topOf(5, 1, 3));
        scene.overlay().showControls(util.vector().topOf(1, 1, 3), Pointing.DOWN, 60).rightClick();
        text(scene, 80, "A Logistics Request Pipe on the same pipes lists it all: pick an item and how many",
                util.vector().topOf(1, 1, 3));

        Vec3 start = centre(6, 1, 3);
        Vec3 junction = centre(3, 1, 3);
        Vec3 west = new Vec3(0.9, 1.5, 3.5);
        scene.overlay().showText(90).text("What is ordered is taken out and sent straight to the pipe that asked")
                .pointAt(util.vector().topOf(4, 1, 3)).placeNearTarget().attachKeyFrame();
        for (int i = 0; i < 4; i++) {
            flow(scene, DIAMOND, SLOW, start, west);
            scene.idle(20);
        }
        scene.idle(40);

        scene.world().showSection(util.select().fromTo(3, 1, 1, 3, 1, 2), Direction.SOUTH);
        scene.idle(15);
        scene.overlay().showText(90).text("Ordered items carry an address. A plain Logistics Pipe at each junction reads it and sends them the right way")
                .pointAt(util.vector().topOf(3, 1, 3)).placeNearTarget().attachKeyFrame();
        for (int i = 0; i < 4; i++) {
            flow(scene, DIAMOND, SLOW, start, west);
            scene.idle(20);
        }
        scene.idle(50);

        Vec3 north = new Vec3(3.5, 1.5, 1.9);
        scene.overlay().showText(100).colored(PonderPalette.GREEN)
                .text("Items nobody ordered go to a Logistics Sink Pipe: one with filters takes what matches, one without takes the rest")
                .pointAt(util.vector().topOf(3, 1, 2)).placeNearTarget().attachKeyFrame();
        for (int i = 0; i < 4; i++) {
            flow(scene, COBBLE, SLOW, west, junction, north);
            scene.idle(25);
        }
        scene.idle(60);
        scene.markAsFinished();
    }

    public static void crafting(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("crafting_pipe_crafting", "Making Items to Order with Logistics Crafting Pipes");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        scene.idle(5);
        showLine(scene, util, 6, 0, 3);
        scene.world().showSection(util.select().position(3, 1, 2), Direction.SOUTH);
        scene.idle(15);

        ItemStack wheat = new ItemStack(net.minecraft.world.item.Items.WHEAT);
        ItemStack flour = AllItems.WHEAT_FLOUR.asStack();
        scene.overlay().showControls(util.vector().topOf(3, 1, 3), Pointing.DOWN, 70).rightClick();
        text(scene, 90, "A Logistics Crafting Pipe is told what goes into the machine next to it, and what comes out",
                util.vector().topOf(3, 1, 3));

        Vec3 start = centre(6, 1, 3);
        Vec3 pipe = centre(3, 1, 3);
        Vec3 machine = new Vec3(3.5, 1.5, 2.9);
        Vec3 west = new Vec3(0.9, 1.5, 3.5);
        scene.overlay().showText(90).text("When its output is ordered and none is in stock, it orders the inputs itself...")
                .pointAt(util.vector().topOf(4, 1, 3)).placeNearTarget().attachKeyFrame();
        for (int i = 0; i < 3; i++) {
            flow(scene, wheat, SLOW, start, pipe, machine);
            scene.idle(20);
        }
        scene.idle(60);
        scene.overlay().showText(90).text("...feeds the machine, and sends on what it makes to whoever ordered it")
                .pointAt(util.vector().topOf(3, 1, 2)).placeNearTarget().attachKeyFrame();
        for (int i = 0; i < 3; i++) {
            flow(scene, flour, SLOW, machine, pipe, west);
            scene.idle(20);
        }
        scene.idle(70);
        text(scene, 100, "An input that another Logistics Crafting Pipe makes is ordered from it in turn, as many steps deep as it takes",
                util.vector().centerOf(3, 1, 3));
        scene.overlay().showText(90).colored(PonderPalette.GREEN)
                .text("A Logistics Supplier Pipe keeps the inventory next to it stocked, ordering whatever runs low")
                .pointAt(util.vector().topOf(1, 1, 3)).placeNearTarget().attachKeyFrame();
        scene.idle(100);
        scene.markAsFinished();
    }

    public static void boosterNetwork(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("booster_pipe_network", "Speeding up a Logistics Network");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        scene.idle(5);
        showLine(scene, util, 6, 0, 3);
        scene.idle(10);

        Vec3 start = centre(6, 1, 3);
        Vec3 west = new Vec3(0.9, 1.5, 3.5);
        scene.overlay().showText(80).text("Ordered items set off at an unhurried pace")
                .pointAt(util.vector().topOf(4, 1, 3)).placeNearTarget().attachKeyFrame();
        for (int i = 0; i < 3; i++) {
            flow(scene, DIAMOND, SLOW, start, west);
            scene.idle(25);
        }
        scene.idle(40);

        BlockPos booster = new BlockPos(3, 1, 2);
        Selection shaft = util.select().fromTo(3, 1, 2, 4, 1, 2);
        scene.world().showSection(shaft, Direction.SOUTH);
        scene.idle(15);
        text(scene, 80, "A Precision Logistics Booster Pipe joined anywhere to the network: a stub off the side is enough",
                util.vector().topOf(booster));
        scene.world().setKineticSpeed(shaft, 256);
        scene.effects().rotationSpeedIndicator(new BlockPos(4, 1, 2));
        scene.overlay().showText(100).colored(PonderPalette.FAST)
                .text("Turned at 128 RPM or more, it makes every logistics pipe on the network send items on at its speed")
                .pointAt(util.vector().topOf(2, 1, 3)).placeNearTarget().attachKeyFrame();
        for (int i = 0; i < 8; i++) {
            flow(scene, DIAMOND, 0.3f, start, west);
            scene.idle(12);
        }
        scene.idle(40);
        text(scene, 80, "Faster rotation gives more, up to 6 blocks a second at 256 RPM", util.vector().topOf(4, 1, 2));
        text(scene, 80, "Unlike other boosters it lets items pass both ways, so it can also sit in the line",
                util.vector().centerOf(booster));
        scene.markAsFinished();
    }

    // ------------------------------------------------------------------ teleport, gate, stripes

    public static void teleport(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("teleport_pipe_link", "Sending Items afar with Teleport Pipes");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        scene.idle(5);
        showLine(scene, util, 6, 3, 1);
        power(scene, util, 5, 1, 32);
        showLine(scene, util, 3, 1, 5);
        scene.idle(10);

        Vec3 start = centre(6, 1, 1);
        Vec3 in = centre(3, 1, 1);
        Vec3 out = centre(3, 1, 5);
        Vec3 end = centre(1, 1, 5);
        scene.overlay().showText(90).colored(PonderPalette.GREEN)
                .text("What enters a Teleport Pipe comes out of another one on the same channel")
                .pointAt(util.vector().topOf(3, 1, 1)).placeNearTarget().attachKeyFrame();
        for (int i = 0; i < 5; i++) {
            flow(scene, DIAMOND, 0.07f, start, in);
            scene.idle(40);
            flow(scene, DIAMOND, 0.07f, out, end);
        }
        scene.idle(50);
        text(scene, 80, "Right-click it to set the channel. However far apart the two are, even in another dimension",
                util.vector().topOf(3, 1, 5));
        text(scene, 80, "A channel is yours alone unless you make the pipe public",
                util.vector().centerOf(3, 1, 5));
        scene.overlay().showText(90).colored(PonderPalette.RED)
                .text("While the far pipe is not loaded, items wait inside the near one: nothing is lost")
                .pointAt(util.vector().centerOf(3, 1, 1)).placeNearTarget().attachKeyFrame();
        scene.idle(100);
        scene.markAsFinished();
    }

    public static void gate(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("gate_pipe_signal", "Redstone and Gate Pipes");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);
        showLine(scene, util, 4, 0, 2);
        power(scene, util, 3, 2, 32);
        scene.world().showSection(util.select().position(2, 2, 2), Direction.DOWN);
        scene.idle(10);

        BlockPos gate = new BlockPos(2, 1, 2);
        BlockPos lamp = new BlockPos(2, 2, 2);
        Vec3 start = centre(4, 1, 2);
        Vec3 middle = centre(2, 1, 2);
        Vec3 end = centre(0, 1, 2);
        scene.overlay().showText(90).colored(PonderPalette.RED)
                .text("A Gate Pipe gives a redstone signal while items pass through it")
                .pointAt(util.vector().topOf(lamp)).placeNearTarget().attachKeyFrame();
        scene.world().modifyBlock(lamp, state -> state.setValue(RedstoneLampBlock.LIT, true), false);
        for (int i = 0; i < 4; i++) {
            flow(scene, COBBLE, 0.07f, start, end);
            scene.idle(18);
        }
        scene.idle(50);
        scene.world().modifyBlock(lamp, state -> state.setValue(RedstoneLampBlock.LIT, false), false);
        text(scene, 80, "Or while the inventory next to it is full, is empty, or holds an item you choose",
                util.vector().centerOf(gate));

        scene.world().showSection(util.select().position(2, 1, 1), Direction.SOUTH);
        scene.idle(10);
        scene.overlay().showText(90).text("It can also hold items back while it is powered, or while it is not")
                .pointAt(util.vector().centerOf(2, 1, 1)).placeNearTarget().attachKeyFrame();
        flow(scene, COBBLE, 0.07f, start, middle);
        scene.idle(100);
        scene.world().hideSection(util.select().position(2, 1, 1), Direction.NORTH);
        scene.idle(15);
        flow(scene, COBBLE, 0.07f, middle, end);
        scene.idle(40);
        text(scene, 90, "Its own signal counts as power: set to Full and Powered, it stops the line when the chest is full",
                util.vector().centerOf(gate));
        scene.markAsFinished();
    }

    public static void stripes(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("stripes_pipe_work", "Placing and Breaking Blocks with Stripes Pipes");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);
        showLine(scene, util, 4, 1, 2);
        power(scene, util, 3, 2, 32);
        scene.idle(10);

        BlockPos front = new BlockPos(0, 1, 2);
        Vec3 start = centre(4, 1, 2);
        Vec3 pipe = centre(1, 1, 2);
        scene.overlay().showText(80).text("A Stripes Pipe at the end of a line places the blocks that reach it")
                .pointAt(util.vector().blockSurface(new BlockPos(1, 1, 2), Direction.WEST)).placeNearTarget()
                .attachKeyFrame();
        flow(scene, COBBLE, 0.07f, start, pipe);
        scene.idle(45);
        scene.world().setBlock(front, Blocks.COBBLESTONE.defaultBlockState(), false);
        scene.world().showSection(util.select().position(front), Direction.EAST);
        scene.idle(50);
        text(scene, 70, "Items that are not blocks drop out in front of it", util.vector().centerOf(front));

        scene.world().showSection(util.select().position(1, 2, 2), Direction.DOWN);
        scene.idle(15);
        scene.world().toggleRedstonePower(util.select().position(1, 2, 2));
        scene.effects().indicateRedstone(new BlockPos(1, 2, 2));
        scene.world().destroyBlock(front);
        scene.overlay().showText(90).colored(PonderPalette.RED)
                .text("A redstone pulse makes it break the block in front and send the drops back down the line")
                .pointAt(util.vector().centerOf(front)).placeNearTarget().attachKeyFrame();
        scene.idle(5);
        flow(scene, COBBLE, 0.07f, pipe, centre(3, 1, 2));
        scene.idle(100);
        scene.markAsFinished();
    }

    // ------------------------------------------------------------------ more logistics

    public static void firewall(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("firewall_pipe_split", "Splitting a Network with Firewall Pipes");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        scene.idle(5);
        showLine(scene, util, 6, 1, 3);
        scene.idle(10);

        Vec3 wall = util.vector().topOf(4, 1, 3);
        text(scene, 80, "A Firewall Pipe lists items. Only those may be ordered or sent across it", wall);
        scene.overlay().showText(80).colored(PonderPalette.GREEN).text("Listed: the order goes through")
                .pointAt(wall).placeNearTarget().attachKeyFrame();
        for (int i = 0; i < 4; i++) {
            flow(scene, REDSTONE, 0.09f, centre(6, 1, 3), centre(1, 1, 3));
            scene.idle(14);
        }
        scene.idle(60);
        scene.overlay().showText(90).colored(PonderPalette.RED)
                .text("Not listed: the Request Pipe does not even see it in stock")
                .pointAt(util.vector().topOf(2, 1, 3)).placeNearTarget().attachKeyFrame();
        scene.idle(100);
        text(scene, 80, "Its button turns the list round: everything passes except what is listed", wall);
        scene.markAsFinished();
    }

    public static void satellite(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("satellite_pipe_second_input", "A second way in with Satellite Pipes");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        scene.idle(5);
        showLine(scene, util, 6, 1, 3);
        scene.world().showSection(util.select().fromTo(4, 1, 2, 4, 2, 2), Direction.SOUTH);
        scene.idle(10);
        text(scene, 90, "A Crafting Pipe under a furnace can put fuel in and take ingots out, but ore only goes in at the top",
                util.vector().centerOf(4, 2, 2));
        scene.world().showSection(util.select().fromTo(4, 2, 3, 4, 3, 3), Direction.DOWN);
        scene.world().showSection(util.select().position(4, 3, 2), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(90).colored(PonderPalette.BLUE)
                .text("Give a Satellite Pipe a number, and the Crafting Pipe the same number")
                .pointAt(util.vector().topOf(4, 3, 2)).placeNearTarget().attachKeyFrame();
        scene.idle(100);
        scene.overlay().showText(100).text("The bottom row of the recipe's inputs then goes in through the satellite")
                .pointAt(util.vector().centerOf(4, 1, 2)).placeNearTarget().attachKeyFrame();
        for (int i = 0; i < 3; i++) {
            flow(scene, new ItemStack(Items.COAL), 0.09f, centre(6, 1, 3), centre(4, 1, 3), centre(4, 1, 2), centre(4, 2, 2));
            scene.idle(10);
            flow(scene, new ItemStack(Items.RAW_IRON), 0.09f, centre(6, 1, 3), centre(4, 1, 3), centre(4, 3, 3),
                    centre(4, 3, 2), centre(4, 2, 2));
            scene.idle(20);
        }
        scene.idle(80);
        for (int i = 0; i < 3; i++) {
            flow(scene, new ItemStack(Items.IRON_INGOT), 0.09f, centre(4, 2, 2), centre(4, 1, 2), centre(4, 1, 3),
                    centre(1, 1, 3));
            scene.idle(14);
        }
        scene.idle(60);
        scene.markAsFinished();
    }

    public static void chassis(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("chassis_pipe_modules", "One Pipe, several jobs: the Chassis Pipe");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        scene.idle(5);
        showLine(scene, util, 5, 1, 3);
        scene.world().showSection(util.select().fromTo(3, 1, 1, 3, 1, 2), Direction.SOUTH);
        scene.idle(10);

        Vec3 chassis = util.vector().topOf(4, 1, 3);
        text(scene, 80, "A Chassis Pipe does what the module cards in it say. It holds up to four", chassis);
        scene.overlay().showControls(chassis, Pointing.DOWN, 50).withItem(ModItems.module(ModuleItem.Kind.PROVIDER));
        scene.overlay().showText(80).colored(PonderPalette.BLUE).text("Provider: its chest is in stock and can be ordered from")
                .pointAt(chassis).placeNearTarget().attachKeyFrame();
        for (int i = 0; i < 3; i++) {
            flow(scene, DIAMOND, 0.09f, centre(5, 1, 3), centre(1, 1, 3));
            scene.idle(14);
        }
        scene.idle(60);
        scene.overlay().showControls(chassis, Pointing.DOWN, 50).withItem(ModItems.module(ModuleItem.Kind.SINK));
        scene.overlay().showText(80).colored(PonderPalette.GREEN).text("Sink: loose items that reach the network go into the same chest")
                .pointAt(chassis).placeNearTarget().attachKeyFrame();
        for (int i = 0; i < 3; i++) {
            flow(scene, COBBLE, 0.09f, centre(3, 1, 1), centre(3, 1, 3), centre(5, 1, 3));
            scene.idle(14);
        }
        scene.idle(60);
        text(scene, 90, "Other cards take in by what the chest already holds or by mod, or push out what belongs elsewhere",
                chassis);
        scene.markAsFinished();
    }

    // ------------------------------------------------------------------ plugs and facades

    private static void cover(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos pos,
                              java.util.function.Consumer<io.github.cheerslovedani.createpipes.pipe.PipeCovers> change) {
        scene.world().modifyBlockEntity(pos, PipeBlockEntity.class, pipe -> change.accept(pipe.covers()));
        scene.world().modifyBlockEntityNBT(util.select().position(pos), PipeBlockEntity.class, nbt -> {
        }, true);
    }

    public static void covers(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("pipe_plug_covers", "Closing and hiding Pipes with Plugs and Facades");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);
        showLine(scene, util, 4, 0, 2);
        scene.world().showSection(util.select().position(2, 1, 1), Direction.SOUTH);
        power(scene, util, 3, 2, 32);
        scene.idle(10);

        BlockPos corner = new BlockPos(2, 1, 2);
        Vec3 start = centre(4, 1, 2);
        Vec3 middle = centre(2, 1, 2);
        text(scene, 70, "A pipe joins every pipe and inventory beside it, wanted or not",
                util.vector().blockSurface(corner, Direction.NORTH));
        for (int i = 0; i < 4; i++) {
            flow(scene, COBBLE, 0.07f, start, middle, i % 2 == 0 ? centre(2, 1, 1) : centre(0, 1, 2));
            scene.idle(18);
        }
        scene.idle(30);

        scene.overlay().showControls(util.vector().blockSurface(corner, Direction.NORTH), Pointing.RIGHT, 40).rightClick()
                .withItem(ModItems.PIPE_PLUG.asStack());
        scene.idle(10);
        cover(scene, util, corner, covers -> covers.setPlug(Direction.NORTH, true));
        scene.world().modifyBlock(corner, state -> state.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.NORTH, false), false);
        scene.overlay().showText(80).colored(PonderPalette.RED).text("A Pipe Plug closes one side: nothing joins there any more")
                .pointAt(util.vector().blockSurface(corner, Direction.NORTH)).placeNearTarget().attachKeyFrame();
        for (int i = 0; i < 4; i++) {
            flow(scene, COBBLE, 0.07f, start, centre(0, 1, 2));
            scene.idle(18);
        }
        scene.idle(40);

        BlockPos hidden = new BlockPos(1, 1, 2);
        ItemStack facade = io.github.cheerslovedani.createpipes.item.FacadeItem.of(ModItems.PIPE_FACADE.get(),
                Blocks.STONE_BRICKS.defaultBlockState());
        text(scene, 80, "Right-click any plain block with Pipe Facades and they take its look",
                util.vector().centerOf(hidden));
        scene.overlay().showControls(util.vector().blockSurface(hidden, Direction.SOUTH), Pointing.RIGHT, 40).rightClick()
                .withItem(facade);
        scene.idle(10);
        cover(scene, util, hidden, covers -> covers.setFacade(Direction.SOUTH, Blocks.STONE_BRICKS.defaultBlockState()));
        scene.idle(10);
        cover(scene, util, hidden, covers -> covers.setFacade(Direction.UP, Blocks.STONE_BRICKS.defaultBlockState()));
        scene.overlay().showText(80).text("On a pipe, each one hides a side behind a thin plate. Items pass as before")
                .pointAt(util.vector().blockSurface(hidden, Direction.UP)).placeNearTarget().attachKeyFrame();
        for (int i = 0; i < 4; i++) {
            flow(scene, COBBLE, 0.07f, start, centre(0, 1, 2));
            scene.idle(18);
        }
        scene.idle(40);
        text(scene, 70, "Sneak and right-click with an empty hand to take either off again",
                util.vector().blockSurface(hidden, Direction.SOUTH));
        scene.markAsFinished();
    }
}
