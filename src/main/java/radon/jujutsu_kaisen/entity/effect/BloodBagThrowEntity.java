package radon.jujutsu_kaisen.entity.effect;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.blood.BloodType;
import radon.jujutsu_kaisen.entity.JJKEntities;
import radon.jujutsu_kaisen.item.JJKItems;

public class BloodBagThrowEntity extends Entity {
    private static final double GRAVITY = 0.045D;
    private static final double DRAG = 0.99D;

    private static final float PROXIMITY = 1.6F;
    private static final int LIFETIME = 100;

    private static final float RED = 0.62F;
    private static final float GREEN = 0.05F;
    private static final float BLUE = 0.09F;

    private static final EntityDataAccessor<Integer> DATA_OWNER = SynchedEntityData.defineId(BloodBagThrowEntity.class, EntityDataSerializers.INT);

    private BloodType blood = BloodType.SORCERER;

    public BloodBagThrowEntity(EntityType<?> pType, Level pLevel) {
        super(pType, pLevel);

        this.noPhysics = true;
    }

    public BloodBagThrowEntity(LivingEntity owner, BloodType blood, Vec3 velocity) {
        super(JJKEntities.BLOOD_BAG_THROW.get(), owner.level());

        this.noPhysics = true;
        this.blood = blood;

        this.entityData.set(DATA_OWNER, owner.getId());

        Vec3 eye = owner.getEyePosition();

        this.setPos(eye.x, eye.y - 0.15D, eye.z);
        this.setDeltaMovement(velocity);

        float yaw = (float) (Math.atan2(-velocity.x, velocity.z) * (180.0D / Math.PI));

        this.setYRot(yaw);
        this.yRotO = yaw;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_OWNER, -1);
    }

    public @Nullable LivingEntity getThrowOwner() {
        int identifier = this.entityData.get(DATA_OWNER);

        if (identifier == -1) return null;

        return this.level().getEntity(identifier) instanceof LivingEntity living ? living : null;
    }

    @Override
    public void tick() {
        super.tick();

        Vec3 from = this.position();
        Vec3 motion = this.getDeltaMovement();
        Vec3 to = from.add(motion);

        if (!this.level().isClientSide) {
            BlockHitResult hit = this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));

            if (hit.getType() != HitResult.Type.MISS) {
                this.setPos(hit.getLocation());
                this.splash();
                return;
            }
        }

        this.setPos(to);
        this.setDeltaMovement(motion.x * DRAG, motion.y * DRAG - GRAVITY, motion.z * DRAG);

        if (this.level().isClientSide) return;

        LivingEntity prey = this.scan();

        if (prey != null) {
            this.burst(prey);
            return;
        }

        if (this.tickCount >= LIFETIME) this.splash();
    }

    private @Nullable LivingEntity scan() {
        LivingEntity owner = this.getThrowOwner();

        AABB area = this.getBoundingBox().inflate(PROXIMITY);

        LivingEntity nearest = null;

        double best = Double.MAX_VALUE;

        for (Entity entity : this.level().getEntities(this, area)) {
            if (entity == owner) continue;
            if (!(entity instanceof LivingEntity living)) continue;
            if (living.isDeadOrDying() || living.isSpectator()) continue;

            double distance = living.distanceToSqr(this.position());

            if (distance >= best) continue;

            best = distance;
            nearest = living;
        }

        return nearest;
    }

    private void burst(LivingEntity prey) {
        this.splatter();

        LivingEntity owner = this.getThrowOwner();

        if (owner != null && !JJKAbilities.hasToggled(prey, JJKAbilities.INFINITY.get())) {
            Vec3 centre = new Vec3(prey.getX(), prey.getY() + prey.getBbHeight() * 0.5D, prey.getZ());

            Vec3 heading = centre.subtract(this.position());

            if (heading.lengthSqr() < 1.0E-4D) heading = this.getDeltaMovement();
            if (heading.lengthSqr() < 1.0E-4D) heading = new Vec3(0.0D, 0.0D, 1.0D);

            CrimsonBindingEntity binding = new CrimsonBindingEntity(owner, this.position(), heading, this.blood);

            this.level().addFreshEntity(binding);

            binding.erupt(prey);
        }

        this.discard();
    }

    private void splash() {
        this.splatter();
        this.discard();
    }

    private void splatter() {
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(JJKItems.BLOOD_BAG.get())),
                    this.getX(), this.getY(), this.getZ(), 14, 0.15D, 0.15D, 0.15D, 0.12D);
            level.sendParticles(new DustParticleOptions(new Vector3f(RED, GREEN, BLUE), 1.8F),
                    this.getX(), this.getY(), this.getZ(), 45, 0.45D, 0.45D, 0.45D, 0.0D);
            level.sendParticles(new DustParticleOptions(new Vector3f(RED * 0.6F, 0.02F, 0.03F), 1.1F),
                    this.getX(), this.getY(), this.getZ(), 30, 0.7D, 0.7D, 0.7D, 0.0D);
        }

        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.HONEY_BLOCK_BREAK, SoundSource.PLAYERS, 1.0F, 0.7F);
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag pCompound) {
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
        pCompound.putString("blood", this.blood.name());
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
