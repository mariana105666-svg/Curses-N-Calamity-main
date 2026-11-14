package radon.jujutsu_kaisen.client.render.entity.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;
import radon.jujutsu_kaisen.client.render.blood.BloodMesh;
import radon.jujutsu_kaisen.entity.effect.CrimsonBindingEntity;

public class CrimsonBindingRenderer extends EntityRenderer<CrimsonBindingEntity> {
    private static final int STRANDS = 11;
    private static final int RIM_SEGMENTS = 26;

    private static final int MERIDIANS = 6;
    private static final int LATITUDES = 5;
    private static final int CAGE_SEGMENTS = 16;

    private static final float CORD = 0.042F;
    private static final float RIM_CORD = 0.062F;

    private static final float OVERLAP = 1.15F;

    private static final float HALO_CORD = 1.3F;
    private static final float HALO_ALPHA = 0.1F;

    public CrimsonBindingRenderer(EntityRendererProvider.Context pContext) {
        super(pContext);
    }

    @Override
    public void render(@NotNull CrimsonBindingEntity pEntity, float pEntityYaw, float pPartialTick,
                       @NotNull PoseStack pPoseStack, @NotNull MultiBufferSource pBuffer, int pPackedLight) {
        float age = pEntity.getTime() + pPartialTick;

        float grow = Mth.clamp(age / 5.0F, 0.0F, 1.0F);

        if (grow <= 0.01F) return;

        LivingEntity caught = pEntity.getCaught();

        if (caught != null) {
            this.cage(pPoseStack, pBuffer, pEntity, caught, pPartialTick, age, pPackedLight);
            return;
        }

        int closing = CrimsonBindingEntity.TRAVEL + CrimsonBindingEntity.PAUSE;

        float shrink = age < closing ? 1.0F : Mth.clamp(1.0F - (age - closing) / CrimsonBindingEntity.CLOSE, 0.2F, 1.0F);

        float radius = CrimsonBindingEntity.RADIUS * grow * shrink;

        float sway = age < closing ? Mth.sin(age * 0.22F) * 0.18F : 0.0F;

        pPoseStack.pushPose();
        pPoseStack.mulPose(Axis.YP.rotationDegrees(-Mth.lerp(pPartialTick, pEntity.yRotO, pEntity.getYRot())));
        pPoseStack.mulPose(Axis.XP.rotationDegrees(Mth.lerp(pPartialTick, pEntity.xRotO, pEntity.getXRot())));

        this.weave(pPoseStack, pBuffer, radius, sway, age, pPackedLight, false);
        this.weave(pPoseStack, pBuffer, radius, sway, age, pPackedLight, true);

        pPoseStack.popPose();
    }

    private void weave(PoseStack poseStack, MultiBufferSource buffer, float radius, float sway, float age, int light, boolean halo) {
        float cord = halo ? CORD * HALO_CORD : CORD;
        float rim = halo ? RIM_CORD * HALO_CORD : RIM_CORD;

        poseStack.pushPose();
        poseStack.mulPose(Axis.ZP.rotationDegrees(45.0F));

        float step = radius * 2.0F / (STRANDS + 1);

        for (int index = 1; index <= STRANDS; index++) {
            float offset = -radius + step * index;

            float half = Mth.sqrt(Math.max(0.0F, radius * radius - offset * offset));

            if (half <= 0.05F) continue;

            float bow = sway * (1.0F - Math.abs(offset) / radius);

            Vector3f[][] strand = BloodMesh.cord(cord, half, cord);

            poseStack.pushPose();
            poseStack.translate(offset, 0.0F, bow);
            this.emit(poseStack, buffer, strand, age, light, halo);
            poseStack.popPose();

            poseStack.pushPose();
            poseStack.translate(0.0F, offset, bow);
            poseStack.mulPose(Axis.ZP.rotationDegrees(90.0F));
            this.emit(poseStack, buffer, strand, age, light, halo);
            poseStack.popPose();
        }

        poseStack.popPose();

        this.hoop(poseStack, buffer, radius, radius, rim, RIM_SEGMENTS, age, light, halo, true);
    }

    private void cage(PoseStack poseStack, MultiBufferSource buffer, CrimsonBindingEntity binding, LivingEntity caught,
                      float partialTick, float age, int light) {
        float wrap = Mth.clamp((binding.getCaged() + partialTick) / 6.0F, 0.0F, 1.0F);

        float ease = 1.0F + (1.0F - wrap) * (1.0F - wrap) * 2.2F;

        float wide = caught.getBbWidth() * 0.78F * ease;
        float tall = caught.getBbHeight() * 0.58F * ease;

        this.mesh(poseStack, buffer, wide, tall, age, light, false);
        this.mesh(poseStack, buffer, wide, tall, age, light, true);
    }

    private void mesh(PoseStack poseStack, MultiBufferSource buffer, float wide, float tall, float age, int light, boolean halo) {
        float cord = halo ? CORD * HALO_CORD : CORD;

        for (int index = 0; index < MERIDIANS; index++) {
            float spin = (float) index / MERIDIANS * Mth.PI;

            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotation(spin));

            this.hoop(poseStack, buffer, wide, tall, cord, CAGE_SEGMENTS, age, light, halo, true);

            poseStack.popPose();
        }

        for (int index = 1; index <= LATITUDES; index++) {
            float phi = (float) index / (LATITUDES + 1) * Mth.PI;

            float ring = Mth.sin(phi) * wide;
            float height = Mth.cos(phi) * tall;

            poseStack.pushPose();
            poseStack.translate(0.0F, height, 0.0F);

            this.hoop(poseStack, buffer, ring, ring, cord, CAGE_SEGMENTS, age, light, halo, false);

            poseStack.popPose();
        }
    }

    private void hoop(PoseStack poseStack, MultiBufferSource buffer, float wide, float tall, float cord, int segments,
                      float age, int light, boolean halo, boolean vertical) {
        if (wide <= 0.02F || tall <= 0.02F) return;

        float span = Mth.TWO_PI / segments;

        for (int index = 0; index < segments; index++) {
            float theta = index * span;

            float sin = Mth.sin(theta);
            float cos = Mth.cos(theta);

            float alongX = -wide * sin;
            float alongY = tall * cos;

            float reach = Mth.sqrt(alongX * alongX + alongY * alongY);

            if (reach <= 1.0E-4F) continue;

            float phi = (float) Math.atan2(wide * sin, tall * cos);

            float segment = reach * span * 0.5F * OVERLAP;

            Vector3f[][] arc = BloodMesh.cord(cord, segment, cord);

            poseStack.pushPose();

            if (vertical) {
                poseStack.translate(cos * wide, sin * tall, 0.0F);
                poseStack.mulPose(Axis.ZP.rotation(phi));
            } else {
                poseStack.translate(cos * wide, 0.0F, sin * tall);
                poseStack.mulPose(Axis.YP.rotation(Mth.HALF_PI - phi));
                poseStack.mulPose(Axis.ZP.rotationDegrees(90.0F));
            }

            this.emit(poseStack, buffer, arc, age, light, halo);

            poseStack.popPose();
        }
    }

    private void emit(PoseStack poseStack, MultiBufferSource buffer, Vector3f[][] grid, float age, int light, boolean halo) {
        if (halo) {
            BloodMesh.glow(poseStack, buffer, grid, -age * 0.03F, HALO_ALPHA);
            return;
        }
        BloodMesh.draw(poseStack, buffer, grid, age * 0.04F, 0.92F, light);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull CrimsonBindingEntity pEntity) {
        return BloodMesh.TEXTURE;
    }
}
