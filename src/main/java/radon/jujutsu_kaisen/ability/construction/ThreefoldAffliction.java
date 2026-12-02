package radon.jujutsu_kaisen.ability.construction;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.ability.base.DomainExpansion;
import radon.jujutsu_kaisen.damage.JJKDamageSources;
import radon.jujutsu_kaisen.entity.effect.MetalCageEntity;
import radon.jujutsu_kaisen.block.JJKBlocks;
import radon.jujutsu_kaisen.entity.ClosedDomainExpansionEntity;
import radon.jujutsu_kaisen.entity.ThreefoldAfflictionEntity;
import radon.jujutsu_kaisen.entity.base.DomainExpansionEntity;

import java.util.List;

public class ThreefoldAffliction extends DomainExpansion implements DomainExpansion.IClosedDomain {
    private static final float SPIKE_DAMAGE = 20.0F;

    @Override
    public void onHitEntity(DomainExpansionEntity domain, LivingEntity owner, LivingEntity entity, boolean instant) {
        if (entity instanceof MetalCageEntity) return;

        boolean sphere = JJKAbilities.hasToggled(owner, JJKAbilities.THREEFOLD_TRUE_SPHERE.get());
        boolean spikes = JJKAbilities.hasToggled(owner, JJKAbilities.THREEFOLD_METAL_SPIKES.get());
        boolean cage = JJKAbilities.hasToggled(owner, JJKAbilities.THREEFOLD_METAL_CAGE.get());

        if (!sphere && !spikes && !cage) return;

        super.onHitEntity(domain, owner, entity, instant);

        if (sphere) {
            entity.hurt(JJKDamageSources.indirectJujutsuAttack(domain, owner, JJKAbilities.THREEFOLD_TRUE_SPHERE.get()), Float.MAX_VALUE);
        } else if (spikes) {
            if (entity.onGround()) {
                entity.hurt(JJKDamageSources.indirectJujutsuAttack(domain, owner, this), SPIKE_DAMAGE);
            }
        } else {
            MetalCageEntity.capture(owner, entity);
        }
    }

    @Override
    public void onHitBlock(DomainExpansionEntity domain, LivingEntity owner, BlockPos pos) {

    }

    @Override
    public ActivationType getActivationType(LivingEntity owner) {
        return ActivationType.DOMAIN;
    }

    @Override
    protected DomainExpansionEntity createBarrier(LivingEntity owner) {
        int radius = Math.round(this.getRadius(owner));

        ClosedDomainExpansionEntity domain = new ClosedDomainExpansionEntity(owner, this, radius);
        owner.level().addFreshEntity(domain);

        if (!owner.level().isClientSide) {
            ThreefoldAfflictionEntity decorator = new ThreefoldAfflictionEntity(domain);
            decorator.moveTo(owner.getX(), owner.getY(), owner.getZ(), 0.0F, 0.0F);
            owner.level().addFreshEntity(decorator);
        }
        return domain;
    }

    @Override
    public List<Block> getBlocks() {
        return List.of(JJKBlocks.DOMAIN_SKY.get());
    }

    @Override
    public List<Block> getBottomFloorBlocks() {
        return List.of(JJKBlocks.DOMAIN_FILLER.get());
    }
}
