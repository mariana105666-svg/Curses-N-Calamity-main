package radon.jujutsu_kaisen.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.entity.UltimatePuppetEntity;
import radon.jujutsu_kaisen.network.PacketHandler;
import radon.jujutsu_kaisen.network.packet.c2s.PuppetPunchC2SPacket;

@Mod.EventBusSubscriber(modid = JujutsuKaisen.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class UltimatePuppetClientHandler {
    private static long lastPunch;

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        if (UltimatePuppetEntity.isControlling(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (UltimatePuppetEntity.isControlling(Minecraft.getInstance().player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRenderGui(net.minecraftforge.client.event.RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();

        if (mc.player == null || mc.options.hideGui) return;
        if (!UltimatePuppetEntity.isControlling(mc.player)) return;
        if (!radon.jujutsu_kaisen.ability.JJKAbilities.hasToggled(mc.player, radon.jujutsu_kaisen.ability.JJKAbilities.SIMPLE_DOMAIN.get())) return;

        net.minecraft.client.gui.GuiGraphics graphics = event.getGuiGraphics();

        int width = graphics.guiWidth();
        int height = graphics.guiHeight();

        int edge = Math.max(GLOW_MIN_EDGE, Math.min(width, height) / GLOW_EDGE_DIVISOR);

        int solid = (GLOW_ALPHA << 24) | GLOW_RGB;
        int clear = GLOW_RGB;

        graphics.fillGradient(0, 0, width, edge, solid, clear);
        graphics.fillGradient(0, height - edge, width, height, clear, solid);

        for (int x = 0; x < edge; x++) {
            int alpha = Math.round(GLOW_ALPHA * (1.0F - (float) x / edge));
            int color = (alpha << 24) | GLOW_RGB;

            graphics.fill(x, 0, x + 1, height, color);
            graphics.fill(width - x - 1, 0, width - x, height, color);
        }
    }

    private static final int GLOW_RGB = 9756159;
    private static final int GLOW_ALPHA = 70;
    private static final int GLOW_MIN_EDGE = 12;
    private static final int GLOW_EDGE_DIVISOR = 8;

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;

        Minecraft mc = Minecraft.getInstance();

        if (mc.player == null) return;
        if (!(mc.player.getVehicle() instanceof UltimatePuppetEntity puppet)) return;
        if (!puppet.isCannonLocked()) return;

        float yaw = puppet.getLockYaw();
        float pitch = puppet.getLockPitch();

        mc.player.setYRot(yaw);
        mc.player.setXRot(pitch);
        mc.player.yRotO = yaw;
        mc.player.xRotO = pitch;
        mc.player.setYHeadRot(yaw);
        mc.player.yHeadRotO = yaw;
    }

    @SubscribeEvent
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();

        if (mc.player == null || mc.level == null) return;
        if (!UltimatePuppetEntity.isControlling(mc.player)) return;
        if (!event.isAttack()) return;

        event.setCanceled(true);
        event.setSwingHand(false);

        long now = mc.level.getGameTime();

        if (now - lastPunch < UltimatePuppetEntity.PUNCH_COOLDOWN) return;

        lastPunch = now;

        PacketHandler.sendToServer(new PuppetPunchC2SPacket());
    }
}
