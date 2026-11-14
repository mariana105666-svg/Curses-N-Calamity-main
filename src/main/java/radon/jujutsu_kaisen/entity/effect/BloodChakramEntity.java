package radon.jujutsu_kaisen.entity.effect;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.block.fluid.JJKFluids;
import radon.jujutsu_kaisen.blood.BloodManipulationHandler;
import radon.jujutsu_kaisen.blood.BloodType;
import radon.jujutsu_kaisen.config.ConfigHolder;
import radon.jujutsu_kaisen.damage.JJKDamageSources;
import radon.jujutsu_kaisen.entity.JJKEntities;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class BloodChakramEntity extends Entity {
    public static final float RADIUS = 0.55F;

    private static final float SPEED = 1.15F;
    private static final int STEPS = 3;

    private static final float RANGE = 40.0F;
    private static final float HIT = 0.45F;

    private static final float SPIN_IDLE = 0.35F;
    private static final float SPIN_FULL = 2.6F;

    private static final EntityDataAccessor<Integer> DATA_OWNER = SynchedEntityData.defineId(BloodChakramEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TIME = SynchedEntityData.defineId(BloodChakramEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_HELD = SynchedEntityData.defineId(BloodChakramEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_SPIN = SynchedEntityData.defineId(BloodChakramEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_WIND = SynchedEntityData.defineId(BloodChakramEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_YAW = SynchedEntityData.defineId(BloodChakramEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_PITCH = SynchedEntityData.defineId(BloodChakramEntity.class, EntityDataSerializers.FLOAT);

    private final Set<UUID> struck = new HashSet<>();

    private float power = 1.0F;
    private float travelled;
    private Vec3 heading = new Vec3(0.0D, 0.0D, 1.0D);
    private BloodType blood = BloodType.SORCERER;

    public BloodChakramEntity(EntityType<?> pType, Level pLevel) {
        super(pType, pLevel);

        this.noPhysics = true;
    }

    public BloodChakramEntity(LivingEntity owner, float power, Vec3 origin, Vec3 heading, boolean held) {
        super(JJKEntities.BLOOD_CHAKRAM.get(), owner.level());

        this.noPhysics = true;
        this.power = power;
        this.blood = BloodManipulationHandler.type(owner);

        this.aim(heading);

        this.entityData.set(DATA_OWNER, owner.getId());
        this.entityData.set(DATA_HELD, held);

        this.setPos(origin.x, origin.y, origin.z);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_OWNER, -1);
        this.entityData.define(DATA_TIME, 0);
        this.entityData.define(DATA_HELD, false);
        this.entityData.define(DATA_SPIN, 0.0F);
        this.entityData.define(DATA_WIND, 0.0F);
        this.entityData.define(DATA_YAW, 0.0F);
        this.entityData.define(DATA_PITCH, 0.0F);
    }

    public boolean isHeld() {
        return this.entityData.get(DATA_HELD);
    }

    public float getSpin() {
        return this.entityData.get(DATA_SPIN);
    }

    public float getWind() {
        return this.entityData.get(DATA_WIND);
    }

    public void hold(Vec3 at, Vec3 facing) {
        this.entityData.set(DATA_HELD, true);

        this.aim(facing);

        this.setPos(at.x, at.y, at.z);
    }

    public void wind(Vec3 at, Vec3 facing, float ratio) {
        this.entityData.set(DATA_WIND, Mth.clamp(ratio, 0.0F, 1.0F));

        this.aim(facing);

        this.setPos(at.x, at.y, at.z);
    }

    public void release(Vec3 facing) {
        this.entityData.set(DATA_HELD, false);
        this.entityData.set(DATA_WIND, 1.0F);

        this.aim(facing);
    }

    private void aim(Vec3 facing) {
        if (facing.lengthSqr() < 1.0E-6D) return;

        this.heading = facing.normalize();

        this.entityData.set(DATA_YAW, (float) Math.atan2(this.heading.z, this.heading.x));
        this.entityData.set(DATA_PITCH, (float) Math.asin(Mth.clamp(this.heading.y, -1.0D, 1.0D)));
    }

    public int getTime() {
        return this.entityData.get(DATA_TIME);
    }

    public @Nullable LivingEntity getChakramOwner() {
        int identifier = this.entityData.get(DATA_OWNER);

        if (identifier == -1) return null;

        return this.level().getEntity(identifier) instanceof LivingEntity living ? living : null;
    }

    public Vec3 getHeading() {
        float yaw = this.entityData.get(DATA_YAW);
        float pitch = this.entityData.get(DATA_PITCH);

        double flat = Math.cos(pitch);

        return new Vec3(Math.cos(yaw) * flat, Math.sin(pitch), Math.sin(yaw) * flat);
    }

    private boolean isDoused() {
        FluidState fluid = this.level().getFluidState(this.blockPosition());

        if (fluid.is(FluidTags.WATER)) return true;
        if (fluid.getType() == JJKFluids.FAKE_WATER_SOURCE.get() || fluid.getType() == JJKFluids.FAKE_WATER_FLOWING.get()) return true;

        return this.level().isRainingAt(BlockPos.containing(this.getX(), this.getY(), this.getZ()));
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level().isClientSide) return;

        this.entityData.set(DATA_TIME, this.getTime() + 1);

        LivingEntity owner = this.getChakramOwner();

        if (owner == null || owner.isRemoved() || this.isDoused()) {
            this.burst();
            return;
        }

        this.entityData.set(DATA_SPIN, this.getSpin() + SPIN_IDLE + (SPIN_FULL - SPIN_IDLE) * this.getWind());

        if (this.isHeld()) return;

        float step = SPEED / STEPS;

        for (int index = 0; index < STEPS; index++) {
            if (this.travelled >= RANGE) {
                this.burst();
                return;
            }

            Vec3 before = this.position();
            Vec3 after = before.add(this.heading.scale(step));

            HitResult clip = this.level().clip(new ClipContext(before, after, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, this));

            if (clip.getType() != HitResult.Type.MISS) {
                this.burst();
                return;
            }

            this.travelled += step;

            this.setPos(after.x, after.y, after.z);

            this.slice(owner, before, after);
        }
    }

    private void slice(LivingEntity owner, Vec3 from, Vec3 to) {
        float damage = ConfigHolder.SERVER.bloodChakramDamage.get().floatValue() * this.power;

        AABB area = new AABB(from, to).inflate(RADIUS + 1.0D);

        for (Entity entity : this.level().getEntities(this, area)) {
            if (entity == owner) continue;
            if (!(entity instanceof LivingEntity living)) continue;
            if (this.struck.contains(entity.getUUID())) continue;

            AABB box = entity.getBoundingBox().inflate(HIT);

            if (!box.contains(to) && box.clip(from, to).isEmpty()) continue;

            this.struck.add(entity.getUUID());

            entity.hurt(JJKDamageSources.indirectJujutsuAttack(this, owner, JJKAbilities.SLICING_EXORCISM_CHAKRAM.get()), damage);

            BloodManipulationHandler.poison(this.blood, living);

            this.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                    SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.6F, 0.9F);
        }
    }

    public void burst() {
        if (!this.level().isClientSide) {
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.HONEY_BLOCK_BREAK, SoundSource.PLAYERS, 0.5F, 0.9F);
        }
        this.discard();
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag pCompound) {
        this.entityData.set(DATA_TIME, pCompound.getInt("time"));
        this.entityData.set(DATA_HELD, pCompound.getBoolean("held"));
        this.entityData.set(DATA_WIND, pCompound.getFloat("wind"));

        this.power = pCompound.getFloat("power");
        this.travelled = pCompound.getFloat("travelled");

        this.aim(new Vec3(pCompound.getDouble("heading_x"), pCompound.getDouble("heading_y"),
                pCompound.getDouble("heading_z")));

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
        pCompound.putBoolean("held", this.isHeld());
        pCompound.putFloat("wind", this.getWind());
        pCompound.putFloat("power", this.power);
        pCompound.putFloat("travelled", this.travelled);
        pCompound.putDouble("heading_x", this.heading.x);
        pCompound.putDouble("heading_y", this.heading.y);
        pCompound.putDouble("heading_z", this.heading.z);
        pCompound.putString("blood", this.blood.name());
    }

    @Override
    protected @NotNull AABB makeBoundingBox() {
        return new AABB(this.getX() - RADIUS, this.getY() - RADIUS, this.getZ() - RADIUS,
                this.getX() + RADIUS, this.getY() + RADIUS, this.getZ() + RADIUS);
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
