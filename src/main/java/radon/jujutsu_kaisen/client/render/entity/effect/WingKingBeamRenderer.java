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
import radon.jujutsu_kaisen.entity.effect.WingKingBeamEntity;

import java.util.ArrayList;
import java.util.List;

public class WingKingBeamRenderer extends EntityRenderer<WingKingBeamEntity> {
    private static final int SIDES = 8;
    private static final float TIP = 0.45F;
    private static final float ROOT = 1.1F;

    public WingKingBeamRenderer(EntityRendererProvider.Context pContext) {
        super(pContext);
    }

    @Override
    public void render(@NotNull WingKingBeamEntity pEntity, float pEntityYaw, float pPartialTick,
                       @NotNull PoseStack pPoseStack, @NotNull MultiBufferSource pBuffer, int pPackedLight) {
        float age = pEntity.getTime() + pPartialTick;

        float grow = Mth.clamp(age / 3.0F, 0.0F, 1.0F);

        if (grow <= 0.01F) return;

        Vec3 at = new Vec3(Mth.lerp(pPartialTick, pEntity.xOld, pEntity.getX()),
                Mth.lerp(pPartialTick, pEntity.yOld, pEntity.getY()),
                Mth.lerp(pPartialTick, pEntity.zOld, pEntity.getZ()));

        net.minecraft.world.entity.LivingEntity owner = pEntity.getBeamOwner();

        Vec3 root = owner == null ? null
                : radon.jujutsu_kaisen.ability.blood_manipulation.WingKing.anchor(owner, pEntity.getSlot(), pPartialTick);

        List<Vec3> points = pEntity.getTrail();
        List<Vec3> roots = pEntity.getRoots();

        List<Vec3> path = new ArrayList<>();

        path.add(Vec3.ZERO);

        int total = Math.max(1, points.size() - 1);

        for (int index = 0; index < points.size(); index++) {
            Vec3 world = points.get(index);

            if (root != null && index < roots.size()) {
                double weight = (double) index / total;

                world = world.add(root.subtract(roots.get(index)).scale(weight * weight));
            }

            Vec3 local = world.subtract(at);

            if (local.distanceToSqr(path.get(path.size() - 1)) < 0.0025D) continue;

            path.add(local);
        }

        if (root != null) {
            Vec3 local = root.subtract(at);

            if (path.size() < 2 || local.distanceToSqr(path.get(path.size() - 1)) > 0.0025D) {
                path.add(local);
            } else {
                path.set(path.size() - 1, local);
            }
        }

        if (path.size() < 2) return;

        float radius = WingKingBeamEntity.RADIUS * 0.45F * grow;

        BloodMesh.draw(pPoseStack, pBuffer, this.sweep(path, radius), -age * 0.2F, 1.0F, LightTexture.FULL_BRIGHT);
        BloodMesh.glow(pPoseStack, pBuffer, this.sweep(path, radius * 1.45F), age * 0.09F, 0.22F);
    }

    private Vector3f[][] sweep(List<Vec3> path, float radius) {
        int rings = path.size();

        Vector3f[][] grid = new Vector3f[rings][SIDES + 1];

        float[] run = new float[rings];

        for (int ring = 1; ring < rings; ring++) {
            run[ring] = run[ring - 1] + (float) path.get(ring).distanceTo(path.get(ring - 1));
        }

        float total = run[rings - 1];

        for (int ring = 0; ring < rings; ring++) {
            Vec3 point = path.get(ring);

            Vec3 ahead = path.get(Math.max(0, ring - 1));
            Vec3 behind = path.get(Math.min(rings - 1, ring + 1));

            Vec3 tangent = ahead.subtract(behind);

            if (tangent.lengthSqr() < 1.0E-6D) tangent = new Vec3(0.0D, 0.0D, 1.0D);

            tangent = tangent.normalize();

            Vec3 up = Math.abs(tangent.y) > 0.98D ? new Vec3(0.0D, 0.0D, 1.0D) : new Vec3(0.0D, 1.0D, 0.0D);

            Vec3 side = tangent.cross(up).normalize();
            Vec3 lift = side.cross(tangent).normalize();

            float taper = Mth.clamp(run[ring] / TIP, 0.0F, 1.0F) * Mth.clamp((total - run[ring]) / ROOT, 0.0F, 1.0F);

            float half = radius * taper;

            for (int index = 0; index <= SIDES; index++) {
                float theta = (float) index / SIDES * Mth.TWO_PI;

                double cos = Mth.cos(theta) * half;
                double sin = Mth.sin(theta) * half;

                grid[ring][index] = new Vector3f(
                        (float) (point.x + side.x * cos + lift.x * sin),
                        (float) (point.y + side.y * cos + lift.y * sin),
                        (float) (point.z + side.z * cos + lift.z * sin));
            }
        }
        return grid;
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull WingKingBeamEntity pEntity) {
        return BloodMesh.TEXTURE;
    }
}
