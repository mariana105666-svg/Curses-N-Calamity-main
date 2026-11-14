package radon.jujutsu_kaisen.entity.effect;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.block.fluid.JJKFluids;
import radon.jujutsu_kaisen.blood.BloodType;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.entity.JJKEntities;

public class ConvergenceOrbEntity extends Entity {
    public static final float SIZE = 0.06F;

    private static final EntityDataAccessor<Integer> DATA_OWNER = SynchedEntityData.defineId(ConvergenceOrbEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SLOT = SynchedEntityData.defineId(ConvergenceOrbEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TIME = SynchedEntityData.defineId(ConvergenceOrbEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DATA_BLOOD = SynchedEntityData.defineId(ConvergenceOrbEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_RIDE = SynchedEntityData.defineId(ConvergenceOrbEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_RANK = SynchedEntityData.defineId(ConvergenceOrbEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TOTAL = SynchedEntityData.defineId(ConvergenceOrbEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_ANCHORED = SynchedEntityData.defineId(ConvergenceOrbEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_LAUNCHED = SynchedEntityData.defineId(ConvergenceOrbEntity.class, EntityDataSerializers.BOOLEAN);

    private static final double ORBIT = 1.45D;
    private static final double HOVER = 0.45D;
    private static final double FOLLOW = 0.55D;
    private static final double CATCHUP = 0.4D;
    private static final float SPIN = 0.06F;
    private static final double SCATTER = 0.75D;
    private static final double LAUNCH_SPEED = 1.35D;

    private Vec3 destination;

    public ConvergenceOrbEntity(EntityType<?> pType, Level pLevel) {
        super(pType, pLevel);

        this.noPhysics = true;
    }

    public ConvergenceOrbEntity(LivingEntity owner, int slot, BloodType blood) {
        super(JJKEntities.CONVERGENCE_ORB.get(), owner.level());

        this.noPhysics = true;

        this.entityData.set(DATA_OWNER, owner.getId());
        this.entityData.set(DATA_SLOT, slot);
        this.entityData.set(DATA_BLOOD, blood.name());

        Vec3 anchor = anchor(owner, 0, 1, 0.0F);

        this.setPos(anchor.x, anchor.y, anchor.z);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_OWNER, -1);
        this.entityData.define(DATA_SLOT, 0);
        this.entityData.define(DATA_TIME, 0);
        this.entityData.define(DATA_BLOOD, BloodType.SORCERER.name());
        this.entityData.define(DATA_RIDE, -1);
        this.entityData.define(DATA_RANK, 0);
        this.entityData.define(DATA_TOTAL, 1);
        this.entityData.define(DATA_ANCHORED, false);
        this.entityData.define(DATA_LAUNCHED, false);
    }

    public int getTime() {
        return this.entityData.get(DATA_TIME);
    }

    public void ride(Entity carrier) {
        this.entityData.set(DATA_RIDE, carrier.getId());
        this.entityData.set(DATA_ANCHORED, false);
    }

    public boolean isCarried() {
        return this.entityData.get(DATA_RIDE) != -1 || this.entityData.get(DATA_ANCHORED) || this.isLaunched();
    }

    public boolean isLaunched() {
        return this.entityData.get(DATA_LAUNCHED);
    }

    public void hold() {
        this.destination = null;

        this.entityData.set(DATA_RIDE, -1);
        this.entityData.set(DATA_LAUNCHED, false);
        this.entityData.set(DATA_ANCHORED, true);
    }

    public void release() {
        this.destination = null;

        this.entityData.set(DATA_RIDE, -1);
        this.entityData.set(DATA_LAUNCHED, false);
        this.entityData.set(DATA_ANCHORED, false);
    }

    public void launch(Vec3 target) {
        this.destination = target;

        this.entityData.set(DATA_RIDE, -1);
        this.entityData.set(DATA_ANCHORED, false);
        this.entityData.set(DATA_LAUNCHED, true);
    }

    public int getSlot() {
        return this.entityData.get(DATA_SLOT);
    }

    public int getRank() {
        return this.entityData.get(DATA_RANK);
    }

    public int getTotal() {
        return this.entityData.get(DATA_TOTAL);
    }

    public boolean isAnchored() {
        return this.entityData.get(DATA_ANCHORED);
    }

    public BloodType getBlood() {
        try {
            return BloodType.valueOf(this.entityData.get(DATA_BLOOD));
        } catch (IllegalArgumentException ignored) {
            return BloodType.SORCERER;
        }
    }

    public @Nullable LivingEntity getOrbOwner() {
        int identifier = this.entityData.get(DATA_OWNER);

        if (identifier == -1) return null;

        return this.level().getEntity(identifier) instanceof LivingEntity living ? living : null;
    }

    public static Vec3 anchor(LivingEntity owner, int rank, int total, float spin) {
        int slots = Math.max(1, total);

        double angle = spin + rank * (Math.PI * 2.0D / slots);

        return new Vec3(owner.getX() + Math.cos(angle) * ORBIT,
                owner.getY() + owner.getBbHeight() + HOVER,
                owner.getZ() + Math.sin(angle) * ORBIT);
    }

    public static float spin(double time) {
        return (float) ((time % 36000.0D) * SPIN);
    }

    public static double orbit() {
        return ORBIT;
    }

    public static double hover() {
        return HOVER;
    }

    private void rank(LivingEntity owner) {
        java.util.List<ConvergenceOrbEntity> siblings = radon.jujutsu_kaisen.blood.ConvergenceHandler.following(owner);

        siblings.sort(java.util.Comparator.comparingInt(ConvergenceOrbEntity::getSlot));

        int rank = 0;

        for (int index = 0; index < siblings.size(); index++) {
            if (siblings.get(index) != this) continue;

            rank = index;
            break;
        }

        this.entityData.set(DATA_RANK, rank);
        this.entityData.set(DATA_TOTAL, Math.max(1, siblings.size()));
    }

    private Vec3 scatter() {
        int slots = Math.max(1, this.getTotal());

        double angle = this.getRank() * (Math.PI * 2.0D / slots);

        return new Vec3(Math.cos(angle) * SCATTER, (this.getRank() % 2 == 0 ? 1.0D : -1.0D) * SCATTER * 0.6D,
                Math.sin(angle) * SCATTER);
    }

    private boolean isDoused() {
        FluidState fluid = this.level().getFluidState(this.blockPosition());

        if (fluid.is(FluidTags.WATER)) return true;
        if (fluid.getType() == JJKFluids.FAKE_WATER_SOURCE.get() || fluid.getType() == JJKFluids.FAKE_WATER_FLOWING.get()) return true;

        return this.level().isRainingAt(BlockPos.containing(this.getX(), this.getY(), this.getZ()));
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level().isClientSide) return;

        int time = this.getTime();

        this.entityData.set(DATA_TIME, time + 1);

        LivingEntity owner = this.getOrbOwner();

        if (owner == null || owner.isRemoved() || owner.isDeadOrDying()) {
            this.burst();
            return;
        }

        if (this.isDoused()) {
            this.burst();
            return;
        }

        if (this.isLaunched()) {
            this.travel();
            return;
        }

        if (this.entityData.get(DATA_ANCHORED)) return;

        int ride = this.entityData.get(DATA_RIDE);

        if (ride != -1) {
            Entity carrier = this.level().getEntity(ride);

            if (carrier == null || carrier.isRemoved()) {
                this.entityData.set(DATA_RIDE, -1);
                this.entityData.set(DATA_ANCHORED, true);

                this.setPos(this.position().add(this.scatter()));
                return;
            }

            this.setPos(carrier.getX(), carrier.getY(), carrier.getZ());
            return;
        }

        this.rank(owner);

        Vec3 anchor = anchor(owner, this.getRank(), this.getTotal(), spin(this.level().getGameTime()));

        Vec3 heading = anchor.subtract(this.position());

        double distance = heading.length();

        if (distance > 0.05D) {
            double step = Math.min(distance, Math.max(FOLLOW, distance * CATCHUP));

            this.setPos(this.position().add(heading.scale(step / distance)));
        }
    }

    private void travel() {
        if (this.destination == null) {
            this.entityData.set(DATA_LAUNCHED, false);
            this.entityData.set(DATA_ANCHORED, true);
            return;
        }

        Vec3 heading = this.destination.subtract(this.position());

        double distance = heading.length();

        if (distance <= LAUNCH_SPEED) {
            this.setPos(this.destination.x, this.destination.y, this.destination.z);

            this.destination = null;

            this.entityData.set(DATA_LAUNCHED, false);
            this.entityData.set(DATA_ANCHORED, true);
            return;
        }

        this.setPos(this.position().add(heading.scale(LAUNCH_SPEED / distance)));
    }

    public void burst() {
        if (this.level().isClientSide) {
            this.discard();
            return;
        }

        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.FALLING_DRIPSTONE_LAVA, this.getX(), this.getY(), this.getZ(),
                    18, 0.25D, 0.25D, 0.25D, 0.0D);
        }

        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.HONEY_BLOCK_BREAK, SoundSource.PLAYERS, 0.5F, 0.7F);

        this.discard();
    }

    @Override
    public void remove(@NotNull RemovalReason pReason) {
        if (!this.level().isClientSide) {
            LivingEntity owner = this.getOrbOwner();

            if (owner != null) owner.getCapability(SorcererDataHandler.INSTANCE).ifPresent(cap -> cap.removeSummon(this));
        }
        super.remove(pReason);
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag pCompound) {
        this.entityData.set(DATA_TIME, pCompound.getInt("time"));
        this.entityData.set(DATA_SLOT, pCompound.getInt("slot"));

        if (pCompound.contains("blood")) this.entityData.set(DATA_BLOOD, pCompound.getString("blood"));

        this.entityData.set(DATA_ANCHORED, pCompound.getBoolean("anchored"));
        this.entityData.set(DATA_LAUNCHED, pCompound.getBoolean("launched"));

        if (pCompound.contains("destination_x")) {
            this.destination = new Vec3(pCompound.getDouble("destination_x"),
                    pCompound.getDouble("destination_y"), pCompound.getDouble("destination_z"));
        }
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag pCompound) {
        pCompound.putInt("time", this.getTime());
        pCompound.putInt("slot", this.entityData.get(DATA_SLOT));
        pCompound.putString("blood", this.entityData.get(DATA_BLOOD));
        pCompound.putBoolean("anchored", this.entityData.get(DATA_ANCHORED));
        pCompound.putBoolean("launched", this.isLaunched());

        if (this.destination != null) {
            pCompound.putDouble("destination_x", this.destination.x);
            pCompound.putDouble("destination_y", this.destination.y);
            pCompound.putDouble("destination_z", this.destination.z);
        }
    }

    @Override
    protected @NotNull AABB makeBoundingBox() {
        return new AABB(this.getX() - SIZE, this.getY() - SIZE, this.getZ() - SIZE,
                this.getX() + SIZE, this.getY() + SIZE, this.getZ() + SIZE);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double pDistance) {
        return pDistance < 4096.0D;
    }

    @Override
    public @NotNull Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
