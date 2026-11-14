package radon.jujutsu_kaisen.ability.construction;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.client.ClientWrapper;
import radon.jujutsu_kaisen.construction.LiquidMetalHandler;
import radon.jujutsu_kaisen.ability.MenuType;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.entity.projectile.LiquidMetalSpearProjectile;
import radon.jujutsu_kaisen.util.HelperMethods;
import radon.jujutsu_kaisen.util.RotationUtil;

public class MetalSpears extends Ability implements Ability.ICharged {
    public static final int CHARGE_TIME = 30;
    public static final double RANGE = 48.0D;

    public static final Vec3[] OFFSETS = {
            new Vec3(-0.58D, 0.30D, -0.35D),
            new Vec3(0.58D, 0.30D, -0.35D),
            new Vec3(-0.80D, -0.26D, -0.55D),
            new Vec3(0.80D, -0.26D, -0.55D)
    };

    public static Vec3 rotate(Vec3 offset, float yaw) {
        double radians = yaw * (Math.PI / 180.0D);

        double sin = Math.sin(radians);
        double cos = Math.cos(radians);

        return new Vec3(offset.x * cos - offset.z * sin, offset.y, offset.x * sin + offset.z * cos);
    }

    public static Vec3 convergence(LivingEntity owner) {
        Vec3 start = owner.getEyePosition();
        Vec3 look = RotationUtil.getTargetAdjustedLookAngle(owner);
        Vec3 end = start.add(look.scale(RANGE));

        HitResult result = RotationUtil.getHitResult(owner, start, end);

        if (result.getType() == HitResult.Type.MISS) return end;

        return result.getLocation();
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
        if (target == null || target.isDeadOrDying()) return false;
        if (!owner.hasLineOfSight(target)) return false;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        if (cap.isChanneling(this)) return this.getCharge(owner) < CHARGE_TIME;

        return HelperMethods.RANDOM.nextInt(40) == 0;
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

        return cap.getMetalFormingMastery() >= ISorcererData.METAL_SPEAR_MASTERY;
    }

    @Override
    public Status getStatus(LivingEntity owner) {
        if (!owner.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return Status.FAILURE;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        if (!cap.isChanneling(this) && cap.getEnergy() < LiquidMetalHandler.surcharge(owner)) return Status.ENERGY;

        boolean ready = owner.level().isClientSide
                ? ClientWrapper.isLiquidMetalReady(owner)
                : LiquidMetalHandler.isAvailable(owner);

        if (!ready) return Status.FAILURE;

        return super.getStatus(owner);
    }

    @Override
    public void run(LivingEntity owner) {
        if (!(owner instanceof Player) || !owner.level().isClientSide) return;

        int charge = Math.min(CHARGE_TIME, this.getCharge(owner));

        ClientWrapper.setOverlayMessage(charge >= CHARGE_TIME
                ? Component.translatable(String.format("chat.%s.metal_spears_ready", JujutsuKaisen.MOD_ID))
                : Component.translatable(String.format("chat.%s.metal_spears_charge", JujutsuKaisen.MOD_ID),
                        Math.round(100.0F * charge / CHARGE_TIME)), false);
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
    }

    @Override
    public boolean onRelease(LivingEntity owner) {
        if (owner.level().isClientSide) return false;
        if (this.getCharge(owner) < CHARGE_TIME) return false;

        Vec3 convergence = convergence(owner);

        float power = this.getPower(owner);
        float yaw = owner.getYRot();

        for (Vec3 offset : OFFSETS) {
            Vec3 rotated = rotate(offset, yaw);

            LiquidMetalSpearProjectile spear = new LiquidMetalSpearProjectile(owner, power,
                    owner.getEyePosition().add(rotated), convergence);

            owner.level().addFreshEntity(spear);
        }

        LiquidMetalHandler.deploy(owner, OFFSETS.length);

        owner.getCapability(SorcererDataHandler.INSTANCE).ifPresent(cap ->
                cap.addMetalFormingMastery(ISorcererData.METAL_SPEAR_PER_USE));

        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 0.7F, 1.4F);

        return true;
    }

    @Override
    public float getCost(LivingEntity owner) {
        return 120.0F / CHARGE_TIME;
    }

    @Override
    public int getCooldown() {
        return 140;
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
