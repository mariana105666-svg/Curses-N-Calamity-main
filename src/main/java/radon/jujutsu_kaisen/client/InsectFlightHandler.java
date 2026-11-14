package radon.jujutsu_kaisen.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.client.visual.ClientVisualHandler;
import radon.jujutsu_kaisen.network.PacketHandler;
import radon.jujutsu_kaisen.network.packet.c2s.InsectFlightC2SPacket;

@Mod.EventBusSubscriber(modid = JujutsuKaisen.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class InsectFlightHandler {
    private static final int WINDOW = 8;

    private static boolean held;
    private static int since = Integer.MAX_VALUE;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Minecraft mc = Minecraft.getInstance();

        LocalPlayer player = mc.player;

        if (player == null) {
            held = false;
            since = Integer.MAX_VALUE;
            return;
        }

        if (since < Integer.MAX_VALUE) since++;

        boolean down = mc.options.keyJump.isDown();

        boolean pressed = down && !held;

        held = down;

        if (!pressed) return;

        if (player.isCreative() || player.isSpectator()) return;

        ClientVisualHandler.ClientData data = ClientVisualHandler.get(player);

        if (data == null || !data.toggled.contains(JJKAbilities.INSECT_ARMOR.get())) {
            since = Integer.MAX_VALUE;
            return;
        }

        if (since <= WINDOW) {
            PacketHandler.sendToServer(new InsectFlightC2SPacket());
            since = Integer.MAX_VALUE;
            return;
        }
        since = 0;
    }
}
