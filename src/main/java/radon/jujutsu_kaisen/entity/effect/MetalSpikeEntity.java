package radon.jujutsu_kaisen.entity.effect;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.construction.ILiquidMetal;
import radon.jujutsu_kaisen.construction.LiquidMetalHandler;
import radon.jujutsu_kaisen.damage.JJKDamageSources;
import radon.jujutsu_kaisen.entity.JJKEntities;

public class MetalSpikeEntity extends Entity implements ILiquidMetal {
    public static final int FORM_TIME = 8;
    public static final int HOLD_TIME = 38;
    public static final int MELT_TIME = 22;
    public static final int DURATION = FORM_TIME + HOLD_TIME + MELT_TIME;

    public static final float HEIGHT = 7.0F;

    private static final EntityDataAccessor<Integer> DATA_TIME = SynchedEntityData.defineId(MetalSpikeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_OWNER = SynchedEntityData.defineId(MetalSpikeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SEED = SynchedEntityData.defineId(MetalSpikeEntity.class, EntityDataSerializers.INT);

    private static final float DAMAGE = 23.75F;
    private static final double REACH = 5.5D;

    private float power = 1.0F;
    private boolean primary;
    private boolean struck;
    private boolean retired;

    public MetalSpikeEntity(EntityType<?> pType, Level pLevel) {
        super(pType, pLevel);
    }

    public MetalSpikeEntity(LivingEntity owner, float power, double x, double y, double z, boolean primary) {
        super(JJKEntities.METAL_SPIKE.get(), owner.level());

        this.power = power;
        this.primary = primary;

        this.entityData.set(DATA_OWNER, owner.getId());
        this.entityData.set(DATA_SEED, owner.getRandom().nextInt(10000));

        this.setPos(x, y, z);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_TIME, 0);
        this.entityData.define(DATA_OWNER, -1);
        this.entityData.define(DATA_SEED, 0);
    }

    public int getTime() {
        return this.entityData.get(DATA_TIME);
    }

    public int getSeed() {
        return this.entityData.get(DATA_SEED);
    }

    @Override
    public @Nullable Entity getMetalOwner() {
        int identifier = this.entityData.get(DATA_OWNER);

        return identifier == -1 ? null : this.level().getEntity(identifier);
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag pCompound) {
        this.entityData.set(DATA_TIME, pCompound.getInt("time"));
        this.entityData.set(DATA_SEED, pCompound.getInt("seed"));

        this.power = pCompound.getFloat("power");
        this.primary = pCompound.getBoolean("primary");
        this.struck = pCompound.getBoolean("struck");
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag pCompound) {
        pCompound.putInt("time", this.getTime());
        pCompound.putInt("seed", this.getSeed());
        pCompound.putFloat("power", this.power);
        pCompound.putBoolean("primary", this.primary);
        pCompound.putBoolean("struck", this.struck);
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level().isClientSide) return;

        int time = this.getTime();

        this.entityData.set(DATA_TIME, time + 1);

        if (this.primary && !this.struck && time >= FORM_TIME) {
            this.struck = true;

            if (this.getMetalOwner() instanceof LivingEntity owner) {
                AABB area = new AABB(this.getX() - REACH, this.getY() - 2.0D, this.getZ() - REACH,
                        this.getX() + REACH, this.getY() + HEIGHT, this.getZ() + REACH);

                for (Entity entity : this.level().getEntities(this, area)) {
                    if (entity == owner) continue;
                    if (!(entity instanceof LivingEntity)) continue;

                    entity.hurt(JJKDamageSources.indirectJujutsuAttack(this, owner, JJKAbilities.METAL_SPIKES.get()), DAMAGE * this.power);
                }
            }

            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.0F, 0.6F);
        }

        if (time >= DURATION) this.discard();
    }

    @Override
    public void remove(@NotNull RemovalReason pReason) {
        if (!this.level().isClientSide && !this.retired) {
            this.retired = true;

            if (this.getMetalOwner() instanceof LivingEntity owner) {
                LiquidMetalHandler.retire(owner, this.position().add(0.0D, HEIGHT * 0.4D, 0.0D));
            }
        }
        super.remove(pReason);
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
