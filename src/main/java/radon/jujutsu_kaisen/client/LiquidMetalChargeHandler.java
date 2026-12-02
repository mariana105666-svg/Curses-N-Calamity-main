package radon.jujutsu_kaisen.client;

import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.ability.construction.LiquidShield;
import radon.jujutsu_kaisen.ability.construction.MetalSpears;
import radon.jujutsu_kaisen.client.ability.ClientAbilityHandler;
import radon.jujutsu_kaisen.client.visual.ClientVisualHandler;
import radon.jujutsu_kaisen.construction.LiquidMetalHandler;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = JujutsuKaisen.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class LiquidMetalChargeHandler {
    public static final int RETURN_TIME = LiquidMetalHandler.RECOVER_TIME;

    private static final int DECAY = 3;

    private static final Map<UUID, Integer> CHARGE = new HashMap<>();
    private static final Map<UUID, Integer> PREVIOUS = new HashMap<>();
    private static final Set<UUID> AWAY = new HashSet<>();
    private static final Map<UUID, Integer> RETURNING = new HashMap<>();
    private static final Map<UUID, List<Vec3>> SOURCES = new HashMap<>();
    private static final Map<UUID, Integer> SHIELD = new HashMap<>();
    private static final Map<UUID, Integer> SHIELD_PREVIOUS = new HashMap<>();
    private static final Set<UUID> RAISING = new HashSet<>();
    private static final Map<UUID, Float> SURGE = new HashMap<>();
    private static final Map<UUID, Float> SURGE_PREVIOUS = new HashMap<>();
    private static final Map<UUID, Float> FLOW = new HashMap<>();
    private static final Map<UUID, Float> FLOW_PREVIOUS = new HashMap<>();

    private static final float SURF_SPEED = 0.72F;
    private static final float SURF_RISE = 0.20F;
    private static final float SURF_FALL = 0.09F;
    private static final float FLOW_IDLE = 0.025F;
    private static final float FLOW_RUSH = 0.075F;

    public static void receive(UUID identifier, boolean away, List<Vec3> sources) {
        if (away) {
            AWAY.add(identifier);
            RETURNING.remove(identifier);
            SOURCES.remove(identifier);

            CHARGE.remove(identifier);
            PREVIOUS.remove(identifier);
            return;
        }
        AWAY.remove(identifier);

        RETURNING.put(identifier, RETURN_TIME);
        SOURCES.put(identifier, new ArrayList<>(sources));
    }

    public static float progress(UUID identifier, float partialTick) {
        Integer current = CHARGE.get(identifier);

        if (current == null) return 0.0F;

        Integer previous = PREVIOUS.getOrDefault(identifier, current);

        return Mth.clamp(Mth.lerp(partialTick, previous, current) / MetalSpears.CHARGE_TIME, 0.0F, 1.0F);
    }

    public static float shield(UUID identifier, float partialTick) {
        Integer current = SHIELD.get(identifier);

        if (current == null) return 0.0F;

        Integer previous = SHIELD_PREVIOUS.getOrDefault(identifier, current);

        return Mth.clamp(Mth.lerp(partialTick, previous, current) / LiquidShield.FORM_TIME, 0.0F, 1.0F);
    }

    public static float surge(UUID identifier, float partialTick) {
        Float current = SURGE.get(identifier);

        if (current == null) return 0.0F;

        return Mth.clamp(Mth.lerp(partialTick, SURGE_PREVIOUS.getOrDefault(identifier, current), current), -1.0F, 1.0F);
    }

    public static float flow(UUID identifier, float partialTick) {
        Float current = FLOW.get(identifier);

        if (current == null) return 0.0F;

        float previous = FLOW_PREVIOUS.getOrDefault(identifier, current);

        return Mth.lerp(partialTick, previous, current < previous ? current + 1.0F : current);
    }

    public static boolean isRaising(UUID identifier) {
        return RAISING.contains(identifier);
    }

    public static boolean isFired(UUID identifier) {
        return AWAY.contains(identifier);
    }

    public static boolean isReturning(UUID identifier) {
        return RETURNING.containsKey(identifier);
    }

    public static float returning(UUID identifier, float partialTick) {
        Integer remaining = RETURNING.get(identifier);

        if (remaining == null) return 1.0F;

        return Mth.clamp(1.0F - Math.max(0.0F, remaining - partialTick) / RETURN_TIME, 0.0F, 1.0F);
    }

    public static List<Vec3> sources(UUID identifier) {
        return SOURCES.getOrDefault(identifier, List.of());
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Minecraft mc = Minecraft.getInstance();

        if (mc.level == null) {
            CHARGE.clear();
            PREVIOUS.clear();
            AWAY.clear();
            RETURNING.clear();
            SOURCES.clear();
            SHIELD.clear();
            SHIELD_PREVIOUS.clear();
            RAISING.clear();
            SURGE.clear();
            SURGE_PREVIOUS.clear();
            FLOW.clear();
            FLOW_PREVIOUS.clear();
            return;
        }

        for (Map.Entry<UUID, Integer> entry : new HashMap<>(RETURNING).entrySet()) {
            int remaining = entry.getValue() - 1;

            if (remaining <= 0) {
                RETURNING.remove(entry.getKey());
                SOURCES.remove(entry.getKey());
            } else {
                RETURNING.put(entry.getKey(), remaining);
            }
        }

        for (Player player : mc.level.players()) {
            UUID identifier = player.getUUID();

            double dx = player.getX() - player.xo;
            double dz = player.getZ() - player.zo;

            float yaw = player.yBodyRot * ((float) Math.PI / 180.0F);

            double forward = dx * -Mth.sin(yaw) + dz * Mth.cos(yaw);

            float target = Mth.clamp((float) forward / SURF_SPEED, -1.0F, 1.0F);

            float eased = SURGE.getOrDefault(identifier, 0.0F);

            SURGE_PREVIOUS.put(identifier, eased);

            eased += (target - eased) * (Math.abs(target) > Math.abs(eased) ? SURF_RISE : SURF_FALL);

            SURGE.put(identifier, eased);

            float flowed = FLOW.getOrDefault(identifier, 0.0F);

            FLOW_PREVIOUS.put(identifier, flowed);

            FLOW.put(identifier, (flowed + Mth.lerp(Math.abs(eased), FLOW_IDLE, FLOW_RUSH)) % 1.0F);

            ClientVisualHandler.ClientData shielding = ClientVisualHandler.get(player);

            boolean raising = shielding != null
                    && shielding.toggled.contains(JJKAbilities.LIQUID_METAL.get())
                    && (player == mc.player
                        ? ClientAbilityHandler.getHeld() == JJKAbilities.LIQUID_SHIELD.get()
                        : shielding.channeled == JJKAbilities.LIQUID_SHIELD.get());

            if (raising) {
                RAISING.add(identifier);
            } else {
                RAISING.remove(identifier);
            }

            int standing = SHIELD.getOrDefault(identifier, 0);

            SHIELD_PREVIOUS.put(identifier, standing);

            int raised = raising
                    ? Math.min(LiquidShield.FORM_TIME, standing + 1)
                    : Math.max(0, standing - 2);

            if (raised == 0 && standing == 0) {
                SHIELD.remove(identifier);
                SHIELD_PREVIOUS.remove(identifier);
            } else {
                SHIELD.put(identifier, raised);
            }

            if (AWAY.contains(identifier)) continue;

            ClientVisualHandler.ClientData data = ClientVisualHandler.get(player);

            int current = CHARGE.getOrDefault(identifier, 0);

            PREVIOUS.put(identifier, current);

            boolean held = player == mc.player
                    ? ClientAbilityHandler.getHeld() == JJKAbilities.METAL_SPEARS.get()
                    : data != null && data.channeled == JJKAbilities.METAL_SPEARS.get();

            boolean charging = held && data != null && data.toggled.contains(JJKAbilities.LIQUID_METAL.get());

            int next = charging
                    ? Math.min(MetalSpears.CHARGE_TIME, current + 1)
                    : Math.max(0, current - DECAY);

            if (next >= MetalSpears.CHARGE_TIME && current < MetalSpears.CHARGE_TIME && player == mc.player) {
                player.playSound(SoundEvents.ANVIL_LAND, 0.4F, 1.9F);
            }

            if (next == 0 && current == 0) {
                CHARGE.remove(identifier);
                PREVIOUS.remove(identifier);
                continue;
            }
            CHARGE.put(identifier, next);
        }
    }
}
