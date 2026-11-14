package radon.jujutsu_kaisen.entity.effect;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.config.ConfigHolder;
import radon.jujutsu_kaisen.construction.ILiquidMetal;
import radon.jujutsu_kaisen.damage.JJKDamageSources;
import radon.jujutsu_kaisen.entity.JJKEntities;
import radon.jujutsu_kaisen.entity.base.ICommandable;

public class TrueSphereEntity extends Entity implements ILiquidMetal, ICommandable {
    public static final float RADIUS = 2.0F;
    public static final int FORM_TIME = 20;

    private static final EntityDataAccessor<Integer> DATA_TIME = SynchedEntityData.defineId(TrueSphereEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_OWNER = SynchedEntityData.defineId(TrueSphereEntity.class, EntityDataSerializers.INT);

    private static final float SPEED = 0.085F;
    private static final float FOLLOW = 0.22F;
    private static final float MARGIN = 0.75F;
    private static final int STRIKE_INTERVAL = 10;

    private float power = 1.0F;

    @Nullable
    private Entity target;

    public TrueSphereEntity(EntityType<?> pType, Level pLevel) {
        super(pType, pLevel);

        this.noPhysics = true;
    }

    public TrueSphereEntity(LivingEntity owner, float power) {
        super(JJKEntities.TRUE_SPHERE.get(), owner.level());

        this.noPhysics = true;
        this.power = power;

        this.entityData.set(DATA_OWNER, owner.getId());

        Vec3 spawn = anchor(owner);

        this.setPos(spawn.x, spawn.y, spawn.z);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_TIME, 0);
        this.entityData.define(DATA_OWNER, -1);
    }

    public int getTime() {
        return this.entityData.get(DATA_TIME);
    }

    @Override
    public @Nullable Entity getMetalOwner() {
        int identifier = this.entityData.get(DATA_OWNER);

        return identifier == -1 ? null : this.level().getEntity(identifier);
    }

    @Override
    public boolean canChangeTarget() {
        return true;
    }

    @Override
    public void changeTarget(LivingEntity target) {
        this.target = target;
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag pCompound) {
        this.entityData.set(DATA_TIME, pCompound.getInt("time"));

        this.power = pCompound.getFloat("power");
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag pCompound) {
        pCompound.putInt("time", this.getTime());
        pCompound.putFloat("power", this.power);
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level().isClientSide) return;

        int time = this.getTime();

        this.entityData.set(DATA_TIME, time + 1);

        if (!(this.getMetalOwner() instanceof LivingEntity owner) || owner.isRemoved() || owner.isDeadOrDying()) {
            this.discard();
            return;
        }

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        if (cap == null) {
            this.discard();
            return;
        }

        float drain = ConfigHolder.SERVER.trueSphereDrain.get().floatValue() / 20.0F;

        if (cap.getEnergy() < drain) {
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ANVIL_DESTROY, SoundSource.PLAYERS, 1.2F, 0.5F);

            this.discard();
            return;
        }
        cap.useEnergy(drain);

        if (this.target != null && (this.target.isRemoved() || !this.target.isAlive())) this.target = null;

        if (this.target != null) {
            Vec3 heading = this.target.position().add(0.0D, this.target.getBbHeight() * 0.5D, 0.0D).subtract(this.position());

            if (heading.lengthSqr() > 0.04D) {
                this.setPos(this.position().add(heading.normalize().scale(SPEED)));
            }
        } else {
            Vec3 anchor = anchor(owner);

            Vec3 heading = anchor.subtract(this.position());

            double distance = heading.length();

            if (distance > 0.35D) {
                this.setPos(this.position().add(heading.scale(Math.min(FOLLOW, distance * 0.25D) / distance)));
            }
        }

        if (time < FORM_TIME) return;

        this.carve();

        if (time % STRIKE_INTERVAL == 0) this.strike(owner);
    }

    public static Vec3 anchor(LivingEntity owner) {
        Vec3 behind = owner.getLookAngle().multiply(1.0D, 0.0D, 1.0D);

        if (behind.lengthSqr() < 1.0E-4D) behind = new Vec3(0.0D, 0.0D, 1.0D);

        behind = behind.normalize().scale(-(RADIUS + 1.6D));

        return new Vec3(owner.getX() + behind.x, owner.getY() + RADIUS * 0.6D, owner.getZ() + behind.z);
    }

    private void carve() {
        float reach = RADIUS + MARGIN;

        int range = Mth.ceil(reach);

        BlockPos centre = this.blockPosition();

        for (int x = -range; x <= range; x++) {
            for (int y = -range; y <= range; y++) {
                for (int z = -range; z <= range; z++) {
                    BlockPos pos = centre.offset(x, y, z);

                    double dx = pos.getX() + 0.5D - this.getX();
                    double dy = pos.getY() + 0.5D - this.getY();
                    double dz = pos.getZ() + 0.5D - this.getZ();

                    if (dx * dx + dy * dy + dz * dz > reach * reach) continue;

                    BlockState state = this.level().getBlockState(pos);

                    if (state.isAir()) continue;
                    if (state.getDestroySpeed(this.level(), pos) < 0.0F) continue;

                    this.level().destroyBlock(pos, false);
                }
            }
        }
    }

    private void strike(LivingEntity owner) {
        float damage = ConfigHolder.SERVER.trueSphereDamage.get().floatValue() * this.power;

        AABB area = new AABB(this.getX() - RADIUS, this.getY() - RADIUS, this.getZ() - RADIUS,
                this.getX() + RADIUS, this.getY() + RADIUS, this.getZ() + RADIUS);

        for (Entity entity : this.level().getEntities(this, area)) {
            if (entity == owner) continue;
            if (!(entity instanceof LivingEntity)) continue;

            entity.hurt(JJKDamageSources.indirectJujutsuAttack(this, owner, JJKAbilities.TRUE_SPHERE.get()), damage);
        }
    }

    @Override
    public void remove(@NotNull RemovalReason pReason) {
        if (!this.level().isClientSide && this.getMetalOwner() instanceof LivingEntity owner) {
            owner.getCapability(SorcererDataHandler.INSTANCE).ifPresent(cap -> cap.removeSummon(this));
        }
        super.remove(pReason);
    }

    @Override
    protected @NotNull AABB makeBoundingBox() {
        return new AABB(this.getX() - RADIUS, this.getY() - RADIUS, this.getZ() - RADIUS,
                this.getX() + RADIUS, this.getY() + RADIUS, this.getZ() + RADIUS);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double pDistance) {
        return pDistance < 65536.0D;
    }

    @Override
    public @NotNull Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
