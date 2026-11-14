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
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
import radon.jujutsu_kaisen.ability.blood_manipulation.PiercingBlood;
import radon.jujutsu_kaisen.blood.BloodManipulationHandler;
import radon.jujutsu_kaisen.blood.BloodType;
import radon.jujutsu_kaisen.config.ConfigHolder;
import radon.jujutsu_kaisen.damage.JJKDamageSources;
import radon.jujutsu_kaisen.entity.JJKEntities;
import radon.jujutsu_kaisen.util.RotationUtil;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PiercingBloodEntity extends Entity {
    public static final float RADIUS = 0.15F;
    public static final float RANGE = 64.0F;

    private static final float SPEED = 3.0F;

    private static final int LINGER = 6;
    private static final int REHIT = 15;
    private static final int ROOTED = 7;

    private static final double TURN = 1.6D;
    private static final float HIT = 0.9F;

    private static final EntityDataAccessor<Integer> DATA_OWNER = SynchedEntityData.defineId(PiercingBloodEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TIME = SynchedEntityData.defineId(PiercingBloodEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_LENGTH = SynchedEntityData.defineId(PiercingBloodEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_FADE = SynchedEntityData.defineId(PiercingBloodEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_YAW = SynchedEntityData.defineId(PiercingBloodEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_PITCH = SynchedEntityData.defineId(PiercingBloodEntity.class, EntityDataSerializers.FLOAT);

    private final Map<UUID, Integer> struck = new HashMap<>();

    private float power = 1.0F;
    private int linger;
    private Vec3 heading = new Vec3(0.0D, 0.0D, 1.0D);
    private BloodType blood = BloodType.SORCERER;

    public PiercingBloodEntity(EntityType<?> pType, Level pLevel) {
        super(pType, pLevel);

        this.noPhysics = true;
    }

    public PiercingBloodEntity(LivingEntity owner, float power, Vec3 origin, Vec3 heading) {
        super(JJKEntities.PIERCING_BLOOD.get(), owner.level());

        this.noPhysics = true;
        this.power = power;
        this.blood = BloodManipulationHandler.type(owner);

        this.entityData.set(DATA_OWNER, owner.getId());

        this.aim(heading);

        this.setPos(origin.x, origin.y, origin.z);
    }

    private void aim(Vec3 direction) {
        this.heading = direction.normalize();

        this.entityData.set(DATA_YAW, (float) Math.atan2(this.heading.z, this.heading.x));
        this.entityData.set(DATA_PITCH, (float) Math.asin(Mth.clamp(this.heading.y, -1.0D, 1.0D)));

        this.setYRot((float) (Math.atan2(-this.heading.x, this.heading.z) * (180.0D / Math.PI)));
        this.setXRot((float) (-Math.asin(this.heading.y) * (180.0D / Math.PI)));
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_OWNER, -1);
        this.entityData.define(DATA_TIME, 0);
        this.entityData.define(DATA_LENGTH, 0.0F);
        this.entityData.define(DATA_FADE, 1.0F);
        this.entityData.define(DATA_YAW, 0.0F);
        this.entityData.define(DATA_PITCH, 0.0F);
    }

    public int getTime() {
        return this.entityData.get(DATA_TIME);
    }

    public float getLength() {
        return this.entityData.get(DATA_LENGTH);
    }

    public float getFade() {
        return this.entityData.get(DATA_FADE);
    }

    public Vec3 getHeading() {
        float yaw = this.entityData.get(DATA_YAW);
        float pitch = this.entityData.get(DATA_PITCH);

        double flat = Math.cos(pitch);

        return new Vec3(Math.cos(yaw) * flat, Math.sin(pitch), Math.sin(yaw) * flat);
    }

    public @Nullable LivingEntity getStreamOwner() {
        int identifier = this.entityData.get(DATA_OWNER);

        if (identifier == -1) return null;

        return this.level().getEntity(identifier) instanceof LivingEntity living ? living : null;
    }

    private boolean held(LivingEntity owner) {
        return JJKAbilities.isChanneling(owner, JJKAbilities.PIERCING_BLOOD.get());
    }

    private void root(LivingEntity owner) {
        owner.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, ROOTED, false, false, false));

        owner.setDeltaMovement(owner.getDeltaMovement().multiply(0.0D, 1.0D, 0.0D));
        owner.hurtMarked = true;
    }

    private Vec3 tip() {
        return this.position().add(this.heading.scale(this.getLength()));
    }

    private double distance(Vec3 point) {
        Vec3 start = this.position();
        Vec3 axis = this.heading.scale(this.getLength());

        double span = axis.length();

        if (span < 1.0E-4D) return point.distanceTo(start);

        double along = Mth.clamp(point.subtract(start).dot(axis) / (span * span), 0.0D, 1.0D);

        return point.distanceTo(start.add(axis.scale(along)));
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level().isClientSide) return;

        this.entityData.set(DATA_TIME, this.getTime() + 1);

        LivingEntity owner = this.getStreamOwner();

        if (owner == null || owner.isRemoved() || !this.held(owner)) {
            this.linger++;

            this.entityData.set(DATA_FADE, Math.max(0.0F, 1.0F - (float) this.linger / LINGER));

            if (this.linger >= LINGER) this.discard();
            return;
        }

        this.root(owner);
        this.steer(owner);

        Vec3 mouth = PiercingBlood.mouth(owner);

        this.setPos(mouth.x, mouth.y, mouth.z);

        this.entityData.set(DATA_LENGTH, Math.min(RANGE, this.getLength() + SPEED));

        this.pierce(owner);
        this.carve();
    }

    private void steer(LivingEntity owner) {
        Vec3 look = RotationUtil.getTargetAdjustedLookAngle(owner).normalize();

        double dot = Mth.clamp(this.heading.dot(look), -1.0D, 1.0D);

        double angle = Math.acos(dot);

        if (angle < 1.0E-4D) return;

        double limit = Math.toRadians(TURN);

        if (angle <= limit) {
            this.aim(look);
            return;
        }

        Vec3 blended = this.heading.add(look.subtract(this.heading).scale(limit / angle));

        if (blended.lengthSqr() < 1.0E-6D) return;

        this.aim(blended);
    }

    private void pierce(LivingEntity owner) {
        float damage = ConfigHolder.SERVER.bloodPiercingDamage.get().floatValue() * this.power;

        AABB area = new AABB(this.position(), this.tip()).inflate(HIT + 1.0D);

        for (Entity entity : this.level().getEntities(this, area)) {
            if (entity == owner) continue;
            if (!(entity instanceof LivingEntity living)) continue;

            double reach = this.distance(entity.position().add(0.0D, entity.getBbHeight() * 0.5D, 0.0D))
                    - entity.getBbWidth() * 0.5D;

            if (reach > HIT) continue;

            Integer last = this.struck.get(entity.getUUID());

            if (last != null && this.tickCount - last < REHIT) continue;

            this.struck.put(entity.getUUID(), this.tickCount);

            entity.hurt(JJKDamageSources.indirectJujutsuAttack(this, owner, JJKAbilities.PIERCING_BLOOD.get()), damage);

            BloodManipulationHandler.poison(this.blood, living);

            this.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                    SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.7F, 0.6F);
        }
    }

    private void carve() {
        float length = this.getLength();

        if (length <= 0.0F) return;

        int samples = Mth.ceil(length / 0.5F);

        int range = Mth.ceil(RADIUS + 0.5F);

        for (int sample = 0; sample <= samples; sample++) {
            Vec3 at = this.position().add(this.heading.scale(length * sample / samples));

            BlockPos centre = BlockPos.containing(at.x, at.y, at.z);

            for (int x = -range; x <= range; x++) {
                for (int y = -range; y <= range; y++) {
                    for (int z = -range; z <= range; z++) {
                        BlockPos pos = centre.offset(x, y, z);

                        Vec3 middle = new Vec3(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);

                        if (this.distance(middle) > RADIUS + 0.45D) continue;

                        BlockState state = this.level().getBlockState(pos);

                        if (state.isAir()) continue;
                        if (state.getDestroySpeed(this.level(), pos) < 0.0F) continue;

                        this.level().destroyBlock(pos, false);
                    }
                }
            }
        }
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag pCompound) {
        this.entityData.set(DATA_TIME, pCompound.getInt("time"));
        this.entityData.set(DATA_LENGTH, pCompound.getFloat("length"));

        this.power = pCompound.getFloat("power");
        this.linger = pCompound.getInt("linger");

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
        pCompound.putFloat("length", this.getLength());
        pCompound.putFloat("power", this.power);
        pCompound.putInt("linger", this.linger);
        pCompound.putDouble("heading_x", this.heading.x);
        pCompound.putDouble("heading_y", this.heading.y);
        pCompound.putDouble("heading_z", this.heading.z);
        pCompound.putString("blood", this.blood.name());
    }

    @Override
    protected @NotNull AABB makeBoundingBox() {
        Vec3 start = this.position();

        if (this.heading == null) {
            return new AABB(start.x - 1.0D, start.y - 1.0D, start.z - 1.0D,
                    start.x + 1.0D, start.y + 1.0D, start.z + 1.0D);
        }
        return new AABB(start, start.add(this.heading.scale(this.getLength()))).inflate(RADIUS + 1.0D);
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
