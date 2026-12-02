package io.github.cheerslovedani.createpipes.datagen;

import java.util.Arrays;
import java.util.Locale;

import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateBlockstateProvider;
import com.tterrag.registrate.providers.RegistrateItemModelProvider;

import io.github.cheerslovedani.createpipes.block.ExtractionPipeBlock;
import io.github.cheerslovedani.createpipes.block.ExtractionTier;
import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.block.PipeStatus;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.client.model.generators.MultiPartBlockStateBuilder;

/**
 * Generates block states and models. Every pipe is a multipart of two hand-written shapes pointing
 * north ({@code block/pipe/arm} and {@code block/pipe/core_face}) turned to each side: an arm where
 * the pipe is connected, a closed face where it is not.
 */
public final class PipeModels {
    private static final Direction[] DIRECTIONS = Direction.values();

    private PipeModels() {
    }

    public static void blockstate(PipeType type, DataGenContext<Block, ItemPipeBlock> context,
                                  RegistrateBlockstateProvider provider) {
        String id = type.id();
        ModelFile arm = part(provider, id + "_arm", "arm", id);
        ModelFile face = part(provider, id + "_face", "core_face", id);
        MultiPartBlockStateBuilder builder = provider.getMultipartBuilder(context.get());

        for (Direction side : DIRECTIONS) {
            // Reaches into whatever the pipe is connected to, so narrow blocks leave no gap.
            ModelFile sleeve = part(provider, id + "_sleeve", "arm_sleeve", id);
            add(builder, sleeve, side).condition(ItemPipeBlock.sideProperty(side), true).end();
            if (type.isKinetic()) {
                // Both arms are always there, so one that leads nowhere gets a closed end.
                ModelFile cap = provider.models().withExistingParent("block/" + id + "_cap",
                                provider.modLoc("block/pipe/arm_cap"))
                        .texture("cap", provider.modLoc("block/" + id + "_cap"));
                add(builder, cap, side).condition(ItemPipeBlock.FACING, side, side.getOpposite())
                        .condition(ItemPipeBlock.sideProperty(side), false).end();
            }
            if (type == PipeType.BOOSTER) {
                // A straight piece with nothing to tell its ends apart.
                add(builder, arm, side).condition(ItemPipeBlock.FACING, side, side.getOpposite()).end();
                add(builder, face, side).condition(ItemPipeBlock.FACING, perpendicular(side)).end();
                if (side == Direction.NORTH || side == Direction.EAST || side == Direction.UP) {
                    // The gearbox, modelled for a pipe running north-south.
                    ModelFile box = provider.models().getExistingFile(provider.modLoc("block/pipe/booster_box"));
                    add(builder, box, side).condition(ItemPipeBlock.FACING, side, side.getOpposite()).end();
                }
                for (ExtractionTier tier : new ExtractionTier[] {ExtractionTier.ANDESITE, ExtractionTier.BRASS,
                        ExtractionTier.PRECISION}) {
                    ModelFile collar = provider.models().getExistingFile(
                            provider.modLoc("block/pipe/collar_" + tier.getSerializedName()));
                    add(builder, collar, side).condition(ItemPipeBlock.FACING, side, side.getOpposite())
                            .condition(ExtractionPipeBlock.TIER, tier).end();
                }
                continue;
            }
            if (type.isKinetic()) {
                // A straight piece: both ends always shown, the working end marked with a band.
                ModelFile working = part(provider, id + "_arm_working", "arm", id + "_working");
                add(builder, working, side).condition(ItemPipeBlock.FACING, side).end();
                add(builder, arm, side).condition(ItemPipeBlock.FACING, side.getOpposite()).end();
                add(builder, face, side).condition(ItemPipeBlock.FACING, perpendicular(side)).end();
                if (type.kind() == PipeType.Kind.EXTRACTION)
                    for (ExtractionTier tier : ExtractionTier.values()) {
                        if (tier == ExtractionTier.BASIC)
                            continue;
                        // Upgrades show as a collar round the working end.
                        ModelFile collar = provider.models().getExistingFile(
                                provider.modLoc("block/pipe/collar_" + tier.getSerializedName()));
                        add(builder, collar, side).condition(ItemPipeBlock.FACING, side)
                                .condition(ExtractionPipeBlock.TIER, tier).end();
                    }
                continue;
            }
            add(builder, face, side).condition(ItemPipeBlock.sideProperty(side), false).end();
            switch (type) {
                case IRON, DAIZULI -> {
                    ModelFile output = part(provider, id + "_arm_output", "arm", id + "_output");
                    add(builder, output, side).condition(ItemPipeBlock.sideProperty(side), true)
                            .condition(ItemPipeBlock.FACING, side).end();
                    add(builder, arm, side).condition(ItemPipeBlock.sideProperty(side), true)
                            .condition(ItemPipeBlock.FACING, others(side)).end();
                }
                case DIAMOND -> {
                    String name = side.getName().toLowerCase(Locale.ROOT);
                    ModelFile coloured = part(provider, id + "_arm_" + name, "arm", id + "_" + name);
                    add(builder, coloured, side).condition(ItemPipeBlock.sideProperty(side), true).end();
                }
                default -> add(builder, arm, side).condition(ItemPipeBlock.sideProperty(side), true).end();
            }
            if (type.isLogistics()) {
                // Lit overlays: the pipe's own coloured marks, and the lamps for each status.
                add(builder, light(provider, id + "_arm_glow", "arm_light", id + "_glow"), side)
                        .condition(ItemPipeBlock.sideProperty(side), true).end();
                add(builder, light(provider, id + "_face_glow", "core_face_light", id + "_glow"), side)
                        .condition(ItemPipeBlock.sideProperty(side), false).end();
                for (PipeStatus status : PipeStatus.values()) {
                    if (status == PipeStatus.OFF)
                        continue;
                    String lamp = "logistics_lamp_" + status.getSerializedName();
                    add(builder, light(provider, lamp + "_arm", "arm_light", lamp), side)
                            .condition(ItemPipeBlock.sideProperty(side), true)
                            .condition(ItemPipeBlock.STATUS, status).end();
                    add(builder, light(provider, lamp + "_face", "core_face_light", lamp), side)
                            .condition(ItemPipeBlock.sideProperty(side), false)
                            .condition(ItemPipeBlock.STATUS, status).end();
                }
            }
            if (type == PipeType.LAPIS || type == PipeType.DAIZULI) {
                // Tinted overlays showing the pipe's colour.
                ModelFile armBand = provider.models().getExistingFile(provider.modLoc("block/pipe/arm_band"));
                ModelFile faceBand = provider.models().getExistingFile(provider.modLoc("block/pipe/core_face_band"));
                add(builder, armBand, side).condition(ItemPipeBlock.sideProperty(side), true).end();
                add(builder, faceBand, side).condition(ItemPipeBlock.sideProperty(side), false).end();
            }
        }
    }

    public static void item(PipeType type, DataGenContext<Item, ? extends Item> context,
                            RegistrateItemModelProvider provider) {
        String parent = type == PipeType.BOOSTER ? "block/pipe/item_booster"
                : type.isKinetic() ? "block/pipe/item_kinetic"
                : type == PipeType.LAPIS || type == PipeType.DAIZULI ? "block/pipe/item_banded"
                : type.isLogistics() ? "block/pipe/item_logistics" : "block/pipe/item";
        var model = provider.withExistingParent(context.getName(), provider.modLoc(parent))
                .texture("pipe", provider.modLoc("block/" + type.id()));
        if (type.isLogistics())
            model.texture("light", provider.modLoc("block/" + type.id() + "_glow"));
    }

    /** Upgraded pipes: the basic item with a collar in the material of the tier. */
    public static void tierItem(PipeType type, ExtractionTier tier, DataGenContext<Item, ? extends Item> context,
                                RegistrateItemModelProvider provider) {
        String parent = "block/pipe/item_" + (type == PipeType.BOOSTER ? "booster" : "kinetic") + "_"
                + tier.getSerializedName();
        provider.withExistingParent(context.getName(), provider.modLoc(parent))
                .texture("pipe", provider.modLoc("block/" + type.id()));
    }

    private static ModelFile part(RegistrateBlockstateProvider provider, String name, String parent, String texture) {
        return provider.models().withExistingParent("block/" + name, provider.modLoc("block/pipe/" + parent))
                .texture("pipe", provider.modLoc("block/" + texture))
                .texture("particle", provider.modLoc("block/" + texture));
    }

    private static ModelFile light(RegistrateBlockstateProvider provider, String name, String parent, String texture) {
        return provider.models().withExistingParent("block/" + name, provider.modLoc("block/pipe/" + parent))
                .texture("light", provider.modLoc("block/" + texture));
    }

    /** Adds a north-pointing model turned to face {@code side}. */
    private static MultiPartBlockStateBuilder.PartBuilder add(MultiPartBlockStateBuilder builder, ModelFile model,
                                                              Direction side) {
        ConfiguredModel.Builder<MultiPartBlockStateBuilder.PartBuilder> part = builder.part().modelFile(model);
        switch (side) {
            case UP -> part.rotationX(270);
            case DOWN -> part.rotationX(90);
            case EAST -> part.rotationY(90);
            case SOUTH -> part.rotationY(180);
            case WEST -> part.rotationY(270);
            default -> {
            }
        }
        return part.addModel();
    }

    private static Direction[] others(Direction side) {
        return Arrays.stream(DIRECTIONS).filter(d -> d != side).toArray(Direction[]::new);
    }

    private static Direction[] perpendicular(Direction side) {
        return Arrays.stream(DIRECTIONS).filter(d -> d.getAxis() != side.getAxis()).toArray(Direction[]::new);
    }
}
