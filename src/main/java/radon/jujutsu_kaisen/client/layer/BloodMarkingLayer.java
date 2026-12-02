package radon.jujutsu_kaisen.client.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.blood.BloodMarkings;
import radon.jujutsu_kaisen.capability.data.sorcerer.CursedTechnique;
import radon.jujutsu_kaisen.client.visual.ClientVisualHandler;

import java.util.HashMap;
import java.util.Map;

public class BloodMarkingLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
    private static final Map<String, ResourceLocation> CACHE = new HashMap<>();

    private static final String HARDENING = "marking_hardening";

    public BloodMarkingLayer(RenderLayerParent<T, M> pRenderer) {
        super(pRenderer);
    }

    private static ResourceLocation texture(String name) {
        return CACHE.computeIfAbsent(name, key ->
                new ResourceLocation(JujutsuKaisen.MOD_ID, String.format("textures/overlay/%s.png", key)));
    }

    @Override
    public void render(@NotNull PoseStack pMatrixStack, @NotNull MultiBufferSource pBuffer, int pPackedLight, @NotNull T pLivingEntity,
                       float pLimbSwing, float pLimbSwingAmount, float pPartialTicks, float pAgeInTicks, float pNetHeadYaw, float pHeadPitch) {
        if (pLivingEntity.isInvisible()) return;

        ClientVisualHandler.ClientData data = ClientVisualHandler.get(pLivingEntity);

        if (data == null) return;
        if (data.techniques == null || !data.techniques.contains(CursedTechnique.BLOOD_MANIPULATION)) return;

        boolean stacked = data.toggled.contains(JJKAbilities.FLOWING_RED_SCALE_STACK.get());
        boolean scaled = stacked || data.toggled.contains(JJKAbilities.FLOWING_RED_SCALE.get());

        String name = BloodMarkings.name(pLivingEntity, scaled, stacked);

        this.overlay(pMatrixStack, pBuffer, name, scaled ? LightTexture.FULL_BRIGHT : pPackedLight);

        if (data.toggled.contains(JJKAbilities.BLOOD_HARDENING.get())) {
            this.overlay(pMatrixStack, pBuffer, HARDENING, LightTexture.FULL_BRIGHT);
        }
    }

    private void overlay(PoseStack poseStack, MultiBufferSource buffer, String name, int light) {
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(texture(name)));

        this.getParentModel().renderToBuffer(poseStack, consumer, light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
    }
}
