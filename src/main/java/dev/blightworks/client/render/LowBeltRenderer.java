package dev.blightworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.lib.render.CachedBuffers;
import com.simibubi.create.foundation.lib.render.SuperByteBuffer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import com.simibubi.create.AllPartialModels;
import dev.blightworks.block.low.LowBeltBlock;
import dev.blightworks.block.low.LowBeltBlockEntity;

/** One half-slab belt segment (26.1.2: extract -> submit; used when Flywheel is off). */
public class LowBeltRenderer implements BlockEntityRenderer<LowBeltBlockEntity, LowRenderState> {
    public LowBeltRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public LowRenderState createRenderState() {
        return new LowRenderState();
    }

    @Override
    public void extractRenderState(LowBeltBlockEntity be, LowRenderState state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, cameraPosition, breakProgress);
        LowRenderHelper.extractKinetic(be, state, partialTicks);
        state.facing = be.getBlockState().getValue(LowBeltBlock.FACING);
    }

    @Override
    public void submit(LowRenderState state, PoseStack ms, SubmitNodeCollector collector, CameraRenderState camera) {
        LowRenderHelper.beltPiece(state, AllPartialModels.BELT_MIDDLE, state.facing, ms, collector);
    }
}
