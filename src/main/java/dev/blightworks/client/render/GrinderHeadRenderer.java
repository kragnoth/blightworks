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
import dev.blightworks.block.grinder.GrinderHeadBlock;
import dev.blightworks.block.grinder.GrinderHeadBlockEntity;
import dev.blightworks.client.GrinderPartials;

/** Create's shaft plus the saw discs, spinning about the axle (26.1.2: extract -> submit; used when Flywheel is off). */
public class GrinderHeadRenderer implements BlockEntityRenderer<GrinderHeadBlockEntity, LowRenderState> {
    public GrinderHeadRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public LowRenderState createRenderState() {
        return new LowRenderState();
    }

    @Override
    public void extractRenderState(GrinderHeadBlockEntity be, LowRenderState state, float partialTicks,
            Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, cameraPosition, breakProgress);
        LowRenderHelper.extractKinetic(be, state, partialTicks);
        state.axis = be.getBlockState().getValue(GrinderHeadBlock.AXIS);
        state.angle = KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), state.axis, partialTicks);
    }

    @Override
    public void submit(LowRenderState state, PoseStack ms, SubmitNodeCollector collector, CameraRenderState camera) {
        Direction spin = Direction.get(Direction.AxisDirection.POSITIVE, state.axis);
        CachedBuffers.block(KineticBlockEntityRenderer.shaft(state.axis))
                .light(state.lightCoords)
                .rotateCentered(state.angle, spin)
                .submit(ms, collector);

        SuperByteBuffer blades = CachedBuffers.partial(
                state.axis == Direction.Axis.Y ? GrinderPartials.BLADES_V : GrinderPartials.BLADES, state.state);
        blades.light(state.lightCoords).rotateCentered(state.angle, spin);
        if (state.axis == Direction.Axis.Z) {
            // applied before the spin (transforms compose like a PoseStack): X-authored discs turned onto Z
            blades.rotateCentered((float) -Math.PI / 2.0F, Direction.UP);
        }
        blades.submit(ms, collector);
    }
}
