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
import radon.jujutsu_kaisen.entity.effect.LiquidCrushEntity;

import java.util.ArrayList;
import java.util.List;

public class LiquidCrushRenderer extends EntityRenderer<LiquidCrushEntity> {
    private static final int SPIKES = 68;
    private static final int SPIKE_SEGMENTS = 3;
    private static final int SIDES = 5;

    public LiquidCrushRenderer(EntityRendererProvider.Context pContext) {
        super(pContext);
    }

    @Override
    public void render(@NotNull LiquidCrushEntity pEntity, float pEntityYaw, float pPartialTick,
                       @NotNull PoseStack pPoseStack, @NotNull MultiBufferSource pBuffer, int pPackedLight) {
        float age = pEntity.getTime() + pPartialTick;

        float grow = Mth.clamp(age / LiquidCrushEntity.FORM_TIME, 0.0F, 1.0F);
        float fade = Mth.clamp((LiquidCrushEntity.DURATION - age) / 8.0F, 0.0F, 1.0F);

        float scale = Mth.clamp(grow * fade, 0.0F, 1.0F);

        if (scale <= 0.01F) return;

        float crush = 1.0F - Mth.clamp((age - LiquidCrushEntity.FORM_TIME) / 6.0F, 0.0F, 1.0F) * 0.12F;

        float radius = pEntity.getRadius() * scale * crush;
        float time = age * 0.05F;

        RandomSource random = RandomSource.create(pEntity.getId() * 31L + 17L);

        List<List<Vector3f>> meshes = new ArrayList<>(SPIKES);
        List<float[]> widths = new ArrayList<>(SPIKES);

        for (int i = 0; i < SPIKES; i++) {
            float y = 1.0F - 2.0F * (i + 0.5F) / SPIKES;
            float ring = Mth.sqrt(Math.max(0.0F, 1.0F - y * y));
            float theta = i * 2.39996F + random.nextFloat() * 0.35F;

            Vector3f direction = new Vector3f(Mth.cos(theta) * ring, y, Mth.sin(theta) * ring).normalize();

            float length = radius * (0.88F + random.nextFloat() * 0.62F);
            float jitter = Mth.sin(time * 3.0F + i) * 0.03F * radius;

            Vector3f inner = new Vector3f(direction).mul(radius * 0.03F);
            Vector3f outer = new Vector3f(direction).mul(length + jitter);

            List<Vector3f> points = new ArrayList<>(SPIKE_SEGMENTS + 1);

            for (int step = 0; step <= SPIKE_SEGMENTS; step++) {
                points.add(new Vector3f(inner).lerp(outer, (float) step / SPIKE_SEGMENTS));
            }
            meshes.add(points);

            float thick = radius * (0.30F + random.nextFloat() * 0.12F);

            float[] radii = new float[points.size()];

            for (int step = 0; step < radii.length; step++) {
                float progress = (float) step / (radii.length - 1);

                radii[step] = Mth.lerp(progress * progress, thick, 0.004F);
            }
            widths.add(radii);
        }

        pPoseStack.pushPose();

        VertexConsumer body = pBuffer.getBuffer(JJKRenderTypes.liquidMetal(LiquidMetalSpearRenderer.TEXTURE));

        for (int i = 0; i < meshes.size(); i++) {
            LiquidMetalMesh.tube(body, pPoseStack.last(), meshes.get(i), widths.get(i), SIDES, false,
                    -time * 1.4F, 1.3F, 0.74F, 0.76F, 0.79F, 1.0F, pPackedLight);
        }

        VertexConsumer glow = pBuffer.getBuffer(JJKRenderTypes.liquidMetalGlow(LiquidMetalSpearRenderer.TEXTURE));

        for (int i = 0; i < meshes.size(); i++) {
            float[] radii = widths.get(i);

            float[] outer = new float[radii.length];

            for (int step = 0; step < radii.length; step++) {
                outer[step] = radii[step] * 1.12F;
            }
            LiquidMetalMesh.tube(glow, pPoseStack.last(), meshes.get(i), outer, SIDES, false,
                    time * 0.6F, 0.8F, 0.46F, 0.42F, 0.40F, 0.20F, pPackedLight);
        }

        pPoseStack.popPose();
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull LiquidCrushEntity pEntity) {
        return LiquidMetalSpearRenderer.TEXTURE;
    }
}
