package radon.jujutsu_kaisen.client.render.domain;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.entity.ThreefoldAfflictionEntity;
import radon.jujutsu_kaisen.entity.base.DomainExpansionEntity;

@Mod.EventBusSubscriber(modid = JujutsuKaisen.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class ThreefoldReflectionRenderer {
    private static final double SEARCH = 128.0D;
    private static final int SEGMENTS = 64;

    private static final float RED = 0x14 / 255.0F;
    private static final float GREEN = 0x2C / 255.0F;
    private static final float BLUE = 0x2E / 255.0F;

    private static final float GLAZE = 0.6F;
    private static final double LIFT = 0.02D;
    private static final double BLOCK_REACH = 0.75D;

    private static boolean covering;
    private static int coveredFloor;
    private static double coveredX;
    private static double coveredZ;
    private static double coveredRadius;

    public static boolean covers(BlockPos pos) {
        if (!covering || pos.getY() != coveredFloor - 1) return false;

        double dx = pos.getX() + 0.5D - coveredX;
        double dz = pos.getZ() + 0.5D - coveredZ;

        double limit = coveredRadius - BLOCK_REACH;

        return limit > 0.0D && dx * dx + dz * dz < limit * limit;
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            covering = false;
            return;
        }
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) return;

        Minecraft mc = Minecraft.getInstance();

        if (mc.level == null) return;

        Vec3 camera = event.getCamera().getPosition();

        for (ThreefoldAfflictionEntity domain : mc.level.getEntitiesOfClass(ThreefoldAfflictionEntity.class,
                AABB.ofSize(camera, SEARCH, SEARCH, SEARCH))) {
            float radius = domain.getFloorRadius();

            if (radius <= 0.0F) continue;

            double dx = camera.x - domain.getCenterX();
            double dz = camera.z - domain.getCenterZ();

            if (dx * dx + dz * dz > radius * radius) continue;
            if (camera.y < domain.getFloor()) continue;

            reflect(event, mc, domain, camera, radius);
            return;
        }
    }

    private static void reflect(RenderLevelStageEvent event, Minecraft mc, ThreefoldAfflictionEntity domain, Vec3 camera, float radius) {
        PoseStack poseStack = event.getPoseStack();
        Matrix4f matrix = poseStack.last().pose();

        double floor = domain.getFloor();
        double cx = domain.getCenterX();
        double cz = domain.getCenterZ();

        covering = true;
        coveredFloor = Mth.floor(floor);
        coveredX = cx;
        coveredZ = cz;
        coveredRadius = radius;

        RenderSystem.disableCull();

        RenderSystem.depthFunc(GL11.GL_ALWAYS);
        RenderSystem.depthMask(true);
        GL11.glDepthRange(1.0D, 1.0D);

        disc(matrix, camera, cx, floor, cz, radius, 1.0F);

        GL11.glDepthRange(0.0D, 1.0D);
        RenderSystem.depthFunc(GL11.GL_LEQUAL);

        mirror(event, mc, domain, camera, floor, cx, cz, radius);

        RenderSystem.disableCull();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthFunc(GL11.GL_ALWAYS);
        RenderSystem.depthMask(false);

        disc(matrix, camera, cx, floor, cz, radius, GLAZE);

        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        RenderSystem.colorMask(false, false, false, false);

        disc(matrix, camera, cx, floor + LIFT, cz, radius, 1.0F);

        RenderSystem.colorMask(true, true, true, true);
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.enableCull();
    }

    private static void mirror(RenderLevelStageEvent event, Minecraft mc, ThreefoldAfflictionEntity domain, Vec3 camera,
                               double floor, double cx, double cz, float radius) {
        PoseStack poseStack = event.getPoseStack();
        float partialTick = event.getPartialTick();

        EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
        MultiBufferSource.BufferSource buffer = mc.renderBuffers().bufferSource();

        AABB area = new AABB(cx - radius, floor - 1.0D, cz - radius, cx + radius, floor + radius * 2.0D, cz + radius);

        double plane = floor - camera.y;

        poseStack.pushPose();
        poseStack.translate(0.0D, plane, 0.0D);
        poseStack.scale(1.0F, -1.0F, 1.0F);
        poseStack.translate(0.0D, -plane, 0.0D);

        boolean hitboxes = dispatcher.shouldRenderHitBoxes();

        dispatcher.setRenderShadow(false);
        dispatcher.setRenderHitBoxes(false);

        GL11.glFrontFace(GL11.GL_CW);

        for (Entity entity : mc.level.getEntities((Entity) null, area)) {
            if (entity == domain || entity instanceof DomainExpansionEntity) continue;
            if (entity.isInvisible()) continue;

            double x = Mth.lerp(partialTick, entity.xOld, entity.getX());
            double y = Mth.lerp(partialTick, entity.yOld, entity.getY());
            double z = Mth.lerp(partialTick, entity.zOld, entity.getZ());

            if (y < floor - 0.5D) continue;

            double ex = x - cx;
            double ez = z - cz;

            if (ex * ex + ez * ez > radius * radius) continue;

            float yaw = Mth.lerp(partialTick, entity.yRotO, entity.getYRot());

            dispatcher.render(entity, x - camera.x, y - camera.y, z - camera.z, yaw, partialTick,
                    poseStack, buffer, dispatcher.getPackedLightCoords(entity, partialTick));
        }

        buffer.endBatch();

        GL11.glFrontFace(GL11.GL_CCW);

        dispatcher.setRenderShadow(mc.options.entityShadows().get());
        dispatcher.setRenderHitBoxes(hitboxes);

        poseStack.popPose();
    }

    private static void disc(Matrix4f matrix, Vec3 camera, double cx, double y, double cz, float radius, float alpha) {
        float x0 = (float) (cx - camera.x);
        float y0 = (float) (y - camera.y);
        float z0 = (float) (cz - camera.z);

        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        BufferBuilder builder = Tesselator.getInstance().getBuilder();

        builder.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        builder.vertex(matrix, x0, y0, z0).color(RED, GREEN, BLUE, alpha).endVertex();

        for (int segment = 0; segment <= SEGMENTS; segment++) {
            float angle = segment * Mth.TWO_PI / SEGMENTS;

            builder.vertex(matrix, x0 + Mth.cos(angle) * radius, y0, z0 + Mth.sin(angle) * radius)
                    .color(RED, GREEN, BLUE, alpha).endVertex();
        }

        BufferUploader.drawWithShader(builder.end());
    }
}
