package radon.jujutsu_kaisen;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.capability.data.sorcerer.Trait;
import radon.jujutsu_kaisen.damage.JJKDamageSources;
import radon.jujutsu_kaisen.entity.UltimatePuppetEntity;
import radon.jujutsu_kaisen.limb.Limb;
import radon.jujutsu_kaisen.limb.Wound;
import radon.jujutsu_kaisen.util.HelperMethods;

@Mod.EventBusSubscriber(modid = JujutsuKaisen.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class FragileHandler {
    public static final double RANGE_MULTIPLIER = 2.0D;

    private static final int WEAKNESS_AMPLIFIER = 1;
    private static final int WEAKNESS_DURATION = 220;
    private static final int WEAKNESS_REFRESH = 40;

    private static final float RECOIL = 0.25F;

    private FragileHandler() {
    }

    public static boolean isFragile(@Nullable LivingEntity entity) {
        return entity != null && JJKAbilities.hasTrait(entity, Trait.HEAVENLY_RESTRICTION_FRAGILE);
    }

    public static double range(@Nullable LivingEntity entity, double range) {
        return isFragile(entity) ? range * RANGE_MULTIPLIER : range;
    }

    public static boolean isAfflicted(@Nullable LivingEntity entity) {
        if (!isFragile(entity)) return false;

        ISorcererData cap = entity.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        return cap != null && !cap.isFragileRestored();
    }

    public static boolean restore(LivingEntity target) {
        if (target.level().isClientSide || !isAfflicted(target)) return false;

        ISorcererData cap = target.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        if (cap == null) return false;

        cap.setFragileRestored(true);
        cap.updateMaxHealth();

        target.level().playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.5F, 0.7F);

        if (target instanceof ServerPlayer player) {
            radon.jujutsu_kaisen.network.PacketHandler.sendToClient(
                    new radon.jujutsu_kaisen.network.packet.s2c.SyncSorcererDataS2CPacket(cap.serializeNBT()), player);
            player.displayClientMessage(Component.translatable(String.format("chat.%s.fragile_restored", JujutsuKaisen.MOD_ID)), false);
        }
        return true;
    }

    private static boolean inPuppet(LivingEntity entity) {
        ISorcererData cap = entity.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        return cap != null && cap.isPossessing();
    }

    public static boolean refuseDash(LivingEntity owner) {
        if (!isAfflicted(owner) || inPuppet(owner)) return false;

        if (!owner.level().isClientSide && owner instanceof Player player) {
            player.displayClientMessage(Component.translatable(String.format("chat.%s.fragile_dash", JujutsuKaisen.MOD_ID)), true);
        }
        return true;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        if (!isFragile(player)) return;

        ISorcererData cap = player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        if (cap == null) return;

        MobEffectInstance weakness = player.getEffect(MobEffects.WEAKNESS);

        if (cap.isPossessing() || cap.isFragileRestored()) {
            if (weakness != null && weakness.getAmplifier() == WEAKNESS_AMPLIFIER && !weakness.isVisible()
                    && weakness.getDuration() <= WEAKNESS_DURATION) {
                player.removeEffect(MobEffects.WEAKNESS);
            }

            if (cap.isFragileRestored() && !cap.isPossessing() && cap.getWound(Limb.LEFT_ARM) == Wound.SEALED
                    && cap.getSoulCap(Limb.LEFT_ARM) >= 1.0F) {
                cap.wound(Limb.LEFT_ARM, 1.0F, Wound.CLEAN);
            }
            return;
        }

        if (weakness == null || weakness.getAmplifier() < WEAKNESS_AMPLIFIER || weakness.getDuration() < WEAKNESS_REFRESH) {
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, WEAKNESS_DURATION, WEAKNESS_AMPLIFIER, false, false, true));
        }

        float cap_ = cap.getFragileArm();

        float arm = cap.getLimb(Limb.LEFT_ARM);

        if (arm >= cap_) {
            if (arm > cap_ || cap.getCut(Limb.LEFT_ARM) != cap_ || cap.getWound(Limb.LEFT_ARM) != Wound.SEALED) {
                cap.wound(Limb.LEFT_ARM, cap_, Wound.SEALED);
            }
        } else if (cap.getCut(Limb.LEFT_ARM) > arm) {
            cap.wound(Limb.LEFT_ARM, arm, Wound.CLEAN);
        }

        ItemStack offhand = player.getItemBySlot(EquipmentSlot.OFFHAND);

        if (!offhand.isEmpty()) {
            player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            stow(player, offhand);
        }
    }

    private static void stow(ServerPlayer player, ItemStack held) {
        Inventory inventory = player.getInventory();

        for (int i = 0; i < inventory.items.size(); i++) {
            if (i == inventory.selected || !inventory.items.get(i).isEmpty()) continue;

            inventory.items.set(i, held);
            return;
        }
        player.drop(held, false);
    }

    private static boolean piloting(LivingEntity attacker) {
        if (attacker.getVehicle() instanceof UltimatePuppetEntity) return true;

        ISorcererData cap = attacker.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        return cap != null && (cap.isPossessing() || cap.isInside());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onLivingDamage(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();

        if (victim.level().isClientSide) return;

        DamageSource source = event.getSource();

        if (!(source.getEntity() instanceof LivingEntity attacker)) return;
        if (attacker == victim) return;
        if (!isAfflicted(attacker)) return;
        if (!HelperMethods.isMelee(source)) return;
        if (piloting(attacker)) return;

        float recoil = event.getAmount() * RECOIL;

        if (recoil <= 0.0F) return;

        int invulnerable = attacker.invulnerableTime;

        attacker.invulnerableTime = 0;
        attacker.hurt(JJKDamageSources.self(attacker), recoil);
        attacker.invulnerableTime = invulnerable;
    }
}
