package radon.jujutsu_kaisen.blood;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.config.ConfigHolder;
import radon.jujutsu_kaisen.damage.JJKDamageSources;
import radon.jujutsu_kaisen.effect.base.JJKEffectUtil;
import radon.jujutsu_kaisen.network.PacketHandler;
import radon.jujutsu_kaisen.network.packet.s2c.SyncBloodClotS2CPacket;

@Mod.EventBusSubscriber(modid = JujutsuKaisen.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class FlowingRedScaleHandler {
    private static final int SYNC_INTERVAL = 5;

    public static final float WARN = 0.4F;
    public static final float SEVERE = 0.65F;
    public static final float CRITICAL = 0.85F;

    public static boolean isActive(LivingEntity owner) {
        if (!owner.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return false;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        return cap.hasToggled(JJKAbilities.FLOWING_RED_SCALE.get());
    }

    public static boolean isHardened(LivingEntity owner) {
        if (!owner.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return false;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        return cap.hasToggled(JJKAbilities.BLOOD_HARDENING.get());
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();

        if (victim.level().isClientSide) return;
        if (!isHardened(victim)) return;
        if (JJKDamageSources.isBlood(event.getSource())) return;

        float reduction = Mth.clamp(ConfigHolder.SERVER.bloodHardeningDefence.get().floatValue(), 0.0F, 0.95F);

        if (reduction <= 0.0F) return;

        event.setAmount(event.getAmount() * (1.0F - reduction));
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (event.player.level().isClientSide) return;
        if (!(event.player instanceof ServerPlayer player)) return;

        tick(player);
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity owner = event.getEntity();

        if (owner instanceof Player) return;
        if (owner.level().isClientSide) return;

        tick(owner);
    }

    private static void tick(LivingEntity player) {
        if (!player.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return;

        ISorcererData cap = player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        boolean active = isActive(player);
        boolean hardened = isHardened(player);

        if (!(player instanceof ServerPlayer) && !hardened && !active && cap.getBloodClot() <= 0.0F) return;

        if (active && player.getTicksFrozen() > 0) player.setTicksFrozen(0);

        float max = ConfigHolder.SERVER.bloodClotMax.get().floatValue();
        float clot = cap.getBloodClot();

        if (hardened) {
            clot += ConfigHolder.SERVER.bloodClotRise.get().floatValue();
        } else {
            clot -= ConfigHolder.SERVER.bloodClotDecay.get().floatValue();
        }

        clot = Mth.clamp(clot, 0.0F, max);

        if (clot != cap.getBloodClot()) cap.setBloodClot(clot);

        float ratio = max <= 0.0F ? 0.0F : clot / max;

        if (ratio >= 1.0F) {
            burst(player, cap);
            return;
        }

        if (hardened) thrombosis(player, ratio);

        if (player instanceof ServerPlayer serverPlayer && player.tickCount % SYNC_INTERVAL == 0) {
            PacketHandler.sendToClient(new SyncBloodClotS2CPacket(clot, max), serverPlayer);
        }
    }

    public static float clotRatio(ISorcererData cap) {
        float max = ConfigHolder.SERVER.bloodClotMax.get().floatValue();

        return max <= 0.0F ? 0.0F : cap.getBloodClot() / max;
    }

    private static void thrombosis(LivingEntity player, float ratio) {
        if (ratio >= CRITICAL) {
            JJKEffectUtil.addEffect(player, new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 1, false, false, false));
            JJKEffectUtil.addEffect(player, new MobEffectInstance(MobEffects.WEAKNESS, 20, 1, false, false, false));

            if (player.tickCount % 20 == 0) {
                player.hurt(JJKDamageSources.thrombosis(player), ConfigHolder.SERVER.bloodClotDamage.get().floatValue() * 2.0F);
            }
            return;
        }

        if (ratio >= SEVERE) {
            JJKEffectUtil.addEffect(player, new MobEffectInstance(MobEffects.WEAKNESS, 20, 0, false, false, false));

            if (player.tickCount % 40 == 0) {
                player.hurt(JJKDamageSources.thrombosis(player), ConfigHolder.SERVER.bloodClotDamage.get().floatValue());
            }
            return;
        }

        if (ratio >= WARN) {
            JJKEffectUtil.addEffect(player, new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 0, false, false, false));
        }
    }

    private static void burst(LivingEntity player, ISorcererData cap) {
        cap.setBloodClot(0.0F);

        if (cap.hasToggled(JJKAbilities.BLOOD_HARDENING.get())) cap.toggle(JJKAbilities.BLOOD_HARDENING.get());
        if (cap.hasToggled(JJKAbilities.FLOWING_RED_SCALE_STACK.get())) cap.toggle(JJKAbilities.FLOWING_RED_SCALE_STACK.get());
        if (cap.hasToggled(JJKAbilities.FLOWING_RED_SCALE.get())) cap.toggle(JJKAbilities.FLOWING_RED_SCALE.get());

        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 1.0F, 0.5F);

        player.invulnerableTime = 0;
        player.hurt(JJKDamageSources.thrombosis(player), Float.MAX_VALUE);

        if (player instanceof ServerPlayer serverPlayer) {
            PacketHandler.sendToClient(new SyncBloodClotS2CPacket(0.0F, ConfigHolder.SERVER.bloodClotMax.get().floatValue()), serverPlayer);
        }
    }
}
