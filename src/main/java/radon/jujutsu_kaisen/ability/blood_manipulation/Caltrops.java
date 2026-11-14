package radon.jujutsu_kaisen.ability.blood_manipulation;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.MenuType;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.blood.ConvergenceHandler;
import radon.jujutsu_kaisen.config.ConfigHolder;
import radon.jujutsu_kaisen.entity.effect.BloodCaltropEntity;
import radon.jujutsu_kaisen.entity.effect.ConvergenceOrbEntity;

import java.util.List;

public class Caltrops extends Ability {
    private static final double PICK = 48.0D;
    private static final double TOLERANCE = 2.0D;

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
        return false;
    }

    @Override
    public ActivationType getActivationType(LivingEntity owner) {
        return ActivationType.INSTANT;
    }

    @Override
    public Status getStatus(LivingEntity owner) {
        if (ConvergenceHandler.detached(owner).isEmpty()) return Status.FAILURE;

        if (!owner.isShiftKeyDown() && ConvergenceHandler.looking(owner, PICK, TOLERANCE) == null) return Status.FAILURE;

        return super.getStatus(owner);
    }

    private void plant(LivingEntity owner, ConvergenceOrbEntity orb) {
        Vec3 at = orb.position();

        orb.discard();

        owner.level().addFreshEntity(new BloodCaltropEntity(owner, this.getPower(owner), at));

        owner.level().playSound(null, at.x, at.y, at.z,
                SoundEvents.HONEY_BLOCK_PLACE, SoundSource.PLAYERS, 0.8F, 0.7F);
    }

    @Override
    public void run(LivingEntity owner) {
        if (owner.level().isClientSide) return;

        if (owner.isShiftKeyDown()) {
            List<ConvergenceOrbEntity> loose = ConvergenceHandler.detached(owner);

            if (loose.isEmpty()) return;

            for (ConvergenceOrbEntity orb : loose) this.plant(owner, orb);
            return;
        }

        ConvergenceOrbEntity aimed = ConvergenceHandler.looking(owner, PICK, TOLERANCE);

        if (aimed != null) this.plant(owner, aimed);
    }

    @Override
    public float getCost(LivingEntity owner) {
        return ConfigHolder.SERVER.bloodCaltropCost.get().floatValue();
    }

    @Override
    public int getCooldown() {
        return 80;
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
