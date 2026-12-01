package io.github.cheerslovedani.createpipes.ponder;

import com.mojang.blaze3d.vertex.PoseStack;

import net.createmod.ponder.api.level.PonderLevel;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.element.AnimatedSceneElementBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * An item travelling along a path of points in a Ponder scene, drawn the way items in pipes are.
 *
 * <p>Ponder scenes run in a preview world where the pipe ticker and the level renderer hook of
 * the real game do not exist, so scenes script the movement instead.
 */
public class PipeItemElement extends AnimatedSceneElementBase {
    private final ItemStack stack;
    private final Vec3[] path;
    /** Blocks per tick on each leg of the path; the last entry is used for any further legs. */
    private final float[] speeds;
    private int leg;
    private float along;
    private Vec3 position;
    private Vec3 previous;
    private boolean finished;

    public PipeItemElement(ItemStack stack, float[] speeds, Vec3... path) {
        this.stack = stack;
        this.speeds = speeds;
        this.path = path;
        this.position = this.previous = path[0];
    }

    @Override
    public void reset(PonderScene scene) {
        super.reset(scene);
        leg = 0;
        along = 0;
        position = previous = path[0];
        finished = false;
    }

    @Override
    public void whileSkipping(PonderScene scene) {
        tick(scene);
    }

    @Override
    public void tick(PonderScene scene) {
        super.tick(scene);
        previous = position;
        if (finished)
            return;
        float step = speeds[Math.min(leg, speeds.length - 1)];
        while (leg < path.length - 1) {
            double length = path[leg].distanceTo(path[leg + 1]);
            if (along + step < length) {
                along += step;
                position = path[leg].lerp(path[leg + 1], along / length);
                return;
            }
            step -= (float) (length - along);
            along = 0;
            leg++;
        }
        position = path[path.length - 1];
        finished = true;
    }

    @Override
    protected void renderLast(PonderLevel world, MultiBufferSource buffer, GuiGraphics graphics, float fade,
                              float partialTicks) {
        if (finished && previous == position)
            return;
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(Mth.lerp(partialTicks, previous.x, position.x), Mth.lerp(partialTicks, previous.y, position.y),
                Mth.lerp(partialTicks, previous.z, position.z));
        ItemRenderer renderer = Minecraft.getInstance().getItemRenderer();
        BakedModel model = renderer.getModel(stack, world, null, 0);
        float scale = model.isGui3d() ? 0.7f : 0.4f; // the sizes the in-world renderer uses
        pose.scale(scale, scale, scale);
        renderer.render(stack, ItemDisplayContext.FIXED, false, pose, buffer, LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, model);
        pose.popPose();
    }
}
