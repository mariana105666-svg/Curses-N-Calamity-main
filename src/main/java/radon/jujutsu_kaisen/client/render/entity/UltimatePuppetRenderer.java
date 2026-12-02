package radon.jujutsu_kaisen.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.client.render.entity.effect.RedGlowRenderer;
import radon.jujutsu_kaisen.client.render.entity.effect.ColorGlowRenderer;
import radon.jujutsu_kaisen.entity.effect.PigeonViolaShotEntity;
import org.joml.Vector3f;
import radon.jujutsu_kaisen.entity.UltimatePuppetEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class UltimatePuppetRenderer extends GeoEntityRenderer<UltimatePuppetEntity> {
    private static final float GLOW_MIN = 0.4F;
    private static final float GLOW_GROWTH = 1.8F;
    private static final float RAYS_MIN = 4.0F;
    private static final float RAYS_GROWTH = 26.0F;
    private static final float RAY_MIN = 1.0F;
    private static final float RAY_GROWTH = 4.0F;
    private static final float VIOLA_MIN = 0.3F;
    private static final float VIOLA_GROWTH = 1.4F;

    public UltimatePuppetRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new Model());

        this.shadowRadius = UltimatePuppetEntity.WIDTH / 2.0F;
    }

    private static class Model extends DefaultedEntityGeoModel<UltimatePuppetEntity> {
        private Model() {
            super(new ResourceLocation(JujutsuKaisen.MOD_ID, "ultimate_puppet"), true);
        }

        @Override
        public void setCustomAnimations(UltimatePuppetEntity animatable, long instanceId, AnimationState<UltimatePuppetEntity> animationState) {
            super.setCustomAnimations(animatable, instanceId, animationState);

            float lean = animatable.getLean(animationState.getPartialTick());

            float dip = animatable.getLeapDip(animationState.getPartialTick());

            if (lean != 0.0F || dip != 0.0F) {
                CoreGeoBone upper = this.getAnimationProcessor().getBone("upper");

                if (upper != null) {
                    upper.setRotX(-lean * Mth.DEG_TO_RAD);
                    upper.setPosY(upper.getPosY() - dip);
                }
            }

            float pitch = animatable.isCannonLocked() ? animatable.getLockPitch() : animatable.getXRot();

            int miracle = animatable.getMiracleMode();

            if (miracle == UltimatePuppetEntity.MIRACLE_BEAM) {
                this.pose("rightArm", 90.0F - pitch);
                this.pose("leftArm", 90.0F - pitch);
                return;
            }

            if (miracle == UltimatePuppetEntity.MIRACLE_SLAM) {
                float angle = animatable.getMiracleSlamArms(animationState.getPartialTick());

                this.pose("rightArm", angle);
                this.pose("leftArm", angle);
                return;
            }

            if (animatable.isCannonActive()) {
                this.pose("rightArm", 90.0F - pitch);
            }
        }

        private void pose(String name, float degrees) {
            CoreGeoBone bone = this.getAnimationProcessor().getBone(name);

            if (bone == null) return;

            bone.setRotX(degrees * Mth.DEG_TO_RAD);
            bone.setRotY(0.0F);
            bone.setRotZ(0.0F);
        }
    }

    @Override
    public void render(@NotNull UltimatePuppetEntity entity, float entityYaw, float partialTick, @NotNull PoseStack poseStack, @NotNull MultiBufferSource bufferSource, int packedLight) {
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);

        if (entity.isViolaCharging()) {
            float charge = entity.getViolaCharge();
            float time = entity.tickCount + partialTick;

            for (int i = 0; i < UltimatePuppetEntity.VIOLA_ORBS; i++) {
                Vec3 offset = entity.getViolaOrb(i).subtract(entity.position());
                Vector3f color = PigeonViolaShotEntity.COLORS[i];
                float pulse = 1.0F + Mth.sin(time * 0.7F + i) * 0.1F;

                poseStack.pushPose();
                poseStack.translate(offset.x, offset.y, offset.z);

                ColorGlowRenderer.orb(poseStack, bufferSource, this.entityRenderDispatcher.cameraOrientation(),
                        (VIOLA_MIN + VIOLA_GROWTH * charge) * pulse, color, 1.0F);
                ColorGlowRenderer.star(poseStack, bufferSource, this.entityRenderDispatcher.cameraOrientation(),
                        0.6F + 2.0F * charge, 0.1F + 0.15F * charge, time * 8.0F + i * 18.0F, color, 0.8F);

                poseStack.popPose();
            }
        }

        if (entity.isCannonCharging()) {
            this.glow(entity, poseStack, bufferSource, entity.getXRot(), false, entity.getCannonCharge(), partialTick);
        }

        if (entity.isMiracleCharging()) {
            boolean slam = entity.getMiracleMode() == UltimatePuppetEntity.MIRACLE_SLAM;
            float pitch = entity.getMiracleHandPitch(partialTick);
            float charge = entity.getMiracleGlow();

            if (slam && charge <= 0.0F) return;

            this.glow(entity, poseStack, bufferSource, pitch, false, charge, partialTick);
            this.glow(entity, poseStack, bufferSource, pitch, true, charge, partialTick);
        }
    }

    private void glow(UltimatePuppetEntity entity, PoseStack poseStack, MultiBufferSource buffer, float pitch, boolean left, float charge, float partialTick) {
        Vec3 offset = entity.getHand(entity.getYRot(), pitch, left).subtract(entity.position());

        float time = entity.tickCount + partialTick;
        float pulse = 1.0F + Mth.sin(time * 0.8F) * 0.08F;

        poseStack.pushPose();
        poseStack.translate(offset.x, offset.y, offset.z);

        RedGlowRenderer.orb(poseStack, buffer, this.entityRenderDispatcher.cameraOrientation(), (GLOW_MIN + GLOW_GROWTH * charge) * pulse, 1.0F);
        RedGlowRenderer.rays(poseStack, buffer, left ? 97L : 31L, Math.round(RAYS_MIN + RAYS_GROWTH * charge),
                RAY_MIN + RAY_GROWTH * charge, 0.3F + 0.5F * charge, time * 6.0F, 200);

        poseStack.popPose();
    }

    @Override
    public void preRender(PoseStack poseStack, UltimatePuppetEntity animatable, BakedGeoModel model, MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        Minecraft mc = Minecraft.getInstance();

        boolean inside = mc.player != null && mc.player.getVehicle() == animatable && mc.options.getCameraType().isFirstPerson();

        model.getBone("head").ifPresent(bone -> bone.setHidden(inside));

        poseStack.scale(UltimatePuppetEntity.SCALE, UltimatePuppetEntity.SCALE, UltimatePuppetEntity.SCALE);

        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
