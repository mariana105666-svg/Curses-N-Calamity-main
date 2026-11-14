package radon.jujutsu_kaisen.ability.blood_manipulation;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.ability.MenuType;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.blood.BloodManipulationHandler;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.config.ConfigHolder;
import radon.jujutsu_kaisen.entity.effect.BloodChakramEntity;
import radon.jujutsu_kaisen.util.RotationUtil;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SlicingExorcismChakram extends Ability implements Ability.IChannelened {
    public static final int CHARGE_TIME = 16;

    private static final double REACH = 1.1D;
    private static final double SIDE = 0.45D;

    private static final Map<UUID, Integer> SPINNING = new HashMap<>();

    @Override
    public boolean isScalable(LivingEntity owner) {
        return true;
    }

    @Override
    public boolean usesHands() {
        return true;
    }

    @Override
    public boolean shouldTrigger(PathfinderMob owner, @Nullable LivingEntity target) {
        return target != null && !target.isDeadOrDying() && owner.hasLineOfSight(target)
                && owner.distanceTo(target) < 36.0F;
    }

    @Override
    public ActivationType getActivationType(LivingEntity owner) {
        return ActivationType.CHANNELED;
    }

    private static float health() {
        return ConfigHolder.SERVER.bloodEdgeHealth.get().floatValue() * 0.5F;
    }

    @Override
    public Status getStatus(LivingEntity owner) {
        if (BloodManipulationHandler.isRestricted(owner)) return Status.FAILURE;

        if (!JJKAbilities.isChanneling(owner, this) && !BloodManipulationHandler.canPay(owner, health())) return Status.FAILURE;

        return super.getStatus(owner);
    }

    private static Vec3 grip(LivingEntity owner) {
        Vec3 look = RotationUtil.getTargetAdjustedLookAngle(owner);

        Vec3 flat = new Vec3(-look.z, 0.0D, look.x);

        if (flat.lengthSqr() < 1.0E-6D) flat = new Vec3(1.0D, 0.0D, 0.0D);

        return owner.getEyePosition().subtract(0.0D, 0.25D, 0.0D)
                .add(look.scale(REACH)).add(flat.normalize().scale(SIDE));
    }

    private static @Nullable BloodChakramEntity spinning(LivingEntity owner) {
        Integer identifier = SPINNING.get(owner.getUUID());

        if (identifier == null) return null;

        if (owner.level().getEntity(identifier) instanceof BloodChakramEntity blade && !blade.isRemoved()) return blade;

        SPINNING.remove(owner.getUUID());

        return null;
    }

    @Override
    public void onStart(LivingEntity owner) {
        if (owner.level().isClientSide) return;

        BloodManipulationHandler.pay(owner, health());

        Vec3 look = RotationUtil.getTargetAdjustedLookAngle(owner);

        BloodChakramEntity blade = new BloodChakramEntity(owner, this.getPower(owner), grip(owner), look, true);

        owner.level().addFreshEntity(blade);

        SPINNING.put(owner.getUUID(), blade.getId());

        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.HONEY_BLOCK_PLACE, SoundSource.PLAYERS, 0.8F, 1.3F);
    }

    @Override
    public void onStop(LivingEntity owner) {
        if (owner.level().isClientSide) return;

        BloodChakramEntity blade = spinning(owner);

        SPINNING.remove(owner.getUUID());

        if (blade != null) blade.burst();
    }

    private void throwBlade(LivingEntity owner, BloodChakramEntity blade) {
        SPINNING.remove(owner.getUUID());

        blade.release(RotationUtil.getTargetAdjustedLookAngle(owner));

        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 1.3F);

        owner.getCapability(SorcererDataHandler.INSTANCE).ifPresent(cap -> cap.channel(this));
    }

    @Override
    public void run(LivingEntity owner) {
        if (owner.level().isClientSide) return;

        BloodChakramEntity blade = spinning(owner);

        if (blade == null) return;

        int charge = this.getCharge(owner);

        if (charge >= CHARGE_TIME) {
            this.throwBlade(owner, blade);
            return;
        }

        blade.wind(grip(owner), RotationUtil.getTargetAdjustedLookAngle(owner), (float) charge / CHARGE_TIME);

        if (charge % 4 == 0) {
            owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                    SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.PLAYERS, 0.4F,
                    1.0F + (float) charge / CHARGE_TIME);
        }
    }

    @Override
    public float getCost(LivingEntity owner) {
        return BloodManipulationHandler.energyCost(owner, ConfigHolder.SERVER.bloodChakramCost.get().floatValue()) / CHARGE_TIME;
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
