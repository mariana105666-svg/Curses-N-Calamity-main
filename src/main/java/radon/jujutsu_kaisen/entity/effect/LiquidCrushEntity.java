package radon.jujutsu_kaisen.entity.effect;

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
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.construction.ILiquidMetal;
import radon.jujutsu_kaisen.construction.LiquidMetalHandler;
import radon.jujutsu_kaisen.damage.JJKDamageSources;
import radon.jujutsu_kaisen.effect.JJKEffects;
import radon.jujutsu_kaisen.effect.base.JJKEffectUtil;
import radon.jujutsu_kaisen.entity.JJKEntities;

import java.util.UUID;

public class LiquidCrushEntity extends Entity implements ILiquidMetal {
    public static final int FORM_TIME = 10;
    public static final int DURATION = 70;

    private static final EntityDataAccessor<Integer> DATA_TIME = SynchedEntityData.defineId(LiquidCrushEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_RADIUS = SynchedEntityData.defineId(LiquidCrushEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_OWNER = SynchedEntityData.defineId(LiquidCrushEntity.class, EntityDataSerializers.INT);

    private static final float DAMAGE = 21.25F;

    private float power = 1.0F;
    private boolean struck;
    private boolean retired;

    @Nullable
    private UUID ownerUUID;
    @Nullable
    private UUID targetUUID;

    public LiquidCrushEntity(EntityType<?> pType, Level pLevel) {
        super(pType, pLevel);
    }

    public LiquidCrushEntity(LivingEntity owner, float power, LivingEntity target) {
        super(JJKEntities.LIQUID_CRUSH.get(), owner.level());

        this.ownerUUID = owner.getUUID();
        this.targetUUID = target.getUUID();

        this.entityData.set(DATA_OWNER, owner.getId());
        this.power = power;

        this.setRadius(Math.max(0.95F, Math.max(target.getBbWidth(), target.getBbHeight() * 0.6F) * 0.95F));
        this.follow(target);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_TIME, 0);
        this.entityData.define(DATA_RADIUS, 1.0F);
        this.entityData.define(DATA_OWNER, -1);
    }

    public int getTime() {
        return this.entityData.get(DATA_TIME);
    }

    public float getRadius() {
        return this.entityData.get(DATA_RADIUS);
    }

    private void setRadius(float radius) {
        this.entityData.set(DATA_RADIUS, radius);
    }

    @Override
    public @Nullable Entity getMetalOwner() {
        int identifier = this.entityData.get(DATA_OWNER);

        if (identifier != -1) {
            Entity found = this.level().getEntity(identifier);

            if (found != null) return found;
        }

        if (this.ownerUUID == null) return null;
        if (!(this.level() instanceof ServerLevel level)) return this.level().getPlayerByUUID(this.ownerUUID);

        return level.getEntity(this.ownerUUID);
    }

    @Nullable
    private LivingEntity getTarget() {
        if (this.targetUUID == null) return null;
        if (!(this.level() instanceof ServerLevel level)) return null;

        return level.getEntity(this.targetUUID) instanceof LivingEntity living ? living : null;
    }

    private void follow(LivingEntity target) {
        this.setPos(target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ());
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag pCompound) {
        this.entityData.set(DATA_TIME, pCompound.getInt("time"));
        this.setRadius(pCompound.getFloat("radius"));

        this.power = pCompound.getFloat("power");
        this.struck = pCompound.getBoolean("struck");

        if (pCompound.hasUUID("owner")) this.ownerUUID = pCompound.getUUID("owner");
        if (pCompound.hasUUID("target")) this.targetUUID = pCompound.getUUID("target");
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag pCompound) {
        pCompound.putInt("time", this.getTime());
        pCompound.putFloat("radius", this.getRadius());
        pCompound.putFloat("power", this.power);
        pCompound.putBoolean("struck", this.struck);

        if (this.ownerUUID != null) pCompound.putUUID("owner", this.ownerUUID);
        if (this.targetUUID != null) pCompound.putUUID("target", this.targetUUID);
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level().isClientSide) return;

        int time = this.getTime();

        this.entityData.set(DATA_TIME, time + 1);

        LivingEntity target = this.getTarget();

        if (target == null || target.isRemoved() || target.isDeadOrDying()) {
            this.discard();
            return;
        }

        this.follow(target);

        target.setDeltaMovement(0.0D, Math.min(0.0D, target.getDeltaMovement().y), 0.0D);
        target.hurtMarked = true;
        target.fallDistance = 0.0F;

        JJKEffectUtil.addEffect(target, new MobEffectInstance(JJKEffects.STUN.get(), 10, 0, false, false, false));

        if (!this.struck && time >= FORM_TIME) {
            this.struck = true;

            if (this.getMetalOwner() instanceof LivingEntity owner) {
                target.hurt(JJKDamageSources.indirectJujutsuAttack(this, owner, JJKAbilities.LIQUID_CRUSH.get()), DAMAGE * this.power);
            }

            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.8F, 0.7F);
        }

        if (time >= DURATION) this.discard();
    }

    @Override
    public void remove(@NotNull RemovalReason pReason) {
        if (!this.level().isClientSide && !this.retired) {
            this.retired = true;

            if (this.getMetalOwner() instanceof LivingEntity owner) {
                LiquidMetalHandler.retire(owner, this.position());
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
