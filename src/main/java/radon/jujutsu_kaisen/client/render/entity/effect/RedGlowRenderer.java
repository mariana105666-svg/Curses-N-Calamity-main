package radon.jujutsu_kaisen.client.render.entity.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.client.JJKRenderTypes;

public final class RedGlowRenderer {
    private static final ResourceLocation TEXTURE = new ResourceLocation(JujutsuKaisen.MOD_ID, "textures/entity/red.png");
    private static final RenderType GLOW = JJKRenderTypes.glow(TEXTURE);
    private static final float HALF_SQRT_3 = (float) (Math.sqrt(3.0D) / 2.0D);

    private RedGlowRenderer() {

    }

    public static void orb(PoseStack poseStack, MultiBufferSource buffer, Quaternionf camera, float size, float alpha) {
        poseStack.pushPose();
        poseStack.mulPose(camera);

        VertexConsumer consumer = buffer.getBuffer(GLOW);
        Matrix4f pose = poseStack.last().pose();

        vertex(consumer, pose, -size, -size, 0.0F, 0.0F, alpha);
        vertex(consumer, pose, -size, size, 0.0F, 1.0F, alpha);
        vertex(consumer, pose, size, size, 1.0F, 1.0F, alpha);
        vertex(consumer, pose, size, -size, 1.0F, 0.0F, alpha);

        poseStack.popPose();
    }

    public static void ring(PoseStack poseStack, MultiBufferSource buffer, float radius, float alpha) {
        VertexConsumer consumer = buffer.getBuffer(GLOW);
        Matrix4f pose = poseStack.last().pose();

        consumer.vertex(pose, -radius, 0.0F, -radius).color(1.0F, 1.0F, 1.0F, alpha).uv(0.0F, 0.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0.0F, 1.0F, 0.0F).endVertex();
        consumer.vertex(pose, -radius, 0.0F, radius).color(1.0F, 1.0F, 1.0F, alpha).uv(0.0F, 1.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0.0F, 1.0F, 0.0F).endVertex();
        consumer.vertex(pose, radius, 0.0F, radius).color(1.0F, 1.0F, 1.0F, alpha).uv(1.0F, 1.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0.0F, 1.0F, 0.0F).endVertex();
        consumer.vertex(pose, radius, 0.0F, -radius).color(1.0F, 1.0F, 1.0F, alpha).uv(1.0F, 0.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0.0F, 1.0F, 0.0F).endVertex();
    }

    public static void rays(PoseStack poseStack, MultiBufferSource buffer, long seed, int count, float length, float width, float spin, int alpha) {
        if (count <= 0) return;

        RandomSource random = RandomSource.create(seed);
        VertexConsumer consumer = buffer.getBuffer(RenderType.lightning());

        poseStack.pushPose();

        for (int i = 0; i < count; i++) {
            poseStack.mulPose(Axis.XP.rotationDegrees(random.nextFloat() * 360.0F));
            poseStack.mulPose(Axis.YP.rotationDegrees(random.nextFloat() * 360.0F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(random.nextFloat() * 360.0F + spin));

            float reach = (random.nextFloat() * 0.6F + 0.4F) * length;
            float spread = (random.nextFloat() * 0.6F + 0.4F) * width;

            Matrix4f matrix = poseStack.last().pose();

            center(consumer, matrix, alpha);
            edge(consumer, matrix, -HALF_SQRT_3 * spread, reach, -0.5F * spread);
            edge(consumer, matrix, HALF_SQRT_3 * spread, reach, -0.5F * spread);
            center(consumer, matrix, alpha);
            edge(consumer, matrix, HALF_SQRT_3 * spread, reach, -0.5F * spread);
            edge(consumer, matrix, 0.0F, reach, spread);
            center(consumer, matrix, alpha);
            edge(consumer, matrix, 0.0F, reach, spread);
            edge(consumer, matrix, -HALF_SQRT_3 * spread, reach, -0.5F * spread);
        }
        poseStack.popPose();
    }

    private static void center(VertexConsumer consumer, Matrix4f matrix, int alpha) {
        consumer.vertex(matrix, 0.0F, 0.0F, 0.0F).color(255, 60, 50, alpha).endVertex();
    }

    private static void edge(VertexConsumer consumer, Matrix4f matrix, float x, float y, float z) {
        consumer.vertex(matrix, x, y, z).color(255, 0, 0, 0).endVertex();
    }

    private static void vertex(VertexConsumer consumer, Matrix4f pose, float x, float y, float u, float v, float alpha) {
        consumer.vertex(pose, x, y, 0.0F)
                .color(1.0F, 1.0F, 1.0F, alpha)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(0.0F, 1.0F, 0.0F)
                .endVertex();
    }
}
