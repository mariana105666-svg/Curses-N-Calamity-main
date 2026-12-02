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
import radon.jujutsu_kaisen.entity.effect.TrueSphereEntity;

public class TrueSphere extends Ability {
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
        return target != null && !target.isDeadOrDying() && owner.distanceTo(target) < 24.0F;
    }

    @Override
    public ActivationType getActivationType(LivingEntity owner) {
        return ActivationType.INSTANT;
    }

    @Override
    public boolean isValid(LivingEntity owner) {
        if (!super.isValid(owner)) return false;
        if (!owner.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return false;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        return cap.getMetalFormingMastery() >= ISorcererData.TRUE_SPHERE_MASTERY;
    }

    @Override
    public Status getStatus(LivingEntity owner) {
        if (!owner.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return Status.FAILURE;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        if (active(owner)) return Status.SUCCESS;

        return super.getStatus(owner);
    }

    private static boolean active(LivingEntity owner) {
        if (!owner.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return false;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        return cap.hasSummonOfClass(TrueSphereEntity.class);
    }

    @Override
    public float getCost(LivingEntity owner) {
        return active(owner) || ThreefoldSureHit.inDomain(owner) ? 0.0F : 900.0F;
    }

    @Override
    public int getRealCooldown(LivingEntity owner) {
        return active(owner) || ThreefoldSureHit.inDomain(owner) ? 0 : super.getRealCooldown(owner);
    }

    @Override
    public void run(LivingEntity owner) {
        if (ThreefoldSureHit.deploy(owner, JJKAbilities.THREEFOLD_TRUE_SPHERE.get())) return;

        if (owner.level().isClientSide) return;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        if (cap.hasSummonOfClass(TrueSphereEntity.class)) {
            for (TrueSphereEntity existing : cap.getSummonsByClass(TrueSphereEntity.class)) {
                existing.discard();
            }

            owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                    SoundEvents.NETHERITE_BLOCK_BREAK, SoundSource.PLAYERS, 1.2F, 0.5F);
            return;
        }

        TrueSphereEntity sphere = new TrueSphereEntity(owner, this.getPower(owner));

        owner.level().addFreshEntity(sphere);

        cap.addSummon(sphere);

        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.RESPAWN_ANCHOR_DEPLETE.get(), SoundSource.PLAYERS, 1.4F, 0.4F);
    }

    @Override
    public int getCooldown() {
        return 600;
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
