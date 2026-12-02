package radon.jujutsu_kaisen.client.ability;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.ability.AbilityHandler;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.network.PacketHandler;
import radon.jujutsu_kaisen.network.packet.c2s.TriggerAbilityC2SPacket;
import radon.jujutsu_kaisen.network.packet.c2s.UntriggerAbilityC2SPacket;

@Mod.EventBusSubscriber(modid = JujutsuKaisen.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class AbilityKeybindHandler {
    @Nullable
    private static Ability held;
    @Nullable
    private static InputConstants.Key holding;

    public static @Nullable Ability getHeld() {
        return held;
    }

    @SubscribeEvent
    public static void onKeyInput(InputEvent.Key event) {
        if (event.getAction() != InputConstants.PRESS) return;
        if (event.getKey() == GLFW.GLFW_KEY_UNKNOWN) return;

        press(InputConstants.getKey(event.getKey(), event.getScanCode()));
    }

    @SubscribeEvent
    public static void onMouseInput(InputEvent.MouseButton.Pre event) {
        if (event.getAction() != InputConstants.PRESS) return;

        press(InputConstants.Type.MOUSE.getOrCreate(event.getButton()));
    }

    private static void press(InputConstants.Key key) {
        Minecraft mc = Minecraft.getInstance();

        if (mc.player == null || mc.screen != null) return;

        Ability ability = AbilityKeybinds.find(key);

        if (ability == null) return;
        if (!JJKAbilities.getAbilities(mc.player).contains(ability)) return;

        ISorcererData cap = mc.player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        if (cap == null) return;

        if (ability.getActivationType(mc.player) == Ability.ActivationType.CHANNELED) {
            if (held != null) return;

            held = ability;
            holding = key;

            PacketHandler.sendToServer(new TriggerAbilityC2SPacket(JJKAbilities.getKey(ability)));
            return;
        }

        if (cap.hasToggled(ability) || cap.isChanneling(ability)) {
            AbilityHandler.untrigger(mc.player, ability);
            PacketHandler.sendToServer(new UntriggerAbilityC2SPacket(JJKAbilities.getKey(ability)));
        } else {
            PacketHandler.sendToServer(new TriggerAbilityC2SPacket(JJKAbilities.getKey(ability)));
        }
    }

    private static boolean isDown(InputConstants.Key key) {
        long window = Minecraft.getInstance().getWindow().getWindow();

        if (key.getType() == InputConstants.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS;
        }
        return InputConstants.isKeyDown(window, key.getValue());
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (held == null || holding == null) return;

        Minecraft mc = Minecraft.getInstance();

        if (mc.player != null && isDown(holding)) return;

        if (mc.player != null) {
            AbilityHandler.untrigger(mc.player, held);
            PacketHandler.sendToServer(new UntriggerAbilityC2SPacket(JJKAbilities.getKey(held)));
        }
        held = null;
        holding = null;
    }
}
