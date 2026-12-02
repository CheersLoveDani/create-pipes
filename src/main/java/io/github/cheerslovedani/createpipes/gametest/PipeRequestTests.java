package io.github.cheerslovedani.createpipes.gametest;

import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.at;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.barrel;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.count;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.floor;
import static io.github.cheerslovedani.createpipes.gametest.PipeGameTests.pipe;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import io.github.cheerslovedani.createpipes.CreatePipes;
import io.github.cheerslovedani.createpipes.blockentity.LogisticsPipeBlockEntity;
import io.github.cheerslovedani.createpipes.logic.Favourites;
import io.github.cheerslovedani.createpipes.logistics.PipeLogistics;
import io.github.cheerslovedani.createpipes.logistics.RequestAccess;
import io.github.cheerslovedani.createpipes.net.OrderPayload;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import io.netty.buffer.Unpooled;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What the request screen can ask for beyond a plain order: stock only, and the list of favourites. */
@GameTestHolder(CreatePipes.ID)
@PrefixGameTestTemplate(false)
public final class PipeRequestTests {
    private static final String EMPTY = "empty";

    private PipeRequestTests() {
    }

    /** barrel (4 sticks, 16 planks) - provider - crafting (two planks make a stick) - request - barrel. */
    private static void workshop(GameTestHelper helper) {
        floor(helper, 0, 8);
        barrel(helper, at(0, 2), new ItemStack(Items.STICK, 4), new ItemStack(Items.OAK_PLANKS, 16));
        pipe(helper, at(1, 2), PipeType.PROVIDER);
        pipe(helper, at(2, 2), PipeType.CRAFTING);
        LogisticsPipeBlockEntity crafter = helper.getBlockEntity(at(2, 2));
        pipe(helper, at(3, 2), PipeType.REQUEST);
        barrel(helper, at(4, 2));
        helper.setBlock(at(2, 2).above(), Blocks.BARREL);
        helper.onEachTick(() -> {
            Container machine = helper.getBlockEntity(at(2, 2).above());
            for (int slot = 0; slot < machine.getContainerSize(); slot++) {
                if (!machine.getItem(slot).is(Items.OAK_PLANKS) || machine.getItem(slot).getCount() < 2)
                    continue;
                machine.removeItem(slot, 2);
                for (int free = 0; free < machine.getContainerSize(); free++) {
                    ItemStack there = machine.getItem(free);
                    if (there.isEmpty()) {
                        machine.setItem(free, new ItemStack(Items.STICK));
                        return;
                    }
                    if (there.is(Items.STICK) && there.getCount() < 64) {
                        there.grow(1);
                        return;
                    }
                }
            }
        });
        crafter.setFilter(0, new ItemStack(Items.OAK_PLANKS), 2);
        crafter.setFilter(LogisticsPipeBlockEntity.OUTPUT, new ItemStack(Items.STICK), 1);
    }

    private static boolean refused(Component message) {
        TextColor colour = message.getStyle().getColor();
        return colour != null && colour.getValue() == ChatFormatting.RED.getColor();
    }

    @GameTest(template = EMPTY, timeoutTicks = 600)
    public static void anOrderFromStockOnlyMakesNothing(GameTestHelper helper) {
        workshop(helper);
        BlockPos request = helper.absolutePos(at(3, 2));
        ItemStack stick = new ItemStack(Items.STICK);
        helper.runAfterDelay(2, () -> {
            PipeLogistics.Result short6 = PipeLogistics.order(helper.getLevel(), request, stick, 6, false, false);
            helper.assertTrue(!short6.ok() && short6.sent() == 0, "six sticks are not in stock: " + short6);
            helper.assertTrue(short6.missing().size() == 1 && short6.missing().get(0).getCount() == 2,
                    "two are missing, and they are not made");
            helper.assertTrue(refused(RequestAccess.order(helper.getLevel(), request, stick, 6, false)),
                    "the player is told no");
            helper.assertTrue(count(helper, at(0, 2), Items.OAK_PLANKS) == 16 && count(helper, at(0, 2), Items.STICK) == 4,
                    "and nothing moved");
            helper.assertTrue(!refused(RequestAccess.order(helper.getLevel(), request, stick, 3, false)),
                    "three are in stock: yes");
            helper.assertTrue(!refused(RequestAccess.order(helper.getLevel(), request, stick, 3, true)),
                    "three more with crafting on: one from stock, two made");
        });
        helper.runAfterDelay(3, () -> helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, at(4, 2), Items.STICK) == 6, "six sticks arrive in the end");
            helper.assertTrue(count(helper, at(0, 2), Items.OAK_PLANKS) == 12, "four planks made the last two");
        }));
    }

    @GameTest(template = EMPTY)
    public static void theOrderMessageCarriesTheCraftSwitch(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(at(1, 2));
        for (boolean craft : new boolean[] {true, false}) {
            RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess(), net.neoforged.neoforge.network.connection.ConnectionType.NEOFORGE);
            OrderPayload.STREAM_CODEC.encode(buffer, new OrderPayload(pos, new ItemStack(Items.CAKE), 7, craft));
            OrderPayload back = OrderPayload.STREAM_CODEC.decode(buffer);
            helper.assertTrue(back.pos().equals(pos) && back.stack().is(Items.CAKE) && back.amount() == 7
                    && back.craft() == craft, "what was sent is what arrives, craft " + craft);
        }
        helper.assertTrue(new OrderPayload(pos, ItemStack.EMPTY, 0).craft(), "crafting is on unless said otherwise");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void favouritesAreKeptInAFile(GameTestHelper helper) {
        try {
            Path folder = Files.createTempDirectory("createpipes-test");
            Path file = folder.resolve("sub").resolve("favourites.txt");
            Favourites first = new Favourites(file);
            helper.assertTrue(first.isEmpty(), "none to begin with, and no file is no error");
            helper.assertTrue(first.toggle("minecraft:stick") && first.toggle("create:brass_ingot"), "two starred");
            helper.assertTrue(!first.toggle("minecraft:stick"), "one unstarred again");
            Favourites second = new Favourites(file);
            helper.assertTrue(second.size() == 1 && second.contains("create:brass_ingot") && !second.contains("minecraft:stick"),
                    "the list is read back as it was left");
            Files.writeString(file, "# mine\n\n  minecraft:cake  \n");
            helper.assertTrue(new Favourites(file).contains("minecraft:cake") && new Favourites(file).size() == 1,
                    "blank lines, comments and spaces are ignored");
            Favourites memory = new Favourites(null);
            helper.assertTrue(memory.toggle("minecraft:stick") && memory.contains("minecraft:stick"), "works without a file");
            Favourites blocked = new Favourites(folder); // a folder is not a file to write to
            helper.assertTrue(blocked.toggle("minecraft:stick") && blocked.contains("minecraft:stick"),
                    "a file that cannot be written loses nothing but the saving");
            Files.deleteIfExists(file);
            Files.deleteIfExists(file.getParent());
            Files.deleteIfExists(folder);
        } catch (IOException e) {
            helper.fail("could not use a temporary folder: " + e);
        }
        helper.succeed();
    }
}
