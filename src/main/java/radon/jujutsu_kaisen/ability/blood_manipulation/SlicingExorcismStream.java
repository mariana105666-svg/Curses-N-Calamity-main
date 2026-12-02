package radon.jujutsu_kaisen.ability.blood_manipulation;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.MenuType;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.blood.BloodManipulationHandler;
import radon.jujutsu_kaisen.blood.ConvergenceHandler;
import radon.jujutsu_kaisen.config.ConfigHolder;
import radon.jujutsu_kaisen.entity.effect.SlicingExorcismStreamEntity;
import radon.jujutsu_kaisen.util.RotationUtil;

public class SlicingExorcismStream extends Ability {
    private static final double MERGE = 1.6D;

    @Override
    public boolean isScalable(LivingEntity owner) {
        return true;
    }

    @Override
    public boolean usesHands() {
        return false;
    }

    @Override
    public boolean shouldTrigger(PathfinderMob owner, @Nullable LivingEntity target) {
        return target != null && !target.isDeadOrDying() && owner.hasLineOfSight(target)
                && owner.distanceTo(target) <= SlicingExorcismStreamEntity.RANGE
                && ConvergenceHandler.count(owner) > 0;
    }

    @Override
    public ActivationType getActivationType(LivingEntity owner) {
        return ActivationType.INSTANT;
    }

    @Override
    public Status getStatus(LivingEntity owner) {
        if (BloodManipulationHandler.isRestricted(owner)) return Status.FAILURE;
        if (ConvergenceHandler.following(owner).isEmpty()) return Status.FAILURE;

        return super.getStatus(owner);
    }

    @Override
    public void run(LivingEntity owner) {
        if (owner.level().isClientSide) return;

        if (!ConvergenceHandler.consume(owner)) return;

        Vec3 look = RotationUtil.getTargetAdjustedLookAngle(owner);

        Vec3 origin = owner.getEyePosition().subtract(0.0D, 0.3D, 0.0D).add(look.scale(MERGE));

        owner.level().addFreshEntity(new SlicingExorcismStreamEntity(owner, this.getPower(owner), origin, look));

        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 0.5F);
    }

    @Override
    public float getCost(LivingEntity owner) {
        return ConfigHolder.SERVER.bloodStreamCost.get().floatValue();
    }

    @Override
    public int getCooldown() {
        return 160;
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
