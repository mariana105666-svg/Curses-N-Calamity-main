package radon.jujutsu_kaisen.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.CursedTechnique;
import radon.jujutsu_kaisen.ability.AbilityHandler;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.entity.base.DomainExpansionEntity;
import radon.jujutsu_kaisen.effect.TechniqueSeal;
import radon.jujutsu_kaisen.JujutsuKaisen;
import net.minecraft.network.chat.Component;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import radon.jujutsu_kaisen.client.particle.CursedEnergyParticle;
import radon.jujutsu_kaisen.damage.JJKDamageSources;
import radon.jujutsu_kaisen.entity.effect.UltraCannonEntity;
import radon.jujutsu_kaisen.entity.effect.MiracleCannonEntity;
import radon.jujutsu_kaisen.entity.effect.MiracleBlastEntity;
import radon.jujutsu_kaisen.entity.effect.PigeonViolaShotEntity;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.util.HelperMethods;
import radon.jujutsu_kaisen.util.SorcererUtil;
import radon.jujutsu_kaisen.config.ConfigHolder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class UltimatePuppetEntity extends PathfinderMob implements GeoEntity {
    public static final float HEIGHT = 12.0F;
    public static final float WIDTH = 5.0F;

    private static final float MODEL_HEIGHT = 41.26907F / 16.0F;

    public static final float SCALE = HEIGHT / MODEL_HEIGHT;

    private static final double EYE_HEIGHT = 38.5D / 16.0D * SCALE;
    private static final double EYE_FORWARD = 6.0D / 16.0D * SCALE;

    private static final double HIP_HEIGHT = 19.0D / 16.0D * SCALE;
    private static final double HIP_FORWARD = 1.0D / 16.0D * SCALE;

    private static final EntityDataAccessor<Integer> DATA_SMASH = SynchedEntityData.defineId(UltimatePuppetEntity.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Integer> DATA_CANNON = SynchedEntityData.defineId(UltimatePuppetEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_CANNON_LOCK = SynchedEntityData.defineId(UltimatePuppetEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_LOCK_YAW = SynchedEntityData.defineId(UltimatePuppetEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_LOCK_PITCH = SynchedEntityData.defineId(UltimatePuppetEntity.class, EntityDataSerializers.FLOAT);

    private static final int CANNON_CHARGE = 2 * 20;
    private static final int CANNON_FIRE = UltraCannonEntity.DURATION + 10;
    private static final int CANNON_TOTAL = CANNON_CHARGE + CANNON_FIRE;

    private static final double ARM_SIDE = 8.0D / 16.0D * SCALE;
    private static final double ARM_HEIGHT = 31.84D / 16.0D * SCALE;
    private static final double ARM_FORWARD = 1.57D / 16.0D * SCALE;
    private static final double ARM_LENGTH = 15.0D / 16.0D * SCALE;

    private static final Vector3f CANNON_COLOR = new Vector3f(1.0F, 0.08F, 0.06F);

    private static final EntityDataAccessor<Integer> DATA_MIRACLE = SynchedEntityData.defineId(UltimatePuppetEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_MIRACLE_MODE = SynchedEntityData.defineId(UltimatePuppetEntity.class, EntityDataSerializers.INT);

    public static final int MIRACLE_NONE = 0;
    public static final int MIRACLE_BEAM = 1;
    public static final int MIRACLE_SLAM = 2;

    private static final int MIRACLE_CHARGE = 4 * 20;
    private static final int MIRACLE_BEAM_FIRE = MiracleCannonEntity.DURATION + 10;
    private static final int MIRACLE_SLAM_DROP = 6;
    private static final int MIRACLE_SLAM_RECOVER = 20;
    private static final int MIRACLE_HOLD_GRACE = 3;
    private static final float MIRACLE_SLAM_PITCH = 70.0F;
    private static final float MIRACLE_ARMS_RAISED = 10.0F;

    private static final double MIRACLE_SLAM_RADIUS = 12.0D;
    public static final float SPECIAL_GRADE_POWER = SorcererUtil.getPower(20000.0F);

    private static final float MIRACLE_SLAM_DAMAGE = 40.0F * SPECIAL_GRADE_POWER;

    private static final float[][] MIRACLE_SLAM_LEAN = {
            {0.0F, 0.0F},
            {4.0F, -10.0F},
            {4.3F, 25.0F},
            {4.8F, 25.0F},
            {5.3F, 0.0F}
    };

    private static final float[][] MIRACLE_SLAM_ARMS = {
            {0.0F, 0.0F},
            {0.5F, 180.0F},
            {4.0F, 180.0F},
            {4.3F, 25.0F},
            {4.8F, 25.0F},
            {5.3F, 0.0F}
    };

    private long miracleHold;
    private boolean miracleLatched;

    private static final EntityDataAccessor<Integer> DATA_VIOLA = SynchedEntityData.defineId(UltimatePuppetEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_VIOLA_ROOT = SynchedEntityData.defineId(UltimatePuppetEntity.class, EntityDataSerializers.BOOLEAN);

    public static final int VIOLA_ORBS = 5;
    private static final int VIOLA_CHARGE = 4 * 20;
    private static final int VIOLA_TIMEOUT = 6 * 20;
    private static final double VIOLA_RING = 4.5D;
    private static final double VIOLA_BEHIND = WIDTH / 2.0D + 2.5D;
    private static final double VIOLA_HEIGHT = HEIGHT * 0.62D;
    private static final double VIOLA_RANGE = 64.0D;
    private static final double VIOLA_CONE = 0.9D;
    private static final double VIOLA_FALLBACK = 40.0D;

    private int violaInFlight;

    private static final EntityDataAccessor<Integer> DATA_SD_TUBES = SynchedEntityData.defineId(UltimatePuppetEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SD_CHARGER = SynchedEntityData.defineId(UltimatePuppetEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SD_PROGRESS = SynchedEntityData.defineId(UltimatePuppetEntity.class, EntityDataSerializers.INT);

    public static final int SD_TUBE_COUNT = 4;
    private static final float SD_TUBE_COST = 250.0F;
    private static final int SD_TUBE_TIME = 2 * 20;
    private static final double SD_TUBE_RANGE = 10.0D;

    @Nullable
    private java.util.UUID pilot;

    private static final int PIERCE_DURATION = 8 * 20;
    private static final Vector3f PIERCE_COLOR = new Vector3f(0.58F, 0.86F, 1.0F);

    private boolean armingCockpit;
    private boolean cockpitActive;

    public boolean isArmingCockpit() {
        return this.armingCockpit;
    }

    public void toggleCockpit(LivingEntity controller) {
        Ability simple = JJKAbilities.SIMPLE_DOMAIN.get();

        if (JJKAbilities.hasToggled(controller, simple)) {
            AbilityHandler.untrigger(controller, simple);
            this.cockpitActive = false;
            return;
        }

        if (this.getSimpleDomainTubes() <= 0) {
            if (controller instanceof Player player) {
                player.displayClientMessage(Component.translatable(String.format("chat.%s.ultimate_puppet.no_tubes", JujutsuKaisen.MOD_ID)), true);
            }
            return;
        }

        this.armingCockpit = true;

        try {
            AbilityHandler.trigger(controller, simple);
        } finally {
            this.armingCockpit = false;
        }

        if (!JJKAbilities.hasToggled(controller, simple)) return;

        this.cockpitActive = true;
        this.entityData.set(DATA_SD_TUBES, this.getSimpleDomainTubes() - 1);

        this.level().playSound(null, controller.getX(), controller.getY(), controller.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.5F, 1.6F);
    }

    @Override
    protected void removePassenger(@NotNull Entity pPassenger) {
        super.removePassenger(pPassenger);

        if (this.level().isClientSide || !this.cockpitActive) return;

        this.cockpitActive = false;

        if (pPassenger instanceof LivingEntity living && JJKAbilities.hasToggled(living, JJKAbilities.SIMPLE_DOMAIN.get())) {
            AbilityHandler.untrigger(living, JJKAbilities.SIMPLE_DOMAIN.get());
        }
    }

    private void pierce(List<LivingEntity> hit, Vec3 point) {
        if (hit.isEmpty()) return;
        if (this.getSimpleDomainTubes() <= 0) return;

        LivingEntity controller = this.getControllingPassenger();

        if (controller == null || !JJKAbilities.hasToggled(controller, JJKAbilities.TUBE_PIERCER.get())) return;

        LivingEntity target = null;
        double closest = Double.MAX_VALUE;

        for (LivingEntity entity : hit) {
            if (!entity.isAlive()) continue;

            double distance = entity.distanceToSqr(point);

            if (distance < closest) {
                closest = distance;
                target = entity;
            }
        }

        if (target == null) return;

        TechniqueSeal.seal(target, PIERCE_DURATION);

        this.entityData.set(DATA_SD_TUBES, this.getSimpleDomainTubes() - 1);

        if (this.level() instanceof ServerLevel level) {
            Vec3 center = target.getBoundingBox().getCenter();

            level.sendParticles(new CursedEnergyParticle.CursedEnergyParticleOptions(PIERCE_COLOR, 1.2F, 1.0F, 12),
                    center.x, center.y, center.z, 0, 0.0D, 0.0D, 0.0D, 0.0D);

            for (int i = 0; i < 20; i++) {
                level.sendParticles(new CursedEnergyParticle.CursedEnergyParticleOptions(PIERCE_COLOR, 0.5F + this.random.nextFloat() * 0.5F, 1.0F, 15),
                        center.x + (this.random.nextDouble() - 0.5D) * target.getBbWidth() * 2.0D,
                        center.y + (this.random.nextDouble() - 0.5D) * target.getBbHeight(),
                        center.z + (this.random.nextDouble() - 0.5D) * target.getBbWidth() * 2.0D,
                        0, 0.0D, 0.0D, 0.0D, 0.0D);
            }

            level.playSound(null, center.x, center.y, center.z, SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 2.0F, 0.6F);
        }
    }

    private static final EntityDataAccessor<Integer> DATA_CHARGE = SynchedEntityData.defineId(UltimatePuppetEntity.class, EntityDataSerializers.INT);

    private static final int CHARGE_DURATION = 75;
    private static final float CHARGE_SPEED = 2.4F;
    private static final int STOMP_INTERVAL = 8;
    private static final double STOMP_SIDE = 4.0D / 16.0D * SCALE;
    private static final double STOMP_RADIUS = 1.5D;
    private static final double STOMP_CRATER = 1.6D;
    private static final float STOMP_DAMAGE = 3.0F * SPECIAL_GRADE_POWER;
    private static final float TRAMPLE_DAMAGE = 12.0F * SPECIAL_GRADE_POWER;
    private static final double TRAMPLE_KNOCKBACK = 3.5D;
    private static final double TRAMPLE_LIFT = 1.2D;

    private final java.util.Set<Integer> trampled = new java.util.HashSet<>();

    private static final EntityDataAccessor<Integer> DATA_LEAP = SynchedEntityData.defineId(UltimatePuppetEntity.class, EntityDataSerializers.INT);

    private static final int LEAP_CROUCH = 12;
    private static final int LEAP_SETTLE = 6;
    private static final int LEAP_RECOVER = 3;
    private static final int LEAP_GRACE = 40;
    private static final float LEAP_LEAN = 20.0F;
    private static final float LEAP_DIP = 3.0F;
    private static final double LEAP_HORIZONTAL = 1.8D;
    private static final double LEAP_VERTICAL = 1.1D;
    private static final int LEAP_FLIGHT = 50;
    private static final int LEAP_LIFTOFF = 4;

    private Vec3 leapDirection = Vec3.ZERO;
    private int leapFlight;
    private static final double LEAP_RADIUS = 3.5D;
    private static final float LEAP_DAMAGE = 8.0F * SPECIAL_GRADE_POWER;

    private int leapLaunched = Integer.MIN_VALUE;
    private boolean stompLeft;

    private static final int SMASH_DURATION = 25;
    private static final float[][] SMASH_LEAN = {
            {0.0F, 0.0F},
            {0.5F, -12.0F},
            {0.65F, 25.0F},
            {0.95F, 25.0F},
            {1.25F, 0.0F}
    };

    private static final float STEP_HEIGHT = 5.0F;
    private static final float BACKWARD_FACTOR = 0.4F;
    private static final float STRAFE_FACTOR = 0.6F;

    public static final int PUNCH_COOLDOWN = 13;
    private static final int PUNCH_IMPACT = 5;
    private static final float PUNCH_DAMAGE = 35.0F;
    private static final double PUNCH_RANGE = 15.0D;
    private static final double PUNCH_SIZE = 6.0D;

    private static final int SMASH_COOLDOWN = 30;
    private static final int SMASH_IMPACT = 13;
    private static final float SMASH_DAMAGE = 40.0F;
    private static final float SMASH_BONUS = 60.0F;
    private static final double SMASH_REACH = 6.0D;
    private static final double SMASH_MIN_RADIUS = 4.0D;
    private static final double SMASH_BONUS_RADIUS = 4.0D;

    private static final int STRIKE_COOLDOWN = 25;
    private static final int STRIKE_IMPACT = 10;
    private static final double STRIKE_RANGE = 12.0D;
    private static final double AIM_ASSIST = 1.0D;
    private static final float STRIKE_DAMAGE = 30.0F;
    private static final float STRIKE_BONUS = 50.0F;
    private static final double STRIKE_MIN_RADIUS = 2.0D;
    private static final double STRIKE_BONUS_RADIUS = 2.0D;

    private static final int BARRAGE_COOLDOWN = 30;
    private static final int[] BARRAGE_IMPACTS = {4, 9, 14, 19};
    private static final double BARRAGE_RANGE = 12.0D;
    private static final float BARRAGE_DAMAGE = 18.0F;
    private static final double BARRAGE_RADIUS = 1.5D;

    private static final double RENDER_DISTANCE = 256.0D;

    private static final String ATTACK_CONTROLLER = "Attack";

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("misc.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("move.walk");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("move.run");
    private static final RawAnimation PUNCH = RawAnimation.begin().thenPlay("attack.punch");
    private static final RawAnimation SMASH = RawAnimation.begin().thenPlay("attack.smash");
    private static final RawAnimation STRIKE = RawAnimation.begin().thenPlay("attack.strike");
    private static final RawAnimation BARRAGE = RawAnimation.begin().thenPlay("attack.barrage");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private final List<Pending> pending = new ArrayList<>();

    private static final double WALK_THRESHOLD = 1.0E-4D;
    private static final int WALK_GRACE = 3;

    private int walkTicks;

    private int attackCooldown;
    @Nullable
    private LivingEntity attacker;

    private static class Pending {
        private int delay;
        private final Consumer<ServerLevel> action;

        private Pending(int delay, Consumer<ServerLevel> action) {
            this.delay = delay;
            this.action = action;
        }
    }

    public UltimatePuppetEntity(EntityType<? extends PathfinderMob> pType, Level pLevel) {
        super(pType, pLevel);

        this.setMaxUpStep(STEP_HEIGHT);
    }

    private static final float SPECIAL_GRADE_EXPERIENCE = 20000.0F;
    private static final double HEALTH_MULTIPLIER = 2.5D;
    private static final double DEFAULT_HEALTH = 750.0D;

    private boolean statsApplied;

    private static final int REPAIR_INGOTS = 45;

    private void repair(Player player, ItemStack held) {
        if (!(this.level() instanceof ServerLevel level)) return;

        this.heal(this.getMaxHealth() / REPAIR_INGOTS);

        if (!player.getAbilities().instabuild) held.shrink(1);

        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY(0.5D), this.getZ(),
                16, this.getBbWidth() * 0.5D, this.getBbHeight() * 0.4D, this.getBbWidth() * 0.5D, 0.0D);
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.IRON_GOLEM_REPAIR, SoundSource.NEUTRAL, 1.5F, 0.8F);
    }

    private static double specialGradeHealth() {
        double power = SorcererUtil.getPower(SPECIAL_GRADE_EXPERIENCE);

        double bonus = Math.ceil(((power - 1.0D) * ConfigHolder.SERVER.playerHPMult.get()) / 20.0D) * 20.0D
                + ConfigHolder.SERVER.playerHPMin.get();

        return (20.0D + bonus) * HEALTH_MULTIPLIER;
    }

    private static float specialGradeDefense() {
        return SorcererUtil.getDefense(SPECIAL_GRADE_EXPERIENCE) * ConfigHolder.SERVER.jujutsuDefenseMult.get().floatValue();
    }

    private void applyStats() {
        if (this.statsApplied) return;

        this.statsApplied = true;

        AttributeInstance attribute = this.getAttribute(Attributes.MAX_HEALTH);

        if (attribute == null) return;

        double target = specialGradeHealth();

        if (attribute.getBaseValue() == target) return;

        float fraction = this.getHealth() / this.getMaxHealth();

        attribute.setBaseValue(target);
        this.setHealth((float) (target * Mth.clamp(fraction, 0.0F, 1.0F)));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, DEFAULT_HEALTH)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.ATTACK_DAMAGE, 20.0D)
                .add(Attributes.FOLLOW_RANGE, 64.0D);
    }

    public static boolean isControlling(@Nullable Entity entity) {
        return entity != null && entity.getVehicle() instanceof UltimatePuppetEntity;
    }

    public int getSimpleDomainTubes() {
        return this.entityData.get(DATA_SD_TUBES);
    }

    public int getTubeCharger() {
        return this.entityData.get(DATA_SD_CHARGER);
    }

    public float getTubeProgress() {
        return Mth.clamp(this.entityData.get(DATA_SD_PROGRESS) / (float) SD_TUBE_TIME, 0.0F, 1.0F);
    }

    private void startTubeCharge(Player player) {
        if (this.getSimpleDomainTubes() >= SD_TUBE_COUNT) return;
        if (!JJKAbilities.SIMPLE_DOMAIN.get().isUnlocked(player)) return;

        this.entityData.set(DATA_SD_CHARGER, player.getId());
        this.entityData.set(DATA_SD_PROGRESS, 0);
    }

    private void stopTubeCharge() {
        this.entityData.set(DATA_SD_CHARGER, -1);
        this.entityData.set(DATA_SD_PROGRESS, 0);
    }

    private void tubeTick(ServerLevel level) {
        int id = this.getTubeCharger();

        if (id < 0) return;

        if (!(level.getEntity(id) instanceof Player player) || !player.isAlive() || !player.isShiftKeyDown()
                || player.isPassenger() || player.distanceTo(this) > SD_TUBE_RANGE || this.getSimpleDomainTubes() >= SD_TUBE_COUNT) {
            this.stopTubeCharge();
            return;
        }

        int progress = this.entityData.get(DATA_SD_PROGRESS) + 1;

        if (progress < SD_TUBE_TIME) {
            this.entityData.set(DATA_SD_PROGRESS, progress);
            return;
        }

        ISorcererData cap = player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        boolean free = player.getAbilities().instabuild;

        if (!free && (cap == null || cap.getEnergy() < SD_TUBE_COST)) {
            this.stopTubeCharge();
            return;
        }

        if (!free) cap.useEnergy(SD_TUBE_COST);

        int tubes = this.getSimpleDomainTubes() + 1;

        this.entityData.set(DATA_SD_TUBES, tubes);
        this.entityData.set(DATA_SD_PROGRESS, 0);

        level.playSound(null, this.getX(), this.getY() + HEIGHT * 0.5D, this.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.5F, 1.2F + tubes * 0.1F);

        if (tubes >= SD_TUBE_COUNT) this.stopTubeCharge();
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag pCompound) {
        super.addAdditionalSaveData(pCompound);

        pCompound.putInt("simple_domain_tubes", this.getSimpleDomainTubes());

        if (this.pilot != null) {
            pCompound.putUUID("pilot", this.pilot);
        }
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag pCompound) {
        super.readAdditionalSaveData(pCompound);

        this.entityData.set(DATA_SD_TUBES, Mth.clamp(pCompound.getInt("simple_domain_tubes"), 0, SD_TUBE_COUNT));

        this.pilot = pCompound.hasUUID("pilot") ? pCompound.getUUID("pilot") : null;
    }

    private static boolean hasPuppetManipulation(Player player) {
        ISorcererData cap = player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        return cap != null && cap.hasTechnique(CursedTechnique.PUPPET_MANIPULATION);
    }

    private boolean refusePilot(Player player) {
        if (!hasPuppetManipulation(player)) {
            player.displayClientMessage(Component.translatable(String.format("chat.%s.ultimate_puppet.no_technique", JujutsuKaisen.MOD_ID)), true);
            return true;
        }

        if (this.pilot != null && !this.pilot.equals(player.getUUID())) {
            player.displayClientMessage(Component.translatable(String.format("chat.%s.ultimate_puppet.owned", JujutsuKaisen.MOD_ID)), true);
            return true;
        }
        return false;
    }

    @Override
    protected @NotNull InteractionResult mobInteract(@NotNull Player pPlayer, @NotNull InteractionHand pHand) {
        if (pHand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;

        ItemStack held = pPlayer.getItemInHand(pHand);

        if (!pPlayer.isSecondaryUseActive() && held.is(Items.IRON_INGOT) && this.getHealth() < this.getMaxHealth()) {
            if (!this.level().isClientSide && !this.refusePilot(pPlayer)) {
                this.repair(pPlayer, held);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }

        if (pPlayer.isSecondaryUseActive()) {
            if (!this.level().isClientSide && !this.refusePilot(pPlayer)) {
                this.startTubeCharge(pPlayer);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }

        if (this.isVehicle()) return super.mobInteract(pPlayer, pHand);

        if (!this.level().isClientSide) {
            if (this.refusePilot(pPlayer)) return InteractionResult.CONSUME;

            if (this.pilot == null) {
                this.pilot = pPlayer.getUUID();
            }

            pPlayer.setYRot(this.getYRot());
            pPlayer.setXRot(this.getXRot());
            pPlayer.startRiding(this);
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    @Override
    protected boolean canAddPassenger(@NotNull Entity pPassenger) {
        return this.getPassengers().isEmpty() && pPassenger instanceof Player;
    }

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        return this.getFirstPassenger() instanceof Player player ? player : null;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();

        this.entityData.define(DATA_SMASH, -SMASH_DURATION);
        this.entityData.define(DATA_CANNON, -CANNON_TOTAL);
        this.entityData.define(DATA_CANNON_LOCK, false);
        this.entityData.define(DATA_LOCK_YAW, 0.0F);
        this.entityData.define(DATA_LOCK_PITCH, 0.0F);
        this.entityData.define(DATA_MIRACLE, -10000);
        this.entityData.define(DATA_MIRACLE_MODE, MIRACLE_NONE);
        this.entityData.define(DATA_VIOLA, -10000);
        this.entityData.define(DATA_VIOLA_ROOT, false);
        this.entityData.define(DATA_CHARGE, -10000);
        this.entityData.define(DATA_LEAP, -10000);
        this.entityData.define(DATA_SD_TUBES, 0);
        this.entityData.define(DATA_SD_CHARGER, -1);
        this.entityData.define(DATA_SD_PROGRESS, 0);
    }

    private float leapElapsed(float partialTick) {
        return (float) (this.level().getGameTime() - this.entityData.get(DATA_LEAP)) + partialTick;
    }

    public boolean isLeapCrouching() {
        float elapsed = this.leapElapsed(0.0F);

        return elapsed >= 0.0F && elapsed < LEAP_CROUCH;
    }

    public float getLeapCrouch(float partialTick) {
        float elapsed = this.leapElapsed(partialTick);

        if (elapsed < 0.0F || elapsed >= LEAP_CROUCH + LEAP_RECOVER) return 0.0F;
        if (elapsed < LEAP_SETTLE) return elapsed / LEAP_SETTLE;
        if (elapsed < LEAP_CROUCH) return 1.0F;

        return 1.0F - (elapsed - LEAP_CROUCH) / LEAP_RECOVER;
    }

    public float getLeapDip(float partialTick) {
        return this.getLeapCrouch(partialTick) * LEAP_DIP;
    }

    public boolean canLeap() {
        float elapsed = this.leapElapsed(0.0F);

        return this.onGround() && !this.isRooted() && !(elapsed >= 0.0F && elapsed < LEAP_CROUCH + LEAP_GRACE);
    }

    public void leap(LivingEntity controller) {
        if (!this.canLeap()) return;

        this.attacker = controller;
        this.entityData.set(DATA_LEAP, (int) this.level().getGameTime());

        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 5.0F, 0.4F);
    }

    private void leapTick() {
        int start = this.entityData.get(DATA_LEAP);
        float elapsed = this.leapElapsed(0.0F);

        boolean driving = this.isControlledByLocalInstance() || !this.level().isClientSide;

        if (this.leapFlight > 0 && driving) {
            this.leapFlight--;

            boolean landed = this.onGround() && this.leapFlight < LEAP_FLIGHT - LEAP_LIFTOFF;

            if (landed) {
                this.leapFlight = 0;
            } else {
                Vec3 motion = this.getDeltaMovement();

                this.setDeltaMovement(this.leapDirection.x * LEAP_HORIZONTAL, motion.y, this.leapDirection.z * LEAP_HORIZONTAL);
                this.hasImpulse = true;
            }
        }

        if (elapsed < LEAP_CROUCH || elapsed >= LEAP_CROUCH + LEAP_GRACE || this.leapLaunched == start) return;

        this.leapLaunched = start;

        LivingEntity controller = this.getControllingPassenger();

        float yaw = controller != null ? controller.getYRot() : this.getYRot();
        float pitch = controller != null ? controller.getXRot() : this.getXRot();

        Vec3 look = Vec3.directionFromRotation(pitch, yaw);
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);

        if (flat.lengthSqr() < 1.0E-4D) flat = this.forward();

        double lift = LEAP_VERTICAL + Math.max(0.0D, look.y) * 0.6D;

        if (driving) {
            this.leapDirection = flat.normalize();
            this.leapFlight = LEAP_FLIGHT;

            this.setDeltaMovement(this.leapDirection.scale(LEAP_HORIZONTAL).add(0.0D, lift, 0.0D));
            this.setOnGround(false);
            this.hasImpulse = true;
        }

        if (this.level() instanceof ServerLevel level) {
            this.leapBlast(level);
        }
    }

    private void leapBlast(ServerLevel level) {
        Vec3 center = this.position();
        LivingEntity source = this.source();

        BlockPos origin = BlockPos.containing(center.x, center.y - 1.0D, center.z);
        int r = Mth.ceil(LEAP_RADIUS);

        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-r, -r, -r), origin.offset(r, 0, r))) {
            double dx = pos.getX() - origin.getX();
            double dy = pos.getY() - origin.getY();
            double dz = pos.getZ() - origin.getZ();

            if (dx * dx + dy * dy * 2.0D + dz * dz > LEAP_RADIUS * LEAP_RADIUS) continue;
            if (!HelperMethods.isDestroyable(level, source, pos)) continue;

            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }

        double reach = LEAP_RADIUS + WIDTH / 2.0D;

        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(center, reach * 2.0D, 4.0D, reach * 2.0D), this::canHit)) {
            entity.invulnerableTime = 0;

            if (entity.hurt(JJKDamageSources.indirectJujutsuAttack(this, source, null), LEAP_DAMAGE)) {
                Vec3 away = entity.position().subtract(center).multiply(1.0D, 0.0D, 1.0D);
                Vec3 push = away.lengthSqr() > 1.0E-4D ? away.normalize() : this.forward();

                entity.setDeltaMovement(push.scale(1.8D).add(0.0D, 0.8D, 0.0D));
                entity.hurtMarked = true;
            }
        }

        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.5D, center.z, 8, LEAP_RADIUS / 2.0D, 0.3D, LEAP_RADIUS / 2.0D, 0.0D);
        level.sendParticles(ParticleTypes.CLOUD, center.x, center.y + 0.3D, center.z, 30, LEAP_RADIUS / 2.0D, 0.2D, LEAP_RADIUS / 2.0D, 0.15D);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 5.0F, 0.7F);
    }

    @Override
    public boolean causeFallDamage(float pFallDistance, float pMultiplier, @NotNull DamageSource pSource) {
        return false;
    }

    private int chargeElapsed() {
        return (int) this.level().getGameTime() - this.entityData.get(DATA_CHARGE);
    }

    public boolean isCharging() {
        int elapsed = this.chargeElapsed();

        return elapsed >= 0 && elapsed < CHARGE_DURATION;
    }

    public boolean canCharge() {
        return !this.isCharging() && !this.isRooted();
    }

    public void startCharge(LivingEntity controller) {
        if (!this.canCharge()) return;

        this.attacker = controller;
        this.trampled.clear();
        this.entityData.set(DATA_CHARGE, (int) this.level().getGameTime());

        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 4.0F, 0.5F);
    }

    private void chargeTick(ServerLevel level) {
        int elapsed = this.chargeElapsed();

        if (elapsed % STOMP_INTERVAL == 0) {
            this.stomp(level, this.stompLeft);
            this.stompLeft = !this.stompLeft;
        }

        LivingEntity source = this.source();
        Vec3 forward = this.forward();

        AABB area = this.getBoundingBox().inflate(1.0D).expandTowards(forward.scale(1.5D));

        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area, this::canHit)) {
            if (!this.trampled.add(entity.getId())) continue;

            entity.invulnerableTime = 0;

            if (entity.hurt(JJKDamageSources.indirectJujutsuAttack(this, source, null), TRAMPLE_DAMAGE)) {
                Vec3 away = entity.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D);
                Vec3 side = away.lengthSqr() > 1.0E-4D ? away.normalize() : forward;
                Vec3 push = forward.add(side).normalize();

                entity.setDeltaMovement(push.scale(TRAMPLE_KNOCKBACK).add(0.0D, TRAMPLE_LIFT, 0.0D));
                entity.hurtMarked = true;

                level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 2.0F, 0.6F);
            }
        }
    }

    private void stomp(ServerLevel level, boolean left) {
        float yaw = this.getYRot() * Mth.DEG_TO_RAD;
        Vec3 right = new Vec3(-Mth.cos(yaw), 0.0D, -Mth.sin(yaw));

        Vec3 foot = this.position().add(right.scale(left ? -STOMP_SIDE : STOMP_SIDE));

        LivingEntity source = this.source();

        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(foot, STOMP_RADIUS * 2.0D, 2.0D, STOMP_RADIUS * 2.0D), this::canHit)) {
            entity.invulnerableTime = 0;
            entity.hurt(JJKDamageSources.indirectJujutsuAttack(this, source, null), STOMP_DAMAGE);
        }

        BlockPos ground = BlockPos.containing(foot.x, foot.y - 0.5D, foot.z);
        net.minecraft.world.level.block.state.BlockState surface = level.getBlockState(ground);
        int r = Mth.ceil(STOMP_CRATER);

        for (BlockPos pos : BlockPos.betweenClosed(ground.offset(-r, -1, -r), ground.offset(r, 0, r))) {
            double dx = pos.getX() + 0.5D - foot.x;
            double dz = pos.getZ() + 0.5D - foot.z;
            double depth = ground.getY() - pos.getY();

            if (dx * dx + dz * dz + depth * depth * 2.0D > STOMP_CRATER * STOMP_CRATER) continue;
            if (!HelperMethods.isDestroyable(level, source, pos)) continue;

            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }

        level.sendParticles(ParticleTypes.EXPLOSION, foot.x, foot.y + 0.3D, foot.z, 2, 0.6D, 0.1D, 0.6D, 0.0D);
        level.sendParticles(ParticleTypes.CLOUD, foot.x, foot.y + 0.2D, foot.z, 8, 0.8D, 0.1D, 0.8D, 0.05D);
        level.playSound(null, foot.x, foot.y, foot.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.5F, 1.2F + this.random.nextFloat() * 0.2F);
        level.playSound(null, foot.x, foot.y, foot.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 2.5F, 0.5F + this.random.nextFloat() * 0.1F);
        level.playSound(null, foot.x, foot.y, foot.z, SoundEvents.IRON_GOLEM_STEP, SoundSource.HOSTILE, 4.0F, 0.5F);
        if (!surface.isAir()) {
            level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, surface),
                    foot.x, foot.y + 0.2D, foot.z, 30, 1.0D, 0.2D, 1.0D, 0.3D);
        }
    }

    private int violaElapsed() {
        return (int) this.level().getGameTime() - this.entityData.get(DATA_VIOLA);
    }

    public boolean isViolaCharging() {
        int elapsed = this.violaElapsed();

        return elapsed >= 0 && elapsed < VIOLA_CHARGE;
    }

    public float getViolaCharge() {
        return Mth.clamp(this.violaElapsed() / (float) VIOLA_CHARGE, 0.0F, 1.0F);
    }

    private double violaAngle(int index) {
        return Math.toRadians(90.0D + index * (360.0D / VIOLA_ORBS));
    }

    public Vec3 getViolaOrb(int index) {
        float yaw = this.getYRot() * Mth.DEG_TO_RAD;

        Vec3 forward = new Vec3(-Mth.sin(yaw), 0.0D, Mth.cos(yaw));
        Vec3 right = new Vec3(-Mth.cos(yaw), 0.0D, -Mth.sin(yaw));

        double angle = this.violaAngle(index);

        return this.position()
                .add(0.0D, VIOLA_HEIGHT, 0.0D)
                .subtract(forward.scale(VIOLA_BEHIND))
                .add(right.scale(Math.cos(angle) * VIOLA_RING))
                .add(0.0D, Math.sin(angle) * VIOLA_RING, 0.0D);
    }

    private Vec3 violaOutward(int index) {
        float yaw = this.getYRot() * Mth.DEG_TO_RAD;

        Vec3 right = new Vec3(-Mth.cos(yaw), 0.0D, -Mth.sin(yaw));

        double angle = this.violaAngle(index);
        double side = Math.cos(angle);
        double up = Math.max(0.0D, Math.sin(angle));

        if (Math.abs(side) < 0.2D && up < 0.2D) side = 1.0D;

        return right.scale(side).add(0.0D, up, 0.0D).normalize();
    }

    public void pigeonViola(LivingEntity controller) {
        if (!this.begin(controller, VIOLA_CHARGE + VIOLA_TIMEOUT)) return;

        this.entityData.set(DATA_VIOLA, (int) this.level().getGameTime());
        this.entityData.set(DATA_VIOLA_ROOT, false);

        this.level().playSound(null, this.getX(), this.getY() + VIOLA_HEIGHT, this.getZ(),
                SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 5.0F, 1.2F);

        this.schedule(VIOLA_CHARGE, this::fireViola);
        this.schedule(VIOLA_CHARGE + VIOLA_TIMEOUT, level -> this.releaseViola());
    }

    @Nullable
    private LivingEntity findViolaTarget() {
        Vec3 eye = this.head();
        Vec3 look = this.look();

        LivingEntity best = null;
        double bestDot = VIOLA_CONE;

        for (LivingEntity candidate : this.level().getEntitiesOfClass(LivingEntity.class,
                AABB.ofSize(eye, VIOLA_RANGE * 2.0D, VIOLA_RANGE * 2.0D, VIOLA_RANGE * 2.0D), this::canHit)) {
            if (!candidate.isAlive()) continue;

            Vec3 offset = candidate.getBoundingBox().getCenter().subtract(eye);
            double distance = offset.length();

            if (distance > VIOLA_RANGE || distance < 1.0E-3D) continue;

            double dot = offset.scale(1.0D / distance).dot(look);

            if (dot > bestDot) {
                bestDot = dot;
                best = candidate;
            }
        }
        return best;
    }

    private void fireViola(ServerLevel level) {
        LivingEntity controller = this.attacker;

        if (controller == null || !this.hasPassenger(controller)) {
            this.releaseViola();
            return;
        }

        LivingEntity target = this.findViolaTarget();
        Vec3 fallback = this.head().add(this.look().scale(VIOLA_FALLBACK));

        Vec3 forward = this.forward();
        double floor = this.getY() + 2.0D;
        Vec3 front = this.position().add(0.0D, HEIGHT * 0.5D, 0.0D).add(forward.scale(WIDTH / 2.0D + 8.0D));

        for (int i = 0; i < VIOLA_ORBS; i++) {
            Vec3 start = this.getViolaOrb(i);
            Vec3 outward = this.violaOutward(i);

            Vec3 bend = start.add(outward.scale(10.0D)).add(forward.scale(2.0D));
            Vec3 around = front.add(outward.scale(7.0D));

            if (bend.y < floor) bend = new Vec3(bend.x, floor, bend.z);
            if (around.y < floor) around = new Vec3(around.x, floor, around.z);

            level.addFreshEntity(new PigeonViolaShotEntity(controller, this, i, start, bend, around, target, fallback));
        }

        this.violaInFlight = VIOLA_ORBS;
        this.entityData.set(DATA_VIOLA_ROOT, true);

        level.playSound(null, this.getX(), this.getY() + VIOLA_HEIGHT, this.getZ(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.HOSTILE, 6.0F, 0.6F);
        level.playSound(null, this.getX(), this.getY() + VIOLA_HEIGHT, this.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 6.0F, 1.4F);
    }

    public void violaLanded() {
        if (--this.violaInFlight <= 0) this.releaseViola();
    }

    private void releaseViola() {
        this.violaInFlight = 0;
        this.entityData.set(DATA_VIOLA_ROOT, false);
        this.entityData.set(DATA_VIOLA, -10000);
        this.attackCooldown = 0;
        this.pending.clear();
    }

    private void violaChargeEffects(ServerLevel level) {
        if (this.violaElapsed() % 10 != 0) return;

        float charge = this.getViolaCharge();

        level.playSound(null, this.getX(), this.getY() + VIOLA_HEIGHT, this.getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 4.0F, 0.8F + charge);
    }

    private int miracleTotal(int mode) {
        return mode == MIRACLE_SLAM
                ? MIRACLE_CHARGE + MIRACLE_SLAM_DROP + MIRACLE_SLAM_RECOVER
                : MIRACLE_CHARGE + MIRACLE_BEAM_FIRE;
    }

    private float miracleElapsed(float partialTick) {
        return (float) (this.level().getGameTime() - this.entityData.get(DATA_MIRACLE)) + partialTick;
    }

    public int getMiracleMode() {
        int mode = this.entityData.get(DATA_MIRACLE_MODE);

        if (mode == MIRACLE_NONE) return MIRACLE_NONE;

        float elapsed = this.miracleElapsed(0.0F);

        return elapsed >= 0.0F && elapsed < this.miracleTotal(mode) ? mode : MIRACLE_NONE;
    }

    public boolean isMiracleActive() {
        return this.getMiracleMode() != MIRACLE_NONE;
    }

    public boolean isMiracleCharging() {
        float elapsed = this.miracleElapsed(0.0F);

        return this.isMiracleActive() && elapsed < MIRACLE_CHARGE;
    }

    public float getMiracleCharge() {
        return Mth.clamp(this.miracleElapsed(0.0F) / MIRACLE_CHARGE, 0.0F, 1.0F);
    }

    public float getMiracleGlow() {
        if (this.getMiracleMode() != MIRACLE_SLAM) return this.getMiracleCharge();

        return Mth.clamp((this.miracleElapsed(0.0F) - MIRACLE_ARMS_RAISED) / (MIRACLE_CHARGE - MIRACLE_ARMS_RAISED), 0.0F, 1.0F);
    }

    public float getMiracleHandPitch(float partialTick) {
        if (this.getMiracleMode() != MIRACLE_SLAM) return this.getXRot();

        return 90.0F - this.getMiracleSlamArms(partialTick);
    }

    public float getMiracleSlamArms(float partialTick) {
        return sample(MIRACLE_SLAM_ARMS, this.miracleElapsed(partialTick) / 20.0F);
    }

    public void chargeMiracle(LivingEntity controller) {
        this.miracleHold = this.level().getGameTime();

        if (this.isMiracleActive() || this.miracleLatched) return;
        if (!this.begin(controller, 0)) return;

        this.miracleLatched = true;

        int mode = controller.getXRot() >= MIRACLE_SLAM_PITCH ? MIRACLE_SLAM : MIRACLE_BEAM;

        this.attackCooldown = this.miracleTotal(mode);

        this.entityData.set(DATA_MIRACLE, (int) this.level().getGameTime());
        this.entityData.set(DATA_MIRACLE_MODE, mode);
        this.entityData.set(DATA_CANNON_LOCK, false);

        this.level().playSound(null, this.getX(), this.getY() + ARM_HEIGHT, this.getZ(),
                SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 5.0F, 0.5F);

        if (mode == MIRACLE_SLAM) {
            this.schedule(MIRACLE_CHARGE + MIRACLE_SLAM_DROP, this::miracleSlam);
        } else {
            this.schedule(MIRACLE_CHARGE, this::miracleBeams);
            this.schedule(MIRACLE_CHARGE + MIRACLE_BEAM_FIRE, level -> this.entityData.set(DATA_CANNON_LOCK, false));
        }
    }

    public boolean releaseMiracle() {
        if (this.isMiracleCharging()) {
            this.cancelMiracle();
            return false;
        }
        return this.isMiracleActive();
    }

    private void cancelMiracle() {
        this.entityData.set(DATA_MIRACLE, -10000);
        this.entityData.set(DATA_MIRACLE_MODE, MIRACLE_NONE);
        this.entityData.set(DATA_CANNON_LOCK, false);

        this.pending.clear();
        this.attackCooldown = 0;
    }

    private void miracleBeams(ServerLevel level) {
        LivingEntity controller = this.attacker;

        if (controller == null || !this.hasPassenger(controller)) {
            this.cancelMiracle();
            return;
        }

        float yaw = controller.getYRot();
        float pitch = controller.getXRot();

        this.entityData.set(DATA_LOCK_YAW, yaw);
        this.entityData.set(DATA_LOCK_PITCH, pitch);
        this.entityData.set(DATA_CANNON_LOCK, true);

        Vec3 point = this.aim(level, UltraCannonEntity.RANGE);

        for (boolean left : new boolean[]{false, true}) {
            Vec3 hand = this.getHand(yaw, pitch, left);
            Vec3 direction = point.subtract(hand);

            double horizontal = Math.sqrt(direction.x * direction.x + direction.z * direction.z);

            float beamYaw = (float) (Mth.atan2(-direction.x, direction.z) * Mth.RAD_TO_DEG);
            float beamPitch = (float) (-Mth.atan2(direction.y, horizontal) * Mth.RAD_TO_DEG);

            level.addFreshEntity(new MiracleCannonEntity(controller, SPECIAL_GRADE_POWER, beamYaw, beamPitch, left));
        }

        level.playSound(null, this.getX(), this.getY() + ARM_HEIGHT, this.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 6.0F, 0.4F);
        level.playSound(null, this.getX(), this.getY() + ARM_HEIGHT, this.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 6.0F, 0.4F);
    }

    private void miracleSlam(ServerLevel level) {
        LivingEntity source = this.source();

        Vec3 center = this.position();
        BlockPos origin = BlockPos.containing(center.x, center.y - 1.0D, center.z);

        double radius = MIRACLE_SLAM_RADIUS;
        int r = Mth.ceil(radius);

        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-r, -r, -r), origin.offset(r, r / 2, r))) {
            double dx = pos.getX() - origin.getX();
            double dy = pos.getY() - origin.getY();
            double dz = pos.getZ() - origin.getZ();

            if (dx * dx + dy * dy * 3.0D + dz * dz > radius * radius) continue;
            if (!HelperMethods.isDestroyable(level, source, pos)) continue;

            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }

        double reach = radius + 2.0D;

        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(center, reach * 2.0D, reach, reach * 2.0D), this::canHit)) {
            if (entity.distanceToSqr(center) > reach * reach) continue;

            entity.invulnerableTime = 0;

            if (entity.hurt(JJKDamageSources.indirectJujutsuAttack(this, source, JJKAbilities.MIRACLE_CANNON.get()), MIRACLE_SLAM_DAMAGE)) {
                Vec3 away = entity.position().subtract(center).multiply(1.0D, 0.0D, 1.0D);
                Vec3 push = away.lengthSqr() > 1.0E-4D ? away.normalize() : this.forward();

                entity.setDeltaMovement(push.scale(2.5D).add(0.0D, 1.5D, 0.0D));
                entity.hurtMarked = true;
            }
        }

        for (int i = 0; i < 400; i++) {
            double angle = this.random.nextDouble() * Math.PI * 2.0D;
            double distance = Math.sqrt(this.random.nextDouble()) * radius;

            level.sendParticles(new CursedEnergyParticle.CursedEnergyParticleOptions(CANNON_COLOR, 2.5F + this.random.nextFloat() * 2.0F, 1.0F, 20),
                    center.x + Math.cos(angle) * distance,
                    center.y + this.random.nextDouble() * 4.0D,
                    center.z + Math.sin(angle) * distance,
                    0, 0.0D, 0.0D, 0.0D, 0.0D);
        }

        level.addFreshEntity(new MiracleBlastEntity(source, center));

        level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 10.0F, 0.4F);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.WITHER_BREAK_BLOCK, SoundSource.HOSTILE, 6.0F, 0.5F);
    }

    private void miracleChargeEffects(ServerLevel level) {
        float charge = this.getMiracleGlow();

        if (this.getMiracleMode() == MIRACLE_SLAM && this.miracleElapsed(0.0F) < MIRACLE_ARMS_RAISED) return;

        float pitch = this.getMiracleHandPitch(0.0F);

        float size = 0.6F + 2.4F * charge;
        int count = 3 + Math.round(8 * charge);

        for (boolean left : new boolean[]{false, true}) {
            Vec3 hand = this.getHand(this.getYRot(), pitch, left);

            for (int i = 0; i < count; i++) {
                double spread = 0.4D + charge * 1.5D;

                level.sendParticles(new CursedEnergyParticle.CursedEnergyParticleOptions(CANNON_COLOR, size, 1.0F, 4),
                        hand.x + (this.random.nextDouble() - 0.5D) * spread,
                        hand.y + (this.random.nextDouble() - 0.5D) * spread,
                        hand.z + (this.random.nextDouble() - 0.5D) * spread,
                        0, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }

        if ((int) this.miracleElapsed(0.0F) % 10 == 0) {
            level.playSound(null, this.getX(), this.getY() + ARM_HEIGHT, this.getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 4.0F, 0.5F + charge);
        }
    }

    private int cannonElapsed() {
        return (int) this.level().getGameTime() - this.entityData.get(DATA_CANNON);
    }

    public boolean isCannonActive() {
        int elapsed = this.cannonElapsed();

        return elapsed >= 0 && elapsed < CANNON_TOTAL;
    }

    public boolean isCannonCharging() {
        int elapsed = this.cannonElapsed();

        return elapsed >= 0 && elapsed < CANNON_CHARGE;
    }

    public float getCannonCharge() {
        return Mth.clamp(this.cannonElapsed() / (float) CANNON_CHARGE, 0.0F, 1.0F);
    }

    public boolean isCannonLocked() {
        return this.entityData.get(DATA_CANNON_LOCK) && (this.isCannonActive() || this.isMiracleActive());
    }

    public boolean isRooted() {
        return this.isCannonActive() || this.isMiracleActive() || this.entityData.get(DATA_VIOLA_ROOT) || this.isLeapCrouching();
    }

    public float getLockYaw() {
        return this.entityData.get(DATA_LOCK_YAW);
    }

    public float getLockPitch() {
        return this.entityData.get(DATA_LOCK_PITCH);
    }

    public Vec3 getHand(float yRot, float xRot) {
        return this.getHand(yRot, xRot, false);
    }

    public Vec3 getHand(float yRot, float xRot, boolean left) {
        float yaw = yRot * Mth.DEG_TO_RAD;

        Vec3 forward = new Vec3(-Mth.sin(yaw), 0.0D, Mth.cos(yaw));
        Vec3 right = new Vec3(-Mth.cos(yaw), 0.0D, -Mth.sin(yaw));

        Vec3 shoulder = this.position()
                .add(right.scale(left ? -ARM_SIDE : ARM_SIDE))
                .add(0.0D, ARM_HEIGHT, 0.0D)
                .add(forward.scale(ARM_FORWARD));

        return shoulder.add(Vec3.directionFromRotation(xRot, yRot).scale(ARM_LENGTH));
    }

    public void ultraCannon(LivingEntity controller) {
        if (!this.begin(controller, CANNON_TOTAL)) return;

        this.entityData.set(DATA_CANNON, (int) this.level().getGameTime());
        this.entityData.set(DATA_CANNON_LOCK, false);

        this.level().playSound(null, this.getX(), this.getY() + ARM_HEIGHT, this.getZ(),
                SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 4.0F, 0.6F);

        this.schedule(CANNON_CHARGE, this::fireCannon);
        this.schedule(CANNON_TOTAL, level -> this.entityData.set(DATA_CANNON_LOCK, false));
    }

    private void fireCannon(ServerLevel level) {
        LivingEntity controller = this.attacker;

        if (controller == null || !this.hasPassenger(controller)) {
            this.entityData.set(DATA_CANNON, -CANNON_TOTAL);
            return;
        }

        float yaw = controller.getYRot();
        float pitch = controller.getXRot();

        this.entityData.set(DATA_LOCK_YAW, yaw);
        this.entityData.set(DATA_LOCK_PITCH, pitch);
        this.entityData.set(DATA_CANNON_LOCK, true);

        level.addFreshEntity(new UltraCannonEntity(controller, SPECIAL_GRADE_POWER, yaw, pitch));

        Vec3 hand = this.getHand(yaw, pitch);

        level.playSound(null, hand.x, hand.y, hand.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 5.0F, 0.5F);
        level.playSound(null, hand.x, hand.y, hand.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 5.0F, 0.5F);
    }

    private void chargeEffects(ServerLevel level) {
        float charge = this.getCannonCharge();

        Vec3 hand = this.getHand(this.getYRot(), this.getXRot());

        float size = 0.4F + 1.6F * charge;
        int count = 2 + Math.round(6 * charge);

        for (int i = 0; i < count; i++) {
            double spread = 0.3D + charge;

            level.sendParticles(new CursedEnergyParticle.CursedEnergyParticleOptions(CANNON_COLOR, size, 1.0F, 4),
                    hand.x + (this.random.nextDouble() - 0.5D) * spread,
                    hand.y + (this.random.nextDouble() - 0.5D) * spread,
                    hand.z + (this.random.nextDouble() - 0.5D) * spread,
                    0, 0.0D, 0.0D, 0.0D, 0.0D);
        }

        if (this.cannonElapsed() % 10 == 0) {
            level.playSound(null, hand.x, hand.y, hand.z, SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 3.0F, 0.6F + charge);
        }
    }

    private static float sample(float[][] keys, float time) {
        if (time <= keys[0][0]) return keys[0][1];

        for (int i = 1; i < keys.length; i++) {
            if (time <= keys[i][0]) {
                float span = keys[i][0] - keys[i - 1][0];
                float progress = (time - keys[i - 1][0]) / span;

                return Mth.lerp(progress, keys[i - 1][1], keys[i][1]);
            }
        }
        return keys[keys.length - 1][1];
    }

    public float getLean(float partialTick) {
        float crouch = this.getLeapCrouch(partialTick);

        if (crouch > 0.0F) return crouch * LEAP_LEAN;

        if (this.getMiracleMode() == MIRACLE_SLAM) {
            return sample(MIRACLE_SLAM_LEAN, this.miracleElapsed(partialTick) / 20.0F);
        }

        float elapsed = (float) (this.level().getGameTime() - this.entityData.get(DATA_SMASH)) + partialTick;

        if (elapsed < 0.0F || elapsed >= SMASH_DURATION) return 0.0F;

        return sample(SMASH_LEAN, elapsed / 20.0F);
    }

    private float lean() {
        return this.getLean(0.0F);
    }

    private Vec3 eye() {
        float yaw = this.getYRot() * Mth.DEG_TO_RAD;
        float pitch = this.lean() * Mth.DEG_TO_RAD;

        double up = EYE_HEIGHT - HIP_HEIGHT;
        double ahead = EYE_FORWARD - HIP_FORWARD;

        double leanUp = up * Mth.cos(pitch) - ahead * Mth.sin(pitch);
        double leanAhead = ahead * Mth.cos(pitch) + up * Mth.sin(pitch);

        double forward = HIP_FORWARD + leanAhead;

        return new Vec3(this.getX() - Mth.sin(yaw) * forward, this.getY() + HIP_HEIGHT + leanUp, this.getZ() + Mth.cos(yaw) * forward);
    }

    @Override
    protected void positionRider(@NotNull Entity pPassenger, @NotNull MoveFunction pCallback) {
        if (!this.hasPassenger(pPassenger)) return;

        Vec3 eye = this.eye();

        pCallback.accept(pPassenger, eye.x, eye.y - pPassenger.getEyeHeight(), eye.z);
    }

    @Override
    protected void tickRidden(@NotNull Player pPlayer, @NotNull Vec3 pTravelVector) {
        super.tickRidden(pPlayer, pTravelVector);

        if (this.isCannonLocked()) {
            pPlayer.setYRot(this.getLockYaw());
            pPlayer.setXRot(this.getLockPitch());
            pPlayer.setYHeadRot(this.getLockYaw());
        }

        this.setRot(pPlayer.getYRot(), pPlayer.getXRot());

        this.yRotO = this.yBodyRot = this.yHeadRot = this.getYRot();
        this.yBodyRotO = this.yHeadRotO = this.yRotO;
    }

    @Override
    protected @NotNull Vec3 getRiddenInput(@NotNull Player pPlayer, @NotNull Vec3 pTravelVector) {
        if (this.isRooted()) return Vec3.ZERO;

        if (this.isCharging()) return new Vec3(pPlayer.xxa * STRAFE_FACTOR * 0.5F, 0.0D, 1.0D);

        float forward = pPlayer.zza;

        if (forward < 0.0F) forward *= BACKWARD_FACTOR;

        return new Vec3(pPlayer.xxa * STRAFE_FACTOR, 0.0D, forward);
    }

    @Override
    protected float getRiddenSpeed(@NotNull Player pPlayer) {
        float speed = (float) this.getAttributeValue(Attributes.MOVEMENT_SPEED);

        return this.isCharging() ? speed * CHARGE_SPEED : speed;
    }

    private Vec3 forward() {
        return Vec3.directionFromRotation(0.0F, this.getYRot());
    }

    private LivingEntity source() {
        return this.attacker != null ? this.attacker : this;
    }

    private boolean begin(LivingEntity controller, int cooldown) {
        if (this.attackCooldown > 0 || !this.pending.isEmpty()) return false;

        this.attacker = controller;
        this.attackCooldown = cooldown;

        return true;
    }

    private void schedule(int delay, Consumer<ServerLevel> action) {
        this.pending.add(new Pending(delay, action));
    }

    public void punch(LivingEntity controller) {
        if (!this.begin(controller, PUNCH_COOLDOWN)) return;

        this.schedule(PUNCH_IMPACT, this::doPunch);
        this.triggerAnim(ATTACK_CONTROLLER, "punch");
    }

    public void smash(LivingEntity controller, float power) {
        if (!this.begin(controller, SMASH_COOLDOWN)) return;

        float charge = Mth.clamp(power, 0.0F, 1.0F);

        this.entityData.set(DATA_SMASH, (int) this.level().getGameTime());
        this.schedule(SMASH_IMPACT, level -> this.doSmash(level, charge));
        this.triggerAnim(ATTACK_CONTROLLER, "smash");
    }

    public void strike(LivingEntity controller, float power) {
        if (!this.begin(controller, STRIKE_COOLDOWN)) return;

        float charge = Mth.clamp(power, 0.0F, 1.0F);

        this.schedule(STRIKE_IMPACT, level -> {
            Vec3 point = this.aim(level, STRIKE_RANGE);

            List<LivingEntity> hit = this.blast(level, point,
                    STRIKE_MIN_RADIUS + STRIKE_BONUS_RADIUS * charge,
                    STRIKE_DAMAGE + STRIKE_BONUS * charge,
                    3.0D);

            this.pierce(hit, point);

            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, point.x, point.y, point.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.playSound(null, point.x, point.y, point.z, SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, SoundSource.HOSTILE, 3.0F, 0.4F);
        });
        this.triggerAnim(ATTACK_CONTROLLER, "strike");
    }

    public void barrage(LivingEntity controller) {
        if (!this.begin(controller, BARRAGE_COOLDOWN)) return;

        for (int impact : BARRAGE_IMPACTS) {
            this.schedule(impact, level -> {
                Vec3 point = this.aim(level, BARRAGE_RANGE);

                this.blast(level, point, BARRAGE_RADIUS, BARRAGE_DAMAGE, 1.2D);
            });
        }
        this.triggerAnim(ATTACK_CONTROLLER, "barrage");
    }

    private Vec3 head() {
        return this.eye();
    }

    public Vec3 getHeadPosition() {
        return this.eye();
    }

    private Vec3 look() {
        LivingEntity controller = this.attacker;

        if (controller != null && this.hasPassenger(controller)) {
            return Vec3.directionFromRotation(controller.getXRot(), controller.getYHeadRot());
        }
        return Vec3.directionFromRotation(this.getXRot(), this.getYRot());
    }

    private Vec3 aim(ServerLevel level, double range) {
        Vec3 start = this.head();
        Vec3 end = start.add(this.look().scale(range));

        BlockHitResult block = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));

        Vec3 point = block.getType() == HitResult.Type.MISS ? end : block.getLocation();

        Vec3 best = null;
        double closest = Double.MAX_VALUE;

        for (Entity entity : level.getEntities(this, new AABB(start, point).inflate(AIM_ASSIST), this::canHit)) {
            AABB box = entity.getBoundingBox().inflate(AIM_ASSIST);

            Vec3 hit = box.clip(start, point).orElse(null);

            if (hit == null) continue;

            double distance = start.distanceToSqr(hit);

            if (distance < closest) {
                closest = distance;
                best = hit;
            }
        }
        return best != null ? best : point;
    }

    private boolean canHit(Entity entity) {
        return entity != this && !this.hasPassenger(entity) && entity != this.attacker && entity.isPickable();
    }

    private List<LivingEntity> blast(ServerLevel level, Vec3 point, double radius, float damage, double knockback) {
        LivingEntity source = this.source();
        List<LivingEntity> hit = new ArrayList<>();

        BlockPos origin = BlockPos.containing(point);
        int r = Mth.ceil(radius);

        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-r, -r, -r), origin.offset(r, r, r))) {
            if (pos.getCenter().distanceToSqr(point) > radius * radius) continue;
            if (!HelperMethods.isDestroyable(level, source, pos)) continue;

            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }

        double reach = radius + 1.5D;

        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(point, reach * 2.0D, reach * 2.0D, reach * 2.0D), this::canHit)) {
            if (entity.distanceToSqr(point) > reach * reach + entity.getBbHeight()) continue;

            if (entity.hurt(JJKDamageSources.indirectJujutsuAttack(this, source, null), damage)) {
                Vec3 away = entity.position().subtract(point);
                Vec3 push = away.lengthSqr() > 1.0E-4D ? away.normalize() : this.forward();

                entity.setDeltaMovement(push.scale(knockback).add(0.0D, 0.4D, 0.0D));
                entity.hurtMarked = true;

                hit.add(entity);
            }
        }

        level.sendParticles(ParticleTypes.EXPLOSION, point.x, point.y, point.z, 3, radius / 2.0D, radius / 2.0D, radius / 2.0D, 0.0D);
        level.playSound(null, point.x, point.y, point.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 2.5F, 1.0F + (this.random.nextFloat() - 0.5F) * 0.2F);

        return hit;
    }

    private void doPunch(ServerLevel level) {
        Vec3 center = this.aim(level, PUNCH_RANGE);

        LivingEntity source = this.source();
        List<LivingEntity> hit = new ArrayList<>();

        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(center, PUNCH_SIZE, PUNCH_SIZE, PUNCH_SIZE), this::canHit)) {
            if (entity.hurt(JJKDamageSources.indirectJujutsuAttack(this, source, null), PUNCH_DAMAGE)) {
                entity.setDeltaMovement(this.forward().scale(2.5D).add(0.0D, 0.5D, 0.0D));
                entity.hurtMarked = true;

                hit.add(entity);
            }
        }

        this.pierce(hit, center);

        level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z, 3, 1.0D, 1.0D, 1.0D, 0.0D);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 2.0F, 1.2F);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, SoundSource.HOSTILE, 2.0F, 0.5F);
    }

    private void doSmash(ServerLevel level, float charge) {
        Vec3 impact = this.position().add(this.forward().scale(WIDTH / 2.0D + SMASH_REACH));

        double radius = SMASH_MIN_RADIUS + SMASH_BONUS_RADIUS * charge;
        float damage = SMASH_DAMAGE + SMASH_BONUS * charge;

        LivingEntity source = this.source();

        BlockPos origin = BlockPos.containing(impact.x, this.getY() - 1.0D, impact.z);
        int r = Mth.ceil(radius);

        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-r, -r, -r), origin.offset(r, r / 2, r))) {
            double dx = pos.getX() - origin.getX();
            double dy = pos.getY() - origin.getY();
            double dz = pos.getZ() - origin.getZ();

            if (dx * dx + dy * dy * 2.0D + dz * dz > radius * radius) continue;
            if (!HelperMethods.isDestroyable(level, source, pos)) continue;

            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);

            if (this.random.nextInt(8) == 0) {
                level.sendParticles(ParticleTypes.EXPLOSION, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }

        Vec3 center = new Vec3(impact.x, this.getY(), impact.z);

        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(center, (radius + 3.0D) * 2.0D, radius * 2.0D, (radius + 3.0D) * 2.0D), this::canHit)) {
            if (entity.hurt(JJKDamageSources.indirectJujutsuAttack(this, source, null), damage)) {
                Vec3 away = entity.position().subtract(center).multiply(1.0D, 0.0D, 1.0D);
                Vec3 push = away.lengthSqr() > 1.0E-4D ? away.normalize() : this.forward();

                entity.setDeltaMovement(push.scale(1.5D).add(0.0D, 1.2D, 0.0D));
                entity.hurtMarked = true;
            }
        }

        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, 2, radius / 3.0D, 0.5D, radius / 3.0D, 0.0D);
        level.sendParticles(ParticleTypes.CLOUD, center.x, center.y + 1.0D, center.z, 40, radius / 2.0D, 0.5D, radius / 2.0D, 0.15D);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 6.0F, 0.6F);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 4.0F, 0.5F);
    }

    @Override
    public void tick() {
        super.tick();

        this.leapTick();

        if (this.level().isClientSide) {
            double dx = this.getX() - this.xo;
            double dz = this.getZ() - this.zo;

            if (dx * dx + dz * dz > WALK_THRESHOLD) {
                this.walkTicks = WALK_GRACE;
            } else if (this.walkTicks > 0) {
                this.walkTicks--;
            }
        }

        if (!(this.level() instanceof ServerLevel level)) return;

        this.applyStats();

        if (this.attackCooldown > 0) this.attackCooldown--;

        if (this.isCannonCharging()) this.chargeEffects(level);

        if (this.isViolaCharging()) this.violaChargeEffects(level);

        if (this.isCharging()) this.chargeTick(level);

        this.tubeTick(level);

        if (this.miracleLatched && level.getGameTime() - this.miracleHold > MIRACLE_HOLD_GRACE) {
            this.miracleLatched = false;
        }

        if (this.isMiracleCharging()) {
            if (level.getGameTime() - this.miracleHold > MIRACLE_HOLD_GRACE) {
                this.cancelMiracle();
            } else {
                this.miracleChargeEffects(level);
            }
        }

        if (this.pending.isEmpty()) return;

        List<Pending> ready = new ArrayList<>();

        for (Pending entry : this.pending) {
            if (entry.delay-- <= 0) ready.add(entry);
        }

        this.pending.removeAll(ready);

        for (Pending entry : ready) {
            entry.action.accept(level);
        }
    }

    @Override
    public boolean hurt(@NotNull DamageSource pSource, float pAmount) {
        if (pSource.getEntity() != null && this.hasPassenger(pSource.getEntity())) return false;

        if (pSource.getDirectEntity() instanceof DomainExpansionEntity) return false;

        if (!pSource.is(net.minecraft.tags.DamageTypeTags.BYPASSES_ARMOR)) {
            pAmount /= specialGradeDefense();
        }

        return super.hurt(pSource, pAmount);
    }

    @Override
    protected boolean updateInWaterStateAndDoFluidPushing() {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(@NotNull Entity pEntity) {

    }

    @Override
    public boolean shouldRenderAtSqrDistance(double pDistance) {
        return pDistance < RENDER_DISTANCE * RENDER_DISTANCE;
    }

    @Override
    public @NotNull AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(WIDTH);
    }

    private PlayState walkIdlePredicate(AnimationState<UltimatePuppetEntity> animationState) {
        if (this.isCharging()) {
            return animationState.setAndContinue(RUN);
        }

        if (animationState.isMoving() || this.walkTicks > 0) {
            return animationState.setAndContinue(WALK);
        }
        return animationState.setAndContinue(IDLE);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "Walk/Idle", 5, this::walkIdlePredicate));
        controllers.add(new AnimationController<>(this, ATTACK_CONTROLLER, 2, state -> PlayState.STOP)
                .triggerableAnim("punch", PUNCH)
                .triggerableAnim("smash", SMASH)
                .triggerableAnim("strike", STRIKE)
                .triggerableAnim("barrage", BARRAGE));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
