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
import dev.blightworks.block.low.LowBeltBlockEntity;
import dev.blightworks.block.low.LowShaftBlock;
import dev.blightworks.block.low.LowShaftBlockEntity;

/** Create's shaft lowered 4/16 plus the belt top run (26.1.2: extract -> submit; used when Flywheel is off). */
public class LowShaftRenderer implements BlockEntityRenderer<LowShaftBlockEntity, LowRenderState> {
    public LowShaftRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public LowRenderState createRenderState() {
        return new LowRenderState();
    }

    @Override
    public void extractRenderState(LowShaftBlockEntity be, LowRenderState state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, cameraPosition, breakProgress);
        LowRenderHelper.extractKinetic(be, state, partialTicks);
        state.axis = be.getBlockState().getValue(LowShaftBlock.HORIZONTAL_AXIS);
        state.angle = KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), state.axis, partialTicks);
        LowRenderHelper.extractEnd(be, LowBeltBlockEntity.endTravelAxis(be.getBlockState()), state);
    }

    @Override
    public void submit(LowRenderState state, PoseStack ms, SubmitNodeCollector collector, CameraRenderState camera) {
        SuperByteBuffer shaft = CachedBuffers.block(KineticBlockEntityRenderer.shaft(state.axis));
        shaft.translateY(LowRenderHelper.AXLE_DROP)
                .light(state.lightCoords)
                .color(state.tint)
                .rotateCentered(state.angle, Direction.get(Direction.AxisDirection.POSITIVE, state.axis))
                .submit(ms, collector);
        LowRenderHelper.endTop(state, ms, collector);
    }
}
