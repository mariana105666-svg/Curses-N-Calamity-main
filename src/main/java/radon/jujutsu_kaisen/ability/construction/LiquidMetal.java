package radon.jujutsu_kaisen.ability.construction;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.MenuType;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.config.ConfigHolder;
import radon.jujutsu_kaisen.construction.LiquidMetalHandler;

public class LiquidMetal extends Ability implements Ability.IToggled {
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
        return target != null && target.isAlive();
    }

    @Override
    public ActivationType getActivationType(LivingEntity owner) {
        return ActivationType.TOGGLED;
    }

    @Override
    public boolean isValid(LivingEntity owner) {
        if (!super.isValid(owner)) return false;
        if (!owner.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return false;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        if (cap.getMetalFormingMastery() < ISorcererData.LIQUID_METAL_MASTERY) return false;

        return cap.getConstructedMetal() >= ConfigHolder.SERVER.liquidMetalRequirement.get();
    }

    @Override
    public Status getStatus(LivingEntity owner) {
        if (!owner.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return Status.FAILURE;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        if (!cap.hasToggled(this) && cap.getEnergy() < ConfigHolder.SERVER.liquidMetalCost.get().floatValue()) {
            return Status.ENERGY;
        }
        return super.getStatus(owner);
    }

    @Override
    public void run(LivingEntity owner) {

    }

    @Override
    public float getCost(LivingEntity owner) {
        return 0.0F;
    }

    @Override
    public void onEnabled(LivingEntity owner) {
        if (!owner.level().isClientSide && !LiquidMetalHandler.consumePrepaid(owner)) {
            owner.getCapability(SorcererDataHandler.INSTANCE).ifPresent(cap ->
                    cap.useEnergy(ConfigHolder.SERVER.liquidMetalCost.get().floatValue()));
        }

        if (!owner.level().isClientSide) {
            owner.getCapability(SorcererDataHandler.INSTANCE).ifPresent(cap ->
                    cap.addMetalFormingMastery(ISorcererData.LIQUID_METAL_PER_USE));
        }

        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.LAVA_AMBIENT, SoundSource.PLAYERS, 0.6F, 1.4F);
    }

    @Override
    public void onDisabled(LivingEntity owner) {
        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.LAVA_EXTINGUISH, SoundSource.PLAYERS, 0.5F, 1.3F);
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
