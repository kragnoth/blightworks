package dev.blightworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import dev.blightworks.block.grinder.GrinderHeadBlock;
import dev.blightworks.block.grinder.GrinderHeadBlockEntity;
import dev.blightworks.client.GrinderPartials;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

/** Fallback for {@code GrinderHeadVisual}: Create's shaft plus the saw discs, spinning about the axle. */
public class GrinderHeadRenderer extends SafeBlockEntityRenderer<GrinderHeadBlockEntity> {
    public GrinderHeadRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    protected void renderSafe(GrinderHeadBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffers,
            int light, int overlay) {
        if (VisualizationManager.supportsVisualization(be.getLevel())) {
            return;
        }
        Direction.Axis axis = be.getBlockState().getValue(GrinderHeadBlock.AXIS);
        VertexConsumer vb = buffers.getBuffer(RenderType.cutoutMipped());
        float angle = KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), axis);

        SuperByteBuffer shaft = CachedBuffers.block(KineticBlockEntityRenderer.KINETIC_BLOCK,
                KineticBlockEntityRenderer.shaft(axis));
        KineticBlockEntityRenderer.kineticRotationTransform(shaft, be, axis, angle, light).renderInto(ms, vb);

        SuperByteBuffer blades = CachedBuffers.partial(
                axis == Direction.Axis.Y ? GrinderPartials.BLADES_V : GrinderPartials.BLADES, be.getBlockState());
        KineticBlockEntityRenderer.kineticRotationTransform(blades, be, axis, angle, light);
        if (axis == Direction.Axis.Z) {
            // applied before the spin (transforms compose like a PoseStack): X-authored discs turned onto Z
            blades.rotateCentered((float) -Math.PI / 2.0F, Direction.UP);
        }
        blades.renderInto(ms, vb);
    }
}
