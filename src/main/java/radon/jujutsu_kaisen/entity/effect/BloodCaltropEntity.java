package radon.jujutsu_kaisen.entity.effect;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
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

public class BloodCaltropEntity extends Entity {
    public static final float RADIUS = 0.055F;
    public static final float SPIKE = 0.17F;

    private static final int ARM = 8;
    private static final int DURATION = 60 * 20;
    private static final float TOUCH = 0.3F;

    private static final EntityDataAccessor<Integer> DATA_OWNER = SynchedEntityData.defineId(BloodCaltropEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TIME = SynchedEntityData.defineId(BloodCaltropEntity.class, EntityDataSerializers.INT);

    private float power = 1.0F;
    private BloodType blood = BloodType.SORCERER;

    public BloodCaltropEntity(EntityType<?> pType, Level pLevel) {
        super(pType, pLevel);

        this.noPhysics = true;
    }

    public BloodCaltropEntity(LivingEntity owner, float power, Vec3 origin) {
        super(JJKEntities.BLOOD_CALTROP.get(), owner.level());

        this.noPhysics = true;
        this.power = power;
        this.blood = BloodManipulationHandler.type(owner);

        this.entityData.set(DATA_OWNER, owner.getId());

        this.setPos(origin.x, origin.y, origin.z);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_OWNER, -1);
        this.entityData.define(DATA_TIME, 0);
    }

    public int getTime() {
        return this.entityData.get(DATA_TIME);
    }

    public @Nullable LivingEntity getCaltropOwner() {
        int identifier = this.entityData.get(DATA_OWNER);

        if (identifier == -1) return null;

        return this.level().getEntity(identifier) instanceof LivingEntity living ? living : null;
    }

    private boolean isDoused() {
        FluidState fluid = this.level().getFluidState(this.blockPosition());

        if (fluid.is(FluidTags.WATER)) return true;
        if (fluid.getType() == JJKFluids.FAKE_WATER_SOURCE.get() || fluid.getType() == JJKFluids.FAKE_WATER_FLOWING.get()) return true;

        return this.level().isRainingAt(BlockPos.containing(this.getX(), this.getY(), this.getZ()));
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean hurt(@NotNull DamageSource pSource, float pAmount) {
        if (this.level().isClientSide) return false;

        this.burst();

        return true;
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level().isClientSide) return;

        int time = this.getTime();

        this.entityData.set(DATA_TIME, time + 1);

        LivingEntity owner = this.getCaltropOwner();

        if (owner == null || owner.isRemoved() || this.isDoused() || time >= DURATION) {
            this.burst();
            return;
        }

        if (time < ARM) return;

        float damage = ConfigHolder.SERVER.bloodCaltropDamage.get().floatValue() * this.power;

        for (Entity entity : this.level().getEntities(this, this.getBoundingBox().inflate(TOUCH))) {
            if (entity == owner) continue;
            if (!(entity instanceof LivingEntity living)) continue;

            entity.hurt(JJKDamageSources.indirectJujutsuAttack(this, owner, JJKAbilities.CALTROPS.get()), damage);

            BloodManipulationHandler.poison(this.blood, living);

            this.burst();
            return;
        }
    }

    public void burst() {
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.FALLING_DRIPSTONE_LAVA, this.getX(), this.getY(), this.getZ(),
                    16, 0.3D, 0.3D, 0.3D, 0.0D);
        }

        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.HONEY_BLOCK_BREAK, SoundSource.PLAYERS, 0.6F, 0.8F);

        this.discard();
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag pCompound) {
        this.entityData.set(DATA_TIME, pCompound.getInt("time"));

        this.power = pCompound.getFloat("power");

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
        pCompound.putFloat("power", this.power);
        pCompound.putString("blood", this.blood.name());
    }

    @Override
    protected @NotNull AABB makeBoundingBox() {
        return new AABB(this.getX() - RADIUS, this.getY() - RADIUS, this.getZ() - RADIUS,
                this.getX() + RADIUS, this.getY() + RADIUS, this.getZ() + RADIUS);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double pDistance) {
        return pDistance < 4096.0D;
    }

    @Override
    public @NotNull Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
