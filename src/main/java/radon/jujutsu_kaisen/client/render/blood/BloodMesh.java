package radon.jujutsu_kaisen.client.render.blood;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.client.JJKRenderTypes;
import radon.jujutsu_kaisen.client.render.liquid.LiquidMetalMesh;

import java.util.List;

public class BloodMesh {
    public static final ResourceLocation TEXTURE = new ResourceLocation(JujutsuKaisen.MOD_ID, "textures/effect/liquid_metal_smooth.png");

    public static final float RED = 0.62F;
    public static final float GREEN = 0.05F;
    public static final float BLUE = 0.09F;
    private static final int BANDS = 16;
    private static final int SLICES = 22;
    private static final float TILING = 2.0F;

    public static Vector3f[][] ellipsoid(float x, float y, float z) {
        return ellipsoid(x, y, z, BANDS, SLICES);
    }

    public static Vector3f[][] cord(float x, float y, float z) {
        return ellipsoid(x, y, z, 5, 7);
    }

    public static Vector3f[][] ellipsoid(float x, float y, float z, int bands, int slices) {
        Vector3f[][] grid = new Vector3f[bands][slices + 1];

        for (int band = 0; band < bands; band++) {
            float phi = (float) band / (bands - 1) * (float) Math.PI;

            for (int slice = 0; slice <= slices; slice++) {
                float theta = (float) slice / slices * (float) Math.PI * 2.0F;

                float ring = Mth.sin(phi);
                float height = Mth.cos(phi);

                grid[band][slice] = new Vector3f(Mth.cos(theta) * ring * x, height * y, Mth.sin(theta) * ring * z);
            }
        }
        return grid;
    }

    public static void strand(PoseStack poseStack, MultiBufferSource buffer, List<Vector3f> points, float[] radii,
                              int sides, float scroll, float alpha, int light, boolean closed) {
        VertexConsumer body = buffer.getBuffer(JJKRenderTypes.liquidMetal(TEXTURE));

        LiquidMetalMesh.tube(body, poseStack.last(), points, radii, sides, closed, scroll, TILING,
                RED, GREEN, BLUE, alpha, light);
    }

    public static void strandGlow(PoseStack poseStack, MultiBufferSource buffer, List<Vector3f> points, float[] radii,
                                  int sides, float scroll, float alpha, boolean closed) {
        VertexConsumer halo = buffer.getBuffer(JJKRenderTypes.liquidMetalGlow(TEXTURE));

        LiquidMetalMesh.tube(halo, poseStack.last(), points, radii, sides, closed, scroll, TILING,
                RED, GREEN * 0.5F, BLUE * 0.5F, alpha, LightTexture.FULL_BRIGHT);
    }

    public static void draw(PoseStack poseStack, MultiBufferSource buffer, Vector3f[][] grid, float scroll, float alpha, int light) {
        VertexConsumer body = buffer.getBuffer(JJKRenderTypes.liquidMetal(TEXTURE));

        LiquidMetalMesh.surface(body, poseStack.last(), grid, new Vector3f(),
                TILING, scroll, RED, GREEN, BLUE, alpha, light);
    }

    public static void glow(PoseStack poseStack, MultiBufferSource buffer, Vector3f[][] grid, float scroll, float alpha) {
        VertexConsumer halo = buffer.getBuffer(JJKRenderTypes.liquidMetalGlow(TEXTURE));

        LiquidMetalMesh.surface(halo, poseStack.last(), grid, new Vector3f(),
                TILING, scroll, RED, GREEN * 0.5F, BLUE * 0.5F, alpha, LightTexture.FULL_BRIGHT);
    }
}
