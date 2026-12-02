package radon.jujutsu_kaisen.entity.effect;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.client.particle.CursedEnergyParticle;
import radon.jujutsu_kaisen.damage.JJKDamageSources;
import radon.jujutsu_kaisen.entity.JJKEntities;
import radon.jujutsu_kaisen.entity.UltimatePuppetEntity;
import radon.jujutsu_kaisen.entity.projectile.base.JujutsuProjectile;

import java.util.ArrayList;
import java.util.List;

public class PigeonViolaShotEntity extends JujutsuProjectile {
    public static final Vector3f[] COLORS = {
            new Vector3f(1.0F, 0.2F, 0.75F),
            new Vector3f(0.7F, 0.45F, 1.0F),
            new Vector3f(0.3F, 1.0F, 0.4F),
            new Vector3f(0.4F, 0.85F, 1.0F),
            new Vector3f(1.0F, 0.95F, 0.3F)
    };

    private static final int TRAIL = 22;
    private static final double SPEED = 1.6D;
    private static final int MIN_DURATION = 20;
    private static final int MAX_DURATION = 80;
    private static final float DAMAGE = 55.0F / 5.0F * UltimatePuppetEntity.SPECIAL_GRADE_POWER;

    private static final EntityDataAccessor<Integer> DATA_COLOR = SynchedEntityData.defineId(PigeonViolaShotEntity.class, EntityDataSerializers.INT);

    private final List<Vec3> trail = new ArrayList<>();

    private Vec3 start = Vec3.ZERO;
    private Vec3 bend = Vec3.ZERO;
    private Vec3 around = Vec3.ZERO;
    private Vec3 destination = Vec3.ZERO;

    private int targetId = -1;
    private int puppetId = -1;
    private int duration = MIN_DURATION;
    private int age;
    private boolean landed;

    public PigeonViolaShotEntity(EntityType<? extends Projectile> pType, Level pLevel) {
        super(pType, pLevel);

        this.noCulling = true;
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public PigeonViolaShotEntity(LivingEntity owner, UltimatePuppetEntity puppet, int color, Vec3 start, Vec3 bend, Vec3 around,
                                 @Nullable LivingEntity target, Vec3 fallback) {
        this(JJKEntities.PIGEON_VIOLA.get(), owner.level());

        this.setOwner(owner);
        this.entityData.set(DATA_COLOR, color);

        this.start = start;
        this.bend = bend;
        this.around = around;
        this.destination = target != null ? target.getBoundingBox().getCenter() : fallback;
        this.targetId = target != null ? target.getId() : -1;
        this.puppetId = puppet.getId();

        double length = start.distanceTo(bend) + bend.distanceTo(around) + around.distanceTo(this.destination);

        this.duration = (int) Math.max(MIN_DURATION, Math.min(MAX_DURATION, Math.round(length / SPEED)));

        this.setPos(start);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();

        this.entityData.define(DATA_COLOR, 0);
    }

    public Vector3f getColor() {
        int index = this.entityData.get(DATA_COLOR);

        return COLORS[Math.floorMod(index, COLORS.length)];
    }

    public List<Vec3> getTrail() {
        return this.trail;
    }

    private static Vec3 bezier(Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, double t) {
        double u = 1.0D - t;

        return p0.scale(u * u * u)
                .add(p1.scale(3.0D * u * u * t))
                .add(p2.scale(3.0D * u * t * t))
                .add(p3.scale(t * t * t));
    }

    @Nullable
    private LivingEntity target() {
        if (this.targetId < 0) return null;

        Entity entity = this.level().getEntity(this.targetId);

        return entity instanceof LivingEntity living && living.isAlive() ? living : null;
    }

    @Override
    public void tick() {
        this.baseTick();

        if (this.level().isClientSide) {
            this.trail.add(this.position());

            while (this.trail.size() > TRAIL) {
                this.trail.remove(0);
            }
            return;
        }

        this.age++;

        LivingEntity target = this.target();

        if (target != null) {
            this.destination = target.getBoundingBox().getCenter();
        }

        double t = Math.min(1.0D, (double) this.age / this.duration);

        this.setPos(bezier(this.start, this.bend, this.around, this.destination, t));

        if (t >= 1.0D) {
            this.land(target);
        }
    }

    private void land(@Nullable LivingEntity target) {
        if (this.landed) return;

        this.landed = true;

        if (this.level() instanceof ServerLevel level) {
            Vec3 point = this.position();

            if (target != null) {
                LivingEntity owner = this.getOwner() instanceof LivingEntity living ? living : null;

                target.invulnerableTime = 0;
                target.hurt(JJKDamageSources.indirectJujutsuAttack(this, owner, JJKAbilities.PIGEON_VIOLA.get()), DAMAGE);
            }

            for (int i = 0; i < 24; i++) {
                level.sendParticles(new CursedEnergyParticle.CursedEnergyParticleOptions(this.getColor(), 0.6F + this.random.nextFloat(), 1.0F, 10),
                        point.x + (this.random.nextDouble() - 0.5D) * 2.0D,
                        point.y + (this.random.nextDouble() - 0.5D) * 2.0D,
                        point.z + (this.random.nextDouble() - 0.5D) * 2.0D,
                        0, 0.0D, 0.0D, 0.0D, 0.0D);
            }

            level.playSound(null, point.x, point.y, point.z, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.HOSTILE, 2.0F, 0.8F + this.random.nextFloat() * 0.4F);

            if (level.getEntity(this.puppetId) instanceof UltimatePuppetEntity puppet) {
                puppet.violaLanded();
            }
        }
        this.discard();
    }

    @Override
    public @NotNull Vec3 getDeltaMovement() {
        return Vec3.ZERO;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public void push(@NotNull Entity pEntity) {

    }

    @Override
    public boolean canDeflect() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double pDistance) {
        return pDistance < 256.0D * 256.0D;
    }
}
