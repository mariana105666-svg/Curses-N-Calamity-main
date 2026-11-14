package radon.jujutsu_kaisen.construction;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.config.ConfigHolder;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = JujutsuKaisen.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class InsectArmorHandler {
    private static final Set<UUID> FLYING = new HashSet<>();

    public static boolean isFlying(Player player) {
        return FLYING.contains(player.getUUID());
    }

    public static void toggleFlight(ServerPlayer player) {
        if (FLYING.remove(player.getUUID())) {
            stop(player);
            return;
        }

        if (!player.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return;

        ISorcererData cap = player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        if (!cap.hasToggled(JJKAbilities.INSECT_ARMOR.get())) return;

        FLYING.add(player.getUUID());

        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.resetFallDistance();
    }

    public static void stop(Player player) {
        FLYING.remove(player.getUUID());

        if (player.isCreative() || player.isSpectator()) return;

        player.getAbilities().mayfly = false;
        player.getAbilities().flying = false;

        if (player instanceof ServerPlayer server) server.onUpdateAbilities();
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (event.player.level().isClientSide) return;
        if (!FLYING.contains(event.player.getUUID())) return;

        ISorcererData cap = event.player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        if (cap == null || !cap.hasToggled(JJKAbilities.INSECT_ARMOR.get())) {
            stop(event.player);
            return;
        }

        if (!event.player.getAbilities().mayfly) {
            event.player.getAbilities().mayfly = true;

            if (event.player instanceof ServerPlayer server) server.onUpdateAbilities();
        }
        event.player.resetFallDistance();
    }

    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        stop(event.getEntity());
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();

        if (victim.level().isClientSide) return;
        if (!victim.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return;

        ISorcererData cap = victim.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        if (!cap.hasToggled(JJKAbilities.INSECT_ARMOR.get())) return;

        float reduction = Mth.clamp(ConfigHolder.SERVER.insectArmorDefence.get().floatValue(), 0.0F, 0.95F);

        if (reduction <= 0.0F) return;

        event.setAmount(event.getAmount() * (1.0F - reduction));
    }
}
