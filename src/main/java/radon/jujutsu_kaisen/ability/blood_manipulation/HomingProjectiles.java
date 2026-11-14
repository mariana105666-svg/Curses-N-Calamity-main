package radon.jujutsu_kaisen.ability.blood_manipulation;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.MenuType;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.blood.BloodManipulationHandler;

public class HomingProjectiles extends Ability implements Ability.IToggled {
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
        return false;
    }

    @Override
    public ActivationType getActivationType(LivingEntity owner) {
        return ActivationType.TOGGLED;
    }

    @Override
    public Status getStatus(LivingEntity owner) {
        if (!owner.getCapability(radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler.INSTANCE).isPresent()) return Status.FAILURE;

        radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData cap =
                owner.getCapability(radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        if (!cap.hasToggled(this) && BloodManipulationHandler.isRestricted(owner)) return Status.FAILURE;

        return super.getStatus(owner);
    }

    @Override
    public void run(LivingEntity owner) {

    }

    @Override
    public void onEnabled(LivingEntity owner) {
        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.4F, 1.6F);
    }

    @Override
    public void onDisabled(LivingEntity owner) {
        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.4F, 1.6F);
    }

    @Override
    public float getCost(LivingEntity owner) {
        return 0.0F;
    }

    @Override
    public MenuType getMenuType() {
        return MenuType.RADIAL;
    }

    @Override
    public Classification getClassification() {
        return Classification.NONE;
    }
}
