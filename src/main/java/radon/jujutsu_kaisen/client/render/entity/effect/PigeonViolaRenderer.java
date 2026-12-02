package radon.jujutsu_kaisen.client.render.entity.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;
import radon.jujutsu_kaisen.entity.effect.PigeonViolaShotEntity;

import java.util.ArrayList;
import java.util.List;

public class PigeonViolaRenderer extends EntityRenderer<PigeonViolaShotEntity> {
    private static final float OUTER_WIDTH = 1.6F;
    private static final float CORE_WIDTH = 0.55F;
    private static final float HEAD_SIZE = 0.9F;
    private static final Vector3f WHITE = new Vector3f(1.0F, 1.0F, 1.0F);

    public PigeonViolaRenderer(EntityRendererProvider.Context pContext) {
        super(pContext);
    }

    @Override
    public void render(@NotNull PigeonViolaShotEntity pEntity, float pEntityYaw, float pPartialTick, @NotNull PoseStack pPoseStack, @NotNull MultiBufferSource pBuffer, int pPackedLight) {
        Vec3 origin = new Vec3(
                Mth.lerp(pPartialTick, pEntity.xo, pEntity.getX()),
                Mth.lerp(pPartialTick, pEntity.yo, pEntity.getY()),
                Mth.lerp(pPartialTick, pEntity.zo, pEntity.getZ()));

        List<Vec3> points = new ArrayList<>();

        for (Vec3 point : pEntity.getTrail()) {
            points.add(point.subtract(origin));
        }
        points.add(Vec3.ZERO);

        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(origin);

        Vector3f color = pEntity.getColor();
        Vector3f core = new Vector3f(color).lerp(WHITE, 0.55F);

        ColorGlowRenderer.ribbon(pPoseStack, pBuffer, points, camera, OUTER_WIDTH, color, 0.55F);
        ColorGlowRenderer.ribbon(pPoseStack, pBuffer, points, camera, CORE_WIDTH, core, 0.95F);

        float time = pEntity.tickCount + pPartialTick;

        ColorGlowRenderer.orb(pPoseStack, pBuffer, this.entityRenderDispatcher.cameraOrientation(), HEAD_SIZE, color, 1.0F);
        ColorGlowRenderer.star(pPoseStack, pBuffer, this.entityRenderDispatcher.cameraOrientation(), 2.2F, 0.18F, time * 12.0F, core, 0.9F);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull PigeonViolaShotEntity pEntity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
