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
import radon.jujutsu_kaisen.entity.effect.ConvergenceOrbEntity;
import radon.jujutsu_kaisen.entity.effect.WingKingBeamEntity;
import radon.jujutsu_kaisen.util.RotationUtil;

import java.util.List;

public class WingKing extends Ability {
    public static final int BEAMS = 4;

    private static final Vec3[] OFFSETS = {
            new Vec3(-0.2D, 0.16D, -0.16D),
            new Vec3(0.2D, 0.16D, -0.16D),
            new Vec3(-0.16D, -0.18D, -0.18D),
            new Vec3(0.16D, -0.18D, -0.18D)
    };

    private static final Vec3[] LAUNCHES = {
            new Vec3(-0.85D, 0.55D, -0.3D),
            new Vec3(0.85D, 0.55D, -0.3D),
            new Vec3(-0.65D, -0.3D, -0.65D),
            new Vec3(0.65D, -0.3D, -0.65D)
    };

    public static Vec3 anchor(LivingEntity owner, int slot, float partialTick) {
        float yaw = net.minecraft.util.Mth.rotLerp(partialTick, owner.yBodyRotO, owner.yBodyRot);

        Vec3 base = new Vec3(net.minecraft.util.Mth.lerp(partialTick, owner.xOld, owner.getX()),
                net.minecraft.util.Mth.lerp(partialTick, owner.yOld, owner.getY()) + owner.getBbHeight() * 0.7D,
                net.minecraft.util.Mth.lerp(partialTick, owner.zOld, owner.getZ()));

        return base.add(rotate(OFFSETS[Math.floorMod(slot, OFFSETS.length)], yaw));
    }

    private static Vec3 rotate(Vec3 offset, float yaw) {
        double radians = yaw * (Math.PI / 180.0D);

        double sin = Math.sin(radians);
        double cos = Math.cos(radians);

        return new Vec3(offset.x * cos - offset.z * sin, offset.y, offset.x * sin + offset.z * cos);
    }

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
        return target != null && !target.isDeadOrDying() && owner.distanceTo(target) < 32.0F;
    }

    @Override
    public ActivationType getActivationType(LivingEntity owner) {
        return ActivationType.INSTANT;
    }

    private static float health() {
        return ConfigHolder.SERVER.bloodWingKingHealth.get().floatValue();
    }

    @Override
    public Status getStatus(LivingEntity owner) {
        if (BloodManipulationHandler.isRestricted(owner)) return Status.FAILURE;
        if (!BloodManipulationHandler.canPay(owner, health())) return Status.FAILURE;

        return super.getStatus(owner);
    }

    private static List<LivingEntity> pick(LivingEntity owner, Vec3 forward) {
        List<LivingEntity> found = new java.util.ArrayList<>();

        for (LivingEntity candidate : owner.level().getEntitiesOfClass(LivingEntity.class,
                owner.getBoundingBox().inflate(WingKingBeamEntity.SEEK))) {
            if (!WingKingBeamEntity.targetable(owner, candidate, forward)) continue;

            found.add(candidate);
        }

        found.sort((first, second) -> Double.compare(WingKingBeamEntity.score(owner, second, forward),
                WingKingBeamEntity.score(owner, first, forward)));

        return found;
    }

    @Override
    public void run(LivingEntity owner) {
        if (owner.level().isClientSide) return;

        BloodManipulationHandler.pay(owner, health());

        Vec3 look = RotationUtil.getTargetAdjustedLookAngle(owner);

        float yaw = owner.getYRot();
        float power = this.getPower(owner);

        List<ConvergenceOrbEntity> orbs = ConvergenceHandler.following(owner);

        List<LivingEntity> targets = pick(owner, look);

        Vec3 back = owner.position().add(0.0D, owner.getBbHeight() * 0.7D, 0.0D);

        for (int index = 0; index < BEAMS; index++) {
            Vec3 origin = back.add(rotate(OFFSETS[index], yaw));
            Vec3 launch = rotate(LAUNCHES[index], yaw);

            LivingEntity target = targets.isEmpty() ? null : targets.get(index % targets.size());

            WingKingBeamEntity beam = new WingKingBeamEntity(owner, power, index, origin, launch, look, target);

            owner.level().addFreshEntity(beam);

            if (index < orbs.size()) orbs.get(index).ride(beam);
        }

        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.0F, 0.6F);
    }

    @Override
    public float getCost(LivingEntity owner) {
        return BloodManipulationHandler.energyCost(owner, ConfigHolder.SERVER.bloodWingKingCost.get().floatValue());
    }

    @Override
    public int getCooldown() {
        return 260;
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
