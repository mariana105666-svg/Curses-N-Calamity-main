package radon.jujutsu_kaisen.client.render.entity.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;
import radon.jujutsu_kaisen.client.JJKRenderTypes;
import radon.jujutsu_kaisen.client.render.liquid.LiquidMetalMesh;
import radon.jujutsu_kaisen.entity.effect.TrueSphereEntity;

public class TrueSphereRenderer extends EntityRenderer<TrueSphereEntity> {
    private static final int BANDS = 22;
    private static final int SLICES = 34;
    private static final float TILING = 3.0F;

    private static final ResourceLocation TEXTURE = new ResourceLocation(radon.jujutsu_kaisen.JujutsuKaisen.MOD_ID, "textures/effect/liquid_metal_smooth.png");

    public TrueSphereRenderer(EntityRendererProvider.Context pContext) {
        super(pContext);
    }

    @Override
    public void render(@NotNull TrueSphereEntity pEntity, float pEntityYaw, float pPartialTick,
                       @NotNull PoseStack pPoseStack, @NotNull MultiBufferSource pBuffer, int pPackedLight) {
        float age = pEntity.getTime() + pPartialTick;

        float grow = Mth.clamp(age / TrueSphereEntity.FORM_TIME, 0.0F, 1.0F);

        if (grow <= 0.01F) return;

        float radius = TrueSphereEntity.RADIUS * (1.0F - (1.0F - grow) * (1.0F - grow));

        float time = age * 0.05F;

        Vector3f centre = new Vector3f();

        Vector3f[][] grid = sphere(radius, 1.0F);

        pPoseStack.pushPose();

        VertexConsumer body = pBuffer.getBuffer(JJKRenderTypes.liquidMetal(TEXTURE));

        LiquidMetalMesh.surface(body, pPoseStack.last(), grid, centre,
                TILING, -time * 0.25F, 0.74F, 0.76F, 0.79F, 1.0F, pPackedLight);

        Vector3f[][] halo = sphere(radius * 1.02F, 1.0F);

        VertexConsumer glow = pBuffer.getBuffer(JJKRenderTypes.liquidMetalGlow(TEXTURE));

        LiquidMetalMesh.surface(glow, pPoseStack.last(), halo, centre,
                TILING, time * 0.18F, 0.42F, 0.44F, 0.48F, 0.16F, LightTexture.FULL_BRIGHT);

        pPoseStack.popPose();
    }

    private static Vector3f[][] sphere(float radius, float scale) {
        Vector3f[][] grid = new Vector3f[BANDS][SLICES + 1];

        for (int band = 0; band < BANDS; band++) {
            float phi = (float) band / (BANDS - 1) * (float) Math.PI;

            for (int slice = 0; slice <= SLICES; slice++) {
                float theta = (float) slice / SLICES * (float) Math.PI * 2.0F;

                float current = radius * scale;

                float ring = Mth.sin(phi) * current;
                float height = Mth.cos(phi) * current;

                grid[band][slice] = new Vector3f(Mth.cos(theta) * ring, height, Mth.sin(theta) * ring);
            }
        }
        return grid;
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull TrueSphereEntity pEntity) {
        return TEXTURE;
    }
}
