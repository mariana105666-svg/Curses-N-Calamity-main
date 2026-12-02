package radon.jujutsu_kaisen.client.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.ability.construction.MetalSpears;
import radon.jujutsu_kaisen.client.JJKRenderTypes;
import radon.jujutsu_kaisen.client.LiquidMetalChargeHandler;
import radon.jujutsu_kaisen.client.render.entity.projectile.LiquidMetalSpearRenderer;
import radon.jujutsu_kaisen.client.render.liquid.LiquidMetalMesh;
import radon.jujutsu_kaisen.client.render.liquid.LiquidMetalShapes;
import radon.jujutsu_kaisen.client.visual.ClientVisualHandler;
import radon.jujutsu_kaisen.entity.projectile.LiquidMetalSpearProjectile;

import java.util.ArrayList;
import java.util.List;

public class LiquidMetalLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(JujutsuKaisen.MOD_ID, "textures/effect/liquid_metal.png");

    private static final int SEGMENTS = 28;
    private static final int SIDES = 7;
    private static final int PATH_SAMPLES = 40;
    private static final float RADIUS = LiquidMetalShapes.RING_RADIUS;
    private static final float HEIGHT = LiquidMetalShapes.RING_HEIGHT;
    private static final float THICKNESS = 0.055F;
    private static final float WOBBLE = 0.05F;
    private static final float SPIN = 1.6F;
    private static final float RETRACT = 0.55F;
    private static final float RECALL_WIDTH = 0.38F;
    private static final float ARRIVE = 0.45F;
    private static final float LIFT_IN = 0.7F;
    private static final int PANEL_ROWS = 17;
    private static final int PANEL_COLUMNS = 13;
    private static final int FEEDERS = 3;
    private static final float PANEL_DISTANCE = 1.25F;
    private static final float PANEL_SPREAD = 0.82F;
    private static final float PANEL_PITCH = 1.15F;
    private static final float PIVOT = 1.15F;
    private static final float LIFT_UP = 0.8F;
    private static final int BOARD_RINGS = 42;
    private static final int BOARD_SIDES = 22;
    private static final float BOARD_LENGTH = 2.3F;
    private static final float BOARD_WIDTH = 0.62F;
    private static final float BOARD_THICK = 0.30F;
    private static final float BOARD_DROP = -0.26F;
    private static final float BOARD_SHIFT = 0.16F;
    private static final float BOARD_NOSE = 0.52F;
    private static final float BOARD_RIM = 0.62F;
    private static final float BOARD_CURL = 0.1F;
    private static final float SURF_STRETCH = 1.24F;
    private static final float SURF_NARROW = 0.78F;
    private static final float SURF_FLATTEN = 0.92F;
    private static final float SURF_POINT = 1.7F;
    private static final float SURF_CHURN = 1.0F;
    private static final float SURF_BROAD = 0.38F;
    private static final float SURF_FINGER = 0.55F;

    public LiquidMetalLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    @Override
    public void render(@NotNull PoseStack pPoseStack, @NotNull MultiBufferSource pBuffer, int pPackedLight, @NotNull T pLivingEntity,
                       float pLimbSwing, float pLimbSwingAmount, float pPartialTick, float pAgeInTicks, float pNetHeadYaw, float pHeadPitch) {
        ClientVisualHandler.ClientData data = ClientVisualHandler.get(pLivingEntity);

        if (data == null) return;
        if (!data.toggled.contains(JJKAbilities.LIQUID_METAL.get())) return;

        boolean fired = LiquidMetalChargeHandler.isFired(pLivingEntity.getUUID());

        boolean recalling = LiquidMetalChargeHandler.isReturning(pLivingEntity.getUUID());

        float recall = LiquidMetalChargeHandler.returning(pLivingEntity.getUUID(), pPartialTick);

        float charge = recalling ? 0.0F : LiquidMetalChargeHandler.progress(pLivingEntity.getUUID(), pPartialTick);

        float time = (pLivingEntity.tickCount + pPartialTick) * 0.05F;
        float bodyYaw = Mth.rotLerp(pPartialTick, pLivingEntity.yBodyRotO, pLivingEntity.yBodyRot);

        pPoseStack.pushPose();

        pPoseStack.translate(0.0F, 1.501F, 0.0F);
        pPoseStack.scale(-1.0F, -1.0F, 1.0F);
        pPoseStack.mulPose(Axis.YP.rotationDegrees(bodyYaw - 180.0F));

        float raised = LiquidMetalChargeHandler.shield(pLivingEntity.getUUID(), pPartialTick);

        boolean raising = LiquidMetalChargeHandler.isRaising(pLivingEntity.getUUID());

        float scale;

        if (raising) {
            scale = 1.0F - raised;
        } else if (fired) {
            scale = 0.0F;
        } else if (recalling) {
            scale = filled(recall);
        } else {
            scale = 1.0F - charge;
        }

        if (scale > 0.02F) {
            pPoseStack.pushPose();
            pPoseStack.mulPose(Axis.YP.rotationDegrees(time * SPIN * 20.0F));

            ring(pPoseStack, pBuffer, time, scale, pPackedLight);

            pPoseStack.popPose();
        }

        if (raised > 0.0F) {
            shield(pPoseStack, pBuffer, pLivingEntity, raised, time, pPartialTick, pPackedLight);
        }

        if (data.toggled.contains(JJKAbilities.METAL_SURF.get())) {
            board(pPoseStack, pBuffer, pLivingEntity, bodyYaw, time, pPartialTick, pPackedLight);
        }

        if (recalling) {
            recall(pPoseStack, pBuffer, pLivingEntity, recall, time, pPartialTick, pPackedLight);
        } else if (!fired && !raising && raised <= 0.0F && charge > 0.0F) {
            spears(pPoseStack, pBuffer, pLivingEntity, bodyYaw, charge, time, pPartialTick, pPackedLight);
        }
        pPoseStack.popPose();
    }

    private static void ring(PoseStack poseStack, MultiBufferSource buffer, float time, float scale, int light) {
        List<Vector3f> points = LiquidMetalShapes.ring(RADIUS, HEIGHT, SEGMENTS, time, WOBBLE * scale);

        float[] radii = LiquidMetalShapes.thickness(SEGMENTS, THICKNESS * scale, time, THICKNESS * 0.35F * scale);

        VertexConsumer body = buffer.getBuffer(JJKRenderTypes.liquidMetal(TEXTURE));

        LiquidMetalMesh.tube(body, poseStack.last(), points, radii, SIDES, true,
                -time * 0.6F, 1.1F, 0.74F, 0.76F, 0.79F, 1.0F, light);

        float[] outer = LiquidMetalShapes.thickness(SEGMENTS, THICKNESS * 1.45F * scale, time, THICKNESS * 0.2F * scale);

        VertexConsumer glow = buffer.getBuffer(JJKRenderTypes.liquidMetalGlow(TEXTURE));

        LiquidMetalMesh.tube(glow, poseStack.last(), points, outer, SIDES, true,
                time * 0.35F, 0.7F, 0.42F, 0.44F, 0.48F, 0.22F, light);
    }

    private static void spears(PoseStack poseStack, MultiBufferSource buffer, LivingEntity entity,
                               float bodyYaw, float charge, float time, float partialTick, int light) {
        Vec3 look = entity.getViewVector(partialTick);

        Vec3 eye = new Vec3(0.0D, entity.getEyeHeight(), 0.0D);

        Vec3 aim = eye.add(look.scale(MetalSpears.RANGE * 0.35D));

        boolean ready = charge >= 1.0F;

        float pulse = ready ? 1.0F + Mth.sin(time * 12.0F) * 0.12F : 1.0F;

        List<List<Vector3f>> meshes = new ArrayList<>(MetalSpears.OFFSETS.length);
        List<float[]> widths = new ArrayList<>(MetalSpears.OFFSETS.length);

        for (Vec3 offset : MetalSpears.OFFSETS) {
            Vec3 local = MetalSpears.rotate(offset, bodyYaw).add(eye);

            Vec3 heading = aim.subtract(local);

            if (heading.lengthSqr() < 1.0E-6D) heading = look;

            heading = heading.normalize();

            Vector3f forward = new Vector3f((float) heading.x, (float) heading.y, (float) heading.z);
            Vector3f centre = new Vector3f((float) local.x, (float) local.y, (float) local.z);

            Vector3f base = new Vector3f(forward).mul(-LiquidMetalSpearProjectile.LENGTH * 0.5F).add(centre);
            Vector3f tip = new Vector3f(forward).mul(LiquidMetalSpearProjectile.LENGTH * 0.5F).add(centre);

            float angle = (float) Math.atan2(local.z, local.x);

            Vector3f source = new Vector3f(Mth.cos(angle) * RADIUS, HEIGHT, Mth.sin(angle) * RADIUS);

            List<Vector3f> anchors = new ArrayList<>(4);

            anchors.add(source);
            anchors.add(new Vector3f(source).lerp(base, 0.5F).add(0.0F, 0.15F, 0.0F));
            anchors.add(base);
            anchors.add(tip);

            List<Vector3f> path = LiquidMetalShapes.curve(anchors, PATH_SAMPLES);

            float span = LiquidMetalSpearProjectile.LENGTH / total(path);

            float reach = 1.0F - (1.0F - charge) * (1.0F - charge);

            float head = Mth.lerp(reach, 0.10F, 1.0F);
            float tail = charge <= RETRACT ? 0.0F : Mth.lerp((charge - RETRACT) / (1.0F - RETRACT), 0.0F, 1.0F - span);

            meshes.add(LiquidMetalShapes.window(path, tail, head, LiquidMetalSpearRenderer.SEGMENTS));

            widths.add(LiquidMetalShapes.taper(LiquidMetalSpearRenderer.SEGMENTS,
                    LiquidMetalSpearRenderer.BASE * Mth.lerp(charge, 0.55F, 1.0F) * pulse,
                    Mth.lerp(charge * charge, LiquidMetalSpearRenderer.BASE * 0.5F, LiquidMetalSpearRenderer.TIP)));
        }

        VertexConsumer body = buffer.getBuffer(JJKRenderTypes.liquidMetal(TEXTURE));

        float tint = ready ? 0.95F : 0.74F;

        for (int i = 0; i < meshes.size(); i++) {
            LiquidMetalMesh.tube(body, poseStack.last(), meshes.get(i), widths.get(i), LiquidMetalSpearRenderer.SIDES, false,
                    -time * 1.2F, 1.4F, tint, tint + 0.02F, tint + 0.05F, 1.0F, light);
        }

        VertexConsumer glow = buffer.getBuffer(JJKRenderTypes.liquidMetalGlow(TEXTURE));

        for (int i = 0; i < meshes.size(); i++) {
            float[] radii = widths.get(i);

            float[] outer = new float[radii.length];

            for (int j = 0; j < radii.length; j++) {
                outer[j] = radii[j] * 1.5F;
            }
            LiquidMetalMesh.tube(glow, poseStack.last(), meshes.get(i), outer, LiquidMetalSpearRenderer.SIDES, false,
                    time * 0.5F, 0.9F, 0.42F, 0.44F, 0.48F, ready ? 0.55F : 0.24F, light);
        }
    }

    private static void recall(PoseStack poseStack, MultiBufferSource buffer, LivingEntity entity,
                               float progress, float time, float partialTick, int light) {
        List<Vec3> sources = LiquidMetalChargeHandler.sources(entity.getUUID());

        if (sources.isEmpty()) return;

        float head = Math.max(0.0F, 1.0F - progress / ARRIVE);

        float tail = progress < ARRIVE
                ? Math.min(1.0F, head + RECALL_WIDTH)
                : RECALL_WIDTH * (1.0F - filled(progress));

        if (tail - head < 1.0E-3F) return;

        double ox = Mth.lerp(partialTick, entity.xo, entity.getX());
        double oy = Mth.lerp(partialTick, entity.yo, entity.getY());
        double oz = Mth.lerp(partialTick, entity.zo, entity.getZ());

        List<List<Vector3f>> meshes = new ArrayList<>(sources.size());

        for (int slot = 0; slot < sources.size(); slot++) {
            Vec3 world = sources.get(slot);

            Vector3f far = new Vector3f((float) (world.x - ox), (float) (world.y - oy), (float) (world.z - oz));

            Vector3f inward = new Vector3f(-far.x, 0.0F, -far.z);

            if (inward.lengthSquared() > 1.0E-4F) {
                inward.normalize().mul(LIFT_IN);

                far.add(inward);
            }
            far.y = Math.max(far.y + LIFT_UP, HEIGHT * 0.5F);

            float angle = (float) Math.atan2(far.z, far.x) + (slot - (sources.size() - 1) * 0.5F) * 0.5F;

            Vector3f source = new Vector3f(Mth.cos(angle) * RADIUS, HEIGHT, Mth.sin(angle) * RADIUS);

            Vector3f mid = new Vector3f(source).lerp(far, 0.5F);

            mid.y = Math.max(mid.y, HEIGHT) + Math.max(0.5F, source.distance(far) * 0.18F);

            List<Vector3f> anchors = new ArrayList<>(3);

            anchors.add(source);
            anchors.add(mid);
            anchors.add(far);

            List<Vector3f> path = LiquidMetalShapes.curve(anchors, PATH_SAMPLES);

            meshes.add(LiquidMetalShapes.window(path, head, tail, LiquidMetalSpearRenderer.SEGMENTS));
        }

        float[] radii = LiquidMetalShapes.taper(LiquidMetalSpearRenderer.SEGMENTS,
                THICKNESS * 1.1F, THICKNESS * 0.2F);

        VertexConsumer body = buffer.getBuffer(JJKRenderTypes.liquidMetal(TEXTURE));

        for (List<Vector3f> mesh : meshes) {
            LiquidMetalMesh.tube(body, poseStack.last(), mesh, radii, LiquidMetalSpearRenderer.SIDES, false,
                    -time * 1.6F, 1.2F, 0.74F, 0.76F, 0.79F, 1.0F, light);
        }

        float[] outer = new float[radii.length];

        for (int i = 0; i < radii.length; i++) {
            outer[i] = radii[i] * 1.5F;
        }

        VertexConsumer glow = buffer.getBuffer(JJKRenderTypes.liquidMetalGlow(TEXTURE));

        for (List<Vector3f> mesh : meshes) {
            LiquidMetalMesh.tube(glow, poseStack.last(), mesh, outer, LiquidMetalSpearRenderer.SIDES, false,
                    time * 0.6F, 0.8F, 0.42F, 0.44F, 0.48F, 0.24F, light);
        }
    }

    private static void shield(PoseStack poseStack, MultiBufferSource buffer, LivingEntity entity,
                               float progress, float time, float partialTick, int light) {
        float yaw = Mth.rotLerp(partialTick, entity.yHeadRotO, entity.yHeadRot) * ((float) Math.PI / 180.0F);

        Vector3f forward = new Vector3f(-Mth.sin(yaw), 0.0F, Mth.cos(yaw));
        Vector3f side = new Vector3f(-forward.z, 0.0F, forward.x);

        Vector3f centre = new Vector3f(0.0F, PIVOT, 0.0F);

        float open = 1.0F - (1.0F - progress) * (1.0F - progress);

        Vector3f[][] grid = new Vector3f[PANEL_ROWS][PANEL_COLUMNS];

        for (int row = 0; row < PANEL_ROWS; row++) {
            float t = (float) row / (PANEL_ROWS - 1);

            float phi = Mth.lerp(t, -PANEL_PITCH, PANEL_PITCH) * open;
            float width = (float) Math.pow(Math.max(0.0F, Mth.sin(t * (float) Math.PI)), 0.38D);

            for (int column = 0; column < PANEL_COLUMNS; column++) {
                float across = Mth.lerp((float) column / (PANEL_COLUMNS - 1), -1.0F, 1.0F);

                float angle = across * PANEL_SPREAD * width * open;

                float ripple = 1.0F + Mth.sin(t * 7.0F + angle * 4.0F + time * 2.2F) * 0.022F;

                float radius = PANEL_DISTANCE * ripple;

                float flat = Mth.cos(phi) * radius;

                grid[row][column] = new Vector3f(
                        centre.x + forward.x * Mth.cos(angle) * flat + side.x * Mth.sin(angle) * flat,
                        centre.y + Mth.sin(phi) * radius,
                        centre.z + forward.z * Mth.cos(angle) * flat + side.z * Mth.sin(angle) * flat);
            }
        }

        VertexConsumer body = buffer.getBuffer(JJKRenderTypes.liquidMetal(TEXTURE));

        LiquidMetalMesh.surface(body, poseStack.last(), grid, centre, 1.0F, -time * 0.35F, 0.74F, 0.76F, 0.79F, 1.0F, light);

        List<Vector3f> rim = new ArrayList<>(PANEL_ROWS * 2);

        for (int row = 0; row < PANEL_ROWS; row++) {
            rim.add(new Vector3f(grid[row][0]));
        }
        for (int row = PANEL_ROWS - 1; row >= 0; row--) {
            rim.add(new Vector3f(grid[row][PANEL_COLUMNS - 1]));
        }

        float[] edge = new float[rim.size()];

        for (int i = 0; i < edge.length; i++) {
            edge[i] = THICKNESS * 0.9F * Mth.lerp(progress, 0.5F, 1.0F);
        }

        LiquidMetalMesh.tube(body, poseStack.last(), rim, edge, SIDES, true,
                -time * 0.9F, 1.1F, 0.80F, 0.82F, 0.85F, 1.0F, light);

        List<List<Vector3f>> feeders = new ArrayList<>(FEEDERS);

        if (progress < 1.0F) {
            for (int feeder = 0; feeder < FEEDERS; feeder++) {
                int row = Math.round((float) (feeder + 1) / (FEEDERS + 1) * (PANEL_ROWS - 1));

                Vector3f target = new Vector3f(grid[row][0]);

                float anchor = (float) Math.atan2(target.z, target.x);

                Vector3f source = new Vector3f(Mth.cos(anchor) * RADIUS, HEIGHT, Mth.sin(anchor) * RADIUS);

                List<Vector3f> anchors = new ArrayList<>(3);

                anchors.add(source);
                anchors.add(new Vector3f(source).lerp(target, 0.5F).add(0.0F, 0.2F, 0.0F));
                anchors.add(target);

                List<Vector3f> path = LiquidMetalShapes.curve(anchors, PATH_SAMPLES);

                float head = Mth.lerp(open, 0.15F, 1.0F);
                float tail = progress <= RETRACT ? 0.0F : Mth.lerp((progress - RETRACT) / (1.0F - RETRACT), 0.0F, 1.0F);

                if (head - tail < 1.0E-3F) continue;

                feeders.add(LiquidMetalShapes.window(path, tail, head, 10));
            }
        }

        float[] strand = new float[10];

        for (int i = 0; i < strand.length; i++) {
            strand[i] = THICKNESS * 0.7F;
        }

        for (List<Vector3f> feed : feeders) {
            LiquidMetalMesh.tube(body, poseStack.last(), feed, strand, SIDES, false,
                    -time * 1.4F, 1.3F, 0.74F, 0.76F, 0.79F, 1.0F, light);
        }

        VertexConsumer glow = buffer.getBuffer(JJKRenderTypes.liquidMetalGlow(TEXTURE));

        float[] halo = new float[rim.size()];

        for (int i = 0; i < halo.length; i++) {
            halo[i] = edge[i] * 1.6F;
        }

        LiquidMetalMesh.tube(glow, poseStack.last(), rim, halo, SIDES, true,
                time * 0.5F, 0.9F, 0.46F, 0.48F, 0.52F, 0.30F, light);
    }

    private static void board(PoseStack poseStack, MultiBufferSource buffer, LivingEntity entity,
                              float bodyYaw, float time, float partialTick, int light) {
        float yaw = bodyYaw * ((float) Math.PI / 180.0F);

        Vector3f flat = new Vector3f(-Mth.sin(yaw), 0.0F, Mth.cos(yaw));
        Vector3f right = new Vector3f(flat.z, 0.0F, -flat.x);

        float pitch = Mth.clamp((float) entity.getDeltaMovement().y * 1.2F, -0.32F, 0.32F);

        Vector3f heading = new Vector3f(flat).mul(Mth.cos(pitch)).add(0.0F, Mth.sin(pitch), 0.0F).normalize();
        Vector3f lift = new Vector3f(heading).cross(right).normalize();

        Vector3f centre = new Vector3f(0.0F, BOARD_DROP, 0.0F);

        float surged = LiquidMetalChargeHandler.surge(entity.getUUID(), partialTick);
        float flow = LiquidMetalChargeHandler.flow(entity.getUUID(), partialTick);

        float speed = Math.abs(surged);
        float way = surged < 0.0F ? -1.0F : 1.0F;

        float span = BOARD_LENGTH * Mth.lerp(speed, 1.0F, SURF_STRETCH);
        float half = span * 0.5F;
        float lead = (span - BOARD_LENGTH) * 0.5F;

        float point = Math.min(half, BOARD_NOSE * Mth.lerp(speed, 1.0F, SURF_POINT));
        float tail = Math.min(half, BOARD_NOSE);

        float narrow = Mth.lerp(speed, 1.0F, SURF_NARROW);
        float flatten = Mth.lerp(speed, 1.0F, SURF_FLATTEN);
        float churned = Mth.lerp(speed, 1.0F, SURF_CHURN);
        float seed = entity.getId() * 0.37F;
        float phase = flow * ((float) Math.PI * 2.0F);

        Vector3f[][] grid = new Vector3f[BOARD_RINGS][BOARD_SIDES + 1];
        Vector3f[][] halo = new Vector3f[BOARD_RINGS][BOARD_SIDES + 1];

        for (int ring = 0; ring < BOARD_RINGS; ring++) {
            float even = (float) ring / (BOARD_RINGS - 1);

            float t = (float) (0.5D - Math.cos(even * Math.PI) * 0.5D);

            float tw = way > 0.0F ? t : 1.0F - t;

            float axis = (t - 0.5F) * span;
            float along = axis + BOARD_SHIFT + lead * way;

            float reach = Math.abs(axis);

            boolean ahead = axis * way >= 0.0F;

            float nose = ahead ? point : tail;
            float straight = Math.max(0.0F, half - nose);
            float run = half - straight;

            float taper = reach <= straight || run <= 1.0E-5F ? 0.0F : Mth.clamp((reach - straight) / run, 0.0F, 1.0F);

            float round = (float) Math.sqrt(Math.max(0.0D, 1.0D - taper * taper));

            float wide = ahead ? Mth.lerp(speed, round, 1.0F - SURF_BROAD * (float) Math.pow(taper, 2.2D)) : round;
            float thin = ahead ? Mth.lerp(speed, round, (float) Math.pow(1.0F - taper, 0.26D)) : round;

            float settle = Mth.lerp(speed, 1.0F, 0.45F);

            float sway = (Mth.sin(t * 2.1F - time * 1.6F) * 0.03F + Mth.sin(t * 4.7F + time * 1.1F) * 0.02F)
                    * Mth.lerp(speed, 1.0F, 0.15F);
            float bob = (Mth.sin(t * 2.6F - time * 2.1F) * 0.025F + Mth.sin(t * 5.3F + time * 1.4F) * 0.015F) * settle;

            float curl = BOARD_CURL * t * t * t;

            Vector3f spine = new Vector3f(heading).mul(along)
                    .add(new Vector3f(right).mul(sway))
                    .add(new Vector3f(lift).mul(bob + curl))
                    .add(centre);

            Vector3f shell = new Vector3f(heading).mul(Math.signum(axis) * 0.035F * (1.0F - wide)).add(spine);

            for (int side = 0; side <= BOARD_SIDES; side++) {
                float angle = (side % BOARD_SIDES) * ((float) Math.PI * 2.0F / BOARD_SIDES);

                float cos = Mth.cos(angle);
                float sin = Mth.sin(angle);

                float across = Math.signum(cos) * (float) Math.pow(Math.abs(cos), BOARD_RIM);
                float upward = Math.signum(sin) * (float) Math.pow(Math.abs(sin), BOARD_RIM);

                float churn = (Mth.sin(t * 5.1F + angle * 2.0F - time * 2.3F) * 0.08F
                        + Mth.sin(t * 8.7F - angle * 3.0F + time * 1.7F) * 0.055F
                        + Mth.sin(t * 3.3F + angle * 5.0F + time * 3.1F) * 0.04F
                        + Mth.sin(t * 13.0F + angle * 1.0F - time * 1.3F) * 0.025F) * churned;

                float swell = 1.0F + churn;

                float halfWidth = BOARD_WIDTH * wide * swell * narrow;
                float halfThick = BOARD_THICK * thin * swell * flatten;

                float reaching = Mth.clamp((tw - 0.3F) * 1.7F, 0.0F, 1.0F);

                float lunge = way * speed * (Mth.sin(tw * 4.3F - phase * 2.0F + seed) * 0.09F
                        + reaching * wide * Mth.sin(tw * 5.9F + across * 2.1F - phase * 3.0F) * 0.10F
                        + reaching * thin * Mth.sin(tw * 7.3F + angle * 2.0F - phase * 4.0F) * 0.05F);

                Vector3f surge = new Vector3f(heading).mul(lunge + (ahead
                        ? way * taper * speed * SURF_FINGER * (0.55F + 0.45F * fingers(across, phase, seed))
                        : 0.0F));

                grid[ring][side] = new Vector3f(spine)
                        .add(surge)
                        .add(new Vector3f(right).mul(halfWidth * across))
                        .add(new Vector3f(lift).mul(halfThick * upward));

                halo[ring][side] = new Vector3f(shell)
                        .add(surge)
                        .add(new Vector3f(right).mul((halfWidth + 0.035F * wide) * across))
                        .add(new Vector3f(lift).mul((halfThick + 0.03F * thin) * upward));
            }
        }

        VertexConsumer body = buffer.getBuffer(JJKRenderTypes.liquidMetal(TEXTURE));

        LiquidMetalMesh.blob(body, poseStack.last(), grid, 1.3F, -flow,
                0.74F, 0.76F, 0.79F, 1.0F, light);

        VertexConsumer glow = buffer.getBuffer(JJKRenderTypes.liquidMetalGlow(TEXTURE));

        LiquidMetalMesh.blob(glow, poseStack.last(), halo, 1.0F, flow * 0.4F,
                0.42F, 0.44F, 0.48F, Mth.lerp(speed, 0.16F, 0.24F), light);
    }

    private static float fingers(float across, float phase, float seed) {
        return Mth.sin(across * 3.7F - phase + seed) * 0.5F
                + Mth.sin(across * 7.1F - phase * 2.0F + seed * 1.7F) * 0.3F
                + Mth.sin(across * 11.3F - phase * 3.0F + seed * 0.6F) * 0.2F;
    }

    private static float length(List<Vector3f> path) {
        return total(path);
    }

    private static float filled(float progress) {
        if (progress <= ARRIVE) return 0.0F;

        return Mth.clamp((progress - ARRIVE) / (1.0F - ARRIVE), 0.0F, 1.0F);
    }

    private static float total(List<Vector3f> path) {
        float length = 0.0F;

        for (int i = 1; i < path.size(); i++) {
            length += path.get(i).distance(path.get(i - 1));
        }
        return Math.max(length, 1.0E-4F);
    }
}
