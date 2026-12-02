package radon.jujutsu_kaisen.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.damage.JJKDamageSources;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.capability.data.ten_shadows.ITenShadowsData;
import radon.jujutsu_kaisen.capability.data.ten_shadows.TenShadowsDataHandler;
import radon.jujutsu_kaisen.entity.ten_shadows.MahoragaEntity;
import radon.jujutsu_kaisen.network.PacketHandler;
import radon.jujutsu_kaisen.network.packet.s2c.SyncSorcererDataS2CPacket;
import radon.jujutsu_kaisen.entity.base.DomainExpansionCenterEntity;
import radon.jujutsu_kaisen.entity.effect.SpikePatchEntity;
import radon.jujutsu_kaisen.entity.base.DomainExpansionEntity;

import java.util.ArrayList;
import java.util.List;

public class ThreefoldAfflictionEntity extends DomainExpansionCenterEntity {
    private static final double SPACING = 4.0D;
    private static final double JITTER = 0.3D;
    private static final double CLEARANCE = 3.5D;
    private static final double MIN_HOVER = 1.0D;
    private static final double MAX_HOVER = 2.0D;
    private static final double CEILING_GAP = 0.5D;
    private static final int LIMIT = 160;
    private static final int SYNC_INTERVAL = 5;
    private static final float SIMPLE_DOMAIN_WEAR = 25.0F;
    private static final double SHELTER_HEIGHT = 3.0D;
    private static final double FLOOR_INSET = 1.5D;

    private static final EntityDataAccessor<Float> DATA_FLOOR = SynchedEntityData.defineId(ThreefoldAfflictionEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_CENTER_X = SynchedEntityData.defineId(ThreefoldAfflictionEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_CENTER_Z = SynchedEntityData.defineId(ThreefoldAfflictionEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_FLOOR_RADIUS = SynchedEntityData.defineId(ThreefoldAfflictionEntity.class, EntityDataSerializers.FLOAT);

    private final List<Slot> slots = new ArrayList<>();
    private final List<Patch> patches = new ArrayList<>();

    private boolean planned;

    public ThreefoldAfflictionEntity(EntityType<?> pType, Level pLevel) {
        super(pType, pLevel);

        this.noPhysics = true;
    }

    public ThreefoldAfflictionEntity(DomainExpansionEntity domain) {
        super(JJKEntities.THREEFOLD_AFFLICTION.get(), domain.level());

        this.noPhysics = true;

        this.setDomain(domain);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();

        this.entityData.define(DATA_FLOOR, 0.0F);
        this.entityData.define(DATA_CENTER_X, 0.0F);
        this.entityData.define(DATA_CENTER_Z, 0.0F);
        this.entityData.define(DATA_FLOOR_RADIUS, 0.0F);
    }

    public float getFloor() {
        return this.entityData.get(DATA_FLOOR);
    }

    public float getCenterX() {
        return this.entityData.get(DATA_CENTER_X);
    }

    public float getCenterZ() {
        return this.entityData.get(DATA_CENTER_Z);
    }

    public float getFloorRadius() {
        return this.entityData.get(DATA_FLOOR_RADIUS);
    }

    private void updateFloor(ClosedDomainExpansionEntity domain) {
        AABB bounds = domain.getBounds();

        float radius = 0.0F;

        if (this.planned && bounds != null && !domain.isClashing()) {
            this.entityData.set(DATA_FLOOR, (float) Mth.floor(bounds.minY + (bounds.maxY - bounds.minY) * 0.5D));
            this.entityData.set(DATA_CENTER_X, (float) bounds.getCenter().x);
            this.entityData.set(DATA_CENTER_Z, (float) bounds.getCenter().z);

            radius = (float) ((bounds.maxX - bounds.minX) * 0.5D - FLOOR_INSET);
        }

        if (this.getFloorRadius() != radius) this.entityData.set(DATA_FLOOR_RADIUS, radius);
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level().isClientSide || this.isRemoved()) return;

        if (!(this.getDomain() instanceof ClosedDomainExpansionEntity domain)) return;

        if (this.tickCount % SYNC_INTERVAL == 0 && this.shatter(domain)) return;

        if (!this.planned) {
            if (!domain.isCompleted()) return;

            AABB bounds = domain.getBounds();

            if (bounds == null) return;

            this.planned = true;

            this.plan(domain, bounds);
            this.planSpikes(domain, bounds);
            this.sync(domain);
            this.syncSpikes(domain);
            return;
        }

        this.wearSimpleDomains(domain);

        if (this.tickCount % SYNC_INTERVAL == 0) {
            this.sync(domain);
            this.syncSpikes(domain);
            this.updateFloor(domain);
        }
    }

    private boolean shatter(ClosedDomainExpansionEntity domain) {
        AABB bounds = domain.getBounds();
        LivingEntity owner = domain.getOwner();

        if (bounds == null || owner == null) return false;

        for (MahoragaEntity mahoraga : this.level().getEntitiesOfClass(MahoragaEntity.class, bounds,
                entity -> entity.isAlive() && domain.isInsideBarrier(entity.blockPosition()))) {
            if (mahoraga.getOwner() == owner) continue;

            ITenShadowsData shadows = mahoraga.getCapability(TenShadowsDataHandler.INSTANCE).resolve().orElse(null);

            if (shadows == null || !shadows.isAdaptedTo(JJKAbilities.THREEFOLD_AFFLICTION.get())) continue;

            ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

            if (cap != null && cap.hasToggled(JJKAbilities.THREEFOLD_AFFLICTION.get())) {
                cap.toggle(JJKAbilities.THREEFOLD_AFFLICTION.get());

                if (owner instanceof ServerPlayer player) {
                    PacketHandler.sendToClient(new SyncSorcererDataS2CPacket(cap.serializeNBT()), player);
                }
            }

            if (!domain.isRemoved()) domain.discard();

            this.level().playSound(null, mahoraga.getX(), mahoraga.getY(), mahoraga.getZ(),
                    SoundEvents.GLASS_BREAK, SoundSource.MASTER, 3.0F, 0.5F);

            this.discard();
            return true;
        }
        return false;
    }

    private void planSpikes(ClosedDomainExpansionEntity domain, AABB bounds) {
        int ground = Mth.floor(bounds.minY + (bounds.maxY - bounds.minY) * 0.5D);

        double step = SpikePatchEntity.SIZE;

        for (double x = bounds.minX + step * 0.5D; x < bounds.maxX; x += step) {
            for (double z = bounds.minZ + step * 0.5D; z < bounds.maxZ; z += step) {
                if (!domain.isInsideBarrier(BlockPos.containing(x, ground, z))) continue;

                this.patches.add(new Patch(x, ground, z, this.random.nextInt()));
            }
        }
    }

    private void wearSimpleDomains(ClosedDomainExpansionEntity domain) {
        LivingEntity owner = domain.getOwner();

        if (owner == null || !domain.isCompleted() || domain.isClashing()) return;

        boolean sphere = JJKAbilities.hasToggled(owner, JJKAbilities.THREEFOLD_TRUE_SPHERE.get());
        boolean cage = JJKAbilities.hasToggled(owner, JJKAbilities.THREEFOLD_METAL_CAGE.get());

        if (!sphere && !cage) return;

        AABB bounds = domain.getBounds();

        if (bounds == null) return;

        for (SimpleDomainEntity simple : this.level().getEntitiesOfClass(SimpleDomainEntity.class, bounds)) {
            LivingEntity protectedOwner = simple.getOwner();

            if (protectedOwner == null || protectedOwner == owner) continue;
            if (!domain.isInsideBarrier(protectedOwner.blockPosition())) continue;

            simple.hurt(JJKDamageSources.indirectJujutsuAttack(domain, owner, JJKAbilities.THREEFOLD_AFFLICTION.get()), SIMPLE_DOMAIN_WEAR, false);
        }
    }

    private void syncSpikes(ClosedDomainExpansionEntity domain) {
        LivingEntity owner = domain.getOwner();

        boolean active = owner != null && !domain.isClashing()
                && JJKAbilities.hasToggled(owner, JJKAbilities.THREEFOLD_METAL_SPIKES.get());

        AABB bounds = domain.getBounds();

        List<SimpleDomainEntity> simples = active && bounds != null
                ? this.level().getEntitiesOfClass(SimpleDomainEntity.class, bounds.inflate(SimpleDomainEntity.MAX_RADIUS))
                : List.of();

        for (Patch patch : this.patches) {
            boolean show = active && !this.sheltered(simples, patch);

            boolean present = patch.entity != null && !patch.entity.isRemoved();

            if (show && !present) {
                SpikePatchEntity entity = new SpikePatchEntity(this.level(), patch.x, patch.y, patch.z, patch.seed);

                this.level().addFreshEntity(entity);

                patch.entity = entity;
            } else if (!show && present) {
                patch.entity.discard();
                patch.entity = null;
            }
        }
    }

    private boolean sheltered(List<SimpleDomainEntity> simples, Patch patch) {
        if (simples.isEmpty()) return false;

        double reach = SpikePatchEntity.SIZE * Math.sqrt(0.5D);

        for (SimpleDomainEntity simple : simples) {
            if (Math.abs(simple.getY() - patch.y) > SHELTER_HEIGHT) continue;

            double dx = simple.getX() - patch.x;
            double dz = simple.getZ() - patch.z;

            double limit = simple.getRadius() + reach;

            if (dx * dx + dz * dz < limit * limit) return true;
        }
        return false;
    }

    private void plan(ClosedDomainExpansionEntity domain, AABB bounds) {
        List<LivingEntity> occupants = this.level().getEntitiesOfClass(LivingEntity.class, bounds,
                entity -> domain.isInsideBarrier(entity.blockPosition()));

        int bottom = Mth.floor(bounds.minY);
        int top = Mth.ceil(bounds.maxY);

        int ground = Mth.floor(bounds.minY + (bounds.maxY - bounds.minY) * 0.5D);

        for (double gx = bounds.minX + SPACING * 0.5D; gx < bounds.maxX; gx += SPACING) {
            for (double gz = bounds.minZ + SPACING * 0.5D; gz < bounds.maxZ; gz += SPACING) {
                if (this.slots.size() >= LIMIT) return;

                double x = gx + (this.random.nextDouble() * 2.0D - 1.0D) * SPACING * JITTER;
                double z = gz + (this.random.nextDouble() * 2.0D - 1.0D) * SPACING * JITTER;

                if (this.crowded(occupants, x, z)) continue;

                int low = Integer.MAX_VALUE;
                int high = Integer.MIN_VALUE;

                for (int y = Math.max(bottom, ground); y <= top; y++) {
                    if (!domain.isInsideBarrier(BlockPos.containing(x, y, z))) continue;

                    low = Math.min(low, y);
                    high = Math.max(high, y);
                }

                if (low == Integer.MAX_VALUE) continue;

                double base = low + MIN_HOVER + this.random.nextDouble() * (MAX_HOVER - MIN_HOVER);

                if (base + BugGangliaEntity.HEIGHT > high + 1.0D - CEILING_GAP) continue;

                this.slots.add(new Slot(x, base, z, this.random.nextFloat() * 360.0F));
            }
        }
    }

    private void sync(ClosedDomainExpansionEntity domain) {
        DomainBarrierEntity barrier = domain.getDomainBarrier();

        boolean clashing = domain.isClashing() && barrier != null;

        for (Slot slot : this.slots) {
            boolean show = !clashing || barrier.getSectorOwner(BlockPos.containing(slot.x, slot.base, slot.z)) == domain;

            boolean present = slot.ganglia != null && !slot.ganglia.isRemoved();

            if (show && !present) {
                BugGangliaEntity ganglia = new BugGangliaEntity(domain);

                ganglia.moveTo(slot.x, slot.base - BugGangliaEntity.OFFSET, slot.z, slot.yaw, 0.0F);

                this.level().addFreshEntity(ganglia);

                slot.ganglia = ganglia;
            } else if (!show && present) {
                slot.ganglia.discard();
                slot.ganglia = null;
            }
        }
    }

    private void clear() {
        for (Slot slot : this.slots) {
            if (slot.ganglia != null && !slot.ganglia.isRemoved()) slot.ganglia.discard();

            slot.ganglia = null;
        }

        for (Patch patch : this.patches) {
            if (patch.entity != null && !patch.entity.isRemoved()) patch.entity.discard();

            patch.entity = null;
        }
    }

    @Override
    public void remove(@NotNull RemovalReason pReason) {
        super.remove(pReason);

        if (!this.level().isClientSide) this.clear();
    }

    private boolean crowded(List<LivingEntity> occupants, double x, double z) {
        for (LivingEntity occupant : occupants) {
            double dx = occupant.getX() - x;
            double dz = occupant.getZ() - z;

            double reach = CLEARANCE + occupant.getBbWidth() * 0.5D;

            if (dx * dx + dz * dz < reach * reach) return true;
        }
        return false;
    }

    private static class Patch {
        private final double x;
        private final double y;
        private final double z;
        private final int seed;

        @Nullable
        private SpikePatchEntity entity;

        private Patch(double x, double y, double z, int seed) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.seed = seed;
        }
    }

    private static class Slot {
        private final double x;
        private final double base;
        private final double z;
        private final float yaw;

        @Nullable
        private BugGangliaEntity ganglia;

        private Slot(double x, double base, double z, float yaw) {
            this.x = x;
            this.base = base;
            this.z = z;
            this.yaw = yaw;
        }
    }
}
