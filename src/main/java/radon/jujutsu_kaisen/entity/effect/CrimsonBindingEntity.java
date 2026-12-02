package radon.jujutsu_kaisen.entity.effect;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.blood.BloodManipulationHandler;
import radon.jujutsu_kaisen.blood.BloodType;
import radon.jujutsu_kaisen.config.ConfigHolder;
import radon.jujutsu_kaisen.effect.JJKEffects;
import radon.jujutsu_kaisen.effect.base.JJKEffectUtil;
import radon.jujutsu_kaisen.entity.JJKEntities;

public class CrimsonBindingEntity extends Entity {
    public static final float BALL = 0.68F;
    public static final float REACH = 4.2F;

    public static final int TRAVEL = 46;
    public static final int ERUPT = 16;

    private static final float DETECT = 1.6F;
    private static final float SPEED = 0.82F;
    private static final float BURY = 1.2F;

    private static final EntityDataAccessor<Integer> DATA_OWNER = SynchedEntityData.defineId(CrimsonBindingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TIME = SynchedEntityData.defineId(CrimsonBindingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_CAUGHT = SynchedEntityData.defineId(CrimsonBindingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_CAGED = SynchedEntityData.defineId(CrimsonBindingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ERUPT = SynchedEntityData.defineId(CrimsonBindingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PREY = SynchedEntityData.defineId(CrimsonBindingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_ANCHOR_X = SynchedEntityData.defineId(CrimsonBindingEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_ANCHOR_Y = SynchedEntityData.defineId(CrimsonBindingEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_ANCHOR_Z = SynchedEntityData.defineId(CrimsonBindingEntity.class, EntityDataSerializers.FLOAT);

    private static final float RED = 0.62F;
    private static final float GREEN = 0.05F;
    private static final float BLUE = 0.09F;

    private Vec3 heading = new Vec3(0.0D, 0.0D, 1.0D);
    private BloodType blood = BloodType.SORCERER;

    public CrimsonBindingEntity(EntityType<?> pType, Level pLevel) {
        super(pType, pLevel);

        this.noPhysics = true;
    }

    public CrimsonBindingEntity(LivingEntity owner, Vec3 origin, Vec3 heading, BloodType blood) {
        super(JJKEntities.CRIMSON_BINDING.get(), owner.level());

        this.noPhysics = true;
        this.heading = heading.normalize();
        this.blood = blood;

        this.entityData.set(DATA_OWNER, owner.getId());

        this.setPos(origin.x, origin.y, origin.z);
        this.setYRot((float) (Math.atan2(-this.heading.x, this.heading.z) * (180.0D / Math.PI)));
        this.setXRot((float) (-Math.asin(this.heading.y) * (180.0D / Math.PI)));
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_OWNER, -1);
        this.entityData.define(DATA_TIME, 0);
        this.entityData.define(DATA_CAUGHT, -1);
        this.entityData.define(DATA_CAGED, 0);
        this.entityData.define(DATA_ERUPT, -1);
        this.entityData.define(DATA_PREY, -1);
        this.entityData.define(DATA_ANCHOR_X, 0.0F);
        this.entityData.define(DATA_ANCHOR_Y, 0.0F);
        this.entityData.define(DATA_ANCHOR_Z, 0.0F);
    }

    public Vec3 getAnchor() {
        return new Vec3(this.entityData.get(DATA_ANCHOR_X), this.entityData.get(DATA_ANCHOR_Y), this.entityData.get(DATA_ANCHOR_Z));
    }

    public int getTime() {
        return this.entityData.get(DATA_TIME);
    }

    public int getCaged() {
        return this.entityData.get(DATA_CAGED);
    }

    public int getErupt() {
        return this.entityData.get(DATA_ERUPT);
    }

    public @Nullable LivingEntity getCaught() {
        return this.living(this.entityData.get(DATA_CAUGHT));
    }

    public @Nullable LivingEntity getPrey() {
        return this.living(this.entityData.get(DATA_PREY));
    }

    public @Nullable LivingEntity getBindingOwner() {
        return this.living(this.entityData.get(DATA_OWNER));
    }

    private @Nullable LivingEntity living(int identifier) {
        if (identifier == -1) return null;

        return this.level().getEntity(identifier) instanceof LivingEntity living ? living : null;
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level().isClientSide) return;

        int time = this.getTime();

        this.entityData.set(DATA_TIME, time + 1);

        LivingEntity caught = this.getCaught();

        if (caught != null) {
            this.hold(caught);
            return;
        }

        int erupt = this.getErupt();

        if (erupt == -1) {
            if (time >= TRAVEL) {
                this.erupt(null);
                return;
            }

            this.setPos(this.position().add(this.heading.scale(SPEED)));

            LivingEntity found = this.scan();

            if (found != null) {
                if (JJKAbilities.hasToggled(found, JJKAbilities.INFINITY.get())) {
                    this.burst();
                    return;
                }

                this.erupt(found);
                return;
            }

            if (this.buried()) this.erupt(null);

            return;
        }

        if (time - erupt < ERUPT) return;

        LivingEntity prey = this.getPrey();

        if (prey != null && !prey.isRemoved() && !prey.isDeadOrDying()
                && prey.distanceToSqr(this.position()) <= REACH * REACH) {
            this.seize(prey);
            return;
        }

        this.burst();
    }

    private @Nullable LivingEntity scan() {
        LivingEntity owner = this.getBindingOwner();

        AABB area = new AABB(this.getX() - DETECT, this.getY() - DETECT, this.getZ() - DETECT,
                this.getX() + DETECT, this.getY() + DETECT, this.getZ() + DETECT);

        LivingEntity nearest = null;

        double best = Double.MAX_VALUE;

        for (Entity entity : this.level().getEntities(this, area)) {
            if (entity == owner) continue;
            if (!(entity instanceof LivingEntity living)) continue;
            if (living.isDeadOrDying()) continue;

            double distance = living.distanceToSqr(this.position());

            if (distance >= best) continue;

            best = distance;
            nearest = living;
        }

        return nearest;
    }

    public void erupt(@Nullable LivingEntity prey) {
        this.entityData.set(DATA_ERUPT, this.getTime());
        this.entityData.set(DATA_PREY, prey == null ? -1 : prey.getId());

        if (prey != null) {
            Vec3 offset = new Vec3(prey.getX(), prey.getY() + prey.getBbHeight() * 0.5D, prey.getZ()).subtract(this.position());

            this.entityData.set(DATA_ANCHOR_X, (float) offset.x);
            this.entityData.set(DATA_ANCHOR_Y, (float) offset.y);
            this.entityData.set(DATA_ANCHOR_Z, (float) offset.z);
        }

        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(new DustParticleOptions(new Vector3f(RED, GREEN, BLUE), 2.2F),
                    this.getX(), this.getY(), this.getZ(), 60, REACH * 0.3D, REACH * 0.3D, REACH * 0.3D, 0.06D);
            level.sendParticles(new DustParticleOptions(new Vector3f(RED * 0.6F, 0.02F, 0.03F), 1.2F),
                    this.getX(), this.getY(), this.getZ(), 40, REACH * 0.18D, REACH * 0.18D, REACH * 0.18D, 0.04D);
        }

        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.HONEY_BLOCK_BREAK, SoundSource.PLAYERS, 1.0F, 0.5F);
    }

    private void seize(LivingEntity prey) {
        this.entityData.set(DATA_CAUGHT, prey.getId());

        BloodManipulationHandler.poison(this.blood, prey);

        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.PLAYERS, 0.9F, 0.6F);
    }

    private boolean buried() {
        BlockPos centre = this.blockPosition();

        if (!this.level().getBlockState(centre).isSolidRender(this.level(), centre)) return false;

        for (Direction direction : Direction.values()) {
            Vec3 offset = this.position().add(
                    direction.getStepX() * BURY, direction.getStepY() * BURY, direction.getStepZ() * BURY);

            BlockPos pos = BlockPos.containing(offset);

            if (!this.level().getBlockState(pos).isSolidRender(this.level(), pos)) return false;
        }
        return true;
    }

    private void burst() {
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(new DustParticleOptions(new Vector3f(RED, GREEN, BLUE), 2.4F),
                    this.getX(), this.getY(), this.getZ(), 70, BALL, BALL, BALL, 0.0D);
            level.sendParticles(new DustParticleOptions(new Vector3f(RED * 0.6F, 0.02F, 0.03F), 1.3F),
                    this.getX(), this.getY(), this.getZ(), 50, BALL * 2.0D, BALL * 2.0D, BALL * 2.0D, 0.0D);
        }

        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.HONEY_BLOCK_BREAK, SoundSource.PLAYERS, 0.8F, 0.6F);

        this.discard();
    }

    private void hold(LivingEntity caught) {
        int caged = this.getCaged();

        this.entityData.set(DATA_CAGED, caged + 1);

        if (caught.isRemoved() || caught.isDeadOrDying() || caged >= ConfigHolder.SERVER.bloodBindingDuration.get() * 20) {
            this.discard();
            return;
        }

        this.setPos(caught.getX(), caught.getY() + caught.getBbHeight() * 0.5D, caught.getZ());

        caught.setDeltaMovement(0.0D, Math.min(0.0D, caught.getDeltaMovement().y), 0.0D);
        caught.hurtMarked = true;
        caught.fallDistance = 0.0F;

        JJKEffectUtil.addEffect(caught, new MobEffectInstance(JJKEffects.STUN.get(), 10, 0, false, false, false));
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag pCompound) {
        this.entityData.set(DATA_TIME, pCompound.getInt("time"));
        this.entityData.set(DATA_CAGED, pCompound.getInt("caged"));
        this.entityData.set(DATA_ERUPT, pCompound.getInt("erupt"));
        this.entityData.set(DATA_ANCHOR_X, pCompound.getFloat("anchor_x"));
        this.entityData.set(DATA_ANCHOR_Y, pCompound.getFloat("anchor_y"));
        this.entityData.set(DATA_ANCHOR_Z, pCompound.getFloat("anchor_z"));

        this.heading = new Vec3(pCompound.getDouble("heading_x"), pCompound.getDouble("heading_y"), pCompound.getDouble("heading_z"));


        if (pCompound.contains("blood")) {
            try {
                this.blood = BloodType.valueOf(pCompound.getString("blood"));
            } catch (IllegalArgumentException ignored) {
                this.blood = BloodType.SORCERER;
            }
        }
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag pCompound) {
        pCompound.putInt("time", this.getTime());
        pCompound.putInt("caged", this.getCaged());
        pCompound.putInt("erupt", this.getErupt());

        Vec3 anchor = this.getAnchor();

        pCompound.putFloat("anchor_x", (float) anchor.x);
        pCompound.putFloat("anchor_y", (float) anchor.y);
        pCompound.putFloat("anchor_z", (float) anchor.z);

        pCompound.putDouble("heading_x", this.heading.x);
        pCompound.putDouble("heading_y", this.heading.y);
        pCompound.putDouble("heading_z", this.heading.z);
        pCompound.putString("blood", this.blood.name());

    }

    @Override
    protected @NotNull AABB makeBoundingBox() {
        return new AABB(this.getX() - REACH, this.getY() - REACH, this.getZ() - REACH,
                this.getX() + REACH, this.getY() + REACH, this.getZ() + REACH);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double pDistance) {
        return pDistance < 16384.0D;
    }

    @Override
    public @NotNull Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
