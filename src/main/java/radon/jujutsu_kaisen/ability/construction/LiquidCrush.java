package radon.jujutsu_kaisen.ability.construction;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.ability.MenuType;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.client.ClientWrapper;
import radon.jujutsu_kaisen.construction.LiquidMetalHandler;
import radon.jujutsu_kaisen.entity.projectile.LiquidCrushProjectile;
import radon.jujutsu_kaisen.util.RotationUtil;

public class LiquidCrush extends Ability {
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
        return target != null && !target.isDeadOrDying() && owner.hasLineOfSight(target);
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

        return cap.getMetalFormingMastery() >= ISorcererData.METAL_CAGE_MASTERY;
    }

    @Override
    public Status getStatus(LivingEntity owner) {
        if (!owner.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return Status.FAILURE;

        if (ThreefoldSureHit.inDomain(owner)) return super.getStatus(owner);

        boolean ready = owner.level().isClientSide
                ? ClientWrapper.isLiquidMetalReady(owner)
                : LiquidMetalHandler.isAvailable(owner);

        if (!ready) return Status.FAILURE;

        return super.getStatus(owner);
    }

    @Override
    public void run(LivingEntity owner) {
        if (ThreefoldSureHit.deploy(owner, JJKAbilities.THREEFOLD_METAL_CAGE.get())) return;

        if (owner.level().isClientSide) return;

        Vec3 look = RotationUtil.getTargetAdjustedLookAngle(owner);

        Vec3 origin = owner.getEyePosition().add(look.scale(0.6D));

        LiquidMetalHandler.ensure(owner);
        LiquidMetalHandler.deploy(owner, 1);

        owner.level().addFreshEntity(new LiquidCrushProjectile(owner, this.getPower(owner), origin, look));

        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.8F, 0.6F);
    }

    @Override
    public float getCost(LivingEntity owner) {
        if (ThreefoldSureHit.inDomain(owner)) return 0.0F;

        return 260.0F + LiquidMetalHandler.surcharge(owner);
    }

    @Override
    public int getCooldown() {
        return 240;
    }

    @Override
    public int getRealCooldown(LivingEntity owner) {
        return ThreefoldSureHit.inDomain(owner) ? 0 : super.getRealCooldown(owner);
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
