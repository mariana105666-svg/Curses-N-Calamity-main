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
    public static final float RADIUS = 3.0F;

    public static final int TRAVEL = 132;
    public static final int PAUSE = 14;
    public static final int CLOSE = 8;

    private static final float SPEED = 0.26F;

    private static final EntityDataAccessor<Integer> DATA_OWNER = SynchedEntityData.defineId(CrimsonBindingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TIME = SynchedEntityData.defineId(CrimsonBindingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_CAUGHT = SynchedEntityData.defineId(CrimsonBindingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_CAGED = SynchedEntityData.defineId(CrimsonBindingEntity.class, EntityDataSerializers.INT);

    private static final float RED = 0.62F;
    private static final float GREEN = 0.05F;
    private static final float BLUE = 0.09F;

    private Vec3 heading = new Vec3(0.0D, 0.0D, 1.0D);
    private BloodType blood = BloodType.SORCERER;
    private boolean closed;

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
    }

    public int getTime() {
        return this.entityData.get(DATA_TIME);
    }

    public int getCaged() {
        return this.entityData.get(DATA_CAGED);
    }

    public @Nullable LivingEntity getCaught() {
        int identifier = this.entityData.get(DATA_CAUGHT);

        if (identifier == -1) return null;

        return this.level().getEntity(identifier) instanceof LivingEntity living ? living : null;
    }

    public @Nullable LivingEntity getBindingOwner() {
        int identifier = this.entityData.get(DATA_OWNER);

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

        if (time < TRAVEL) {
            this.setPos(this.position().add(this.heading.scale(SPEED)));

            this.sweep();

            if (this.getCaught() == null && this.buried()) this.burst();
            return;
        }

        if (time < TRAVEL + PAUSE) return;

        if (!this.closed) {
            this.closed = true;
            this.sweep();

            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.PLAYERS, 0.8F, 0.5F);
        }

        if (this.getCaught() == null && time >= TRAVEL + PAUSE + CLOSE) this.burst();
    }

    private boolean buried() {
        BlockPos centre = this.blockPosition();

        if (!this.level().getBlockState(centre).isSolidRender(this.level(), centre)) return false;

        for (Direction direction : Direction.values()) {
            Vec3 offset = this.position().add(
                    direction.getStepX() * RADIUS, direction.getStepY() * RADIUS, direction.getStepZ() * RADIUS);

            BlockPos pos = BlockPos.containing(offset);

            if (!this.level().getBlockState(pos).isSolidRender(this.level(), pos)) return false;
        }
        return true;
    }

    private void burst() {
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(new DustParticleOptions(new Vector3f(RED, GREEN, BLUE), 2.4F),
                    this.getX(), this.getY(), this.getZ(), 70, RADIUS * 0.25D, RADIUS * 0.25D, RADIUS * 0.25D, 0.0D);
            level.sendParticles(new DustParticleOptions(new Vector3f(RED * 0.6F, 0.02F, 0.03F), 1.3F),
                    this.getX(), this.getY(), this.getZ(), 50, RADIUS * 0.5D, RADIUS * 0.5D, RADIUS * 0.5D, 0.0D);
        }

        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.HONEY_BLOCK_BREAK, SoundSource.PLAYERS, 0.8F, 0.6F);

        this.discard();
    }

    private void sweep() {
        LivingEntity owner = this.getBindingOwner();

        AABB area = new AABB(this.getX() - RADIUS, this.getY() - RADIUS, this.getZ() - RADIUS,
                this.getX() + RADIUS, this.getY() + RADIUS, this.getZ() + RADIUS);

        for (Entity entity : this.level().getEntities(this, area)) {
            if (entity == owner) continue;
            if (!(entity instanceof LivingEntity living)) continue;
            if (living.isDeadOrDying()) continue;

            if (JJKAbilities.hasToggled(living, JJKAbilities.INFINITY.get())) {
                this.burst();
                return;
            }

            this.entityData.set(DATA_CAUGHT, living.getId());

            BloodManipulationHandler.poison(this.blood, living);

            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.PLAYERS, 0.9F, 0.6F);
            return;
        }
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

        this.closed = pCompound.getBoolean("closed");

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
        pCompound.putBoolean("closed", this.closed);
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
