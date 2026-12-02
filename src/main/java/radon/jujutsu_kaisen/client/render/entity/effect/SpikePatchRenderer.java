package radon.jujutsu_kaisen.client.render.entity.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;
import radon.jujutsu_kaisen.client.JJKRenderTypes;
import radon.jujutsu_kaisen.client.render.entity.projectile.LiquidMetalSpearRenderer;
import radon.jujutsu_kaisen.client.render.liquid.LiquidMetalMesh;
import radon.jujutsu_kaisen.entity.effect.SpikePatchEntity;

import java.util.ArrayList;
import java.util.List;

public class SpikePatchRenderer extends EntityRenderer<SpikePatchEntity> {
    private static final int SPIKES = 7;
    private static final int SEGMENTS = 3;
    private static final int SIDES = 5;

    private static final float MIN_HEIGHT = 0.6F;
    private static final float MAX_HEIGHT = 1.4F;
    private static final float BASE = 0.16F;

    public SpikePatchRenderer(EntityRendererProvider.Context pContext) {
        super(pContext);
    }

    @Override
    public void render(@NotNull SpikePatchEntity pEntity, float pEntityYaw, float pPartialTick,
                       @NotNull PoseStack pPoseStack, @NotNull MultiBufferSource pBuffer, int pPackedLight) {
        float rise = Mth.clamp((pEntity.tickCount + pPartialTick) / SpikePatchEntity.FORM_TIME, 0.0F, 1.0F);

        if (rise <= 0.0F) return;

        float ease = 1.0F - (1.0F - rise) * (1.0F - rise);

        RandomSource random = RandomSource.create(pEntity.getSeed() * 31L + 7L);

        VertexConsumer body = pBuffer.getBuffer(JJKRenderTypes.liquidMetal(LiquidMetalSpearRenderer.TEXTURE));

        float half = SpikePatchEntity.SIZE * 0.5F;

        for (int spike = 0; spike < SPIKES; spike++) {
            float x = (random.nextFloat() * 2.0F - 1.0F) * half;
            float z = (random.nextFloat() * 2.0F - 1.0F) * half;

            float height = Mth.lerp(random.nextFloat(), MIN_HEIGHT, MAX_HEIGHT) * ease;
            float base = BASE * (0.7F + random.nextFloat() * 0.6F);

            float leanX = (random.nextFloat() * 2.0F - 1.0F) * 0.12F;
            float leanZ = (random.nextFloat() * 2.0F - 1.0F) * 0.12F;

            List<Vector3f> points = new ArrayList<>(SEGMENTS + 1);
            float[] radii = new float[SEGMENTS + 1];

            for (int step = 0; step <= SEGMENTS; step++) {
                float t = (float) step / SEGMENTS;

                points.add(new Vector3f(x + leanX * t * t, height * t, z + leanZ * t * t));

                radii[step] = Mth.lerp(t, base, 0.01F);
            }

            LiquidMetalMesh.tube(body, pPoseStack.last(), points, radii, SIDES, false,
                    0.0F, 0.7F, 0.74F, 0.76F, 0.79F, 1.0F, pPackedLight);
        }
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull SpikePatchEntity pEntity) {
        return LiquidMetalSpearRenderer.TEXTURE;
    }
}
