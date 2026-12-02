package radon.jujutsu_kaisen.client.render.entity.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.client.JJKRenderTypes;

import java.util.List;

public final class ColorGlowRenderer {
    private static final ResourceLocation TEXTURE = new ResourceLocation(JujutsuKaisen.MOD_ID, "textures/entity/cursed_energy_bomb.png");
    private static final RenderType GLOW = JJKRenderTypes.glow(TEXTURE);

    private static final float MAX_U = 16.0F / 128.0F;
    private static final float MAX_V = 16.0F / 32.0F;

    private ColorGlowRenderer() {

    }

    public static void orb(PoseStack poseStack, MultiBufferSource buffer, Quaternionf camera, float size, Vector3f color, float alpha) {
        poseStack.pushPose();
        poseStack.mulPose(camera);

        VertexConsumer consumer = buffer.getBuffer(GLOW);
        Matrix4f pose = poseStack.last().pose();

        textured(consumer, pose, -size, -size, 0.0F, 0.0F, color, alpha);
        textured(consumer, pose, -size, size, 0.0F, MAX_V, color, alpha);
        textured(consumer, pose, size, size, MAX_U, MAX_V, color, alpha);
        textured(consumer, pose, size, -size, MAX_U, 0.0F, color, alpha);

        poseStack.popPose();
    }

    public static void star(PoseStack poseStack, MultiBufferSource buffer, Quaternionf camera, float length, float width, float spin, Vector3f color, float alpha) {
        VertexConsumer consumer = buffer.getBuffer(RenderType.lightning());

        poseStack.pushPose();
        poseStack.mulPose(camera);
        poseStack.mulPose(Axis.ZP.rotationDegrees(spin));

        for (int arm = 0; arm < 4; arm++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.ZP.rotationDegrees(arm * 90.0F));

            Matrix4f pose = poseStack.last().pose();

            plain(consumer, pose, 0.0F, 0.0F, 0.0F, color, alpha);
            plain(consumer, pose, -width, 0.0F, 0.0F, color, alpha);
            plain(consumer, pose, 0.0F, length, 0.0F, color, 0.0F);
            plain(consumer, pose, width, 0.0F, 0.0F, color, alpha);

            plain(consumer, pose, 0.0F, 0.0F, 0.0F, color, alpha);
            plain(consumer, pose, width, 0.0F, 0.0F, color, alpha);
            plain(consumer, pose, 0.0F, length, 0.0F, color, 0.0F);
            plain(consumer, pose, -width, 0.0F, 0.0F, color, alpha);

            poseStack.popPose();
        }
        poseStack.popPose();
    }

    public static void ribbon(PoseStack poseStack, MultiBufferSource buffer, List<Vec3> points, Vec3 camera, float width, Vector3f color, float alpha) {
        if (points.size() < 2) return;

        VertexConsumer consumer = buffer.getBuffer(RenderType.lightning());
        Matrix4f pose = poseStack.last().pose();

        int count = points.size();

        for (int i = 0; i < count - 1; i++) {
            Vec3 a = points.get(i);
            Vec3 b = points.get(i + 1);

            Vec3 direction = b.subtract(a);

            if (direction.lengthSqr() < 1.0E-6D) continue;

            Vec3 view = camera.subtract(a.add(b).scale(0.5D));
            Vec3 side = direction.cross(view);

            if (side.lengthSqr() < 1.0E-6D) continue;

            float fromShare = (float) i / (count - 1);
            float toShare = (float) (i + 1) / (count - 1);

            Vec3 fromSide = side.normalize().scale(width * (0.35F + 0.65F * fromShare) / 2.0F);
            Vec3 toSide = side.normalize().scale(width * (0.35F + 0.65F * toShare) / 2.0F);

            float fromAlpha = alpha * fromShare;
            float toAlpha = alpha * toShare;

            quad(consumer, pose, a, b, fromSide, toSide, color, fromAlpha, toAlpha);
        }
    }

    private static void quad(VertexConsumer consumer, Matrix4f pose, Vec3 a, Vec3 b, Vec3 fromSide, Vec3 toSide, Vector3f color, float fromAlpha, float toAlpha) {
        point(consumer, pose, a.add(fromSide), color, fromAlpha);
        point(consumer, pose, b.add(toSide), color, toAlpha);
        point(consumer, pose, b.subtract(toSide), color, toAlpha);
        point(consumer, pose, a.subtract(fromSide), color, fromAlpha);

        point(consumer, pose, a.subtract(fromSide), color, fromAlpha);
        point(consumer, pose, b.subtract(toSide), color, toAlpha);
        point(consumer, pose, b.add(toSide), color, toAlpha);
        point(consumer, pose, a.add(fromSide), color, fromAlpha);
    }

    private static void point(VertexConsumer consumer, Matrix4f pose, Vec3 position, Vector3f color, float alpha) {
        plain(consumer, pose, (float) position.x, (float) position.y, (float) position.z, color, alpha);
    }

    private static void plain(VertexConsumer consumer, Matrix4f pose, float x, float y, float z, Vector3f color, float alpha) {
        consumer.vertex(pose, x, y, z).color(color.x, color.y, color.z, alpha).endVertex();
    }

    private static void textured(VertexConsumer consumer, Matrix4f pose, float x, float y, float u, float v, Vector3f color, float alpha) {
        consumer.vertex(pose, x, y, 0.0F)
                .color(color.x, color.y, color.z, alpha)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(0.0F, 1.0F, 0.0F)
                .endVertex();
    }
}
