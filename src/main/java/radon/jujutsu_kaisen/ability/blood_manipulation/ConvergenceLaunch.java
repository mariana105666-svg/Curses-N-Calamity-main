package radon.jujutsu_kaisen.ability.blood_manipulation;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.MenuType;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.blood.ConvergenceHandler;
import radon.jujutsu_kaisen.config.ConfigHolder;
import radon.jujutsu_kaisen.entity.effect.ConvergenceOrbEntity;

import java.util.List;

public class ConvergenceLaunch extends Ability {
    public static final double RANGE = 48.0D;

    private static final double CLEARANCE = 0.6D;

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
        return ActivationType.INSTANT;
    }

    @Override
    public Status getStatus(LivingEntity owner) {
        if (ConvergenceHandler.following(owner).isEmpty()) return Status.FAILURE;

        return super.getStatus(owner);
    }

    public static Vec3 aim(LivingEntity owner) {
        Vec3 eye = owner.getEyePosition();
        Vec3 look = owner.getLookAngle();

        HitResult result = owner.pick(RANGE, 0.0F, false);

        if (result.getType() == HitResult.Type.MISS) return eye.add(look.scale(RANGE));

        Vec3 hit = result.getLocation();

        double distance = Math.max(0.0D, hit.distanceTo(eye) - CLEARANCE);

        return eye.add(look.scale(distance));
    }

    @Override
    public void run(LivingEntity owner) {
        if (owner.level().isClientSide) return;

        List<ConvergenceOrbEntity> orbs = ConvergenceHandler.following(owner);

        if (orbs.isEmpty()) return;

        orbs.get(orbs.size() - 1).launch(aim(owner));

        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, SoundSource.PLAYERS, 0.7F, 1.2F);
    }

    @Override
    public float getCost(LivingEntity owner) {
        return ConfigHolder.SERVER.bloodLaunchCost.get().floatValue();
    }

    @Override
    public int getCooldown() {
        return 40;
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
