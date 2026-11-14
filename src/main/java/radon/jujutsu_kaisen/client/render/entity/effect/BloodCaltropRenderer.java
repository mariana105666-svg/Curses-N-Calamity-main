package radon.jujutsu_kaisen.client.render.entity.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;
import radon.jujutsu_kaisen.client.JJKRenderTypes;
import radon.jujutsu_kaisen.client.render.blood.BloodMesh;
import radon.jujutsu_kaisen.client.render.liquid.LiquidMetalMesh;
import radon.jujutsu_kaisen.entity.effect.BloodCaltropEntity;

import java.util.ArrayList;
import java.util.List;

public class BloodCaltropRenderer extends EntityRenderer<BloodCaltropEntity> {
    private static final int SPIKES = 14;
    private static final int SEGMENTS = 5;
    private static final int SIDES = 4;

    private static final float TILING = 2.0F;

    private static final float BASE = 0.032F;
    private static final float SHORT = 0.62F;
    private static final float LONG = 1.0F;
    private static final float BEND = 0.015F;

    public BloodCaltropRenderer(EntityRendererProvider.Context pContext) {
        super(pContext);
    }

    @Override
    public void render(@NotNull BloodCaltropEntity pEntity, float pEntityYaw, float pPartialTick,
                       @NotNull PoseStack pPoseStack, @NotNull MultiBufferSource pBuffer, int pPackedLight) {
        float age = pEntity.getTime() + pPartialTick;

        float grow = Mth.clamp(age / 4.0F, 0.0F, 1.0F);

        if (grow <= 0.01F) return;

        float ease = 1.0F - (1.0F - grow) * (1.0F - grow);

        float reach = BloodCaltropEntity.SPIKE * ease;
        float core = BloodCaltropEntity.RADIUS * ease;

        float time = age * 0.05F;

        RandomSource random = RandomSource.create(pEntity.getId() * 1103515245L + 12345L);

        List<List<Vector3f>> meshes = new ArrayList<>(SPIKES);
        List<float[]> widths = new ArrayList<>(SPIKES);

        for (int index = 0; index < SPIKES; index++) {
            float length = reach * Mth.lerp(random.nextFloat(), SHORT, LONG);

            add(meshes, widths, direction(index), length, core, random);
        }

        pPoseStack.pushPose();
        pPoseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(age * 0.8F));
        pPoseStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(age * 0.5F));

        VertexConsumer body = pBuffer.getBuffer(JJKRenderTypes.liquidMetal(BloodMesh.TEXTURE));

        LiquidMetalMesh.surface(body, pPoseStack.last(), BloodMesh.ellipsoid(core, core, core), new Vector3f(),
                TILING, -time * 0.3F, BloodMesh.RED, BloodMesh.GREEN, BloodMesh.BLUE, 1.0F, LightTexture.FULL_BRIGHT);

        for (int index = 0; index < meshes.size(); index++) {
            LiquidMetalMesh.tube(body, pPoseStack.last(), meshes.get(index), widths.get(index), SIDES, false,
                    -time * 0.3F, 0.8F, BloodMesh.RED, BloodMesh.GREEN, BloodMesh.BLUE, 1.0F, LightTexture.FULL_BRIGHT);
        }

        VertexConsumer glow = pBuffer.getBuffer(JJKRenderTypes.liquidMetalGlow(BloodMesh.TEXTURE));

        LiquidMetalMesh.surface(glow, pPoseStack.last(), BloodMesh.ellipsoid(core * 1.4F, core * 1.4F, core * 1.4F), new Vector3f(),
                TILING, time * 0.2F, BloodMesh.RED, BloodMesh.GREEN * 0.5F, BloodMesh.BLUE * 0.5F, 0.26F, LightTexture.FULL_BRIGHT);

        for (int index = 0; index < meshes.size(); index++) {
            float[] radii = widths.get(index);

            float[] outer = new float[radii.length];

            for (int step = 0; step < radii.length; step++) {
                outer[step] = radii[step] * 1.5F;
            }

            LiquidMetalMesh.tube(glow, pPoseStack.last(), meshes.get(index), outer, SIDES, false,
                    time * 0.2F, 0.8F, BloodMesh.RED, BloodMesh.GREEN * 0.5F, BloodMesh.BLUE * 0.5F, 0.2F, LightTexture.FULL_BRIGHT);
        }

        pPoseStack.popPose();
    }

    private static Vector3f direction(int index) {
        float offset = 2.0F / SPIKES;

        float y = index * offset - 1.0F + offset * 0.5F;

        float ring = Mth.sqrt(Math.max(0.0F, 1.0F - y * y));

        float theta = index * 2.399963F;

        return new Vector3f(Mth.cos(theta) * ring, y, Mth.sin(theta) * ring);
    }

    private static void add(List<List<Vector3f>> meshes, List<float[]> widths, Vector3f axis,
                            float length, float core, RandomSource random) {
        Vector3f up = Math.abs(axis.y()) > 0.9F ? new Vector3f(0.0F, 0.0F, 1.0F) : new Vector3f(0.0F, 1.0F, 0.0F);

        Vector3f side = new Vector3f(axis).cross(up).normalize();
        Vector3f lift = new Vector3f(side).cross(axis).normalize();

        float sway = (random.nextFloat() - 0.5F) * BEND;
        float tilt = (random.nextFloat() - 0.5F) * BEND;

        List<Vector3f> points = new ArrayList<>(SEGMENTS + 1);

        for (int step = 0; step <= SEGMENTS; step++) {
            float along = (float) step / SEGMENTS;

            float drift = along * along;

            points.add(new Vector3f(
                    axis.x() * (core * 0.5F + length * along) + side.x() * sway * drift + lift.x() * tilt * drift,
                    axis.y() * (core * 0.5F + length * along) + side.y() * sway * drift + lift.y() * tilt * drift,
                    axis.z() * (core * 0.5F + length * along) + side.z() * sway * drift + lift.z() * tilt * drift));
        }

        meshes.add(points);

        float[] radii = new float[points.size()];

        float base = BASE * Mth.lerp(random.nextFloat(), 0.8F, 1.15F);

        for (int step = 0; step < radii.length; step++) {
            float along = (float) step / (radii.length - 1);

            radii[step] = base * (1.0F - along) * (1.0F - along * 0.45F);
        }

        radii[radii.length - 1] = 0.0F;

        widths.add(radii);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull BloodCaltropEntity pEntity) {
        return BloodMesh.TEXTURE;
    }
}
