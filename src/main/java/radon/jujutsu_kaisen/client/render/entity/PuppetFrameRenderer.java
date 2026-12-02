package radon.jujutsu_kaisen.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.entity.PuppetFrameEntity;
import radon.jujutsu_kaisen.entity.UltimatePuppetEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.core.object.Color;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class PuppetFrameRenderer extends GeoEntityRenderer<PuppetFrameEntity> {
    private static final String[][] PARTS = {
            {"rightLeg", "leftLeg"},
            {"body"},
            {"rightArm", "leftArm"},
            {"head"}
    };

    private static final Color GHOST = Color.ofRGBA(0.3F, 0.95F, 0.85F, 0.3F);

    private boolean ghost;

    public PuppetFrameRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new DefaultedEntityGeoModel<>(new ResourceLocation(JujutsuKaisen.MOD_ID, "ultimate_puppet")));

        this.shadowRadius = 0.0F;
    }

    private void show(BakedGeoModel model, int stage, boolean pending) {
        for (int part = 0; part < PARTS.length; part++) {
            boolean visible = pending ? part == stage : part < stage;

            for (String name : PARTS[part]) {
                model.getBone(name).ifPresent(bone -> bone.setHidden(!visible));
            }
        }
    }

    private void restore(BakedGeoModel model) {
        for (String[] part : PARTS) {
            for (String name : part) {
                model.getBone(name).ifPresent(bone -> bone.setHidden(false));
            }
        }
    }

    @Override
    public void render(@NotNull PuppetFrameEntity entity, float entityYaw, float partialTick, @NotNull PoseStack poseStack, @NotNull MultiBufferSource bufferSource, int packedLight) {
        BakedGeoModel model = this.model.getBakedModel(this.model.getModelResource(entity));

        int stage = entity.getStage();

        try {
            if (stage > PuppetFrameEntity.LEGS) {
                this.show(model, stage, false);
                this.ghost = false;
                super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
            }

            this.show(model, stage, true);
            this.ghost = true;
            super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        } finally {
            this.ghost = false;
            this.restore(model);
        }
    }

    @Override
    public void preRender(PoseStack poseStack, PuppetFrameEntity animatable, BakedGeoModel model, MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - animatable.getYRot()));
        poseStack.scale(UltimatePuppetEntity.SCALE, UltimatePuppetEntity.SCALE, UltimatePuppetEntity.SCALE);

        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
    }

    @Override
    public RenderType getRenderType(PuppetFrameEntity animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        if (this.ghost) return RenderType.entityTranslucent(texture);

        return super.getRenderType(animatable, texture, bufferSource, partialTick);
    }

    @Override
    public Color getRenderColor(PuppetFrameEntity animatable, float partialTick, int packedLight) {
        if (this.ghost) return GHOST;

        return super.getRenderColor(animatable, partialTick, packedLight);
    }
}
