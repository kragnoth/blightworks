package dev.blightworks.compat.curios;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.blightworks.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import top.theillusivec4.curios.api.client.ICurioRenderer;

/**
 * Draws a worn Lens / Lensed Goggles from a curio slot exactly as the vanilla head layer draws an item in the
 * helmet slot (CustomHeadLayer): follow the head part, then render the item's "head" model. So the monocle sits
 * in the same place whichever slot it is in.
 */
public class LensCurioRenderer implements ICurioRenderer {
    public static void register() {
        CuriosRendererRegistry.register(ModItems.BLIGHT_LENS.get(), LensCurioRenderer::new);
        CuriosRendererRegistry.register(ModItems.LENSED_GOGGLES.get(), LensCurioRenderer::new);
    }

    @Override
    public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack stack, SlotContext slotContext,
            PoseStack poseStack, RenderLayerParent<T, M> renderLayerParent, MultiBufferSource buffer, int light,
            float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw,
            float headPitch) {
        if (!(renderLayerParent.getModel() instanceof HumanoidModel<?> humanoid)) {
            return;
        }
        LivingEntity entity = slotContext.entity();
        if (entity.isInvisible()) {
            return;
        }
        poseStack.pushPose();
        humanoid.head.translateAndRotate(poseStack);
        // CustomHeadLayer.translateToHead
        poseStack.translate(0.0F, -0.25F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        poseStack.scale(0.625F, -0.625F, -0.625F);
        Minecraft mc = Minecraft.getInstance();
        mc.getItemRenderer().renderStatic(stack, ItemDisplayContext.HEAD, light, OverlayTexture.NO_OVERLAY, poseStack,
                buffer, entity.level(), 0);
        poseStack.popPose();
    }
}
