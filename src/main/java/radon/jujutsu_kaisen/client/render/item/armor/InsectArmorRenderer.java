package radon.jujutsu_kaisen.client.render.item.armor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.item.armor.InsectArmorItem;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

public class InsectArmorRenderer extends GeoArmorRenderer<InsectArmorItem> implements IFirstPersonArmor {
    private static final float FLIGHT_SPEED = 2.2F;
    private static final float FLIGHT_SPREAD = 1.15F;
    private static final float IDLE_SPEED = 0.18F;
    private static final float IDLE_SPREAD = 0.12F;

    @Nullable
    private HumanoidArm arm;

    public InsectArmorRenderer() {
        super(new DefaultedItemGeoModel<>(new ResourceLocation(JujutsuKaisen.MOD_ID, "armor/insect_armor")));
    }

    @Override
    public void setRenderArm(@Nullable HumanoidArm arm) {
        this.arm = arm;
    }

    @Override
    protected void applyBoneVisibilityBySlot(EquipmentSlot currentSlot) {
        if (this.arm == null) {
            super.applyBoneVisibilityBySlot(currentSlot);
            return;
        }
        this.setAllVisible(false);
        this.setBoneVisible(this.arm == HumanoidArm.RIGHT ? this.rightArm : this.leftArm, true);
    }

    @Override
    public void renderRecursively(PoseStack poseStack, InsectArmorItem animatable, GeoBone bone, RenderType renderType,
                                  MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender, float partialTick,
                                  int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        this.flap(bone, partialTick);

        super.renderRecursively(poseStack, animatable, bone, renderType, bufferSource, buffer, isReRender, partialTick,
                packedLight, packedOverlay, red, green, blue, alpha);
    }

    private void flap(GeoBone bone, float partialTick) {
        String name = bone.getName();

        if (!name.startsWith("insectWing")) return;

        boolean right = name.endsWith("Right");
        boolean upper = name.contains("Upper");

        boolean flying = this.currentEntity instanceof LivingEntity living
                && (living.isFallFlying() || living.getDeltaMovement().y > 0.0D || !living.onGround());

        float speed = flying ? FLIGHT_SPEED : IDLE_SPEED;
        float spread = flying ? FLIGHT_SPREAD : IDLE_SPREAD;

        float time = this.currentEntity == null ? 0.0F : this.currentEntity.tickCount + partialTick;

        float wave = Mth.sin(time * speed + (upper ? 0.0F : 0.6F));

        float angle = wave * spread + (upper ? spread * 0.35F : -spread * 0.35F);

        bone.setRotZ(right ? -angle : angle);
    }
}
