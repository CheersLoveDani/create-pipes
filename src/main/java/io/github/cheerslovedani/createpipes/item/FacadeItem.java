package io.github.cheerslovedani.createpipes.item;

import java.util.List;

import javax.annotation.Nullable;

import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import io.github.cheerslovedani.createpipes.registry.ModSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A thin plate that goes on one side of a pipe and looks like another block. Right-clicking a
 * full block with facades in hand makes them look like it; right-clicking a pipe fits one.
 */
public class FacadeItem extends Item {
    private static final String KEY = "Facade";

    public FacadeItem(Properties properties) {
        super(properties);
    }

    /** The block these facades look like, or null if they have not been given a look yet. */
    @Nullable
    public static BlockState look(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || !data.contains(KEY))
            return null;
        ResourceLocation id = ResourceLocation.tryParse(data.copyTag().getString(KEY));
        Block block = id == null ? Blocks.AIR : BuiltInRegistries.BLOCK.get(id);
        return block == Blocks.AIR ? null : block.defaultBlockState();
    }

    public static void setLook(ItemStack stack, BlockState state) {
        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(KEY, id));
    }

    /** One facade that looks like the block, as it comes off a pipe. */
    public static ItemStack of(Item item, BlockState state) {
        ItemStack stack = new ItemStack(item);
        setLook(stack, state);
        return stack;
    }

    /** Only plain, whole blocks: nothing with contents, and nothing that is not a full cube. */
    public static boolean canLookLike(BlockState state, BlockGetter level, BlockPos pos) {
        return !state.isAir() && !state.hasBlockEntity() && state.getRenderShape() == RenderShape.MODEL
                && !(state.getBlock() instanceof ItemPipeBlock) && state.isCollisionShapeFullBlock(level, pos);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof ItemPipeBlock)
            return InteractionResult.PASS; // the pipe fits it, see ItemPipeBlock.useItemOn
        if (!canLookLike(state, level, pos)) {
            if (level.isClientSide && context.getPlayer() != null)
                context.getPlayer().displayClientMessage(Component.translatable("createpipes.facade.not_this"), true);
            return InteractionResult.FAIL;
        }
        BlockState now = look(context.getItemInHand());
        if (now != null && now.getBlock() == state.getBlock())
            return InteractionResult.PASS;
        if (!level.isClientSide) {
            setLook(context.getItemInHand(), state.getBlock().defaultBlockState());
            level.playSound(null, pos, ModSounds.COVER_FIT.get(), SoundSource.BLOCKS, 0.6f, 1.3f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public Component getName(ItemStack stack) {
        BlockState look = look(stack);
        return look == null ? super.getName(stack)
                : Component.translatable("item.createpipes.pipe_facade.of", look.getBlock().getName());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(look(stack) == null ? "createpipes.facade.blank" : "createpipes.facade.set")
                .withStyle(ChatFormatting.GRAY));
    }
}
