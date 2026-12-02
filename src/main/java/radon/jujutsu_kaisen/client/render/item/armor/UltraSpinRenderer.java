package radon.jujutsu_kaisen.client.render.item.armor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.item.armor.UltraSpinItem;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

public class UltraSpinRenderer extends GeoArmorRenderer<UltraSpinItem> {
    private static final String RIGHT = "bone";
    private static final String LEFT = "bone2";

    private static final int GHOSTS = 8;

    private static final float SPEED = 1.9F;

    private static final float ARC = (float) (Math.PI / 2.0D);

    private static final float LEAD = 0.85F;
    private static final float TAIL = 0.18F;

    public UltraSpinRenderer() {
        super(new DefaultedItemGeoModel<>(new ResourceLocation(JujutsuKaisen.MOD_ID, "armor/ultra_spin")));
    }

    @Override
    public RenderType getRenderType(UltraSpinItem animatable, ResourceLocation texture,
                                    @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucent(texture);
    }

    private static void turn(@Nullable GeoBone bone, float angle) {
        if (bone == null) return;

        bone.setRotY(angle);
    }

    @Override
    public void actuallyRender(PoseStack poseStack, UltraSpinItem animatable, BakedGeoModel model, RenderType renderType,
                               MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender, float partialTick,
                               int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        if (isReRender) {
            super.actuallyRender(poseStack, animatable, model, renderType, bufferSource, buffer, true, partialTick,
                    packedLight, packedOverlay, red, green, blue, alpha);
            return;
        }

        GeoBone right = model.getBone(RIGHT).orElse(null);
        GeoBone left = model.getBone(LEFT).orElse(null);

        if (right == null && left == null) {
            super.actuallyRender(poseStack, animatable, model, renderType, bufferSource, buffer, false, partialTick,
                    packedLight, packedOverlay, red, green, blue, alpha);
            return;
        }

        float time = this.currentEntity == null
                ? partialTick
                : this.currentEntity.tickCount + partialTick + this.currentEntity.getId() * 0.7F;

        float base = time * SPEED;

        for (int i = GHOSTS; i >= 0; i--) {
            float sweep = base - ARC * i / GHOSTS;
            float blend = LEAD - (LEAD - TAIL) * i / GHOSTS;

            turn(right, sweep);
            turn(left, -sweep);

            super.actuallyRender(poseStack, animatable, model, renderType, bufferSource, buffer, i != GHOSTS, partialTick,
                    packedLight, packedOverlay, red, green, blue, alpha * blend);
        }
    }
}
