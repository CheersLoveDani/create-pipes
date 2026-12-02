package io.github.cheerslovedani.createpipes.compat.jade;

import io.github.cheerslovedani.createpipes.CreatePipes;
import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.pipe.PipeHost;
import io.github.cheerslovedani.createpipes.pipe.TravellingItem;
import io.github.cheerslovedani.createpipes.blockentity.GatePipeBlockEntity;
import io.github.cheerslovedani.createpipes.blockentity.TeleportPipeBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/** Jade: looking at a pipe shows how much is travelling through it, and how a teleport or gate pipe is set. */
@WailaPlugin
public class PipesJadePlugin implements IWailaPlugin {
    private static final ResourceLocation CONTENTS = CreatePipes.asResource("pipe_contents");
    private static final String ITEMS = "CreatePipesItems";
    private static final String STACKS = "CreatePipesStacks";

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(ContentsProvider.INSTANCE, ItemPipeBlock.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(ContentsProvider.INSTANCE, ItemPipeBlock.class);
    }

    private enum ContentsProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return CONTENTS;
        }

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (!(accessor.getBlockEntity() instanceof PipeHost host) || host.transport().isEmpty())
                return;
            int items = 0;
            for (TravellingItem item : host.transport().items())
                items += item.stack.getCount();
            data.putInt(ITEMS, items);
            data.putInt(STACKS, host.transport().items().size());
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            if (data.getInt(ITEMS) > 0)
                tooltip.add(Component.translatable("createpipes.jade.contents", data.getInt(ITEMS),
                        data.getInt(STACKS)));
            // Settings are on the client already: they are sent with the pipe.
            if (accessor.getBlockEntity() instanceof TeleportPipeBlockEntity teleport) {
                tooltip.add(Component.translatable("createpipes.goggles.teleport.channel", teleport.channel())
                        .append(", ").append(teleport.isPublic() ? Component.translatable("createpipes.goggles.teleport.public")
                                : Component.translatable("createpipes.goggles.teleport.private", teleport.ownerName())));
                boolean linked = teleport.receivers() > 0 || !teleport.mode().sends();
                tooltip.add(Component.translatable(linked ? "createpipes.goggles.teleport.linked"
                        : "createpipes.goggles.teleport.alone", teleport.receivers())
                        .withStyle(linked ? ChatFormatting.GREEN : ChatFormatting.RED));
            } else if (accessor.getBlockEntity() instanceof GatePipeBlockEntity gate) {
                tooltip.add(Component.translatable("createpipes.gui.gate.sense." + gate.sense().key() + ".tooltip")
                        .withStyle(gate.emitting() ? ChatFormatting.RED : ChatFormatting.GRAY));
                if (gate.hold() != GatePipeBlockEntity.Hold.NEVER)
                    tooltip.add(Component.translatable(gate.holding() ? "createpipes.gui.gate.holding"
                            : "createpipes.gui.gate.open").withStyle(gate.holding() ? ChatFormatting.GOLD : ChatFormatting.GREEN));
            }
        }
    }
}
