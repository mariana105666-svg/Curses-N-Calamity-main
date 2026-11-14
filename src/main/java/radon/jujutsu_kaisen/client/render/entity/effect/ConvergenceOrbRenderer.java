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
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.client.JJKRenderTypes;
import radon.jujutsu_kaisen.client.render.liquid.LiquidMetalMesh;
import radon.jujutsu_kaisen.entity.effect.ConvergenceOrbEntity;

public class ConvergenceOrbRenderer extends EntityRenderer<ConvergenceOrbEntity> {
    private static final int BANDS = 14;
    private static final int SLICES = 20;
    private static final float TILING = 2.0F;

    private static final int FORM_TIME = 6;

    private static final int RING_AT = 12;
    private static final int MAJOR = 64;
    private static final int MINOR = 8;
    private static final float TUBE = 0.085F;
    private static final float LABEL = 0.03F;
    private static final int INK = 0xFFE8304A;

    private static final float RED = 0.62F;
    private static final float GREEN = 0.05F;
    private static final float BLUE = 0.09F;

    private static final ResourceLocation TEXTURE = new ResourceLocation(JujutsuKaisen.MOD_ID, "textures/effect/liquid_metal_smooth.png");

    public ConvergenceOrbRenderer(EntityRendererProvider.Context pContext) {
        super(pContext);
    }

    @Override
    public void render(@NotNull ConvergenceOrbEntity pEntity, float pEntityYaw, float pPartialTick,
                       @NotNull PoseStack pPoseStack, @NotNull MultiBufferSource pBuffer, int pPackedLight) {
        float age = pEntity.getTime() + pPartialTick;

        float grow = Mth.clamp(age / FORM_TIME, 0.0F, 1.0F);

        if (grow <= 0.01F) return;

        boolean loose = !pEntity.isCarried() && !pEntity.isAnchored();

        if (loose && pEntity.getTotal() >= RING_AT) {
            if (pEntity.getRank() == 0) this.ring(pEntity, pPartialTick, pPoseStack, pBuffer, grow);
            return;
        }

        float radius = ConvergenceOrbEntity.SIZE * (1.0F - (1.0F - grow) * (1.0F - grow));

        float pulse = 1.0F + Mth.sin(age * 0.18F) * 0.06F;

        float time = age * 0.05F;

        Vector3f centre = new Vector3f();

        pPoseStack.pushPose();

        VertexConsumer body = pBuffer.getBuffer(JJKRenderTypes.liquidMetal(TEXTURE));

        LiquidMetalMesh.surface(body, pPoseStack.last(), sphere(radius * pulse), centre,
                TILING, -time * 0.35F, RED, GREEN, BLUE, 1.0F, pPackedLight);

        VertexConsumer glow = pBuffer.getBuffer(JJKRenderTypes.liquidMetalGlow(TEXTURE));

        LiquidMetalMesh.surface(glow, pPoseStack.last(), sphere(radius * pulse * 1.18F), centre,
                TILING, time * 0.22F, RED, GREEN * 0.5F, BLUE * 0.5F, 0.3F, LightTexture.FULL_BRIGHT);

        pPoseStack.popPose();
    }

    private void ring(ConvergenceOrbEntity entity, float partialTick, PoseStack poseStack, MultiBufferSource buffer, float grow) {
        net.minecraft.world.entity.LivingEntity owner = entity.getOrbOwner();

        if (owner == null) return;

        net.minecraft.world.phys.Vec3 at = new net.minecraft.world.phys.Vec3(
                Mth.lerp(partialTick, entity.xOld, entity.getX()),
                Mth.lerp(partialTick, entity.yOld, entity.getY()),
                Mth.lerp(partialTick, entity.zOld, entity.getZ()));

        net.minecraft.world.phys.Vec3 centre = new net.minecraft.world.phys.Vec3(
                Mth.lerp(partialTick, owner.xOld, owner.getX()),
                Mth.lerp(partialTick, owner.yOld, owner.getY()) + owner.getBbHeight() + ConvergenceOrbEntity.hover(),
                Mth.lerp(partialTick, owner.zOld, owner.getZ()));

        Vector3f local = new Vector3f((float) (centre.x - at.x), (float) (centre.y - at.y), (float) (centre.z - at.z));

        float spin = ConvergenceOrbEntity.spin(owner.level().getGameTime() + partialTick);

        float time = (entity.getTime() + partialTick) * 0.05F;

        poseStack.pushPose();

        VertexConsumer body = buffer.getBuffer(JJKRenderTypes.liquidMetal(TEXTURE));

        LiquidMetalMesh.surface(body, poseStack.last(), this.torus(local, spin, TUBE * grow), new Vector3f(),
                TILING, -time * 0.35F, RED, GREEN, BLUE, 1.0F, LightTexture.FULL_BRIGHT);

        VertexConsumer glow = buffer.getBuffer(JJKRenderTypes.liquidMetalGlow(TEXTURE));

        LiquidMetalMesh.surface(glow, poseStack.last(), this.torus(local, spin, TUBE * grow * 1.5F), new Vector3f(),
                TILING, time * 0.22F, RED, GREEN * 0.5F, BLUE * 0.5F, 0.3F, LightTexture.FULL_BRIGHT);

        poseStack.popPose();

        this.count(entity.getTotal(), local, poseStack, buffer);
    }

    private void count(int total, Vector3f local, PoseStack poseStack, MultiBufferSource buffer) {
        net.minecraft.client.gui.Font font = this.getFont();

        String text = String.valueOf(total);

        poseStack.pushPose();
        poseStack.translate(local.x, local.y + 0.45F, local.z);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        poseStack.scale(-LABEL, -LABEL, LABEL);

        font.drawInBatch(text, -font.width(text) / 2.0F, 0.0F, INK, false,
                poseStack.last().pose(), buffer, net.minecraft.client.gui.Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);

        poseStack.popPose();
    }

    private Vector3f[][] torus(Vector3f centre, float spin, float tube) {
        Vector3f[][] grid = new Vector3f[MAJOR][MINOR + 1];

        float orbit = (float) ConvergenceOrbEntity.orbit();

        for (int major = 0; major < MAJOR; major++) {
            float around = spin + (float) major / (MAJOR - 1) * Mth.TWO_PI;

            float cos = Mth.cos(around);
            float sin = Mth.sin(around);

            for (int minor = 0; minor <= MINOR; minor++) {
                float theta = (float) minor / MINOR * Mth.TWO_PI;

                float reach = orbit + Mth.cos(theta) * tube;

                grid[major][minor] = new Vector3f(centre.x + cos * reach,
                        centre.y + Mth.sin(theta) * tube,
                        centre.z + sin * reach);
            }
        }
        return grid;
    }

    private static Vector3f[][] sphere(float radius) {
        Vector3f[][] grid = new Vector3f[BANDS][SLICES + 1];

        for (int band = 0; band < BANDS; band++) {
            float phi = (float) band / (BANDS - 1) * (float) Math.PI;

            for (int slice = 0; slice <= SLICES; slice++) {
                float theta = (float) slice / SLICES * (float) Math.PI * 2.0F;

                float ring = Mth.sin(phi) * radius;
                float height = Mth.cos(phi) * radius;

                grid[band][slice] = new Vector3f(Mth.cos(theta) * ring, height, Mth.sin(theta) * ring);
            }
        }
        return grid;
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull ConvergenceOrbEntity pEntity) {
        return TEXTURE;
    }
}
