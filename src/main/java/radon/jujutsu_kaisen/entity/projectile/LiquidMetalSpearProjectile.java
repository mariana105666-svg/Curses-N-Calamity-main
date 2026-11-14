package radon.jujutsu_kaisen.entity.projectile;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.ability.construction.MetalSpears;
import radon.jujutsu_kaisen.construction.ILiquidMetal;
import radon.jujutsu_kaisen.construction.LiquidMetalHandler;
import radon.jujutsu_kaisen.damage.JJKDamageSources;
import radon.jujutsu_kaisen.entity.JJKEntities;
import radon.jujutsu_kaisen.entity.projectile.base.JujutsuProjectile;

public class LiquidMetalSpearProjectile extends JujutsuProjectile implements ILiquidMetal {
    private static final EntityDataAccessor<Integer> DATA_OWNER = SynchedEntityData.defineId(LiquidMetalSpearProjectile.class, EntityDataSerializers.INT);

    public static final float LENGTH = 1.6F;

    private static final float DAMAGE = 17.5F;
    private static final float SPEED = 3.4F;
    private static final float TURN = 0.4F;
    private static final int LIFESPAN = 60;
    private static final double LEAD = 2.0D;

    private Vec3 convergence = Vec3.ZERO;
    private boolean retired;

    public LiquidMetalSpearProjectile(EntityType<? extends Projectile> pType, Level pLevel) {
        super(pType, pLevel);
    }

    public LiquidMetalSpearProjectile(LivingEntity owner, float power, Vec3 origin, Vec3 convergence) {
        super(JJKEntities.LIQUID_METAL_SPEAR.get(), owner.level(), owner, power);

        this.entityData.set(DATA_OWNER, owner.getId());

        this.setPos(origin.x, origin.y, origin.z);

        Vec3 direction = convergence.subtract(origin);

        if (direction.lengthSqr() < 1.0E-6D) {
            direction = owner.getLookAngle();
        }
        direction = direction.normalize();

        this.convergence = convergence;

        this.setDeltaMovement(direction.scale(SPEED));
        this.aim(direction);

        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();

        this.entityData.define(DATA_OWNER, -1);
    }

    @Override
    public @org.jetbrains.annotations.Nullable Entity getMetalOwner() {
        int identifier = this.entityData.get(DATA_OWNER);

        return identifier == -1 ? this.getOwner() : this.level().getEntity(identifier);
    }

    private void aim(Vec3 direction) {
        this.setYRot((float) (Math.atan2(-direction.x, direction.z) * (180.0D / Math.PI)));
        this.setXRot((float) (-Math.asin(direction.y) * (180.0D / Math.PI)));
    }

    @Override
    protected void onHitEntity(@NotNull EntityHitResult pResult) {
        super.onHitEntity(pResult);

        if (this.level().isClientSide) return;

        Entity entity = pResult.getEntity();

        if (!(this.getOwner() instanceof LivingEntity owner)) return;
        if (entity == owner) return;

        entity.hurt(JJKDamageSources.indirectJujutsuAttack(this, owner, JJKAbilities.METAL_SPEARS.get()), DAMAGE * this.getPower());

        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.4F, 1.8F);

        this.discard();
    }

    @Override
    protected void onHitBlock(@NotNull BlockHitResult pResult) {
        super.onHitBlock(pResult);

        if (this.level().isClientSide) return;

        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.3F, 1.6F);

        this.discard();
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag pCompound) {
        super.addAdditionalSaveData(pCompound);

        pCompound.putDouble("convergence_x", this.convergence.x);
        pCompound.putDouble("convergence_y", this.convergence.y);
        pCompound.putDouble("convergence_z", this.convergence.z);
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag pCompound) {
        super.readAdditionalSaveData(pCompound);

        this.convergence = new Vec3(pCompound.getDouble("convergence_x"),
                pCompound.getDouble("convergence_y"), pCompound.getDouble("convergence_z"));
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide) {
            if (this.getTime() >= LIFESPAN) {
                this.discard();
                return;
            }

            this.guide();

            Vec3 remaining = this.convergence.subtract(this.position());

            this.yRotO = this.getYRot();
            this.xRotO = this.getXRot();

            if (remaining.lengthSqr() > 1.0D) {
                Vec3 desired = remaining.normalize().scale(SPEED);
                Vec3 current = this.getDeltaMovement();

                Vec3 blended = current.add(desired.subtract(current).scale(TURN));

                if (blended.lengthSqr() > 1.0E-6D) {
                    blended = blended.normalize().scale(SPEED);

                    this.setDeltaMovement(blended);
                    this.aim(blended.normalize());
                }
            }
        }
        super.tick();
    }

    private void guide() {
        if (!(this.getOwner() instanceof LivingEntity owner)) return;
        if (!owner.isAlive() || owner.isRemoved()) return;

        Vec3 cursor = MetalSpears.convergence(owner);

        Vec3 toward = cursor.subtract(this.position());

        if (toward.lengthSqr() < LEAD * LEAD) {
            Vec3 along = cursor.subtract(owner.getEyePosition());

            if (along.lengthSqr() < 1.0E-6D) return;

            cursor = cursor.add(along.normalize().scale(LEAD));
        }
        this.convergence = cursor;
    }

    @Override
    public void remove(@NotNull RemovalReason pReason) {
        if (!this.level().isClientSide && !this.retired) {
            this.retired = true;

            if (this.getOwner() instanceof LivingEntity owner) {
                LiquidMetalHandler.retire(owner, this.position());
            }
        }
        super.remove(pReason);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double pDistance) {
        return pDistance < 4096.0D;
    }
}
