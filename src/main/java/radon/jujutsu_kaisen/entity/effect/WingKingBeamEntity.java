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

public class WingKingBeamEntity extends Entity {
    public static final float RADIUS = 0.6F;
    public static final int DURATION = 70;

    public static final int TRAIL = 80;

    public static final double SEEK = 28.0D;
    private static final double STEEP = 4.0D;
    private static final double SPREAD = -0.25D;

    private static final int LAUNCH = 8;
    private static final int CURVE = 26;

    private static final float BURST_SPEED = 0.42F;
    private static final float SPEED = 0.95F;

    private static final double SWING = 0.18D;
    private static final double TURN = 0.25D;
    private static final double AGILITY = 8.0D;
    private static final double LEASH = 56.0D;
    private static final double EARLY = 10.0D;
    private static final float HIT = 0.9F;

    private static final EntityDataAccessor<Integer> DATA_OWNER = SynchedEntityData.defineId(WingKingBeamEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TIME = SynchedEntityData.defineId(WingKingBeamEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SLOT = SynchedEntityData.defineId(WingKingBeamEntity.class, EntityDataSerializers.INT);

    private final java.util.ArrayDeque<Vec3> trail = new java.util.ArrayDeque<>();
    private final java.util.ArrayDeque<Vec3> roots = new java.util.ArrayDeque<>();

    private float power = 1.0F;
    private Vec3 heading = new Vec3(0.0D, 0.0D, 1.0D);
    private Vec3 forward = new Vec3(0.0D, 0.0D, 1.0D);
    private int target = -1;
    private BloodType blood = BloodType.SORCERER;

    public WingKingBeamEntity(EntityType<?> pType, Level pLevel) {
        super(pType, pLevel);

        this.noPhysics = true;
    }

    public WingKingBeamEntity(LivingEntity owner, float power, int slot, Vec3 origin, Vec3 launch, Vec3 forward, @Nullable LivingEntity target) {
        super(JJKEntities.WING_KING_BEAM.get(), owner.level());

        this.noPhysics = true;
        this.power = power;
        this.heading = launch.normalize();
        this.forward = forward.normalize();
        this.blood = BloodManipulationHandler.type(owner);

        if (target != null) this.target = target.getId();

        this.entityData.set(DATA_OWNER, owner.getId());
        this.entityData.set(DATA_SLOT, slot);

        this.setPos(origin.x, origin.y, origin.z);
    }

    public static Vec3 centre(LivingEntity entity) {
        return entity.position().add(0.0D, entity.getBbHeight() * 0.5D, 0.0D);
    }

    public static boolean targetable(LivingEntity owner, LivingEntity candidate, Vec3 forward) {
        if (candidate == owner) return false;
        if (candidate.isRemoved() || candidate.isDeadOrDying()) return false;
        if (candidate.isSpectator()) return false;

        Vec3 toward = centre(candidate).subtract(owner.getEyePosition());

        if (toward.lengthSqr() < 1.0E-4D) return false;

        Vec3 facing = new Vec3(forward.x, 0.0D, forward.z);
        Vec3 bearing = new Vec3(toward.x, 0.0D, toward.z);

        if (facing.lengthSqr() > 1.0E-4D && bearing.lengthSqr() > STEEP
                && bearing.normalize().dot(facing.normalize()) <= SPREAD) return false;

        return owner.hasLineOfSight(candidate);
    }

    public static double score(LivingEntity owner, LivingEntity candidate, Vec3 forward) {
        Vec3 toward = centre(candidate).subtract(owner.getEyePosition());

        double distance = toward.length();

        return Math.max(0.0D, toward.normalize().dot(forward)) * 2.0D - distance / SEEK;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_OWNER, -1);
        this.entityData.define(DATA_TIME, 0);
        this.entityData.define(DATA_SLOT, 0);
    }

    public int getSlot() {
        return this.entityData.get(DATA_SLOT);
    }

    public int getTime() {
        return this.entityData.get(DATA_TIME);
    }

    public @Nullable LivingEntity getBeamOwner() {
        int identifier = this.entityData.get(DATA_OWNER);

        if (identifier == -1) return null;

        return this.level().getEntity(identifier) instanceof LivingEntity living ? living : null;
    }

    private @Nullable LivingEntity getTarget() {
        if (this.target == -1) return null;

        return this.level().getEntity(this.target) instanceof LivingEntity living ? living : null;
    }

    public java.util.List<Vec3> getTrail() {
        return new java.util.ArrayList<>(this.trail);
    }

    public java.util.List<Vec3> getRoots() {
        return new java.util.ArrayList<>(this.roots);
    }

    @Override
    public void tick() {
        super.tick();

        LivingEntity holder = this.getBeamOwner();

        this.trail.addFirst(this.position());
        this.roots.addFirst(holder == null ? this.position()
                : radon.jujutsu_kaisen.ability.blood_manipulation.WingKing.anchor(holder, this.getSlot(), 1.0F));

        while (this.trail.size() > TRAIL) this.trail.removeLast();
        while (this.roots.size() > TRAIL) this.roots.removeLast();

        if (this.level().isClientSide) return;

        int time = this.getTime();

        this.entityData.set(DATA_TIME, time + 1);

        if (time >= DURATION) {
            this.discard();
            return;
        }

        LivingEntity owner = this.getBeamOwner();

        float speed;

        if (time < LAUNCH) {
            speed = BURST_SPEED;
        } else if (time < CURVE) {
            LivingEntity near = this.getTarget();

            if (near != null && near.distanceToSqr(this) < EARLY * EARLY) {
                this.home(owner);
            } else {
                this.steer(this.forward, SWING);
            }

            speed = BURST_SPEED + (SPEED - BURST_SPEED) * ((float) (time - LAUNCH) / (CURVE - LAUNCH));
        } else {
            this.home(owner);

            speed = SPEED;
        }

        Vec3 before = this.position();

        this.setPos(before.add(this.heading.scale(speed)));

        this.setYRot((float) (Math.atan2(-this.heading.x, this.heading.z) * (180.0D / Math.PI)));
        this.setXRot((float) (-Math.asin(this.heading.y) * (180.0D / Math.PI)));

        this.strike(owner, before, this.position());
    }

    private void steer(Vec3 toward, double rate) {
        if (toward.lengthSqr() < 1.0E-4D) return;

        Vec3 wanted = toward.normalize();

        this.heading = this.heading.add(wanted.subtract(this.heading).scale(rate)).normalize();
    }

    private boolean chasing(@Nullable LivingEntity candidate) {
        if (candidate == null) return false;
        if (candidate.isRemoved() || candidate.isDeadOrDying()) return false;
        if (candidate.isSpectator()) return false;

        return candidate.distanceToSqr(this) <= LEASH * LEASH;
    }

    private Vec3 lead(LivingEntity target) {
        Vec3 aim = centre(target);

        Vec3 drift = new Vec3(target.getX() - target.xo, target.getY() - target.yo, target.getZ() - target.zo);

        double ticks = Math.min(10.0D, aim.distanceTo(this.position()) / SPEED);

        return aim.add(drift.scale(ticks));
    }

    private void home(@Nullable LivingEntity owner) {
        if (owner == null) return;

        LivingEntity locked = this.getTarget();

        if (!this.chasing(locked)) locked = this.reacquire(owner);

        if (locked == null) {
            this.steer(this.forward, SWING);
            return;
        }

        this.target = locked.getId();

        Vec3 toward = this.lead(locked).subtract(this.position());

        double rate = Math.min(1.0D, TURN * (1.0D + AGILITY / Math.max(2.0D, toward.length())));

        this.steer(toward, rate);
    }

    private @Nullable LivingEntity reacquire(LivingEntity owner) {
        this.target = -1;

        AABB area = owner.getBoundingBox().inflate(SEEK);

        LivingEntity best = null;
        double highest = -Double.MAX_VALUE;

        for (LivingEntity candidate : this.level().getEntitiesOfClass(LivingEntity.class, area)) {
            if (!targetable(owner, candidate, this.forward)) continue;

            double rating = score(owner, candidate, this.forward);

            if (rating <= highest) continue;

            highest = rating;
            best = candidate;
        }
        return best;
    }

    private void strike(@Nullable LivingEntity owner, Vec3 from, Vec3 to) {
        if (owner == null) return;

        float damage = ConfigHolder.SERVER.bloodWingKingDamage.get().floatValue() * this.power;

        AABB area = new AABB(from, to).inflate(HIT + 1.0D);

        for (Entity entity : this.level().getEntities(this, area)) {
            if (entity == owner) continue;
            if (!(entity instanceof LivingEntity living)) continue;

            AABB box = entity.getBoundingBox().inflate(HIT);

            if (!box.contains(to) && box.clip(from, to).isEmpty()) continue;

            entity.hurt(JJKDamageSources.indirectJujutsuAttack(this, owner, JJKAbilities.WING_KING.get()), damage);

            BloodManipulationHandler.poison(this.blood, living);

            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.6F, 0.7F);

            this.discard();
            return;
        }
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag pCompound) {
        this.entityData.set(DATA_TIME, pCompound.getInt("time"));

        this.power = pCompound.getFloat("power");
        this.target = pCompound.getInt("target");

        this.heading = new Vec3(pCompound.getDouble("heading_x"), pCompound.getDouble("heading_y"), pCompound.getDouble("heading_z"));
        this.forward = new Vec3(pCompound.getDouble("forward_x"), pCompound.getDouble("forward_y"), pCompound.getDouble("forward_z"));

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
        pCompound.putInt("target", this.target);
        pCompound.putDouble("heading_x", this.heading.x);
        pCompound.putDouble("heading_y", this.heading.y);
        pCompound.putDouble("heading_z", this.heading.z);
        pCompound.putDouble("forward_x", this.forward.x);
        pCompound.putDouble("forward_y", this.forward.y);
        pCompound.putDouble("forward_z", this.forward.z);
        pCompound.putString("blood", this.blood.name());
    }

    @Override
    protected @NotNull AABB makeBoundingBox() {
        return new AABB(this.getX() - RADIUS, this.getY() - RADIUS, this.getZ() - RADIUS,
                this.getX() + RADIUS, this.getY() + RADIUS, this.getZ() + RADIUS);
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
