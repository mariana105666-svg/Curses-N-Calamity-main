package radon.jujutsu_kaisen.ability.construction;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.ability.MenuType;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.client.ClientWrapper;
import radon.jujutsu_kaisen.config.ConfigHolder;
import radon.jujutsu_kaisen.construction.LiquidMetalHandler;

public class LiquidShield extends Ability implements Ability.IChannelened {
    public static final int FORM_TIME = 12;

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

        if (cap.isChanneling(this)) return owner.getHealth() / owner.getMaxHealth() < 0.6F;

        return owner.getHealth() / owner.getMaxHealth() < 0.4F;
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

        if (!cap.isChanneling(this) && cap.getEnergy() < LiquidMetalHandler.surcharge(owner)) return Status.ENERGY;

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

        if (surcharge > 0.0F) {
            ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

            cap.useEnergy(surcharge);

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
        return ConfigHolder.SERVER.liquidShieldDrain.get().floatValue() / 20.0F;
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
