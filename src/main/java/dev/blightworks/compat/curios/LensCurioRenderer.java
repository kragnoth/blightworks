package dev.blightworks.compat.curios;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.blightworks.registry.ModItems;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import top.theillusivec4.curios.api.client.ICurioRenderer;

/**
 * Draws a worn Lens / Lensed Goggles from a curio slot exactly as the vanilla head layer draws an item in the
 * helmet slot (CustomHeadLayer): follow the head part, then submit the item's "head" model. So the monocle sits
 * in the same place whichever slot it is in. 26.1.2: Curios 15 submit-based render.
 */
public class LensCurioRenderer implements ICurioRenderer {
    private final ItemStackRenderState item = new ItemStackRenderState();

    public static void register() {
        CuriosRendererRegistry.register(ModItems.BLIGHT_LENS.get(), LensCurioRenderer::new);
        CuriosRendererRegistry.register(ModItems.LENSED_GOGGLES.get(), LensCurioRenderer::new);
    }

    @Override
    public <S extends LivingEntityRenderState, M extends EntityModel<? super S>> void render(ItemStack stack,
            SlotContext slotContext, PoseStack poseStack, SubmitNodeCollector collector, int light, S renderState,
            RenderLayerParent<S, M> renderLayerParent, EntityRendererProvider.Context context, float yRotation,
            float xRotation) {
        M model = renderLayerParent.getModel();
        if (renderState.isInvisible || !(model instanceof HeadedModel headed)) {
            return;
        }
        LivingEntity entity = slotContext.entity();
        context.getItemModelResolver().updateForTopItem(item, stack, ItemDisplayContext.HEAD, entity.level(), entity, 0);
        poseStack.pushPose();
        model.root().translateAndRotate(poseStack);
        headed.translateToHead(poseStack);
        CustomHeadLayer.translateToHead(poseStack, CustomHeadLayer.Transforms.DEFAULT);
        item.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, renderState.outlineColor);
        poseStack.popPose();
    }
}
