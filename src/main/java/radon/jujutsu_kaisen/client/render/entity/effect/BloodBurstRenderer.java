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
import radon.jujutsu_kaisen.entity.effect.BloodBurstEntity;

import java.util.ArrayList;
import java.util.List;

public class BloodBurstRenderer extends EntityRenderer<BloodBurstEntity> {
    private static final int BANDS = 13;
    private static final int SLICES = 18;

    private static final int SPLASHES = 22;
    private static final int SEGMENTS = 5;
    private static final int SIDES = 4;

    private static final float TILING = 2.0F;

    private static final float CORE = 0.78F;
    private static final float LUMP = 0.42F;

    private static final float SHORT = 0.25F;
    private static final float LONG = 0.62F;
    private static final float WIDTH = 0.3F;
    private static final float BEND = 0.45F;

    public BloodBurstRenderer(EntityRendererProvider.Context pContext) {
        super(pContext);
    }

    @Override
    public void render(@NotNull BloodBurstEntity pEntity, float pEntityYaw, float pPartialTick,
                       @NotNull PoseStack pPoseStack, @NotNull MultiBufferSource pBuffer, int pPackedLight) {
        float age = pEntity.getTime() + pPartialTick;

        float life = Mth.clamp(age / BloodBurstEntity.DURATION, 0.0F, 1.0F);

        if (life >= 1.0F) return;

        float burst = 1.0F - (1.0F - life) * (1.0F - life) * (1.0F - life);

        float alpha = Mth.clamp((1.0F - life) * 1.8F, 0.0F, 1.0F);

        float scale = pEntity.getScale();

        float reach = scale * burst;

        long seed = pEntity.getId() * 6364136223L + 1442695040L;

        List<List<Vector3f>> meshes = new ArrayList<>(SPLASHES);
        List<float[]> widths = new ArrayList<>(SPLASHES);

        RandomSource random = RandomSource.create(seed);

        for (int index = 0; index < SPLASHES; index++) {
            float length = reach * Mth.lerp(random.nextFloat(), SHORT, LONG);

            add(meshes, widths, direction(index), reach * CORE * 0.7F, length, scale, random);
        }

        Vector3f[][] blob = blob(reach * CORE, seed, burst);

        pPoseStack.pushPose();

        VertexConsumer body = pBuffer.getBuffer(JJKRenderTypes.liquidMetal(BloodMesh.TEXTURE));

        LiquidMetalMesh.surface(body, pPoseStack.last(), blob, new Vector3f(),
                TILING, -age * 0.12F, BloodMesh.RED, BloodMesh.GREEN, BloodMesh.BLUE, alpha, LightTexture.FULL_BRIGHT);

        for (int index = 0; index < meshes.size(); index++) {
            LiquidMetalMesh.tube(body, pPoseStack.last(), meshes.get(index), widths.get(index), SIDES, false,
                    -age * 0.14F, 0.8F, BloodMesh.RED, BloodMesh.GREEN, BloodMesh.BLUE, alpha, LightTexture.FULL_BRIGHT);
        }

        VertexConsumer glow = pBuffer.getBuffer(JJKRenderTypes.liquidMetalGlow(BloodMesh.TEXTURE));

        LiquidMetalMesh.surface(glow, pPoseStack.last(), blob(reach * CORE * 1.25F, seed, burst), new Vector3f(),
                TILING, age * 0.08F, BloodMesh.RED, BloodMesh.GREEN * 0.5F, BloodMesh.BLUE * 0.5F, 0.26F * alpha, LightTexture.FULL_BRIGHT);

        pPoseStack.popPose();
    }

    private static Vector3f[][] blob(float radius, long seed, float burst) {
        Vector3f[][] grid = new Vector3f[BANDS][SLICES + 1];

        RandomSource random = RandomSource.create(seed);

        float[][] bump = new float[BANDS][SLICES];

        for (int band = 0; band < BANDS; band++) {
            for (int slice = 0; slice < SLICES; slice++) {
                bump[band][slice] = 1.0F + (random.nextFloat() - 0.4F) * LUMP * burst;
            }
        }

        for (int band = 0; band < BANDS; band++) {
            float phi = (float) band / (BANDS - 1) * (float) Math.PI;

            for (int slice = 0; slice <= SLICES; slice++) {
                float theta = (float) slice / SLICES * Mth.TWO_PI;

                float lump = bump[band][slice % SLICES];

                if (band == 0 || band == BANDS - 1) lump = 1.0F;

                float reach = radius * lump;

                float ring = Mth.sin(phi) * reach;
                float height = Mth.cos(phi) * reach;

                grid[band][slice] = new Vector3f(Mth.cos(theta) * ring, height, Mth.sin(theta) * ring);
            }
        }
        return grid;
    }

    private static Vector3f direction(int index) {
        float offset = 2.0F / SPLASHES;

        float y = index * offset - 1.0F + offset * 0.5F;

        float ring = Mth.sqrt(Math.max(0.0F, 1.0F - y * y));

        float theta = index * 2.399963F;

        return new Vector3f(Mth.cos(theta) * ring, y, Mth.sin(theta) * ring);
    }

    private static void add(List<List<Vector3f>> meshes, List<float[]> widths, Vector3f axis,
                            float start, float length, float scale, RandomSource random) {
        Vector3f up = Math.abs(axis.y()) > 0.9F ? new Vector3f(0.0F, 0.0F, 1.0F) : new Vector3f(0.0F, 1.0F, 0.0F);

        Vector3f side = new Vector3f(axis).cross(up).normalize();
        Vector3f lift = new Vector3f(side).cross(axis).normalize();

        float sway = (random.nextFloat() - 0.5F) * BEND * scale;
        float tilt = (random.nextFloat() - 0.5F) * BEND * scale;

        List<Vector3f> points = new ArrayList<>(SEGMENTS + 1);

        for (int step = 0; step <= SEGMENTS; step++) {
            float along = (float) step / SEGMENTS;

            float drift = along * along;

            float out = start + length * along;

            points.add(new Vector3f(
                    axis.x() * out + side.x() * sway * drift + lift.x() * tilt * drift,
                    axis.y() * out + side.y() * sway * drift + lift.y() * tilt * drift,
                    axis.z() * out + side.z() * sway * drift + lift.z() * tilt * drift));
        }

        meshes.add(points);

        float[] radii = new float[points.size()];

        float base = WIDTH * scale * Mth.lerp(random.nextFloat(), 0.55F, 1.1F);

        for (int step = 0; step < radii.length; step++) {
            float along = (float) step / (radii.length - 1);

            radii[step] = base * (1.0F - along * along);
        }

        radii[radii.length - 1] = 0.0F;

        widths.add(radii);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull BloodBurstEntity pEntity) {
        return BloodMesh.TEXTURE;
    }
}
