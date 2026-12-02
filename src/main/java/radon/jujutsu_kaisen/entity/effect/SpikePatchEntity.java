package radon.jujutsu_kaisen.entity.effect;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.NotNull;
import radon.jujutsu_kaisen.entity.JJKEntities;

public class SpikePatchEntity extends Entity {
    public static final float SIZE = 3.0F;
    public static final int FORM_TIME = 8;

    private static final double RENDER_DISTANCE = 128.0D;

    private static final EntityDataAccessor<Integer> DATA_SEED = SynchedEntityData.defineId(SpikePatchEntity.class, EntityDataSerializers.INT);

    public SpikePatchEntity(EntityType<?> pType, Level pLevel) {
        super(pType, pLevel);

        this.noPhysics = true;
    }

    public SpikePatchEntity(Level level, double x, double y, double z, int seed) {
        this(JJKEntities.SPIKE_PATCH.get(), level);

        this.entityData.set(DATA_SEED, seed);

        this.setPos(x, y, z);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_SEED, 0);
    }

    public int getSeed() {
        return this.entityData.get(DATA_SEED);
    }

    @Override
    public void tick() {

    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double pDistance) {
        return pDistance < RENDER_DISTANCE * RENDER_DISTANCE;
    }

    @Override
    public @NotNull AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(SIZE, 2.0D, SIZE);
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag pCompound) {

    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag pCompound) {

    }

    @Override
    public @NotNull Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
