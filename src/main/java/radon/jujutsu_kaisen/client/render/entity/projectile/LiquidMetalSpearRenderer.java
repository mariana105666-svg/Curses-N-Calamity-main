package radon.jujutsu_kaisen.client.render.entity.projectile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.client.JJKRenderTypes;
import radon.jujutsu_kaisen.client.render.liquid.LiquidMetalMesh;
import radon.jujutsu_kaisen.client.render.liquid.LiquidMetalShapes;
import radon.jujutsu_kaisen.entity.projectile.LiquidMetalSpearProjectile;

import java.util.List;

public class LiquidMetalSpearRenderer extends EntityRenderer<LiquidMetalSpearProjectile> {
    public static final ResourceLocation TEXTURE = new ResourceLocation(JujutsuKaisen.MOD_ID, "textures/effect/liquid_metal.png");

    public static final int SEGMENTS = 12;
    public static final int SIDES = 6;
    public static final float BASE = 0.075F;
    public static final float TIP = 0.004F;

    public LiquidMetalSpearRenderer(EntityRendererProvider.Context pContext) {
        super(pContext);
    }

    @Override
    public void render(@NotNull LiquidMetalSpearProjectile pEntity, float pEntityYaw, float pPartialTick,
                       @NotNull PoseStack pPoseStack, @NotNull MultiBufferSource pBuffer, int pPackedLight) {
        float yaw = Mth.rotLerp(pPartialTick, pEntity.yRotO, pEntity.getYRot());
        float pitch = Mth.rotLerp(pPartialTick, pEntity.xRotO, pEntity.getXRot());

        Vec3 direction = Vec3.directionFromRotation(pitch, yaw);

        Vector3f forward = new Vector3f((float) direction.x, (float) direction.y, (float) direction.z);

        float time = (pEntity.tickCount + pPartialTick) * 0.05F;

        Vector3f from = new Vector3f(forward).mul(-LiquidMetalSpearProjectile.LENGTH * 0.5F);
        Vector3f to = new Vector3f(forward).mul(LiquidMetalSpearProjectile.LENGTH * 0.5F);

        List<Vector3f> points = LiquidMetalShapes.spear(from, to, SEGMENTS, time, 0.02F);
        float[] radii = LiquidMetalShapes.taper(points.size(), BASE, TIP);

        pPoseStack.pushPose();

        draw(pPoseStack, pBuffer, points, radii, time, pPackedLight);

        pPoseStack.popPose();
    }

    public static void draw(PoseStack poseStack, MultiBufferSource buffer, List<Vector3f> points, float[] radii, float time, int light) {
        VertexConsumer body = buffer.getBuffer(JJKRenderTypes.liquidMetal(TEXTURE));

        LiquidMetalMesh.tube(body, poseStack.last(), points, radii, SIDES, false,
                -time * 1.2F, 1.4F, 0.74F, 0.76F, 0.79F, 1.0F, light);

        float[] outer = new float[radii.length];

        for (int i = 0; i < radii.length; i++) {
            outer[i] = radii[i] * 1.5F;
        }

        VertexConsumer glow = buffer.getBuffer(JJKRenderTypes.liquidMetalGlow(TEXTURE));

        LiquidMetalMesh.tube(glow, poseStack.last(), points, outer, SIDES, false,
                time * 0.5F, 0.9F, 0.42F, 0.44F, 0.48F, 0.24F, light);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull LiquidMetalSpearProjectile pEntity) {
        return TEXTURE;
    }
}
