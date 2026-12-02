package radon.jujutsu_kaisen.client.render.entity.sorcerer;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.client.layer.JJKOverlayLayer;
import radon.jujutsu_kaisen.client.model.entity.JujutsuSorcererModel;
import radon.jujutsu_kaisen.entity.sorcerer.JujutsuSorcererEntity;

public class JujutsuSorcererRenderer extends HumanoidMobRenderer<JujutsuSorcererEntity, JujutsuSorcererModel> {
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[JujutsuSorcererEntity.VARIANTS];

    static {
        for (int i = 0; i < TEXTURES.length; i++) {
            TEXTURES[i] = new ResourceLocation(JujutsuKaisen.MOD_ID, String.format("textures/entity/jujutsu-variant-%d.png", i + 1));
        }
    }

    public JujutsuSorcererRenderer(EntityRendererProvider.Context pContext) {
        super(pContext, new JujutsuSorcererModel(pContext.bakeLayer(JujutsuSorcererModel.LAYER)), 0.5F);

        this.addLayer(new HumanoidArmorLayer<>(this, new HumanoidModel<>(pContext.bakeLayer(JujutsuSorcererModel.INNER_LAYER)),
                new HumanoidModel<>(pContext.bakeLayer(JujutsuSorcererModel.OUTER_LAYER)), pContext.getModelManager()));
        this.addLayer(new JJKOverlayLayer<>(this));
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull JujutsuSorcererEntity pEntity) {
        return TEXTURES[Math.floorMod(pEntity.getVariant(), TEXTURES.length)];
    }
}
