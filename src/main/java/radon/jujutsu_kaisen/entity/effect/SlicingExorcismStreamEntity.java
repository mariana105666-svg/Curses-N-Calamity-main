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
import radon.jujutsu_kaisen.blood.BloodManipulationHandler;
import radon.jujutsu_kaisen.blood.BloodType;
import radon.jujutsu_kaisen.config.ConfigHolder;
import radon.jujutsu_kaisen.damage.JJKDamageSources;
import radon.jujutsu_kaisen.entity.JJKEntities;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SlicingExorcismStreamEntity extends Entity {
    public static final float RADIUS = 0.5F;
    public static final float CORE = 1.25F;
    public static final float SPLASH = 3.0F;

    public static final float RANGE = 15.0F;

    private static final float SPEED = 0.45F;
    private static final int STEPS = 3;

    private static final int SUSTAIN = 60;
    private static final int LINGER = 10;
    private static final int REHIT = 10;
    private static final int ROOTED = 7;

    private static final float SPLASH_NEAR = 0.65F;
    private static final float SPLASH_FAR = 0.2F;

    private static final EntityDataAccessor<Integer> DATA_OWNER = SynchedEntityData.defineId(SlicingExorcismStreamEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TIME = SynchedEntityData.defineId(SlicingExorcismStreamEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_LENGTH = SynchedEntityData.defineId(SlicingExorcismStreamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_FADE = SynchedEntityData.defineId(SlicingExorcismStreamEntity.class, EntityDataSerializers.FLOAT);

    private final Map<UUID, Integer> struck = new HashMap<>();

    private float power = 1.0F;
    private float travelled;
    private int sustain;
    private int linger;
    private Vec3 heading = new Vec3(0.0D, 0.0D, 1.0D);
    private Vec3 origin;
    private BloodType blood = BloodType.SORCERER;

    public SlicingExorcismStreamEntity(EntityType<?> pType, Level pLevel) {
        super(pType, pLevel);

        this.noPhysics = true;
    }

    public SlicingExorcismStreamEntity(LivingEntity owner, float power, Vec3 origin, Vec3 heading) {
        super(JJKEntities.SLICING_EXORCISM_STREAM.get(), owner.level());

        this.noPhysics = true;
        this.power = power;
        this.blood = BloodManipulationHandler.type(owner);

        this.aim(heading);

        this.entityData.set(DATA_OWNER, owner.getId());

        this.origin = origin;

        this.setPos(origin.x, origin.y, origin.z);
        this.setYRot((float) (Math.atan2(-this.heading.x, this.heading.z) * (180.0D / Math.PI)));
        this.setXRot((float) (-Math.asin(this.heading.y) * (180.0D / Math.PI)));
    }

    private void aim(Vec3 direction) {
        this.heading = direction.normalize();
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_OWNER, -1);
        this.entityData.define(DATA_TIME, 0);
        this.entityData.define(DATA_LENGTH, 0.0F);
        this.entityData.define(DATA_FADE, 1.0F);
    }

    public float getLength() {
        return this.entityData.get(DATA_LENGTH);
    }

    public float getFade() {
        return this.entityData.get(DATA_FADE);
    }

    public int getTime() {
        return this.entityData.get(DATA_TIME);
    }

    public @Nullable LivingEntity getStreamOwner() {
        int identifier = this.entityData.get(DATA_OWNER);

        if (identifier == -1) return null;

        return this.level().getEntity(identifier) instanceof LivingEntity living ? living : null;
    }

    private Vec3 tail() {
        return this.origin == null ? this.position() : this.origin;
    }

    private double distance(Vec3 point) {
        Vec3 head = this.position();
        Vec3 start = this.tail();

        Vec3 axis = head.subtract(start);

        double length = axis.length();

        if (length < 1.0E-4D) return point.distanceTo(head);

        double along = Mth.clamp(point.subtract(start).dot(axis) / (length * length), 0.0D, 1.0D);

        return point.distanceTo(start.add(axis.scale(along)));
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level().isClientSide) return;

        this.entityData.set(DATA_TIME, this.getTime() + 1);

        if (this.travelled < RANGE || this.sustain < SUSTAIN) this.root();

        if (this.travelled >= RANGE) {
            if (this.sustain < SUSTAIN) {
                this.sustain++;
                this.cut();
                return;
            }

            this.linger++;

            this.entityData.set(DATA_FADE, Math.max(0.0F, 1.0F - (float) this.linger / LINGER));

            if (this.linger >= LINGER) this.discard();
            return;
        }

        float step = SPEED / STEPS;

        for (int index = 0; index < STEPS && this.travelled < RANGE; index++) {
            float move = Math.min(step, RANGE - this.travelled);

            this.travelled += move;

            this.setPos(this.position().add(this.heading.scale(move)));

            this.cut();
            this.carve();
        }

        this.entityData.set(DATA_LENGTH, this.travelled);
    }

    private void root() {
        LivingEntity owner = this.getStreamOwner();

        if (owner == null) return;

        owner.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, ROOTED, false, false, false));

        owner.setDeltaMovement(owner.getDeltaMovement().multiply(0.0D, 1.0D, 0.0D));
        owner.hurtMarked = true;
    }

    private void cut() {
        LivingEntity owner = this.getStreamOwner();

        if (owner == null) return;

        float damage = ConfigHolder.SERVER.bloodStreamDamage.get().floatValue() * this.power;

        AABB area = new AABB(this.tail(), this.position()).inflate(SPLASH + 1.0D);

        for (Entity entity : this.level().getEntities(this, area)) {
            if (entity == owner) continue;
            if (!(entity instanceof LivingEntity living)) continue;

            double reach = this.distance(entity.position().add(0.0D, entity.getBbHeight() * 0.5D, 0.0D)) - entity.getBbWidth() * 0.5D;

            if (reach > SPLASH) continue;

            Integer last = this.struck.get(entity.getUUID());

            if (last != null && this.tickCount - last < REHIT) continue;

            this.struck.put(entity.getUUID(), this.tickCount);

            float factor = reach <= CORE ? 1.0F
                    : Mth.lerp((float) ((reach - CORE) / (SPLASH - CORE)), SPLASH_NEAR, SPLASH_FAR);

            entity.hurt(JJKDamageSources.indirectJujutsuAttack(this, owner, JJKAbilities.SLICING_EXORCISM_STREAM.get()), damage * factor);

            BloodManipulationHandler.poison(this.blood, living);

            this.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                    SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.5F, 0.6F);
        }
    }

    private void carve() {
        int range = Mth.ceil(RADIUS + 1.0F);

        BlockPos centre = this.blockPosition();

        for (int x = -range; x <= range; x++) {
            for (int y = -range; y <= range; y++) {
                for (int z = -range; z <= range; z++) {
                    BlockPos pos = centre.offset(x, y, z);

                    Vec3 middle = new Vec3(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);

                    if (middle.distanceTo(this.position()) > RADIUS + 0.45D) continue;

                    BlockState state = this.level().getBlockState(pos);

                    if (state.isAir()) continue;
                    if (state.getDestroySpeed(this.level(), pos) < 0.0F) continue;

                    this.level().destroyBlock(pos, false);
                }
            }
        }
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag pCompound) {
        this.entityData.set(DATA_TIME, pCompound.getInt("time"));

        this.power = pCompound.getFloat("power");
        this.travelled = pCompound.getFloat("travelled");
        this.sustain = pCompound.getInt("sustain");
        this.linger = pCompound.getInt("linger");

        this.entityData.set(DATA_LENGTH, this.travelled);

        this.aim(new Vec3(pCompound.getDouble("heading_x"), pCompound.getDouble("heading_y"), pCompound.getDouble("heading_z")));

        this.origin = new Vec3(pCompound.getDouble("origin_x"), pCompound.getDouble("origin_y"), pCompound.getDouble("origin_z"));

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
        pCompound.putFloat("travelled", this.travelled);
        pCompound.putInt("sustain", this.sustain);
        pCompound.putInt("linger", this.linger);
        pCompound.putDouble("heading_x", this.heading.x);
        pCompound.putDouble("heading_y", this.heading.y);
        pCompound.putDouble("heading_z", this.heading.z);

        Vec3 start = this.tail();

        pCompound.putDouble("origin_x", start.x);
        pCompound.putDouble("origin_y", start.y);
        pCompound.putDouble("origin_z", start.z);
        pCompound.putString("blood", this.blood.name());
    }

    @Override
    protected @NotNull AABB makeBoundingBox() {
        if (this.origin == null) {
            return new AABB(this.getX() - SPLASH, this.getY() - SPLASH, this.getZ() - SPLASH,
                    this.getX() + SPLASH, this.getY() + SPLASH, this.getZ() + SPLASH);
        }
        return new AABB(this.origin, this.position()).inflate(SPLASH);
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
