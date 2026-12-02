package io.github.cheerslovedani.createpipes.client;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import org.joml.Matrix4f;

import com.mojang.math.Transformation;

import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.pipe.PipeCovers;
import io.github.cheerslovedani.createpipes.pipe.PipeHost;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import io.github.cheerslovedani.createpipes.registry.ModBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.model.QuadTransformers;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

/**
 * Draws a pipe's plugs and facades with the pipe itself, in the chunk mesh. A plug is a small
 * model of its own; a facade is the whole model of the block it looks like, pressed flat against
 * one side of the pipe's space.
 */
public class PipeCoverModel extends BakedModelWrapper<BakedModel> {
    public static final ModelProperty<PipeCovers> COVERS = new ModelProperty<>();
    private static final Direction[] DIRECTIONS = Direction.values();
    private static final float THICKNESS = 1 / 16f;
    /** Tint indices from here up mean a facade: 100 + side * 10 + the facade block's own index. */
    public static final int FACADE_TINT = 100;
    private static final IQuadTransformer[] FLATTEN = new IQuadTransformer[6];

    static {
        for (Direction side : DIRECTIONS) {
            // Squeeze to a sixteenth along the side's axis, then out to the edge of the block.
            float out = 0.5f - THICKNESS / 2;
            // Positions run from 0 to 1, so the squeeze is done about the middle of the block.
            Matrix4f matrix = new Matrix4f()
                    .translate(0.5f + side.getStepX() * out, 0.5f + side.getStepY() * out, 0.5f + side.getStepZ() * out)
                    .scale(side.getAxis() == Direction.Axis.X ? THICKNESS : 1,
                            side.getAxis() == Direction.Axis.Y ? THICKNESS : 1,
                            side.getAxis() == Direction.Axis.Z ? THICKNESS : 1)
                    .translate(-0.5f, -0.5f, -0.5f);
            FLATTEN[side.get3DDataValue()] = QuadTransformers.applying(new Transformation(matrix));
        }
    }

    public PipeCoverModel(BakedModel original) {
        super(original);
    }

    /** Wraps the model of every state of every pipe that can carry covers. */
    public static void onBake(ModelEvent.ModifyBakingResult event) {
        Map<ModelResourceLocation, BakedModel> models = event.getModels();
        Map<BakedModel, BakedModel> wrapped = new IdentityHashMap<>();
        for (PipeType type : PipeType.values()) {
            if (type.isKinetic())
                continue;
            for (BlockState state : ModBlocks.get(type).get().getStateDefinition().getPossibleStates()) {
                ModelResourceLocation location = BlockModelShaper.stateToModelLocation(state);
                BakedModel model = models.get(location);
                if (model != null && !(model instanceof PipeCoverModel))
                    models.put(location, wrapped.computeIfAbsent(model, PipeCoverModel::new));
            }
        }
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
        data = super.getModelData(level, pos, state, data);
        PipeCovers covers = level.getBlockEntity(pos) instanceof PipeHost host ? host.covers() : null;
        return covers == null || covers.isEmpty() ? data : data.derive().with(COVERS, covers.copy()).build();
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource rand, ModelData data) {
        ChunkRenderTypeSet types = super.getRenderTypes(state, rand, data);
        PipeCovers covers = data.get(COVERS);
        if (covers == null)
            return types;
        if (covers.plugMask() != 0)
            types = ChunkRenderTypeSet.union(types, ChunkRenderTypeSet.of(RenderType.cutout()));
        for (Direction side : DIRECTIONS) {
            BlockState look = covers.facade(side);
            if (look != null)
                types = ChunkRenderTypeSet.union(types, model(look).getRenderTypes(look, rand, ModelData.EMPTY));
        }
        return types;
    }

    private static BakedModel model(BlockState state) {
        return Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction cull, RandomSource rand, ModelData data,
                                    @Nullable RenderType renderType) {
        PipeCovers covers = data.get(COVERS);
        // The pipe itself is drawn only in its own layers, whatever layers the facades add.
        boolean own = renderType == null || state == null || covers == null
                || super.getRenderTypes(state, rand, data).contains(renderType);
        List<BakedQuad> base = own ? super.getQuads(state, cull, rand, data, renderType) : List.of();
        if (covers == null || cull != null || state == null || !(state.getBlock() instanceof ItemPipeBlock))
            return base;
        List<BakedQuad> quads = new ArrayList<>(base);
        for (Direction side : DIRECTIONS) {
            if (covers.plugged(side) && (renderType == null || renderType == RenderType.cutout()))
                quads.addAll(ModPartialModels.PLUGS[side.get3DDataValue()].get()
                        .getQuads(state, null, rand, ModelData.EMPTY, renderType));
            BlockState look = covers.facade(side);
            if (look == null)
                continue;
            BakedModel model = model(look);
            if (renderType != null && !model.getRenderTypes(look, rand, ModelData.EMPTY).contains(renderType))
                continue;
            IQuadTransformer flatten = FLATTEN[side.get3DDataValue()];
            for (int i = 0; i <= 6; i++) {
                Direction face = i == 6 ? null : DIRECTIONS[i];
                for (BakedQuad quad : model.getQuads(look, face, rand, ModelData.EMPTY, renderType)) {
                    // The tint is passed on in a number of its own, see CreatePipesClient: side and index.
                    int tint = quad.isTinted() && quad.getTintIndex() >= 0 && quad.getTintIndex() < 10
                            ? FACADE_TINT + side.get3DDataValue() * 10 + quad.getTintIndex() : -1;
                    BakedQuad plain = new BakedQuad(quad.getVertices().clone(), tint, quad.getDirection(), quad.getSprite(),
                            quad.isShade(), quad.hasAmbientOcclusion());
                    flatten.processInPlace(plain);
                    quads.add(plain);
                }
            }
        }
        return quads;
    }
}
