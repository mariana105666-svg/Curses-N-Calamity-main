package radon.jujutsu_kaisen.blood;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.capability.data.sorcerer.CursedTechnique;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.capability.data.sorcerer.Trait;
import radon.jujutsu_kaisen.config.ConfigHolder;
import radon.jujutsu_kaisen.effect.JJKEffects;
import radon.jujutsu_kaisen.effect.base.JJKEffectUtil;
import radon.jujutsu_kaisen.item.JJKItems;

public class BloodManipulationHandler {
    public enum Tier {
        HEALTH,
        REVERSE,
        DEATH_PAINTING
    }

    public static boolean hasTechnique(LivingEntity owner) {
        if (!owner.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return false;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        return cap.getTechniques().contains(CursedTechnique.BLOOD_MANIPULATION);
    }

    public static boolean isRestricted(LivingEntity owner) {
        if (owner.isEyeInFluid(FluidTags.WATER)) return true;

        BlockPos pos = BlockPos.containing(owner.getX(), owner.getEyeY(), owner.getZ());

        return owner.level().isRainingAt(pos);
    }

    public static Tier tier(ISorcererData cap) {
        if (cap.hasTrait(Trait.DEATH_PAINTING)) return Tier.DEATH_PAINTING;

        return cap.hasNode(ISorcererData.RCT_NODE) ? Tier.REVERSE : Tier.HEALTH;
    }

    public static Tier tier(LivingEntity owner) {
        if (!owner.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return Tier.HEALTH;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        Tier tier = tier(cap);

        if (tier == Tier.HEALTH && !(owner instanceof Player) && cap.isUnlocked(JJKAbilities.RCT1.get())) return Tier.REVERSE;

        return tier;
    }

    public static boolean hasBloodBag(LivingEntity owner) {
        if (!(owner instanceof Player player)) return hasAmmo(owner);

        if (player.getMainHandItem().is(JJKItems.BLOOD_BAG.get())) return true;
        if (player.getOffhandItem().is(JJKItems.BLOOD_BAG.get())) return true;

        Inventory inventory = player.getInventory();

        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (inventory.getItem(slot).is(JJKItems.BLOOD_BAG.get())) return true;
        }
        return false;
    }

    private static float deathPaintingFraction(LivingEntity owner) {
        float tier = ConfigHolder.SERVER.bloodDeathPaintingTierCost.get().floatValue();

        if (!hasBloodBag(owner)) return tier;

        return Math.min(tier, ConfigHolder.SERVER.bloodHealthTierCost.get().floatValue());
    }

    public static float energyCost(LivingEntity owner, float base) {
        return switch (tier(owner)) {
            case HEALTH -> base * ConfigHolder.SERVER.bloodHealthTierCost.get().floatValue();
            case REVERSE -> base;
            case DEATH_PAINTING -> base * deathPaintingFraction(owner);
        };
    }

    public static float healthCost(LivingEntity owner, float health) {
        return tier(owner) == Tier.HEALTH ? health : 0.0F;
    }

    private static boolean hasAmmo(LivingEntity owner) {
        return !(owner instanceof Player) && owner.getOffhandItem().is(JJKItems.BLOOD_BAG.get());
    }

    public static boolean canPay(LivingEntity owner, float health) {
        float cost = healthCost(owner, health);

        return cost <= 0.0F || hasAmmo(owner) || owner.getHealth() > cost;
    }

    public static void pay(LivingEntity owner, float health) {
        if (owner.level().isClientSide) return;

        float cost = healthCost(owner, health);

        if (cost <= 0.0F) return;

        if (hasAmmo(owner)) {
            owner.getOffhandItem().shrink(1);
            return;
        }

        float remaining = owner.getHealth() - cost;

        if (remaining > 0.0F) {
            owner.setHealth(remaining);
            return;
        }

        owner.setHealth(1.0F);
        owner.invulnerableTime = 0;
        owner.hurt(radon.jujutsu_kaisen.damage.JJKDamageSources.bloodLoss(owner), Float.MAX_VALUE);
    }

    public static BloodType type(LivingEntity owner) {
        if (!owner.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return BloodType.SORCERER;

        return BloodType.of(owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow());
    }

    public static boolean poisons(LivingEntity source, LivingEntity victim) {
        if (source == victim) return false;
        if (!victim.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return false;

        return type(source).poisons(type(victim));
    }

    public static boolean poison(LivingEntity source, LivingEntity victim) {
        return poison(type(source), victim);
    }

    public static boolean poison(BloodType blood, LivingEntity victim) {
        if (victim.level().isClientSide) return false;
        if (!victim.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return false;
        if (!blood.poisons(type(victim))) return false;

        JJKEffectUtil.addEffect(victim, new MobEffectInstance(JJKEffects.BLOOD_POISON.get(),
                ConfigHolder.SERVER.bloodPoisonDuration.get() * 20, 0, false, true, true));

        return true;
    }
}
