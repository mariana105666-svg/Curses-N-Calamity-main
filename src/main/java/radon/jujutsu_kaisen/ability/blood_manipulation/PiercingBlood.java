package radon.jujutsu_kaisen.ability.blood_manipulation;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.ability.MenuType;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.blood.BloodManipulationHandler;
import radon.jujutsu_kaisen.blood.ConvergenceHandler;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.client.ClientWrapper;
import radon.jujutsu_kaisen.config.ConfigHolder;
import radon.jujutsu_kaisen.entity.effect.ConvergenceOrbEntity;
import radon.jujutsu_kaisen.entity.effect.PiercingBloodEntity;
import radon.jujutsu_kaisen.util.RotationUtil;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class PiercingBlood extends Ability implements Ability.IChannelened {
    public static final int CHARGE_TIME = 3 * 20;

    private static final int BEAM_TIME = 2 * 20;

    private static final double MERGE = 1.1D;
    private static final int ROOTED = 7;

    private static final Map<UUID, Integer> HELD = new HashMap<>();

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
        if (target == null || target.isDeadOrDying()) return false;

        if (JJKAbilities.isChanneling(owner, this)) return this.getCharge(owner) < CHARGE_TIME + BEAM_TIME;

        return owner.hasLineOfSight(target) && !ConvergenceHandler.following(owner).isEmpty();
    }

    @Override
    public ActivationType getActivationType(LivingEntity owner) {
        return ActivationType.CHANNELED;
    }

    @Override
    public Status getStatus(LivingEntity owner) {
        if (BloodManipulationHandler.isRestricted(owner)) return Status.FAILURE;

        if (!JJKAbilities.isChanneling(owner, this) && ConvergenceHandler.following(owner).isEmpty()) return Status.FAILURE;

        return super.getStatus(owner);
    }

    public static Vec3 mouth(LivingEntity owner) {
        Vec3 look = RotationUtil.getTargetAdjustedLookAngle(owner);

        return owner.getEyePosition().subtract(0.0D, 0.25D, 0.0D).add(look.scale(MERGE));
    }

    private static void root(LivingEntity owner) {
        owner.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, ROOTED, false, false, false));

        owner.setDeltaMovement(owner.getDeltaMovement().multiply(0.0D, 1.0D, 0.0D));
        owner.hurtMarked = true;
    }

    private static @Nullable ConvergenceOrbEntity carried(LivingEntity owner) {
        Integer identifier = HELD.get(owner.getUUID());

        if (identifier == null) return null;

        if (owner.level().getEntity(identifier) instanceof ConvergenceOrbEntity orb && !orb.isRemoved()) return orb;

        HELD.remove(owner.getUUID());

        return null;
    }

    private static void stop(LivingEntity owner, Ability ability) {
        owner.getCapability(SorcererDataHandler.INSTANCE).ifPresent(cap -> cap.channel(ability));
    }

    @Override
    public void onStart(LivingEntity owner) {
        if (owner.level().isClientSide) return;

        List<ConvergenceOrbEntity> orbs = ConvergenceHandler.following(owner);

        if (orbs.isEmpty()) return;

        ConvergenceOrbEntity orb = orbs.get(orbs.size() - 1);

        Vec3 at = mouth(owner);

        orb.hold();
        orb.setPos(at.x, at.y, at.z);

        HELD.put(owner.getUUID(), orb.getId());

        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.8F, 0.4F);
    }

    @Override
    public void onStop(LivingEntity owner) {
        if (owner.level().isClientSide) return;

        ConvergenceOrbEntity orb = carried(owner);

        HELD.remove(owner.getUUID());

        if (orb != null) orb.release();
    }

    private void gather(LivingEntity owner, ConvergenceOrbEntity orb, int charge) {
        Vec3 at = mouth(owner);

        orb.setPos(at.x, at.y, at.z);

        if (charge % 10 == 0) {
            owner.level().playSound(null, at.x, at.y, at.z, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP,
                    SoundSource.PLAYERS, 0.5F, 0.5F + (float) charge / CHARGE_TIME * 0.9F);
        }
    }

    private void fire(LivingEntity owner, ConvergenceOrbEntity orb) {
        HELD.remove(owner.getUUID());

        orb.burst();

        Vec3 look = RotationUtil.getTargetAdjustedLookAngle(owner);

        owner.level().addFreshEntity(new PiercingBloodEntity(owner, this.getPower(owner), mouth(owner), look));

        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.2F, 0.4F);
    }

    @Override
    public void run(LivingEntity owner) {
        int charge = this.getCharge(owner);

        if (owner.level().isClientSide) {
            if (owner instanceof Player && charge < CHARGE_TIME) {
                ClientWrapper.setOverlayMessage(Component.translatable(String.format("chat.%s.charge", JujutsuKaisen.MOD_ID),
                        Math.round((float) charge / CHARGE_TIME * 100)), false);
            }
            return;
        }

        root(owner);

        if (charge > CHARGE_TIME) return;

        ConvergenceOrbEntity orb = carried(owner);

        if (orb == null) {
            stop(owner, this);
            return;
        }

        if (charge < CHARGE_TIME) {
            this.gather(owner, orb, charge);
            return;
        }

        this.fire(owner, orb);
    }

    @Override
    public float getCost(LivingEntity owner) {
        float drain = ConfigHolder.SERVER.bloodPiercingCost.get().floatValue();

        return this.getCharge(owner) < CHARGE_TIME ? drain * 0.25F : drain;
    }

    @Override
    public int getCooldown() {
        return 180;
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
