package radon.jujutsu_kaisen.client.render.entity.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import radon.jujutsu_kaisen.entity.effect.MiracleBlastEntity;

public class MiracleBlastRenderer extends EntityRenderer<MiracleBlastEntity> {
    private static final int RAYS = 70;
    private static final float RING_LIFT = 0.15F;

    public MiracleBlastRenderer(EntityRendererProvider.Context pContext) {
        super(pContext);
    }

    @Override
    public void render(@NotNull MiracleBlastEntity pEntity, float pEntityYaw, float pPartialTick, @NotNull PoseStack pPoseStack, @NotNull MultiBufferSource pBuffer, int pPackedLight) {
        float progress = pEntity.getProgress(pPartialTick);
        float burst = 1.0F - (1.0F - progress) * (1.0F - progress) * (1.0F - progress);
        float fade = 1.0F - Mth.clamp((progress - 0.45F) / 0.55F, 0.0F, 1.0F);

        float radius = MiracleBlastEntity.RADIUS * burst;

        pPoseStack.pushPose();
        pPoseStack.translate(0.0F, RING_LIFT, 0.0F);

        RedGlowRenderer.ring(pPoseStack, pBuffer, radius * 1.6F, fade);
        RedGlowRenderer.ring(pPoseStack, pBuffer, radius * 0.9F, fade);

        pPoseStack.popPose();

        pPoseStack.pushPose();
        pPoseStack.translate(0.0F, 2.0F, 0.0F);

        RedGlowRenderer.orb(pPoseStack, pBuffer, this.entityRenderDispatcher.cameraOrientation(), radius * 0.9F, fade);
        RedGlowRenderer.rays(pPoseStack, pBuffer, 1729L, Math.round(RAYS * fade), radius, radius * 0.18F,
                (pEntity.tickCount + pPartialTick) * 3.0F, Math.round(255 * fade));

        pPoseStack.popPose();
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull MiracleBlastEntity pEntity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
