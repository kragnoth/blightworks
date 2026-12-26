package dev.blightworks.client.render;

import net.minecraft.client.renderer.item.ItemModelResolver;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringRenderer;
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

/** Create's shaft plus the saw discs, spinning about the axle (26.1.2: extract -> submit; used when Flywheel is off), and always the mob filter in its slot. */
public class GrinderHeadRenderer implements BlockEntityRenderer<GrinderHeadBlockEntity, GrinderHeadRenderer.State> {
    /** Adds the filter slots to the kinetic values. */
    public static class State extends LowRenderState {
        /** Flywheel draws the shaft and discs. */
        boolean visualized;
        int blades;
        final FilteringRenderer.Slots filter = new FilteringRenderer.Slots();
    }

    private final ItemModelResolver items;

    public GrinderHeadRenderer(BlockEntityRendererProvider.Context context) {
        items = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(GrinderHeadBlockEntity be, State state, float partialTicks,
            Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, cameraPosition, breakProgress);
        state.filter.extract(be, items, cameraPosition);
        state.visualized = KineticBlockEntityRenderer.hasVisual(be);
        if (state.visualized) {
            return;
        }
        LowRenderHelper.extractKinetic(be, state, partialTicks);
        state.blades = be.upgrades().blades().colour;
        state.axis = be.getBlockState().getValue(GrinderHeadBlock.AXIS);
        state.angle = KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), state.axis, partialTicks);
    }

    @Override
    public void submit(State state, PoseStack ms, SubmitNodeCollector collector, CameraRenderState camera) {
        state.filter.submit(ms, collector, state.lightCoords);
        if (state.visualized) {
            return;
        }
        Direction spin = Direction.get(Direction.AxisDirection.POSITIVE, state.axis);
        CachedBuffers.block(KineticBlockEntityRenderer.shaft(state.axis))
                .light(state.lightCoords)
                .color(state.tint)
                .rotateCentered(state.angle, spin)
                .submit(ms, collector);

        SuperByteBuffer blades = CachedBuffers.partial(
                state.axis == Direction.Axis.Y ? GrinderPartials.BLADES_V : GrinderPartials.BLADES, state.state);
        blades.light(state.lightCoords).color(state.tint == -1 ? state.blades : state.tint).rotateCentered(state.angle, spin);
        if (state.axis == Direction.Axis.Z) {
            // applied before the spin (transforms compose like a PoseStack): X-authored discs turned onto Z
            blades.rotateCentered((float) -Math.PI / 2.0F, Direction.UP);
        }
        blades.submit(ms, collector);
    }
}
