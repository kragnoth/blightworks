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
import dev.blightworks.block.low.LowGearBlock;
import dev.blightworks.block.low.LowGearBlockEntity;

/**
 * A half shaft on every shaft face (both axle stubs and the DOWN input), all at the block's own speed (rigid axle, no
 * gearbox sign flips), lowered 4/16, plus the belt top run. 26.1.2: extract -> submit; used when Flywheel is off.
 */
public class LowGearRenderer implements BlockEntityRenderer<LowGearBlockEntity, LowRenderState> {
    public LowGearRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public LowRenderState createRenderState() {
        return new LowRenderState();
    }

    @Override
    public void extractRenderState(LowGearBlockEntity be, LowRenderState state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, cameraPosition, breakProgress);
        LowRenderHelper.extractKinetic(be, state, partialTicks);
        Direction.Axis travel = be.getBlockState().getValue(LowGearBlock.AXIS);
        // one angle per shaft axis: X/Z (the stub axis) and Y (the DOWN input)
        Direction.Axis stub = travel == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        state.axis = stub;
        state.angle = KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), stub, partialTicks);
        state.yAngle = KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), Direction.Axis.Y, partialTicks);
        LowRenderHelper.extractEnd(be, travel, state);
    }

    @Override
    public void submit(LowRenderState state, PoseStack ms, SubmitNodeCollector collector, CameraRenderState camera) {
        for (Direction direction : Direction.values()) {
            if (direction == Direction.UP || direction.getAxis() == state.travel) {
                continue; // same faces as LowGearBlock.hasShaftTowards
            }
            Direction.Axis axis = direction.getAxis();
            float angle = axis == Direction.Axis.Y ? state.yAngle : state.angle;
            SuperByteBuffer half = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state.state, direction);
            half.translateY(LowRenderHelper.AXLE_DROP)
                    .light(state.lightCoords)
                    .color(state.tint)
                    .rotateCentered(angle, Direction.get(Direction.AxisDirection.POSITIVE, axis))
                    .submit(ms, collector);
        }
        LowRenderHelper.endTop(state, ms, collector);
    }
}
