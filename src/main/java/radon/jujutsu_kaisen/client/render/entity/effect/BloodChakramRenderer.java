package radon.jujutsu_kaisen.client.render.entity.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;
import radon.jujutsu_kaisen.client.JJKRenderTypes;
import radon.jujutsu_kaisen.client.render.blood.BloodMesh;
import radon.jujutsu_kaisen.client.render.liquid.LiquidMetalMesh;
import radon.jujutsu_kaisen.entity.effect.BloodChakramEntity;

public class BloodChakramRenderer extends EntityRenderer<BloodChakramEntity> {
    private static final int MAJOR = 36;
    private static final int MINOR = 8;

    private static final int BLADES = 4;
    private static final int SEGMENTS = 7;
    private static final int SIDES = 8;

    private static final float TILING = 2.0F;

    private static final float RING = 0.58F;
    private static final float TUBE = 0.16F;
    private static final float FLAT = 0.3F;

    private static final float REACH = 0.42F;
    private static final float WIDTH = 0.15F;
    private static final float SWEEP = 0.9F;

    public BloodChakramRenderer(EntityRendererProvider.Context pContext) {
        super(pContext);
    }

    @Override
    public void render(@NotNull BloodChakramEntity pEntity, float pEntityYaw, float pPartialTick,
                       @NotNull PoseStack pPoseStack, @NotNull MultiBufferSource pBuffer, int pPackedLight) {
        float age = pEntity.getTime() + pPartialTick;

        float grow = Mth.clamp(age / 3.0F, 0.0F, 1.0F);

        if (grow <= 0.01F) return;

        Vec3 heading = pEntity.getHeading();

        if (heading.lengthSqr() < 1.0E-6D) heading = new Vec3(0.0D, 0.0D, 1.0D);

        heading = heading.normalize();

        Vec3 up = Math.abs(heading.y) > 0.98D ? new Vec3(0.0D, 0.0D, 1.0D) : new Vec3(0.0D, 1.0D, 0.0D);

        Vec3 side = heading.cross(up).normalize();
        Vec3 normal = side.cross(heading).normalize();

        float spin = pEntity.getSpin() + pEntity.getWind() * pPartialTick * 2.6F;

        float radius = BloodChakramEntity.RADIUS * grow;

        float ring = radius * RING;
        float tube = radius * TUBE;

        float start = ring + tube * 0.5F;

        pPoseStack.pushPose();

        VertexConsumer body = pBuffer.getBuffer(JJKRenderTypes.liquidMetal(BloodMesh.TEXTURE));

        LiquidMetalMesh.surface(body, pPoseStack.last(), this.torus(heading, side, normal, spin, ring, tube),
                new Vector3f(), TILING, -age * 0.3F, BloodMesh.RED, BloodMesh.GREEN, BloodMesh.BLUE, 1.0F, LightTexture.FULL_BRIGHT);

        for (int index = 0; index < BLADES; index++) {
            float around = spin + index * (Mth.TWO_PI / BLADES);

            LiquidMetalMesh.surface(body, pPoseStack.last(), this.blade(heading, side, normal, around, start, radius, radius * WIDTH),
                    new Vector3f(), TILING, -age * 0.3F, BloodMesh.RED, BloodMesh.GREEN, BloodMesh.BLUE, 1.0F, LightTexture.FULL_BRIGHT);
        }

        VertexConsumer glow = pBuffer.getBuffer(JJKRenderTypes.liquidMetalGlow(BloodMesh.TEXTURE));

        LiquidMetalMesh.surface(glow, pPoseStack.last(), this.torus(heading, side, normal, spin, ring, tube * 1.6F),
                new Vector3f(), TILING, age * 0.16F, BloodMesh.RED, BloodMesh.GREEN * 0.5F, BloodMesh.BLUE * 0.5F, 0.24F, LightTexture.FULL_BRIGHT);

        for (int index = 0; index < BLADES; index++) {
            float around = spin + index * (Mth.TWO_PI / BLADES);

            LiquidMetalMesh.surface(glow, pPoseStack.last(), this.blade(heading, side, normal, around, start, radius, radius * WIDTH * 1.6F),
                    new Vector3f(), TILING, age * 0.16F, BloodMesh.RED, BloodMesh.GREEN * 0.5F, BloodMesh.BLUE * 0.5F, 0.2F, LightTexture.FULL_BRIGHT);
        }

        pPoseStack.popPose();
    }

    private Vec3 around(Vec3 heading, Vec3 side, float angle, float reach) {
        return heading.scale(Mth.cos(angle) * reach).add(side.scale(Mth.sin(angle) * reach));
    }

    private Vector3f[][] torus(Vec3 heading, Vec3 side, Vec3 normal, float spin, float ring, float tube) {
        Vector3f[][] grid = new Vector3f[MAJOR][MINOR + 1];

        for (int major = 0; major < MAJOR; major++) {
            float angle = spin + (float) major / (MAJOR - 1) * Mth.TWO_PI;

            Vec3 outward = this.around(heading, side, angle, 1.0F);

            for (int minor = 0; minor <= MINOR; minor++) {
                float theta = (float) minor / MINOR * Mth.TWO_PI;

                Vec3 point = outward.scale(ring + Mth.cos(theta) * tube)
                        .add(normal.scale(Mth.sin(theta) * tube * FLAT));

                grid[major][minor] = new Vector3f((float) point.x, (float) point.y, (float) point.z);
            }
        }
        return grid;
    }

    private Vector3f[][] blade(Vec3 heading, Vec3 side, Vec3 normal, float around, float start, float radius, float width) {
        Vector3f[][] grid = new Vector3f[SEGMENTS + 1][SIDES + 1];

        float reach = radius * REACH;

        Vec3[] spine = new Vec3[SEGMENTS + 1];

        for (int step = 0; step <= SEGMENTS; step++) {
            float along = (float) step / SEGMENTS;

            spine[step] = this.around(heading, side, around + SWEEP * along * along, start + reach * along);
        }

        for (int step = 0; step <= SEGMENTS; step++) {
            float along = (float) step / SEGMENTS;

            Vec3 ahead = spine[Math.min(SEGMENTS, step + 1)];
            Vec3 behind = spine[Math.max(0, step - 1)];

            Vec3 tangent = ahead.subtract(behind);

            if (tangent.lengthSqr() < 1.0E-8D) tangent = heading;

            tangent = tangent.normalize();

            Vec3 across = normal.cross(tangent).normalize();

            float half = width * (1.0F - along) * (1.0F - along * 0.35F);

            for (int index = 0; index <= SIDES; index++) {
                float theta = (float) index / SIDES * Mth.TWO_PI;

                Vec3 point = spine[step].add(across.scale(Mth.cos(theta) * half))
                        .add(normal.scale(Mth.sin(theta) * half * FLAT));

                grid[step][index] = new Vector3f((float) point.x, (float) point.y, (float) point.z);
            }
        }
        return grid;
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull BloodChakramEntity pEntity) {
        return BloodMesh.TEXTURE;
    }
}
