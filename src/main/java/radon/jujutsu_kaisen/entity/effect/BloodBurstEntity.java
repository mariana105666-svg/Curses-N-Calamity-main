package radon.jujutsu_kaisen.entity.effect;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.NotNull;
import radon.jujutsu_kaisen.entity.JJKEntities;

public class BloodBurstEntity extends net.minecraft.world.entity.Entity {
    public static final int DURATION = 16;

    private static final EntityDataAccessor<Integer> DATA_TIME = SynchedEntityData.defineId(BloodBurstEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SCALE = SynchedEntityData.defineId(BloodBurstEntity.class, EntityDataSerializers.FLOAT);

    public BloodBurstEntity(EntityType<?> pType, Level pLevel) {
        super(pType, pLevel);

        this.noPhysics = true;
    }

    public BloodBurstEntity(Level level, Vec3 at, float scale) {
        super(JJKEntities.BLOOD_BURST.get(), level);

        this.noPhysics = true;

        this.entityData.set(DATA_SCALE, scale);

        this.setPos(at.x, at.y, at.z);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_TIME, 0);
        this.entityData.define(DATA_SCALE, 1.0F);
    }

    public int getTime() {
        return this.entityData.get(DATA_TIME);
    }

    public float getScale() {
        return this.entityData.get(DATA_SCALE);
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level().isClientSide) return;

        int time = this.getTime();

        this.entityData.set(DATA_TIME, time + 1);

        if (time >= DURATION) this.discard();
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag pCompound) {
        this.entityData.set(DATA_TIME, pCompound.getInt("time"));
        this.entityData.set(DATA_SCALE, pCompound.getFloat("scale"));
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag pCompound) {
        pCompound.putInt("time", this.getTime());
        pCompound.putFloat("scale", this.getScale());
    }

    @Override
    protected @NotNull AABB makeBoundingBox() {
        double reach = this.getScale();

        return new AABB(this.getX() - reach, this.getY() - reach, this.getZ() - reach,
                this.getX() + reach, this.getY() + reach, this.getZ() + reach);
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
