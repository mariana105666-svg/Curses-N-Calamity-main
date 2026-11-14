package radon.jujutsu_kaisen.ability.blood_manipulation;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.ability.MenuType;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.blood.BloodManipulationHandler;
import radon.jujutsu_kaisen.blood.BloodType;
import radon.jujutsu_kaisen.blood.ConvergenceHandler;
import radon.jujutsu_kaisen.config.ConfigHolder;
import radon.jujutsu_kaisen.damage.JJKDamageSources;
import radon.jujutsu_kaisen.entity.effect.ConvergenceOrbEntity;

import java.util.List;

public class Supernova extends Ability {
    private static final float RED = 0.62F;
    private static final float GREEN = 0.05F;
    private static final float BLUE = 0.09F;

    public static final double BLAST = 3.2D;

    private static final float BURST = 2.5F;

    private static final double PICK = 48.0D;
    private static final double TOLERANCE = 2.0D;
    private static final double AHEAD = 2.6D;
    private static final double KNOCKBACK = 1.1D;
    private static final float FALLOFF = 0.3F;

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
        return target != null && !target.isDeadOrDying() && owner.distanceTo(target) < 24.0F
                && !ConvergenceHandler.orbs(owner).isEmpty();
    }

    @Override
    public ActivationType getActivationType(LivingEntity owner) {
        return ActivationType.INSTANT;
    }

    @Override
    public Status getStatus(LivingEntity owner) {
        if (ConvergenceHandler.orbs(owner).isEmpty()) return Status.FAILURE;

        return super.getStatus(owner);
    }

    public static void detonate(LivingEntity owner, Vec3 at, float power, BloodType blood, Ability source) {
        owner.level().addFreshEntity(new radon.jujutsu_kaisen.entity.effect.BloodBurstEntity(owner.level(), at,
                radon.jujutsu_kaisen.entity.effect.ConvergenceOrbEntity.SIZE * BURST));

        if (owner.level() instanceof ServerLevel level) {
            level.sendParticles(new net.minecraft.core.particles.DustParticleOptions(
                            new org.joml.Vector3f(RED, GREEN, BLUE), 2.4F),
                    at.x, at.y, at.z, 70, BLAST * 0.25D, BLAST * 0.25D, BLAST * 0.25D, 0.0D);
            level.sendParticles(new net.minecraft.core.particles.DustParticleOptions(
                            new org.joml.Vector3f(RED * 0.6F, 0.02F, 0.03F), 1.3F),
                    at.x, at.y, at.z, 50, BLAST * 0.5D, BLAST * 0.5D, BLAST * 0.5D, 0.0D);
        }

        float damage = ConfigHolder.SERVER.bloodSupernovaDamage.get().floatValue() * power;

        for (Entity entity : owner.level().getEntities(owner, new AABB(at, at).inflate(BLAST))) {
            if (!(entity instanceof LivingEntity living)) continue;

            Vec3 centre = entity.position().add(0.0D, entity.getBbHeight() * 0.5D, 0.0D);

            double reach = centre.distanceTo(at) - entity.getBbWidth() * 0.5D;

            if (reach > BLAST) continue;

            float factor = 1.0F - (1.0F - FALLOFF) * (float) Math.max(0.0D, reach) / (float) BLAST;

            entity.hurt(JJKDamageSources.indirectJujutsuAttack(owner, owner, source), damage * factor);

            BloodManipulationHandler.poison(blood, living);

            Vec3 away = centre.subtract(at);

            if (away.lengthSqr() < 1.0E-4D) away = new Vec3(0.0D, 1.0D, 0.0D);

            away = away.normalize().scale(KNOCKBACK * factor);

            entity.push(away.x, Math.max(0.35D, away.y), away.z);
            entity.hurtMarked = true;
        }

        owner.level().playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.0F, 1.4F);
    }

    private void blow(LivingEntity owner, ConvergenceOrbEntity orb) {
        Vec3 at = orb.position();

        BloodType blood = orb.getBlood();

        orb.burst();

        detonate(owner, at, this.getPower(owner), blood, JJKAbilities.SUPERNOVA.get());
    }

    @Override
    public void run(LivingEntity owner) {
        if (owner.level().isClientSide) return;

        if (owner.isShiftKeyDown()) {
            List<ConvergenceOrbEntity> loose = ConvergenceHandler.detached(owner);

            if (loose.isEmpty()) return;

            for (ConvergenceOrbEntity orb : loose) this.blow(owner, orb);
            return;
        }

        ConvergenceOrbEntity aimed = ConvergenceHandler.looking(owner, PICK, TOLERANCE);

        if (aimed != null) {
            this.blow(owner, aimed);
            return;
        }

        List<ConvergenceOrbEntity> orbs = ConvergenceHandler.following(owner);

        if (orbs.isEmpty()) return;

        ConvergenceOrbEntity orb = orbs.get(orbs.size() - 1);

        Vec3 at = owner.getEyePosition().add(owner.getLookAngle().scale(AHEAD));

        orb.setPos(at.x, at.y, at.z);

        this.blow(owner, orb);
    }

    @Override
    public float getCost(LivingEntity owner) {
        return ConfigHolder.SERVER.bloodSupernovaCost.get().floatValue();
    }

    @Override
    public int getCooldown() {
        return 120;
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
