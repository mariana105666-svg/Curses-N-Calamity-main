package radon.jujutsu_kaisen.cancer;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.capability.data.sorcerer.CursedTechnique;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.config.ConfigHolder;
import radon.jujutsu_kaisen.damage.JJKDamageSources;
import radon.jujutsu_kaisen.effect.JJKEffects;
import radon.jujutsu_kaisen.entity.ten_shadows.WheelEntity;

import java.util.UUID;

@Mod.EventBusSubscriber(modid = JujutsuKaisen.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class CancerHandler {
    private static final String TAG = "cnc_cancer";
    private static final String ROLLED = "rolled";
    private static final String AFFLICTED = "afflicted";
    private static final String TICKS = "ticks";
    private static final String NEXT = "next";
    private static final String ADAPTED = "adapted";

    private static final UUID HEALTH_UUID = UUID.fromString("5c1e7a93-2d48-4f06-b8e1-94a7c3d260fb");

    private static final float[] DAMAGE = { 1.0F, 2.0F, 3.0F, 8.0F };
    private static final float[] HEALTH_LOSS = { 0.0F, 0.0F, 10.0F, 24.0F };
    private static final int[] WEAKNESS = { -1, 0, 0, 2 };

    private static final int STAGES = 4;
    private static final int ADAPTATIONS = 3;
    private static final int WEAKNESS_REFRESH = 40;

    private static CompoundTag data(Player player) {
        CompoundTag root = player.getPersistentData();

        if (!root.contains(TAG, Tag.TAG_COMPOUND)) root.put(TAG, new CompoundTag());

        return root.getCompound(TAG);
    }

    private static int minutes(double minutes) {
        return Math.max(1, (int) Math.round(minutes * 1200.0D));
    }

    private static int interval(ServerPlayer player) {
        double min = ConfigHolder.SERVER.cancerMinIntervalSeconds.get();
        double max = Math.max(min, ConfigHolder.SERVER.cancerMaxIntervalSeconds.get());

        return Math.max(1, (int) Math.round((min + player.getRandom().nextDouble() * (max - min)) * 20.0D));
    }

    private static int onset() {
        return minutes(ConfigHolder.SERVER.cancerOnsetMinutes.get());
    }

    private static int length() {
        return minutes(ConfigHolder.SERVER.cancerStageMinutes.get());
    }

    private static int stageAt(int ticks) {
        if (ticks < onset()) return 0;

        return Math.min(STAGES, 1 + (ticks - onset()) / length());
    }

    public static int getStage(Player player) {
        CompoundTag data = data(player);

        if (!data.getBoolean(AFFLICTED)) return -1;

        return stageAt(data.getInt(TICKS));
    }

    public static void setStage(ServerPlayer player, int stage) {
        CompoundTag data = data(player);

        if (!data.getBoolean(AFFLICTED)) {
            data.putBoolean(AFFLICTED, true);
            data.putInt(ADAPTED, 0);
            data.putInt(NEXT, interval(player));
        }

        data.putBoolean(ROLLED, true);

        int ticks;

        if (stage <= 0) {
            ticks = 0;
        } else if (stage > STAGES) {
            ticks = onset() + length() * STAGES - 1;
        } else {
            ticks = onset() + length() * (stage - 1);
        }

        data.putInt(TICKS, ticks);
    }

    public static boolean forceTick(Player player) {
        CompoundTag data = data(player);

        if (!data.getBoolean(AFFLICTED) || stageAt(data.getInt(TICKS)) < 1) return false;

        data.putInt(NEXT, 1);

        return true;
    }

    private static void roll(ServerPlayer player) {
        CompoundTag data = data(player);

        data.putBoolean(ROLLED, true);

        if (player.getRandom().nextDouble() >= ConfigHolder.SERVER.cancerChance.get()) return;

        data.putBoolean(AFFLICTED, true);
        data.putInt(TICKS, 0);
        data.putInt(ADAPTED, 0);
        data.putInt(NEXT, interval(player));
    }

    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.isDeadOrDying()) return;
        if (data(player).getBoolean(ROLLED)) return;

        roll(player);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.isEndConquered()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        roll(player);
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (event.isWasDeath()) return;

        CompoundTag original = event.getOriginal().getPersistentData();

        if (!original.contains(TAG, Tag.TAG_COMPOUND)) return;

        event.getEntity().getPersistentData().put(TAG, original.getCompound(TAG).copy());
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        if (!player.isAlive()) return;

        CompoundTag data = data(player);

        if (!data.getBoolean(AFFLICTED)) return;

        int ticks = data.getInt(TICKS) + 1;

        data.putInt(TICKS, ticks);

        int stage = stageAt(ticks);

        if (stage == 0) return;

        symptoms(player, stage);

        if (player.isCreative() || player.isSpectator()) return;

        if (ticks >= onset() + length() * STAGES) {
            kill(player);
            return;
        }

        int next = data.getInt(NEXT) - 1;

        if (next > 0) {
            data.putInt(NEXT, next);
            return;
        }

        data.putInt(NEXT, interval(player));

        inflict(player, DAMAGE[stage - 1]);

        if (player.isAlive()) adapt(player, data);
    }

    private static void symptoms(ServerPlayer player, int stage) {
        MobEffectInstance current = player.getEffect(JJKEffects.CANCER.get());

        if (current == null || current.getAmplifier() != stage - 1) {
            if (current != null) player.removeEffect(JJKEffects.CANCER.get());

            player.addEffect(new MobEffectInstance(JJKEffects.CANCER.get(), MobEffectInstance.INFINITE_DURATION, stage - 1, false, false, true));
        }

        int weakness = WEAKNESS[stage - 1];

        if (weakness >= 0) {
            MobEffectInstance active = player.getEffect(MobEffects.WEAKNESS);

            boolean refresh = active == null || active.getAmplifier() < weakness
                    || (active.getAmplifier() == weakness && !active.isInfiniteDuration() && active.getDuration() < WEAKNESS_REFRESH);

            if (refresh) {
                player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, WEAKNESS_REFRESH * 2, weakness, false, false, true));
            }
        }

        health(player, HEALTH_LOSS[stage - 1]);
    }

    private static void health(ServerPlayer player, float loss) {
        AttributeInstance attribute = player.getAttribute(Attributes.MAX_HEALTH);

        if (attribute == null) return;

        AttributeModifier existing = attribute.getModifier(HEALTH_UUID);

        double amount = -loss;

        if (existing != null && existing.getAmount() == amount) return;

        if (existing != null) attribute.removeModifier(HEALTH_UUID);

        if (loss > 0.0F) {
            attribute.addTransientModifier(new AttributeModifier(HEALTH_UUID, "Cancer max health", amount, AttributeModifier.Operation.ADDITION));
        }

        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    private static void inflict(ServerPlayer player, float amount) {
        DamageSource source = JJKDamageSources.brainCancer(player);

        float remaining = player.getHealth() - amount;

        if (remaining <= 0.0F) {
            kill(player);
            return;
        }

        player.setHealth(remaining);
        player.getCombatTracker().recordDamage(source, amount);

        ((ServerLevel) player.level()).broadcastDamageEvent(player, source);
    }

    private static void kill(ServerPlayer player) {
        DamageSource source = JJKDamageSources.brainCancer(player);

        player.invulnerableTime = 0;
        player.hurt(source, Float.MAX_VALUE);

        if (!player.isAlive()) return;

        player.getCombatTracker().recordDamage(source, player.getHealth());
        player.setHealth(0.0F);
        player.die(source);
    }

    private static void adapt(ServerPlayer player, CompoundTag data) {
        ISorcererData cap = player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        if (cap == null) return;
        if (!cap.hasTechnique(CursedTechnique.TEN_SHADOWS)) return;
        if (!cap.hasToggled(JJKAbilities.WHEEL.get())) return;

        WheelEntity wheel = cap.getSummonByClass(WheelEntity.class);

        if (wheel == null) return;

        int adapted = data.getInt(ADAPTED) + 1;

        data.putInt(ADAPTED, adapted);

        wheel.spin();

        if (adapted >= ADAPTATIONS) cure(player, data);
    }

    private static void cure(ServerPlayer player, CompoundTag data) {
        data.putBoolean(AFFLICTED, false);
        data.remove(TICKS);
        data.remove(NEXT);
        data.remove(ADAPTED);

        player.removeEffect(JJKEffects.CANCER.get());

        health(player, 0.0F);

        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ANVIL_PLACE, SoundSource.MASTER, 3.0F, 1.0F);
    }
}
