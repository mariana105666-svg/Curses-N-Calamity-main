package radon.jujutsu_kaisen.client.render.entity.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;
import radon.jujutsu_kaisen.client.render.blood.BloodMesh;
import radon.jujutsu_kaisen.entity.effect.PiercingBloodEntity;

public class PiercingBloodRenderer extends EntityRenderer<PiercingBloodEntity> {
    private static final int SIDES = 12;
    private static final int RINGS = 44;
    private static final int CAP = 6;

    private static final float MOUTH = 1.6F;
    private static final float POINT = 2.4F;
    private static final float FLARE = 1.45F;

    public PiercingBloodRenderer(EntityRendererProvider.Context pContext) {
        super(pContext);
    }

    @Override
    public void render(@NotNull PiercingBloodEntity pEntity, float pEntityYaw, float pPartialTick,
                       @NotNull PoseStack pPoseStack, @NotNull MultiBufferSource pBuffer, int pPackedLight) {
        float age = pEntity.getTime() + pPartialTick;

        float fade = pEntity.getFade();

        if (fade <= 0.01F) return;

        float length = pEntity.getLength();

        if (length <= 0.05F) return;

        Vec3 heading = pEntity.getHeading();

        if (heading.lengthSqr() < 1.0E-6D) return;

        heading = heading.normalize();

        Vec3 up = Math.abs(heading.y) > 0.98D ? new Vec3(0.0D, 0.0D, 1.0D) : new Vec3(0.0D, 1.0D, 0.0D);

        Vec3 side = heading.cross(up).normalize();
        Vec3 lift = side.cross(heading).normalize();

        float radius = PiercingBloodEntity.RADIUS * fade;

        BloodMesh.draw(pPoseStack, pBuffer, this.beam(heading, side, lift, length, radius, age),
                -age * 0.9F, 1.0F, LightTexture.FULL_BRIGHT);
        BloodMesh.glow(pPoseStack, pBuffer, this.beam(heading, side, lift, length, radius * 1.8F, age),
                age * 0.35F, 0.28F * fade);
    }

    private Vector3f[][] beam(Vec3 heading, Vec3 side, Vec3 lift, float length, float radius, float age) {
        Vector3f[][] grid = new Vector3f[CAP + RINGS][SIDES + 1];

        float mouth = Math.min(MOUTH, length * 0.4F);
        float point = Math.min(POINT, length * 0.4F);

        float dome = radius * FLARE;

        for (int ring = 0; ring < CAP; ring++) {
            float phi = (float) (CAP - ring) / CAP * (Mth.HALF_PI);

            float along = -dome * Mth.sin(phi);
            float half = dome * Mth.cos(phi);

            this.ring(grid, ring, heading, side, lift, along, half);
        }

        for (int ring = 0; ring < RINGS; ring++) {
            float along = (float) ring / (RINGS - 1) * length;

            float open = mouth <= 0.0F ? 1.0F : Mth.clamp(along / mouth, 0.0F, 1.0F);
            float close = point <= 0.0F ? 1.0F : Mth.clamp((length - along) / point, 0.0F, 1.0F);

            float swell = 1.0F + (1.0F - open) * (1.0F - open) * (FLARE - 1.0F);

            float ripple = 1.0F + Mth.sin(along * 1.6F - age * 0.8F) * 0.1F;

            this.ring(grid, CAP + ring, heading, side, lift, along, radius * swell * close * ripple);
        }
        return grid;
    }

    private void ring(Vector3f[][] grid, int row, Vec3 heading, Vec3 side, Vec3 lift, float along, float half) {
        for (int index = 0; index <= SIDES; index++) {
            float theta = (float) index / SIDES * Mth.TWO_PI;

            double cos = Mth.cos(theta) * half;
            double sin = Mth.sin(theta) * half;

            grid[row][index] = new Vector3f(
                    (float) (heading.x * along + side.x * cos + lift.x * sin),
                    (float) (heading.y * along + side.y * cos + lift.y * sin),
                    (float) (heading.z * along + side.z * cos + lift.z * sin));
        }
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull PiercingBloodEntity pEntity) {
        return BloodMesh.TEXTURE;
    }
}
