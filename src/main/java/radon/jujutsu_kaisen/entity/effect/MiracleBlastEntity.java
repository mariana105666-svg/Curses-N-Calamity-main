package radon.jujutsu_kaisen.entity.effect;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import radon.jujutsu_kaisen.entity.JJKEntities;
import radon.jujutsu_kaisen.entity.projectile.base.JujutsuProjectile;

public class MiracleBlastEntity extends JujutsuProjectile {
    public static final int DURATION = 30;
    public static final float RADIUS = 14.0F;

    public MiracleBlastEntity(EntityType<? extends Projectile> pType, Level pLevel) {
        super(pType, pLevel);

        this.noCulling = true;
        this.noPhysics = true;
    }

    public MiracleBlastEntity(LivingEntity owner, Vec3 pos) {
        this(JJKEntities.MIRACLE_BLAST.get(), owner.level());

        this.setOwner(owner);
        this.setPos(pos);
    }

    public float getProgress(float partialTick) {
        return Math.min(1.0F, (this.tickCount + partialTick) / DURATION);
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

    @Override
    public void tick() {
        this.baseTick();

        if (!this.level().isClientSide && this.tickCount >= DURATION) {
            this.discard();
        }
    }
}
