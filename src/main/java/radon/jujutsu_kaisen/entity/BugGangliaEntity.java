package radon.jujutsu_kaisen.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;
import radon.jujutsu_kaisen.entity.base.DomainExpansionCenterEntity;
import radon.jujutsu_kaisen.entity.base.DomainExpansionEntity;

public class BugGangliaEntity extends DomainExpansionCenterEntity {
    public static final double HEIGHT = 4.0D;

    private static final double MODEL_BOTTOM = 3.5D / 16.0D;
    private static final double MODEL_TOP = 38.75D / 16.0D;

    public static final float SCALE = (float) (HEIGHT / (MODEL_TOP - MODEL_BOTTOM));
    public static final double OFFSET = MODEL_BOTTOM * SCALE;

    private static final double CULLING = 2.0D;
    private static final double RENDER_DISTANCE = 128.0D;

    public BugGangliaEntity(EntityType<?> pType, Level pLevel) {
        super(pType, pLevel);

        this.noPhysics = true;
    }

    public BugGangliaEntity(DomainExpansionEntity domain) {
        super(JJKEntities.BUG_GANGLIA.get(), domain.level());

        this.noPhysics = true;

        this.setDomain(domain);
    }

    @Override
    public void tick() {
        if (this.level().isClientSide) return;

        DomainExpansionEntity domain = this.getDomain();

        if (domain == null || domain.isRemoved() || !domain.isAlive()) this.discard();
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double pDistance) {
        return pDistance < RENDER_DISTANCE * RENDER_DISTANCE;
    }

    @Override
    public @NotNull AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(CULLING, HEIGHT, CULLING);
    }
}
