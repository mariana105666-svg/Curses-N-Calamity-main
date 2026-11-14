package radon.jujutsu_kaisen.construction;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.config.ConfigHolder;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.network.PacketHandler;
import radon.jujutsu_kaisen.network.packet.s2c.SyncLiquidMetalS2CPacket;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = JujutsuKaisen.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class LiquidMetalHandler {
    public static final int RECOVER_TIME = 34;

    private static final Map<UUID, Integer> DEPLOYED = new HashMap<>();
    private static final Map<UUID, List<Vec3>> SOURCES = new HashMap<>();
    private static final Map<UUID, Integer> RECOVERING = new HashMap<>();
    private static final Set<UUID> PREPAID = new HashSet<>();

    public static void deploy(LivingEntity owner, int count) {
        if (count <= 0) return;
        if (owner.level().isClientSide) return;

        UUID identifier = owner.getUUID();

        int total = DEPLOYED.merge(identifier, count, Integer::sum);

        RECOVERING.remove(identifier);
        SOURCES.computeIfAbsent(identifier, key -> new ArrayList<>());

        if (total == count) {
            PacketHandler.broadcast(new SyncLiquidMetalS2CPacket(identifier, true, List.of()));
        }
    }

    public static void retire(LivingEntity owner, Vec3 position) {
        if (owner.level().isClientSide) return;

        UUID identifier = owner.getUUID();

        Integer count = DEPLOYED.get(identifier);

        if (count == null) return;

        List<Vec3> sources = SOURCES.computeIfAbsent(identifier, key -> new ArrayList<>());

        sources.add(position);

        if (count > 1) {
            DEPLOYED.put(identifier, count - 1);
            return;
        }
        DEPLOYED.remove(identifier);
        RECOVERING.put(identifier, RECOVER_TIME);

        PacketHandler.broadcast(new SyncLiquidMetalS2CPacket(identifier, false, new ArrayList<>(sources)));

        SOURCES.remove(identifier);
    }

    public static float surcharge(LivingEntity owner) {
        if (!owner.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return 0.0F;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        if (cap.hasToggled(JJKAbilities.LIQUID_METAL.get())) return 0.0F;

        return ConfigHolder.SERVER.liquidMetalCost.get().floatValue();
    }

    public static void ensure(LivingEntity owner) {
        if (owner.level().isClientSide) return;
        if (!owner.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        if (cap.hasToggled(JJKAbilities.LIQUID_METAL.get())) return;

        PREPAID.add(owner.getUUID());

        cap.toggle(JJKAbilities.LIQUID_METAL.get());
    }

    public static boolean consumePrepaid(LivingEntity owner) {
        return PREPAID.remove(owner.getUUID());
    }

    public static boolean isAvailable(LivingEntity owner) {
        UUID identifier = owner.getUUID();

        return !DEPLOYED.containsKey(identifier) && !RECOVERING.containsKey(identifier);
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();

        if (!victim.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return;

        ISorcererData cap = victim.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        if (victim.level().isClientSide) return;
        if (!cap.isChanneling(JJKAbilities.LIQUID_SHIELD.get())) return;

        float reduction = Mth.clamp(ConfigHolder.SERVER.liquidShieldReduction.get().floatValue(), 0.0F, 0.95F);

        float blocked = event.getAmount() * reduction;

        if (blocked <= 0.0F) return;

        float cost = blocked * ConfigHolder.SERVER.liquidShieldCostPerDamage.get().floatValue();

        if (cost > 0.0F) {
            float available = Math.min(cost, cap.getEnergy());

            cap.useEnergy(available);

            float ratio = available / cost;

            blocked *= ratio;

            if (ratio < 1.0F) {
                cap.channel(JJKAbilities.LIQUID_SHIELD.get());

                victim.level().playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                        SoundEvents.ANVIL_DESTROY, SoundSource.PLAYERS, 0.8F, 1.1F);
            }
        }
        if (blocked > 0.0F) cap.addMetalFormingMastery(ISorcererData.LIQUID_SHIELD_PER_BLOCK);

        event.setAmount(event.getAmount() - blocked);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Iterator<Map.Entry<UUID, Integer>> iterator = RECOVERING.entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<UUID, Integer> entry = iterator.next();

            int remaining = entry.getValue() - 1;

            if (remaining <= 0) {
                iterator.remove();
            } else {
                entry.setValue(remaining);
            }
        }
    }
}
