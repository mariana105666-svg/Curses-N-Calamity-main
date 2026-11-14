package radon.jujutsu_kaisen.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.client.gui.screen.ShadowInventoryScreen;

public class ClientWrapper {
    public static @Nullable Level getLevel() {
        return Minecraft.getInstance().level;
    }

    public static @Nullable Player getPlayer() {
        return Minecraft.getInstance().player;
    }

    public static void setOverlayMessage(Component component, boolean animate) {
        Minecraft.getInstance().gui.setOverlayMessage(component, animate);
    }

    public static void openShadowInventory() {
        Minecraft.getInstance().setScreen(new ShadowInventoryScreen());
    }

    public static void receiveLiquidMetal(java.util.UUID owner, boolean away, java.util.List<net.minecraft.world.phys.Vec3> sources) {
        radon.jujutsu_kaisen.client.LiquidMetalChargeHandler.receive(owner, away, sources);
    }

    public static boolean isLiquidMetalReady(net.minecraft.world.entity.LivingEntity owner) {
        java.util.UUID identifier = owner.getUUID();

        return !radon.jujutsu_kaisen.client.LiquidMetalChargeHandler.isFired(identifier)
                && !radon.jujutsu_kaisen.client.LiquidMetalChargeHandler.isReturning(identifier);
    }

    public static void openConstruction(java.util.Map<radon.jujutsu_kaisen.construction.ConstructionEntry, Float> catalogue,
                                        java.util.Map<net.minecraft.world.item.enchantment.Enchantment, Integer> levels,
                                        java.util.Map<net.minecraft.world.item.enchantment.Enchantment, Float> prices) {
        Minecraft.getInstance().setScreen(new radon.jujutsu_kaisen.client.gui.screen.ConstructionScreen(catalogue, levels, prices));
    }

    public static net.minecraft.world.phys.Vec3 getMoveInput() {
        net.minecraft.client.player.LocalPlayer player = Minecraft.getInstance().player;

        if (player == null) return net.minecraft.world.phys.Vec3.ZERO;

        return new net.minecraft.world.phys.Vec3(player.input.leftImpulse, 0.0D, player.input.forwardImpulse);
    }

    public static boolean isRising() {
        return Minecraft.getInstance().options.keyJump.isDown();
    }

    public static boolean isSinking() {
        return Minecraft.getInstance().options.keyShift.isDown();
    }

    public static void startFuga(net.minecraft.world.phys.Vec3 center, float radius) {
        radon.jujutsu_kaisen.client.particle.FugaColumn.start(center, radius);
    }
}
