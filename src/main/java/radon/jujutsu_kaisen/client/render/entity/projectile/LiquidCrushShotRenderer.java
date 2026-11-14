package radon.jujutsu_kaisen.client.render.entity.projectile;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;
import radon.jujutsu_kaisen.client.render.liquid.LiquidMetalShapes;
import radon.jujutsu_kaisen.entity.projectile.LiquidCrushProjectile;

import java.util.List;

public class LiquidCrushShotRenderer extends EntityRenderer<LiquidCrushProjectile> {
    private static final int SEGMENTS = 10;

    public LiquidCrushShotRenderer(EntityRendererProvider.Context pContext) {
        super(pContext);
    }

    @Override
    public void render(@NotNull LiquidCrushProjectile pEntity, float pEntityYaw, float pPartialTick,
                       @NotNull PoseStack pPoseStack, @NotNull MultiBufferSource pBuffer, int pPackedLight) {
        float yaw = Mth.rotLerp(pPartialTick, pEntity.yRotO, pEntity.getYRot());
        float pitch = Mth.rotLerp(pPartialTick, pEntity.xRotO, pEntity.getXRot());

        Vec3 direction = Vec3.directionFromRotation(pitch, yaw);

        Vector3f forward = new Vector3f((float) direction.x, (float) direction.y, (float) direction.z);

        float time = (pEntity.tickCount + pPartialTick) * 0.05F;

        Vector3f from = new Vector3f(forward).mul(-LiquidCrushProjectile.LENGTH * 0.5F);
        Vector3f to = new Vector3f(forward).mul(LiquidCrushProjectile.LENGTH * 0.5F);

        List<Vector3f> points = LiquidMetalShapes.spear(from, to, SEGMENTS, time, 0.05F);

        float[] radii = new float[points.size()];

        for (int i = 0; i < radii.length; i++) {
            float progress = (float) i / (radii.length - 1);

            radii[i] = LiquidCrushProjectile.GIRTH * Mth.sin(progress * (float) Math.PI) * 0.9F + 0.03F;
        }

        pPoseStack.pushPose();

        LiquidMetalSpearRenderer.draw(pPoseStack, pBuffer, points, radii, time, pPackedLight);

        pPoseStack.popPose();
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull LiquidCrushProjectile pEntity) {
        return LiquidMetalSpearRenderer.TEXTURE;
    }
}
