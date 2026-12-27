package net.hydra.jojomod.client.models.projectile.renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.hydra.jojomod.Roundabout;
import net.hydra.jojomod.entity.projectile.IronBallEntity;
import net.hydra.jojomod.event.powers.TimeStop;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * 3D steel ball: a procedurally built sphere that spins while it flies,
 * leaves a fading afterimage trail and throws sparks.
 */
public class SteelBallRenderer extends EntityRenderer<IronBallEntity> {

    public static final ResourceLocation STEEL_BALL_TEXTURE =
            new ResourceLocation(Roundabout.MOD_ID, "textures/entity/projectile/iron_ball.png");

    private static final float RADIUS = 0.45F;
    private static final int STACKS = 14;
    private static final int SLICES = 20;
    private static final int FULL_BRIGHT = 15728880;

    public SteelBallRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(IronBallEntity ball, float yaw, float partialTicks, PoseStack poseStack,
                       MultiBufferSource buffers, int light) {
        float spinTicks = ball.tickCount + partialTicks;
        if (ball.level() instanceof TimeStop ts && ts.inTimeStopRange(ball)) {
            spinTicks = ball.tickCount;
        }
        Vec3 vel = ball.getDeltaMovement();

        // Sparks while it moves fast
        if (vel.lengthSqr() > 0.09 && ball.level().isClientSide() && ball.getRandom().nextFloat() < 0.6F) {
            ball.level().addParticle(ParticleTypes.ELECTRIC_SPARK,
                    ball.getX() + (ball.getRandom().nextDouble() - 0.5) * 0.4,
                    ball.getY() + 0.3 + (ball.getRandom().nextDouble() - 0.5) * 0.4,
                    ball.getZ() + (ball.getRandom().nextDouble() - 0.5) * 0.4,
                    -vel.x * 0.2, -vel.y * 0.2 + 0.05, -vel.z * 0.2);
        }

        VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(STEEL_BALL_TEXTURE));

        // Afterimages behind the ball, fading out
        float[] trailAlpha = {0.35F, 0.15F};
        for (int i = 0; i < trailAlpha.length; i++) {
            poseStack.pushPose();
            float back = (i + 1) * 0.35F;
            poseStack.translate(-vel.x * back, -vel.y * back + 0.3, -vel.z * back);
            applyTransform(poseStack, ball, spinTicks - (i + 1) * 3);
            renderSphere(poseStack, consumer, trailAlpha[i]);
            poseStack.popPose();
        }

        // Main ball
        poseStack.pushPose();
        poseStack.translate(0, 0.3, 0);
        applyTransform(poseStack, ball, spinTicks);
        renderSphere(poseStack, consumer, 1.0F);
        poseStack.popPose();

        super.render(ball, yaw, partialTicks, poseStack, buffers, FULL_BRIGHT);
    }

    /** Tumbles the ball in three axes with a speed that follows its flight speed. */
    private static void applyTransform(PoseStack poseStack, IronBallEntity ball, float spinTicks) {
        double speed = ball.getDeltaMovement().length();
        float spin = spinTicks * (18F + (float) speed * 60F);
        poseStack.mulPose(Axis.YP.rotationDegrees(spin));
        poseStack.mulPose(Axis.XP.rotationDegrees(spin * 0.6F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(spinTicks * 0.1F) * 25F));
    }

    private static void renderSphere(PoseStack poseStack, VertexConsumer consumer, float alpha) {
        PoseStack.Pose pose = poseStack.last();
        int a = Mth.clamp((int) (alpha * 255), 0, 255);
        for (int s = 0; s < STACKS; s++) {
            double phi1 = Math.PI * s / STACKS;
            double phi2 = Math.PI * (s + 1) / STACKS;
            for (int t = 0; t < SLICES; t++) {
                double th1 = 2 * Math.PI * t / SLICES;
                double th2 = 2 * Math.PI * (t + 1) / SLICES;
                vertex(consumer, pose, phi1, th1, s, t, a);
                vertex(consumer, pose, phi2, th1, s + 1, t, a);
                vertex(consumer, pose, phi2, th2, s + 1, t + 1, a);
                vertex(consumer, pose, phi1, th2, s, t + 1, a);
            }
        }
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose,
                               double phi, double theta, int stack, int slice, int alpha) {
        float nx = (float) (Math.sin(phi) * Math.cos(theta));
        float ny = (float) Math.cos(phi);
        float nz = (float) (Math.sin(phi) * Math.sin(theta));
        float u = (float) slice / SLICES;
        float v = (float) stack / STACKS;
        consumer.vertex(pose.pose(), nx * RADIUS, ny * RADIUS, nz * RADIUS)
                .color(255, 255, 255, alpha)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(FULL_BRIGHT)
                .normal(pose.normal(), nx, ny, nz)
                .endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(IronBallEntity ball) {
        return STEEL_BALL_TEXTURE;
    }
}
