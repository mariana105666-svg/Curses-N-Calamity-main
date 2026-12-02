package radon.jujutsu_kaisen.client.render.entity.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;
import radon.jujutsu_kaisen.client.render.blood.BloodMesh;
import radon.jujutsu_kaisen.entity.effect.CrimsonBindingEntity;

import java.util.ArrayList;
import java.util.List;

public class CrimsonBindingRenderer extends EntityRenderer<CrimsonBindingEntity> {
    private static final int MERIDIANS = 6;
    private static final int LATITUDES = 5;
    private static final int CAGE_SEGMENTS = 20;

    private static final int TENDRILS = 10;
    private static final int JOINTS = 26;
    private static final int SIDES = 12;

    private static final float CORD = 0.065F;
    private static final float TENDRIL_CORD = 0.11F;
    private static final float TENDRIL_TAPER = 0.45F;

    private static final float MIN_SWEEP = 0.3F;
    private static final float MAX_SWEEP = Mth.PI;

    private static final float WOBBLE = 0.07F;
    private static final float DRIFT = 0.12F;

    private static final float FLOW = 0.16F;
    private static final float FLOW_WAVES = 9.4F;
    private static final float FLOW_SPEED = 0.35F;

    private static final float HEAD = 0.55F;
    private static final float HEAD_AT = 0.85F;
    private static final float HEAD_WIDTH = 0.12F;

    private static final float ROOT_MASS = 0.5F;
    private static final float ROOT_WIDTH = 0.08F;


    private static final float BLOOM = 0.55F;
    private static final float OPEN_BULGE = 1.7F;

    private static final float MIN_SPAN = 1.0F;
    private static final float MAX_SPAN = 3.0F;
    private static final float DEFAULT_SPAN = 1.6F;

    private static final float HALO_CORD = 1.3F;
    private static final float HALO_ALPHA = 0.1F;

    public CrimsonBindingRenderer(EntityRendererProvider.Context pContext) {
        super(pContext);
    }

    @Override
    public void render(@NotNull CrimsonBindingEntity pEntity, float pEntityYaw, float pPartialTick,
                       @NotNull PoseStack pPoseStack, @NotNull MultiBufferSource pBuffer, int pPackedLight) {
        float age = pEntity.getTime() + pPartialTick;

        float grow = Mth.clamp(age / 3.0F, 0.0F, 1.0F);

        if (grow <= 0.01F) return;

        LivingEntity caught = pEntity.getCaught();

        if (caught != null) {
            this.cage(pPoseStack, pBuffer, pEntity, caught, pPartialTick, age, pPackedLight);
            return;
        }

        int erupt = pEntity.getErupt();

        if (erupt == -1) {
            this.ball(pPoseStack, pBuffer, CrimsonBindingEntity.BALL * grow, age, pPackedLight);
            return;
        }

        float progress = Mth.clamp((age - erupt) / CrimsonBindingEntity.ERUPT, 0.0F, 1.0F);

        this.ball(pPoseStack, pBuffer, CrimsonBindingEntity.BALL * (1.0F - progress * 0.78F), age, pPackedLight);

        this.bloom(pPoseStack, pBuffer, pEntity, progress, pPartialTick, age, pPackedLight);
    }

    private void ball(PoseStack poseStack, MultiBufferSource buffer, float radius, float age, int light) {
        if (radius <= 0.02F) return;

        float pulse = 1.0F + Mth.sin(age * 0.34F) * 0.07F;

        Vector3f[][] body = BloodMesh.ellipsoid(radius * pulse, radius / pulse, radius * pulse);

        BloodMesh.draw(poseStack, buffer, body, age * 0.04F, 0.92F, light);

        Vector3f[][] halo = BloodMesh.ellipsoid(radius * pulse * 1.2F, radius / pulse * 1.2F, radius * pulse * 1.2F);

        BloodMesh.glow(poseStack, buffer, halo, -age * 0.03F, HALO_ALPHA);
    }

    private void bloom(PoseStack poseStack, MultiBufferSource buffer, CrimsonBindingEntity binding,
                       float progress, float partialTick, float age, int light) {
        Vec3 anchor = binding.getAnchor();

        Vector3f target = new Vector3f((float) anchor.x, (float) anchor.y, (float) anchor.z);

        float distance = target.length();

        boolean aimed = distance > 1.0E-3F;

        Vector3f axis = aimed ? new Vector3f(target).div(distance) : this.axis(binding, partialTick);

        float span = aimed ? Mth.clamp(distance, MIN_SPAN, MAX_SPAN) : DEFAULT_SPAN;

        float open = Mth.clamp(progress / BLOOM, 0.0F, 1.0F);
        float close = Mth.clamp((progress - BLOOM) / (1.0F - BLOOM), 0.0F, 1.0F);

        float ease = 1.0F - (1.0F - open) * (1.0F - open) * (1.0F - open);

        float bulge = Mth.lerp(close, OPEN_BULGE * ease, 1.0F);

        float curve = 1.0F - (1.0F - progress) * (1.0F - progress);

        float sweep = Mth.lerp(curve, MIN_SWEEP, MAX_SWEEP);

        Vector3f[] basis = this.basis(axis);

        for (int index = 0; index < TENDRILS; index++) {
            float theta = index * Mth.TWO_PI / TENDRILS;

            Vector3f flat = new Vector3f(basis[0]).mul(Mth.cos(theta))
                    .add(new Vector3f(basis[1]).mul(Mth.sin(theta)));

            if (flat.lengthSquared() < 1.0E-5F) continue;

            flat.normalize();

            Vector3f normal = new Vector3f(flat).cross(axis);

            if (normal.lengthSquared() < 1.0E-5F) continue;

            normal.normalize();

            this.tendril(poseStack, buffer, axis, flat, normal, span, bulge, sweep, close, index, age, light);
        }
    }

    private void tendril(PoseStack poseStack, MultiBufferSource buffer, Vector3f axis, Vector3f flat, Vector3f normal,
                         float span, float bulge, float sweep, float close, int index, float age, int light) {
        List<Vector3f> points = new ArrayList<>();

        float[] radii = new float[JOINTS + 1];
        float[] halo = new float[JOINTS + 1];

        float phase = index * 1.73F;

        float calm = 1.0F - close * 0.6F;
        float taper = TENDRIL_TAPER * (1.0F - close);

        for (int joint = 0; joint <= JOINTS; joint++) {
            float u = (float) joint / JOINTS;

            float angle = u * sweep;

            float lift = Mth.sin(angle);

            float ripple = 1.0F + WOBBLE * calm * Mth.sin(u * 5.0F + age * 0.25F + phase);

            float along = span * (1.0F - Mth.cos(angle));
            float out = span * lift * bulge * ripple;
            float drift = span * DRIFT * calm * lift * Mth.sin(u * 3.0F + age * 0.2F + phase);

            points.add(new Vector3f(axis).mul(along)
                    .add(new Vector3f(flat).mul(out))
                    .add(new Vector3f(normal).mul(drift)));

            float flow = FLOW * calm * Mth.sin(u * FLOW_WAVES - age * FLOW_SPEED + phase);

            float head = HEAD * (1.0F - close) * bell(u, HEAD_AT, HEAD_WIDTH);

            float root = ROOT_MASS * bell(u, 0.0F, ROOT_WIDTH);

            radii[joint] = TENDRIL_CORD * (1.0F - taper * u) * (1.0F + flow + head + root);
            halo[joint] = radii[joint] * HALO_CORD;
        }

        BloodMesh.strand(poseStack, buffer, points, radii, SIDES, age * 0.04F, 0.92F, light, false);
        BloodMesh.strandGlow(poseStack, buffer, points, halo, SIDES, -age * 0.03F, HALO_ALPHA, false);
    }

    private static float bell(float value, float centre, float width) {
        float offset = (value - centre) / width;

        return (float) Math.exp(-offset * offset);
    }


    private Vector3f axis(CrimsonBindingEntity binding, float partialTick) {
        float yaw = Mth.lerp(partialTick, binding.yRotO, binding.getYRot()) * Mth.DEG_TO_RAD;
        float pitch = Mth.lerp(partialTick, binding.xRotO, binding.getXRot()) * Mth.DEG_TO_RAD;

        float cos = Mth.cos(pitch);

        return new Vector3f(-Mth.sin(yaw) * cos, -Mth.sin(pitch), Mth.cos(yaw) * cos);
    }

    private Vector3f[] basis(Vector3f axis) {
        Vector3f reference = Math.abs(axis.y()) > 0.9F ? new Vector3f(1.0F, 0.0F, 0.0F) : new Vector3f(0.0F, 1.0F, 0.0F);

        Vector3f first = new Vector3f(reference).cross(axis);

        if (first.lengthSquared() < 1.0E-5F) first.set(1.0F, 0.0F, 0.0F);

        first.normalize();

        Vector3f second = new Vector3f(axis).cross(first);

        if (second.lengthSquared() < 1.0E-5F) second.set(0.0F, 0.0F, 1.0F);

        second.normalize();

        return new Vector3f[] { first, second };
    }

    private void cage(PoseStack poseStack, MultiBufferSource buffer, CrimsonBindingEntity binding, LivingEntity caught,
                      float partialTick, float age, int light) {
        float wrap = Mth.clamp((binding.getCaged() + partialTick) / 6.0F, 0.0F, 1.0F);

        float ease = 1.0F + (1.0F - wrap) * (1.0F - wrap) * 2.2F;

        float wide = caught.getBbWidth() * 0.78F * ease;
        float tall = caught.getBbHeight() * 0.58F * ease;

        for (int index = 0; index < MERIDIANS; index++) {
            float spin = (float) index / MERIDIANS * Mth.PI;

            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotation(spin));

            this.ring(poseStack, buffer, wide, tall, index * 1.73F, age, light, true);

            poseStack.popPose();
        }

        for (int index = 1; index <= LATITUDES; index++) {
            float phi = (float) index / (LATITUDES + 1) * Mth.PI;

            float band = Mth.sin(phi) * wide;
            float height = Mth.cos(phi) * tall;

            poseStack.pushPose();
            poseStack.translate(0.0F, height, 0.0F);

            this.ring(poseStack, buffer, band, band, index * 2.41F, age, light, false);

            poseStack.popPose();
        }
    }

    private void ring(PoseStack poseStack, MultiBufferSource buffer, float wide, float tall,
                      float phase, float age, int light, boolean vertical) {
        if (wide <= 0.02F || tall <= 0.02F) return;

        List<Vector3f> points = new ArrayList<>();

        float[] radii = new float[CAGE_SEGMENTS];
        float[] halo = new float[CAGE_SEGMENTS];

        for (int index = 0; index < CAGE_SEGMENTS; index++) {
            float theta = index * Mth.TWO_PI / CAGE_SEGMENTS;

            float cos = Mth.cos(theta);
            float sin = Mth.sin(theta);

            points.add(vertical
                    ? new Vector3f(cos * wide, sin * tall, 0.0F)
                    : new Vector3f(cos * wide, 0.0F, sin * tall));

            radii[index] = CORD * (1.0F + FLOW * Mth.sin(theta * 3.0F - age * FLOW_SPEED + phase));
            halo[index] = radii[index] * HALO_CORD;
        }

        BloodMesh.strand(poseStack, buffer, points, radii, SIDES, age * 0.04F, 0.92F, light, true);
        BloodMesh.strandGlow(poseStack, buffer, points, halo, SIDES, -age * 0.03F, HALO_ALPHA, true);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull CrimsonBindingEntity pEntity) {
        return BloodMesh.TEXTURE;
    }
}
