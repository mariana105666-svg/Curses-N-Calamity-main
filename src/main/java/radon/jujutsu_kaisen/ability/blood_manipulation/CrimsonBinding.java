package radon.jujutsu_kaisen.ability.blood_manipulation;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.ability.MenuType;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.blood.BloodManipulationHandler;
import radon.jujutsu_kaisen.blood.BloodType;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.client.ClientWrapper;
import radon.jujutsu_kaisen.config.ConfigHolder;
import radon.jujutsu_kaisen.entity.effect.BloodBagThrowEntity;
import radon.jujutsu_kaisen.entity.effect.CrimsonBindingEntity;
import radon.jujutsu_kaisen.item.BloodBagItem;
import radon.jujutsu_kaisen.item.JJKItems;
import radon.jujutsu_kaisen.util.HelperMethods;
import radon.jujutsu_kaisen.util.RotationUtil;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class CrimsonBinding extends Ability implements Ability.ICharged {
    public static final int CHARGE = 60;

    private static final float THROW_SPEED = 1.1F;
    private static final float THROW_LOFT = 0.18F;

    private static final float GATHER_RADIUS = 1.6F;
    private static final float GATHER_CORE = 0.25F;

    private static final float RED = 0.62F;
    private static final float GREEN = 0.05F;
    private static final float BLUE = 0.09F;

    private static final int AI_CHANCE = 40;

    private final Set<UUID> thrownServer = new HashSet<>();
    private final Set<UUID> thrownClient = new HashSet<>();
    private final Set<UUID> charging = new HashSet<>();

    @Override
    public boolean isScalable(LivingEntity owner) {
        return false;
    }

    @Override
    public boolean usesHands() {
        return true;
    }

    @Override
    public boolean shouldTrigger(PathfinderMob owner, @Nullable LivingEntity target) {
        if (target == null || target.isDeadOrDying()) return false;

        if (JJKAbilities.isChanneling(owner, this)) {
            if (this.thrownServer.contains(owner.getUUID())) return false;

            return this.getCharge(owner) < CHARGE;
        }

        if (owner.distanceTo(target) >= 16.0F || !owner.hasLineOfSight(target)) return false;
        if (HelperMethods.RANDOM.nextInt(AI_CHANCE) != 0) return false;

        if (HelperMethods.RANDOM.nextBoolean()) {
            this.charging.add(owner.getUUID());
        } else {
            this.charging.remove(owner.getUUID());
        }
        return true;
    }

    @Override
    public ActivationType getActivationType(LivingEntity owner) {
        return ActivationType.CHANNELED;
    }

    private static float health() {
        return ConfigHolder.SERVER.bloodBindingHealth.get().floatValue();
    }

    private boolean holdingBag(LivingEntity owner) {
        if (!owner.level().isClientSide && this.charging.contains(owner.getUUID())) return false;

        return owner.getOffhandItem().is(JJKItems.BLOOD_BAG.get());
    }

    private Set<UUID> thrown(LivingEntity owner) {
        return owner.level().isClientSide ? this.thrownClient : this.thrownServer;
    }

    private float ratio(LivingEntity owner) {
        return Math.min(1.0F, (float) this.getCharge(owner) / CHARGE);
    }

    @Override
    public Status getStatus(LivingEntity owner) {
        if (holdingBag(owner) || this.thrown(owner).contains(owner.getUUID())) return super.getStatus(owner);

        if (BloodManipulationHandler.isRestricted(owner)) return Status.FAILURE;
        if (!BloodManipulationHandler.canPay(owner, health())) return Status.FAILURE;

        return super.getStatus(owner);
    }

    @Override
    public float getCost(LivingEntity owner) {
        if (holdingBag(owner)) return 0.0F;

        return BloodManipulationHandler.energyCost(owner, ConfigHolder.SERVER.bloodBindingCost.get().floatValue());
    }

    @Override
    public void onStart(LivingEntity owner) {
        if (!holdingBag(owner)) return;

        this.thrown(owner).add(owner.getUUID());

        owner.swing(InteractionHand.OFF_HAND);

        if (owner.level().isClientSide) return;

        ItemStack stack = owner.getOffhandItem();

        BloodType blood = BloodBagItem.getType(stack);

        boolean creative = owner instanceof Player player && player.getAbilities().instabuild;

        if (!creative) stack.shrink(1);

        Vec3 look = RotationUtil.getTargetAdjustedLookAngle(owner);

        Vec3 velocity = look.scale(THROW_SPEED).add(0.0D, THROW_LOFT, 0.0D);

        owner.level().addFreshEntity(new BloodBagThrowEntity(owner, blood, velocity));

        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.8F, 0.6F);

        if (!creative) {
            owner.getCapability(SorcererDataHandler.INSTANCE).ifPresent(cap -> cap.addCooldown(this));
        }
    }

    @Override
    public void run(LivingEntity owner) {
        if (this.thrown(owner).contains(owner.getUUID())) return;

        int charge = this.getCharge(owner);

        float ratio = this.ratio(owner);

        if (owner.level().isClientSide) {
            if (owner instanceof Player) {
                ClientWrapper.setOverlayMessage(Component.translatable(String.format("chat.%s.charge", JujutsuKaisen.MOD_ID),
                        Math.round(ratio * 100)), false);
            }
            return;
        }

        this.gather(owner, ratio);

        if (charge % 12 == 0 && charge < CHARGE) {
            owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                    SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.PLAYERS, 0.5F, 0.6F + ratio * 0.5F);
        }

        if (charge == CHARGE) {
            owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                    SoundEvents.HONEY_BLOCK_PLACE, SoundSource.PLAYERS, 1.0F, 0.5F);
        }
    }

    private void gather(LivingEntity owner, float ratio) {
        if (!(owner.level() instanceof ServerLevel level)) return;

        Vec3 look = RotationUtil.getTargetAdjustedLookAngle(owner);

        Vec3 centre = owner.getEyePosition().add(look.scale(0.9D)).subtract(0.0D, 0.35D, 0.0D);

        float radius = Mth.lerp(ratio, GATHER_RADIUS, GATHER_CORE);

        DustParticleOptions drop = new DustParticleOptions(new Vector3f(RED, GREEN, BLUE), 0.7F + ratio * 0.6F);

        for (int index = 0; index < 3; index++) {
            Vec3 offset = new Vec3(HelperMethods.RANDOM.nextGaussian(), HelperMethods.RANDOM.nextGaussian(), HelperMethods.RANDOM.nextGaussian());

            if (offset.lengthSqr() < 1.0E-4D) continue;

            Vec3 point = centre.add(offset.normalize().scale(radius));

            level.sendParticles(drop, point.x, point.y, point.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }

        int pooled = Math.round(ratio * 4.0F);

        if (pooled > 0) {
            level.sendParticles(new DustParticleOptions(new Vector3f(RED * 0.8F, GREEN, BLUE), 0.9F + ratio),
                    centre.x, centre.y, centre.z, pooled, GATHER_CORE * 0.5D, GATHER_CORE * 0.5D, GATHER_CORE * 0.5D, 0.0D);
        }
    }

    @Override
    public boolean onRelease(LivingEntity owner) {
        if (!owner.level().isClientSide && owner instanceof PathfinderMob) this.charging.remove(owner.getUUID());

        if (this.thrown(owner).remove(owner.getUUID())) return false;

        if (this.getCharge(owner) < CHARGE) {
            if (!owner.level().isClientSide) {
                owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                        SoundEvents.HONEY_BLOCK_BREAK, SoundSource.PLAYERS, 0.5F, 1.2F);
            }
            return false;
        }

        owner.swing(InteractionHand.MAIN_HAND);

        if (owner.level().isClientSide) return true;

        BloodManipulationHandler.pay(owner, health());

        Vec3 look = RotationUtil.getTargetAdjustedLookAngle(owner);

        Vec3 origin = owner.getEyePosition().add(look.scale(1.5D));

        owner.level().addFreshEntity(new CrimsonBindingEntity(owner, origin, look, BloodManipulationHandler.type(owner)));

        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.PLAYERS, 1.0F, 0.5F);

        return true;
    }

    @Override
    public int getCooldown() {
        return 220;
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
