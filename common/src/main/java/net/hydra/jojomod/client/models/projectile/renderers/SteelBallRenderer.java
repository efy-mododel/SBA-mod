package net.hydra.jojomod.client.models.projectile.renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.hydra.jojomod.entity.projectile.SteelBallEntity;
import net.hydra.jojomod.item.ModItems;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Renders the steel ball as the spinning item it is,
 * the way explosives and thrown objects are rendered.
 */
public class SteelBallRenderer extends EntityRenderer<SteelBallEntity> {
    private final ItemRenderer itemRenderer;

    public SteelBallRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
        this.shadowRadius = 0.25F;
    }

    @Override
    public void render(SteelBallEntity entity, float f, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int light) {
        poseStack.pushPose();
        ItemStack stack = new ItemStack(ModItems.STEEL_BALL);
        //the pitch and yaw follow the throw, the roll is pure spin
        poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(((entity.tickCount + partialTick) * 25.0F) % 360.0F));
        poseStack.scale(0.85F, 0.85F, 0.85F);
        this.itemRenderer.renderStatic(stack, ItemDisplayContext.GROUND, light, OverlayTexture.NO_OVERLAY,
                poseStack, buffer, entity.level(), entity.getId());
        poseStack.popPose();
        super.render(entity, f, partialTick, poseStack, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(SteelBallEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
