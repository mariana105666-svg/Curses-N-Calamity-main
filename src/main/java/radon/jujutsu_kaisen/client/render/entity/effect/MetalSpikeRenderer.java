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
import radon.jujutsu_kaisen.entity.effect.MetalSpikeEntity;

import java.util.ArrayList;
import java.util.List;

public class MetalSpikeRenderer extends EntityRenderer<MetalSpikeEntity> {
    private static final int SEGMENTS = 5;
    private static final int SIDES = 6;
    private static final int SHARDS = 5;

    private static final float BASE = 0.58F;

    public MetalSpikeRenderer(EntityRendererProvider.Context pContext) {
        super(pContext);
    }

    @Override
    public void render(@NotNull MetalSpikeEntity pEntity, float pEntityYaw, float pPartialTick,
                       @NotNull PoseStack pPoseStack, @NotNull MultiBufferSource pBuffer, int pPackedLight) {
        float age = pEntity.getTime() + pPartialTick;

        float rise = Mth.clamp(age / MetalSpikeEntity.FORM_TIME, 0.0F, 1.0F);
        float melt = Mth.clamp((age - MetalSpikeEntity.FORM_TIME - MetalSpikeEntity.HOLD_TIME) / MetalSpikeEntity.MELT_TIME, 0.0F, 1.0F);

        if (rise <= 0.0F) return;

        float ease = 1.0F - (1.0F - rise) * (1.0F - rise);
        float sag = 1.0F - melt * melt * 0.92F;

        float height = MetalSpikeEntity.HEIGHT * ease * sag;

        if (height <= 0.02F) return;

        float spread = 1.0F + melt * 1.4F;
        float time = age * 0.05F;

        RandomSource random = RandomSource.create(pEntity.getSeed() * 73L + 11L);

        List<List<Vector3f>> meshes = new ArrayList<>(SHARDS + 1);
        List<float[]> widths = new ArrayList<>(SHARDS + 1);

        add(meshes, widths, 0.0F, 0.0F, height, BASE * spread, melt, time, 0.0F, random);

        for (int shard = 0; shard < SHARDS; shard++) {
            float angle = (float) (shard * 2.0D * Math.PI / SHARDS) + random.nextFloat() * 0.6F;

            float distance = (0.45F + random.nextFloat() * 0.45F) * spread;

            float scale = 0.35F + random.nextFloat() * 0.35F;

            add(meshes, widths, Mth.cos(angle) * distance, Mth.sin(angle) * distance,
                    height * scale, BASE * 0.55F * spread, melt, time, angle, random);
        }

        pPoseStack.pushPose();

        VertexConsumer body = pBuffer.getBuffer(JJKRenderTypes.liquidMetal(LiquidMetalSpearRenderer.TEXTURE));

        for (int i = 0; i < meshes.size(); i++) {
            LiquidMetalMesh.tube(body, pPoseStack.last(), meshes.get(i), widths.get(i), SIDES, false,
                    -time * 1.1F * melt, 0.7F, 0.74F, 0.76F, 0.79F, 1.0F, pPackedLight);
        }

        VertexConsumer glow = pBuffer.getBuffer(JJKRenderTypes.liquidMetalGlow(LiquidMetalSpearRenderer.TEXTURE));

        for (int i = 0; i < meshes.size(); i++) {
            float[] radii = widths.get(i);

            float[] outer = new float[radii.length];

            for (int step = 0; step < radii.length; step++) {
                outer[step] = radii[step] * 1.25F;
            }
            LiquidMetalMesh.tube(glow, pPoseStack.last(), meshes.get(i), outer, SIDES, false,
                    time * 0.5F * melt, 0.6F, 0.44F, 0.46F, 0.50F, 0.22F, pPackedLight);
        }

        pPoseStack.popPose();
    }

    private static void add(List<List<Vector3f>> meshes, List<float[]> widths, float x, float z,
                            float height, float base, float melt, float time, float phase, RandomSource random) {
        float lean = 0.10F + random.nextFloat() * 0.14F;

        float leanX = Mth.cos(phase) * lean;
        float leanZ = Mth.sin(phase) * lean;

        List<Vector3f> points = new ArrayList<>(SEGMENTS + 1);

        for (int step = 0; step <= SEGMENTS; step++) {
            float t = (float) step / SEGMENTS;

            float droop = Mth.sin(t * 3.0F + phase) * 0.09F * melt;

            points.add(new Vector3f(
                    x + leanX * t * t + droop,
                    height * t,
                    z + leanZ * t * t + droop * 0.6F));
        }
        meshes.add(points);

        float[] radii = new float[points.size()];

        float tip = Mth.lerp(melt, 0.01F, base * 0.55F);

        for (int step = 0; step < radii.length; step++) {
            float t = (float) step / (radii.length - 1);

            radii[step] = Mth.lerp(t * t, base, tip);
        }
        widths.add(radii);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull MetalSpikeEntity pEntity) {
        return LiquidMetalSpearRenderer.TEXTURE;
    }
}
