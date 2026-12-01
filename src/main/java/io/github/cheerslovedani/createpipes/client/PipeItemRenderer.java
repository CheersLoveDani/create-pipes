package io.github.cheerslovedani.createpipes.client;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import io.github.cheerslovedani.createpipes.config.PipesConfig;
import io.github.cheerslovedani.createpipes.pipe.PipeTicker;
import io.github.cheerslovedani.createpipes.pipe.PipeTransport;
import io.github.cheerslovedani.createpipes.pipe.TravellingItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Draws the items travelling through pipes.
 *
 * <p>Pipes have no block entity renderer. One pass per frame walks the client's list of pipes that
 * currently hold items, skips those out of range or out of view, and draws the rest. Empty pipes,
 * however many there are, cost nothing to render beyond their baked block model.
 */
public final class PipeItemRenderer {
    private static final float ITEM_SCALE = 0.4f;
    private static final float BLOCK_SCALE = 0.7f; // block models are already half size in FIXED

    private PipeItemRenderer() {
    }

    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES)
            return;
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null)
            return;
        List<PipeTransport> active = PipeTicker.active(level);
        if (active.isEmpty())
            return;

        Vec3 camera = event.getCamera().getPosition();
        Frustum frustum = event.getFrustum();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        ItemRenderer itemRenderer = minecraft.getItemRenderer();
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float advance = level.tickRateManager().runsNormally() ? partialTick * PipesConfig.speedMultiplier : 0f;
        float billboardYaw = 180f - event.getCamera().getYRot();
        double maxDistance = PipesConfig.itemRenderDistance;
        double maxDistanceSq = maxDistance * maxDistance;
        int maxStacks = PipesConfig.maxRenderedStacks;

        for (int p = 0, pipes = active.size(); p < pipes; p++) {
            PipeTransport transport = active.get(p);
            BlockPos pos = transport.blockEntity().getBlockPos();
            double dx = pos.getX() + 0.5 - camera.x;
            double dy = pos.getY() + 0.5 - camera.y;
            double dz = pos.getZ() + 0.5 - camera.z;
            if (dx * dx + dy * dy + dz * dz > maxDistanceSq || !frustum.isVisible(new AABB(pos)))
                continue;
            List<TravellingItem> items = transport.items();
            int count = Math.min(items.size(), maxStacks);
            if (count == 0)
                continue;
            int light = LevelRenderer.getLightColor(level, pos);
            for (int i = 0; i < count; i++) {
                TravellingItem item = items.get(i);
                float at = Math.min(1f, item.progress + (item.progress < 1f ? item.speed * advance : 0f));
                Direction in = item.input;
                Direction out = item.output;
                if (out == null)
                    at = Math.min(at, 0.5f);
                float x = TravellingItem.offset(at, in.getStepX(), out == null ? 0 : out.getStepX());
                float y = TravellingItem.offset(at, in.getStepY(), out == null ? 0 : out.getStepY());
                float z = TravellingItem.offset(at, in.getStepZ(), out == null ? 0 : out.getStepZ());

                pose.pushPose();
                pose.translate(dx + x, dy + y, dz + z);
                if (item.colour != TravellingItem.NO_COLOUR)
                    renderColourFrame(pose, buffers, item.colour);
                BakedModel model = itemRenderer.getModel(item.stack, level, null, 0);
                if (model.isGui3d()) {
                    pose.scale(BLOCK_SCALE, BLOCK_SCALE, BLOCK_SCALE);
                } else {
                    // Flat items turn to face the viewer so they never disappear edge-on.
                    pose.mulPose(Axis.YP.rotationDegrees(billboardYaw));
                    pose.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
                }
                itemRenderer.render(item.stack, ItemDisplayContext.FIXED, false, pose, buffers, light,
                        OverlayTexture.NO_OVERLAY, model);
                pose.popPose();
            }
        }
        buffers.endBatch();
    }

    /** A small wire box in the dye colour a lapis pipe painted the item with. */
    private static void renderColourFrame(PoseStack pose, MultiBufferSource buffers, byte colour) {
        int rgb = DyeColor.byId(colour).getTextureDiffuseColor();
        float r = (rgb >> 16 & 0xFF) / 255f;
        float g = (rgb >> 8 & 0xFF) / 255f;
        float b = (rgb & 0xFF) / 255f;
        LevelRenderer.renderLineBox(pose, buffers.getBuffer(RenderType.lines()), -0.2, -0.2, -0.2, 0.2, 0.2, 0.2,
                r, g, b, 1f);
    }
}
