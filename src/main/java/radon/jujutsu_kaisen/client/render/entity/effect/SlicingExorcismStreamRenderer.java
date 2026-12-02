package radon.jujutsu_kaisen.client.render.entity.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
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
import radon.jujutsu_kaisen.entity.effect.SlicingExorcismStreamEntity;

public class SlicingExorcismStreamRenderer extends EntityRenderer<SlicingExorcismStreamEntity> {
    private static final int RINGS = 26;
    private static final int SIDES = 12;

    private static final int FLARE_RINGS = 7;
    private static final float FLARE = 1.6F;

    private static final int HEAD_RINGS = 12;
    private static final float HEAD = 1.5F;
    private static final float HEAD_SWELL = 0.45F;
    private static final float HEAD_ROUND = 2.6F;
    private static final float HEAD_PULSE = 0.18F;
    private static final float HEAD_PULSE_SPEED = 0.55F;

    private static final float RIPPLE = 0.09F;
    private static final float RIPPLE_SCALE = 2.2F;
    private static final float RIPPLE_SPEED = 0.9F;

    private static final float SLOSH = 0.06F;
    private static final float SLOSH_SPEED = 0.7F;

    private static final int DROPS = 48;
    private static final float DROP_RATE = 0.085F;
    private static final float DROP_REACH = 2.7F;
    private static final float DROP_SIZE = 0.085F;

    private static final double HAND = 0.42D;
    private static final double REACH_OUT = 0.9D;
    private static final float FEED = 0.2F;

    public SlicingExorcismStreamRenderer(EntityRendererProvider.Context pContext) {
        super(pContext);
    }

    @Override
    public void render(@NotNull SlicingExorcismStreamEntity pEntity, float pEntityYaw, float pPartialTick,
                       @NotNull PoseStack pPoseStack, @NotNull MultiBufferSource pBuffer, int pPackedLight) {
        float length = pEntity.getLength();

        if (length <= 0.05F) return;

        float age = pEntity.getTime() + pPartialTick;
        float fade = pEntity.getFade();

        int lit = LightTexture.FULL_BRIGHT;

        pPoseStack.pushPose();
        pPoseStack.mulPose(Axis.YP.rotationDegrees(-Mth.lerp(pPartialTick, pEntity.yRotO, pEntity.getYRot())));
        pPoseStack.mulPose(Axis.XP.rotationDegrees(Mth.lerp(pPartialTick, pEntity.xRotO, pEntity.getXRot())));

        BloodMesh.draw(pPoseStack, pBuffer, this.stream(length, 1.0F, age), -age * 0.3F, 0.95F * fade, lit);

        this.splatter(pPoseStack, pBuffer, length, age, fade, lit, false);

        pPoseStack.popPose();

        this.feeders(pPoseStack, pBuffer, pEntity, length, pPartialTick, age, fade, lit);

        pPoseStack.pushPose();
        pPoseStack.mulPose(Axis.YP.rotationDegrees(-Mth.lerp(pPartialTick, pEntity.yRotO, pEntity.getYRot())));
        pPoseStack.mulPose(Axis.XP.rotationDegrees(Mth.lerp(pPartialTick, pEntity.xRotO, pEntity.getXRot())));

        BloodMesh.glow(pPoseStack, pBuffer, this.stream(length, 1.18F, age), age * 0.14F, 0.16F * fade);

        this.splatter(pPoseStack, pBuffer, length, age, fade, lit, true);

        pPoseStack.popPose();
    }

    private void feeders(PoseStack poseStack, MultiBufferSource buffer, SlicingExorcismStreamEntity entity,
                         float length, float partialTick, float age, float fade, int light) {
        LivingEntity owner = entity.getStreamOwner();

        if (owner == null) return;

        Vec3 at = new Vec3(Mth.lerp(partialTick, entity.xOld, entity.getX()),
                Mth.lerp(partialTick, entity.yOld, entity.getY()),
                Mth.lerp(partialTick, entity.zOld, entity.getZ()));

        Vec3 heading = Vec3.directionFromRotation(Mth.lerp(partialTick, entity.xRotO, entity.getXRot()),
                Mth.lerp(partialTick, entity.yRotO, entity.getYRot()));

        Vec3 tail = at.add(heading.scale(-length));

        Vec3 look = owner.getViewVector(partialTick);

        Vec3 up = Math.abs(look.y) > 0.98D ? new Vec3(0.0D, 0.0D, 1.0D) : new Vec3(0.0D, 1.0D, 0.0D);

        Vec3 side = look.cross(up).normalize();

        Vec3 hands = new Vec3(Mth.lerp(partialTick, owner.xOld, owner.getX()),
                Mth.lerp(partialTick, owner.yOld, owner.getY()) + owner.getEyeHeight() - 0.35D,
                Mth.lerp(partialTick, owner.zOld, owner.getZ())).add(look.scale(REACH_OUT));

        for (int hand = -1; hand <= 1; hand += 2) {
            this.jet(poseStack, buffer, hands.add(side.scale(HAND * hand)).subtract(at), tail.subtract(at), age, fade, light);
        }
    }

    private void jet(PoseStack poseStack, MultiBufferSource buffer, Vec3 from, Vec3 to, float age, float fade, int light) {
        Vec3 delta = to.subtract(from);

        double span = delta.length();

        if (span < 0.05D) return;

        float yaw = (float) (Math.atan2(-delta.x, delta.z) * (180.0D / Math.PI));
        float pitch = (float) (-Math.asin(delta.y / span) * (180.0D / Math.PI));

        Vec3 middle = from.add(delta.scale(0.5D));

        poseStack.pushPose();
        poseStack.translate(middle.x, middle.y, middle.z);
        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch));

        BloodMesh.draw(poseStack, buffer, BloodMesh.ellipsoid(FEED, FEED, (float) (span * 0.5D + FEED), 6, 10),
                -age * 0.3F, 0.95F * fade, light);

        poseStack.popPose();
    }

    private void splatter(PoseStack poseStack, MultiBufferSource buffer, float length, float age, float fade, int light, boolean halo) {
        for (int index = 0; index < DROPS; index++) {
            float phase = ((age * DROP_RATE + hash(index, 7)) % 1.0F);

            float birth = hash(index, 13) * length;

            float z = -birth + phase * 3.4F;

            if (z > 0.35F) continue;

            float theta = hash(index, 29) * Mth.TWO_PI + phase * 1.4F;

            float spread = SlicingExorcismStreamEntity.RADIUS * 0.7F + phase * DROP_REACH * (0.45F + hash(index, 41) * 0.75F);

            float droop = phase * phase * 0.9F;

            float size = DROP_SIZE * (0.5F + hash(index, 53) * 0.8F) * (1.0F - phase * 0.65F);

            if (size <= 0.01F) continue;

            float alpha = (1.0F - phase) * fade;

            poseStack.pushPose();
            poseStack.translate(Mth.cos(theta) * spread, Mth.sin(theta) * spread - droop, z);

            Vector3f[][] drop = BloodMesh.ellipsoid(size, size, size * (1.0F + phase * 1.8F), 4, 6);

            if (halo) {
                BloodMesh.glow(poseStack, buffer, drop, age * 0.1F, 0.1F * alpha);
            } else {
                BloodMesh.draw(poseStack, buffer, drop, -age * 0.2F, 0.9F * alpha, light);
            }

            poseStack.popPose();
        }
    }

    private Vector3f[][] stream(float length, float swell, float age) {
        int total = RINGS + HEAD_RINGS;

        Vector3f[][] grid = new Vector3f[total][SIDES + 1];

        float girth = SlicingExorcismStreamEntity.RADIUS * swell;

        float head = Math.min(HEAD, length * 0.5F);
        float flare = Math.min(FLARE, length - head);
        float body = length - head;

        float pulse = 1.0F + HEAD_PULSE * Mth.sin(age * HEAD_PULSE_SPEED);

        for (int ring = 0; ring < total; ring++) {
            float reach;
            float shape;
            float u = 0.0F;

            if (ring < RINGS) {
                reach = ring <= FLARE_RINGS
                        ? (float) ring / FLARE_RINGS * flare
                        : flare + (float) (ring - FLARE_RINGS) / (RINGS - FLARE_RINGS) * (body - flare);

                shape = Math.max(0.08F, Mth.clamp(reach / FLARE, 0.0F, 1.0F));
            } else {
                u = (float) (ring - RINGS + 1) / HEAD_RINGS;

                reach = body + u * head;

                float cap = (float) Math.sqrt(Math.max(0.0D, 1.0D - Math.pow(u, HEAD_ROUND)));

                shape = (1.0F + HEAD_SWELL * pulse * Mth.sin(Mth.PI * u)) * cap;
            }

            float z = -length + reach;

            float ripple = 1.0F + RIPPLE * Mth.sin(z * RIPPLE_SCALE - age * RIPPLE_SPEED);

            for (int side = 0; side <= SIDES; side++) {
                float theta = (float) side / SIDES * Mth.TWO_PI;

                float slosh = 1.0F + SLOSH * (0.35F + u) * Mth.sin(theta * 3.0F + age * SLOSH_SPEED + z * 1.7F);

                float half = girth * shape * ripple * slosh;

                grid[ring][side] = new Vector3f(Mth.cos(theta) * half, Mth.sin(theta) * half, z);
            }
        }
        return grid;
    }

    private static float hash(int index, int salt) {
        int mixed = index * 374761393 + salt * 668265263;
        mixed = (mixed ^ (mixed >>> 13)) * 1274126177;
        return ((mixed ^ (mixed >>> 16)) & 0xFFFF) / 65535.0F;
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull SlicingExorcismStreamEntity pEntity) {
        return BloodMesh.TEXTURE;
    }
}
