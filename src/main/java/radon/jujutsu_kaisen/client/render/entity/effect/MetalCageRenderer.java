package radon.jujutsu_kaisen.client.render.entity.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;
import radon.jujutsu_kaisen.client.JJKRenderTypes;
import radon.jujutsu_kaisen.client.render.entity.projectile.LiquidMetalSpearRenderer;
import radon.jujutsu_kaisen.client.render.liquid.LiquidMetalMesh;
import radon.jujutsu_kaisen.entity.effect.MetalCageEntity;

import java.util.ArrayList;
import java.util.List;

public class MetalCageRenderer extends EntityRenderer<MetalCageEntity> {
    private static final int BARS = 8;
    private static final int BAR_SEGMENTS = 8;
    private static final int RING_SEGMENTS = 16;
    private static final int SIDES = 6;

    private static final float BAR = 0.07F;
    private static final float RING = 0.09F;
    private static final float DOME = 0.35F;

    public MetalCageRenderer(EntityRendererProvider.Context pContext) {
        super(pContext);
    }

    @Override
    public void render(@NotNull MetalCageEntity pEntity, float pEntityYaw, float pPartialTick,
                       @NotNull PoseStack pPoseStack, @NotNull MultiBufferSource pBuffer, int pPackedLight) {
        float radius = pEntity.getBbWidth() * 0.5F;
        float height = pEntity.getBbHeight();
        float wall = height * (1.0F - DOME);

        VertexConsumer body = pBuffer.getBuffer(JJKRenderTypes.liquidMetal(LiquidMetalSpearRenderer.TEXTURE));

        for (int bar = 0; bar < BARS; bar++) {
            float angle = bar * Mth.TWO_PI / BARS;

            float cos = Mth.cos(angle);
            float sin = Mth.sin(angle);

            List<Vector3f> points = new ArrayList<>(BAR_SEGMENTS + 1);
            float[] radii = new float[BAR_SEGMENTS + 1];

            for (int step = 0; step <= BAR_SEGMENTS; step++) {
                float t = (float) step / BAR_SEGMENTS;

                float y = t * height;
                float reach = radius;

                if (y > wall) {
                    float dome = (y - wall) / (height - wall);

                    reach = radius * Mth.cos(dome * Mth.HALF_PI);
                }
                points.add(new Vector3f(cos * reach, y, sin * reach));

                radii[step] = BAR;
            }

            LiquidMetalMesh.tube(body, pPoseStack.last(), points, radii, SIDES, false,
                    0.0F, 0.7F, 0.74F, 0.76F, 0.79F, 1.0F, pPackedLight);
        }

        this.ring(body, pPoseStack, radius, 0.05F, pPackedLight);
        this.ring(body, pPoseStack, radius, wall * 0.5F, pPackedLight);
        this.ring(body, pPoseStack, radius, wall, pPackedLight);
    }

    private void ring(VertexConsumer consumer, PoseStack poseStack, float radius, float y, int light) {
        List<Vector3f> points = new ArrayList<>(RING_SEGMENTS);
        float[] radii = new float[RING_SEGMENTS];

        for (int step = 0; step < RING_SEGMENTS; step++) {
            float angle = step * Mth.TWO_PI / RING_SEGMENTS;

            points.add(new Vector3f(Mth.cos(angle) * radius, y, Mth.sin(angle) * radius));

            radii[step] = RING;
        }

        LiquidMetalMesh.tube(consumer, poseStack.last(), points, radii, SIDES, true,
                0.0F, 0.7F, 0.74F, 0.76F, 0.79F, 1.0F, light);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull MetalCageEntity pEntity) {
        return LiquidMetalSpearRenderer.TEXTURE;
    }
}
