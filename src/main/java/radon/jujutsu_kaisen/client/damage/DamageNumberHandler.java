package radon.jujutsu_kaisen.client.damage;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import radon.jujutsu_kaisen.JujutsuKaisen;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

@Mod.EventBusSubscriber(modid = JujutsuKaisen.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class DamageNumberHandler {
    private static final int LIFETIME = 90;
    private static final int FADE = 25;
    private static final double RISE = 0.03D;
    private static final float SCALE = 0.05F;
    private static final double SPREAD = 0.9D;
    private static final double LIFT = 0.5D;
    private static final int COLOR = 0xFFFFFF;
    private static final int BACKGROUND = 0xB0000000;

    private static final List<Entry> ENTRIES = new ArrayList<>();

    private DamageNumberHandler() {
    }

    public static void add(double x, double y, double z, float amount) {
        Minecraft mc = Minecraft.getInstance();

        if (mc.level == null) return;

        double offsetX = (mc.level.getRandom().nextDouble() - 0.5D) * SPREAD;
        double offsetZ = (mc.level.getRandom().nextDouble() - 0.5D) * SPREAD;
        double offsetY = mc.level.getRandom().nextDouble() * LIFT;

        ENTRIES.add(new Entry(x + offsetX, y + offsetY, z + offsetZ, amount));
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;

        if (ENTRIES.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();

        if (mc.level == null) return;

        Camera camera = event.getCamera();
        Vec3 view = camera.getPosition();

        Font font = mc.font;
        MultiBufferSource.BufferSource buffer = mc.renderBuffers().bufferSource();

        PoseStack pose = event.getPoseStack();

        Iterator<Entry> iter = ENTRIES.iterator();

        while (iter.hasNext()) {
            Entry entry = iter.next();

            if (entry.age++ >= LIFETIME) {
                iter.remove();
                continue;
            }

            pose.pushPose();
            pose.translate(entry.x - view.x, (entry.y - view.y) + entry.age * RISE, entry.z - view.z);
            pose.mulPose(camera.rotation());
            pose.scale(-SCALE, -SCALE, SCALE);

            String text = String.format("%.1f", entry.amount);

            int remaining = LIFETIME - entry.age;
            int alpha = remaining >= FADE ? 255 : Math.max(16, (int) (255.0F * remaining / FADE));

            Matrix4f matrix = pose.last().pose();

            int background = (int) ((alpha / 255.0F) * ((BACKGROUND >>> 24) & 0xFF)) << 24;

            font.drawInBatch(text, -font.width(text) / 2.0F, 0.0F, (alpha << 24) | COLOR, false, matrix,
                    buffer, Font.DisplayMode.NORMAL, background, LightTexture.FULL_BRIGHT);

            pose.popPose();
        }
        buffer.endBatch();
    }

    private static class Entry {
        private final double x;
        private final double y;
        private final double z;
        private final float amount;

        private int age;

        private Entry(double x, double y, double z, float amount) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.amount = amount;
        }
    }
}
