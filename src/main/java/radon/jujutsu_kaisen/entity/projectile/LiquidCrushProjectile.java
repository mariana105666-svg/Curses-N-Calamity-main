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
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.construction.ILiquidMetal;
import radon.jujutsu_kaisen.construction.LiquidMetalHandler;
import radon.jujutsu_kaisen.entity.JJKEntities;
import radon.jujutsu_kaisen.entity.effect.LiquidCrushEntity;
import radon.jujutsu_kaisen.entity.projectile.base.JujutsuProjectile;

public class LiquidCrushProjectile extends JujutsuProjectile implements ILiquidMetal {
    private static final EntityDataAccessor<Integer> DATA_OWNER = SynchedEntityData.defineId(LiquidCrushProjectile.class, EntityDataSerializers.INT);

    public static final float LENGTH = 0.9F;
    public static final float GIRTH = 0.2F;

    private static final float SPEED = 2.4F;
    private static final int LIFESPAN = 50;

    private boolean retired;

    public LiquidCrushProjectile(EntityType<? extends Projectile> pType, Level pLevel) {
        super(pType, pLevel);
    }

    public LiquidCrushProjectile(LivingEntity owner, float power, Vec3 origin, Vec3 direction) {
        super(JJKEntities.LIQUID_CRUSH_SHOT.get(), owner.level(), owner, power);

        this.entityData.set(DATA_OWNER, owner.getId());

        this.setPos(origin.x, origin.y, origin.z);

        Vec3 heading = direction.lengthSqr() < 1.0E-6D ? owner.getLookAngle() : direction.normalize();

        this.setDeltaMovement(heading.scale(SPEED));

        this.setYRot((float) (Math.atan2(-heading.x, heading.z) * (180.0D / Math.PI)));
        this.setXRot((float) (-Math.asin(heading.y) * (180.0D / Math.PI)));

        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();

        this.entityData.define(DATA_OWNER, -1);
    }

    @Override
    public @Nullable Entity getMetalOwner() {
        int identifier = this.entityData.get(DATA_OWNER);

        return identifier == -1 ? this.getOwner() : this.level().getEntity(identifier);
    }

    @Override
    protected void onHitEntity(@NotNull EntityHitResult pResult) {
        super.onHitEntity(pResult);

        if (this.level().isClientSide) return;

        Entity entity = pResult.getEntity();

        if (!(this.getOwner() instanceof LivingEntity owner)) return;
        if (entity == owner) return;
        if (!(entity instanceof LivingEntity target)) return;

        LiquidMetalHandler.deploy(owner, 1);

        this.level().addFreshEntity(new LiquidCrushEntity(owner, this.getPower(), target));

        owner.getCapability(radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler.INSTANCE).ifPresent(cap ->
                cap.addMetalFormingMastery(radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData.METAL_CAGE_PER_HIT));

        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.PLAYERS, 0.9F, 0.8F);

        this.discard();
    }

    @Override
    protected void onHitBlock(@NotNull BlockHitResult pResult) {
        super.onHitBlock(pResult);

        if (this.level().isClientSide) return;

        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.4F, 0.9F);

        this.discard();
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag pCompound) {
        super.addAdditionalSaveData(pCompound);
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag pCompound) {
        super.readAdditionalSaveData(pCompound);
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide && this.getTime() >= LIFESPAN) {
            this.discard();
            return;
        }
        super.tick();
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
