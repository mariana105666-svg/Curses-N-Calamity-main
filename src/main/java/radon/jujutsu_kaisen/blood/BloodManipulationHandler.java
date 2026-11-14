package radon.jujutsu_kaisen.blood;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import radon.jujutsu_kaisen.capability.data.sorcerer.CursedTechnique;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.capability.data.sorcerer.Trait;
import radon.jujutsu_kaisen.config.ConfigHolder;
import radon.jujutsu_kaisen.effect.JJKEffects;
import radon.jujutsu_kaisen.effect.base.JJKEffectUtil;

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

        return tier(owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow());
    }

    public static float energyCost(LivingEntity owner, float base) {
        return switch (tier(owner)) {
            case HEALTH -> base * ConfigHolder.SERVER.bloodHealthTierCost.get().floatValue();
            case REVERSE -> base;
            case DEATH_PAINTING -> base * ConfigHolder.SERVER.bloodDeathPaintingTierCost.get().floatValue();
        };
    }

    public static float healthCost(LivingEntity owner, float health) {
        return tier(owner) == Tier.HEALTH ? health : 0.0F;
    }

    public static boolean canPay(LivingEntity owner, float health) {
        return owner.getHealth() > healthCost(owner, health);
    }

    public static void pay(LivingEntity owner, float health) {
        if (owner.level().isClientSide) return;

        float cost = healthCost(owner, health);

        if (cost <= 0.0F) return;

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
