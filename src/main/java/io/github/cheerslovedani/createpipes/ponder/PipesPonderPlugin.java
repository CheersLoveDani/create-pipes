package io.github.cheerslovedani.createpipes.ponder;

import com.simibubi.create.infrastructure.ponder.AllCreatePonderTags;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.RegistryEntry;

import io.github.cheerslovedani.createpipes.CreatePipes;
import io.github.cheerslovedani.createpipes.block.ExtractionTier;
import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import io.github.cheerslovedani.createpipes.registry.ModBlocks;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

/** Registers the "hold W to ponder" scenes of every pipe. */
public class PipesPonderPlugin implements PonderPlugin {
    @Override
    public String getModId() {
        return CreatePipes.ID;
    }

    private static BlockEntry<ItemPipeBlock> pipe(PipeType type) {
        return ModBlocks.get(type);
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        PonderSceneRegistrationHelper<RegistryEntry<?, ?>> scenes = helper.withKeyFunction(RegistryEntry::getId);

        scenes.forComponents(pipe(PipeType.WOODEN), pipe(PipeType.EMERALD))
                .addStoryBoard("wooden_pipe/extraction", PipeScenes::extraction, AllCreatePonderTags.LOGISTICS);
        scenes.forComponents(pipe(PipeType.EMERALD))
                .addStoryBoard("emerald_pipe/filter", PipeScenes::emeraldFilter);
        scenes.forComponents(pipe(PipeType.WOODEN), pipe(PipeType.EMERALD))
                .addStoryBoard("wooden_pipe/tiers", PipeScenes::tiers);
        scenes.forComponents(pipe(PipeType.BOOSTER))
                .addStoryBoard("booster_pipe/boost", PipeScenes::booster, AllCreatePonderTags.LOGISTICS);

        scenes.forComponents(pipe(PipeType.COBBLESTONE), pipe(PipeType.STONE), pipe(PipeType.QUARTZ),
                        pipe(PipeType.COPPER), pipe(PipeType.SANDSTONE))
                .addStoryBoard("pipe/transport", PipeScenes::transport, AllCreatePonderTags.LOGISTICS);
        scenes.forComponents(pipe(PipeType.COBBLESTONE), pipe(PipeType.STONE), pipe(PipeType.QUARTZ),
                        pipe(PipeType.BOOSTER))
                .addStoryBoard("pipe/speed", PipeScenes::speed);
        scenes.forComponents(pipe(PipeType.SANDSTONE))
                .addStoryBoard("sandstone_pipe/pipes_only", PipeScenes::sandstone);

        scenes.forComponents(pipe(PipeType.DIAMOND))
                .addStoryBoard("diamond_pipe/sorting", PipeScenes::diamond, AllCreatePonderTags.LOGISTICS);
        scenes.forComponents(pipe(PipeType.IRON))
                .addStoryBoard("iron_pipe/output", PipeScenes::iron, AllCreatePonderTags.LOGISTICS);
        scenes.forComponents(pipe(PipeType.CLAY))
                .addStoryBoard("clay_pipe/priority", PipeScenes::clay);
        scenes.forComponents(pipe(PipeType.VOID))
                .addStoryBoard("void_pipe/disposal", PipeScenes::voidPipe);
        scenes.forComponents(pipe(PipeType.OBSIDIAN))
                .addStoryBoard("obsidian_pipe/vacuum", PipeScenes::obsidian, AllCreatePonderTags.LOGISTICS);
        scenes.forComponents(pipe(PipeType.REQUEST), pipe(PipeType.PROVIDER), pipe(PipeType.SINK), pipe(PipeType.LOGISTICS))
                .addStoryBoard("request_pipe/ordering", PipeScenes::ordering, AllCreatePonderTags.LOGISTICS);
        scenes.forComponents(pipe(PipeType.CRAFTING), pipe(PipeType.SUPPLIER), pipe(PipeType.REQUEST))
                .addStoryBoard("crafting_pipe/crafting", PipeScenes::crafting);
        scenes.forComponents(ModBlocks.tierEntry(PipeType.BOOSTER, ExtractionTier.PRECISION), pipe(PipeType.LOGISTICS),
                        pipe(PipeType.BOOSTER))
                .addStoryBoard("booster_pipe/network", PipeScenes::boosterNetwork);
        scenes.forComponents(pipe(PipeType.TELEPORT))
                .addStoryBoard("teleport_pipe/link", PipeScenes::teleport, AllCreatePonderTags.LOGISTICS);
        scenes.forComponents(pipe(PipeType.GATE))
                .addStoryBoard("gate_pipe/signal", PipeScenes::gate, AllCreatePonderTags.LOGISTICS);
        scenes.forComponents(pipe(PipeType.STRIPES))
                .addStoryBoard("stripes_pipe/work", PipeScenes::stripes, AllCreatePonderTags.LOGISTICS);
        scenes.forComponents(pipe(PipeType.FIREWALL))
                .addStoryBoard("firewall_pipe/split", PipeScenes::firewall);
        scenes.forComponents(pipe(PipeType.SATELLITE), pipe(PipeType.CRAFTING))
                .addStoryBoard("satellite_pipe/second_input", PipeScenes::satellite);
        scenes.forComponents(pipe(PipeType.CHASSIS))
                .addStoryBoard("chassis_pipe/modules", PipeScenes::chassis);
        scenes.forComponents(io.github.cheerslovedani.createpipes.registry.ModItems.PIPE_PLUG,
                        io.github.cheerslovedani.createpipes.registry.ModItems.PIPE_FACADE)
                .addStoryBoard("pipe_plug/covers", PipeScenes::covers);
        scenes.forComponents(pipe(PipeType.LAPIS), pipe(PipeType.DAIZULI))
                .addStoryBoard("lapis_pipe/colours", PipeScenes::colours);
    }

    @Override
    public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
        PonderTagRegistrationHelper<RegistryEntry<?, ?>> tags = helper.withKeyFunction(RegistryEntry::getId);
        var logistics = tags.addToTag(AllCreatePonderTags.LOGISTICS);
        for (PipeType type : PipeType.values())
            logistics.add(pipe(type));
        tags.addToTag(AllCreatePonderTags.KINETIC_APPLIANCES)
                .add(pipe(PipeType.WOODEN))
                .add(pipe(PipeType.EMERALD))
                .add(pipe(PipeType.OBSIDIAN))
                .add(pipe(PipeType.BOOSTER));
    }
}
