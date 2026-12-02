package radon.jujutsu_kaisen.ability.construction;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.ability.MenuType;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.client.ClientWrapper;
import radon.jujutsu_kaisen.config.ConfigHolder;
import radon.jujutsu_kaisen.construction.LiquidMetalHandler;
import radon.jujutsu_kaisen.util.SorcererUtil;

public class LiquidShield extends Ability implements Ability.IChannelened {
    public static final int FORM_TIME = 12;

    private static final double CLOSE_RANGE = 4.5D;
    private static final double HOLD_RANGE = 6.5D;
    private static final double THREAT_RANGE = 24.0D;
    private static final double STILL_SPEED = 0.01D;
    private static final double AIM_DOT = 0.9D;

    @Override
    public boolean isScalable(LivingEntity owner) {
        return false;
    }

    @Override
    public boolean usesHands() {
        return false;
    }

    @Override
    public boolean shouldTrigger(PathfinderMob owner, @Nullable LivingEntity target) {
        if (target == null || target.isDeadOrDying()) return false;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        double range = cap.isChanneling(this) ? HOLD_RANGE : CLOSE_RANGE;

        if (owner.distanceTo(target) < range) return true;

        return isIncoming(owner, target) || isAimedAt(owner, target);
    }

    private static boolean isIncoming(LivingEntity owner, LivingEntity target) {
        Vec3 center = owner.getBoundingBox().getCenter();

        for (Projectile projectile : owner.level().getEntitiesOfClass(Projectile.class, owner.getBoundingBox().inflate(THREAT_RANGE))) {
            if (!projectile.isAlive()) continue;

            Entity shooter = projectile.getOwner();

            if (shooter == owner) continue;

            Vec3 velocity = projectile.getDeltaMovement();

            if (velocity.lengthSqr() < STILL_SPEED) {
                if (shooter == target) return true;
                continue;
            }
            Vec3 toward = center.subtract(projectile.position()).normalize();

            if (velocity.normalize().dot(toward) > AIM_DOT) return true;
        }
        return false;
    }

    private static boolean isAimedAt(LivingEntity owner, LivingEntity target) {
        if (target.distanceTo(owner) > THREAT_RANGE) return false;
        if (!target.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return false;

        ISorcererData cap = target.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        Ability channeled = cap.getChanneled();

        if (channeled == null || channeled.isReverseCursedTechnique()) return false;

        Vec3 toward = owner.getBoundingBox().getCenter().subtract(target.getEyePosition()).normalize();

        return target.getLookAngle().dot(toward) > AIM_DOT;
    }

    @Override
    public ActivationType getActivationType(LivingEntity owner) {
        return ActivationType.CHANNELED;
    }

    @Override
    public boolean isValid(LivingEntity owner) {
        if (!super.isValid(owner)) return false;
        if (!owner.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return false;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        return cap.getMetalFormingMastery() >= ISorcererData.LIQUID_SHIELD_MASTERY;
    }

    @Override
    public Status getStatus(LivingEntity owner) {
        if (!owner.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return Status.FAILURE;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        if (!cap.isChanneling(this) && cap.getEnergy() < (ConfigHolder.SERVER.liquidShieldCost.get().floatValue() + LiquidMetalHandler.surcharge(owner)) * SorcererUtil.sixEyes(cap)) return Status.ENERGY;

        if (!cap.isChanneling(this)) {
            boolean ready = owner.level().isClientSide
                    ? ClientWrapper.isLiquidMetalReady(owner)
                    : LiquidMetalHandler.isAvailable(owner);

            if (!ready) return Status.FAILURE;
        }
        return super.getStatus(owner);
    }

    @Override
    public void run(LivingEntity owner) {

    }

    @Override
    public void onStart(LivingEntity owner) {
        if (owner.level().isClientSide) return;

        float surcharge = LiquidMetalHandler.surcharge(owner);

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        cap.useEnergy(ConfigHolder.SERVER.liquidShieldCost.get().floatValue() + surcharge);

        if (surcharge > 0.0F) {
            LiquidMetalHandler.ensure(owner);
        }
        LiquidMetalHandler.deploy(owner, 1);

        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.PLAYERS, 0.6F, 1.3F);
    }

    @Override
    public void onStop(LivingEntity owner) {
        if (owner.level().isClientSide) return;

        LiquidMetalHandler.retire(owner, owner.getEyePosition());

        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.NETHERITE_BLOCK_BREAK, SoundSource.PLAYERS, 0.5F, 1.2F);
    }

    @Override
    public float getCost(LivingEntity owner) {
        return 0.0F;
    }

    @Override
    public MenuType getMenuType() {
        return MenuType.J2TSU;
    }

    @Override
    public Classification getClassification() {
        return Classification.NONE;
    }
}
