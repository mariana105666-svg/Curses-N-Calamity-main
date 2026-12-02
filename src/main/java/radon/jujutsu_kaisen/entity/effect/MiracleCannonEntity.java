package radon.jujutsu_kaisen.entity.effect;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.client.particle.CursedEnergyParticle;
import radon.jujutsu_kaisen.damage.JJKDamageSources;
import radon.jujutsu_kaisen.entity.JJKEntities;
import radon.jujutsu_kaisen.entity.UltimatePuppetEntity;
import radon.jujutsu_kaisen.util.HelperMethods;

public class MiracleCannonEntity extends UltraCannonEntity {
    public static final int DURATION = 2 * 20;

    private static final float EXPLOSION_DAMAGE = 20.0F;
    private static final double EXPLOSION_RADIUS = 2.5D;
    private static final double EXPLOSION_REACH = 1.5D;

    private static final Vector3f COLOR = new Vector3f(1.0F, 0.08F, 0.06F);

    private boolean blasted;

    public MiracleCannonEntity(EntityType<? extends Projectile> pType, Level pLevel) {
        super(pType, pLevel);
    }

    public MiracleCannonEntity(LivingEntity owner, float power, float yRot, float xRot, boolean left) {
        super(JJKEntities.MIRACLE_CANNON.get(), owner, power, yRot, xRot, left);
    }

    @Override
    protected float getBaseDamage() {
        return 0.0F;
    }

    @Override
    public int getDuration() {
        return DURATION;
    }

    @Override
    protected boolean shouldExplode() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();

        if (this.blasted || this.getTime() <= this.getCharge()) return;
        if (!(this.level() instanceof ServerLevel level)) return;

        this.blasted = true;

        this.blast(level, new Vec3(this.collidePosX, this.collidePosY, this.collidePosZ));
    }

    private void blast(ServerLevel level, Vec3 point) {
        LivingEntity owner = this.getOwner() instanceof LivingEntity living ? living : null;

        float damage = EXPLOSION_DAMAGE * UltimatePuppetEntity.SPECIAL_GRADE_POWER;
        double reach = EXPLOSION_RADIUS + EXPLOSION_REACH;

        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(point, reach * 2.0D, reach * 2.0D, reach * 2.0D))) {
            if (entity == owner || entity.getVehicle() instanceof UltimatePuppetEntity || entity instanceof UltimatePuppetEntity) continue;
            if (entity.getBoundingBox().distanceToSqr(point) > reach * reach) continue;

            entity.invulnerableTime = 0;

            if (entity.hurt(JJKDamageSources.indirectJujutsuAttack(this, owner, JJKAbilities.MIRACLE_CANNON.get()), damage)) {
                Vec3 away = entity.position().subtract(point);
                Vec3 push = away.lengthSqr() > 1.0E-4D ? away.normalize() : new Vec3(0.0D, 1.0D, 0.0D);

                entity.setDeltaMovement(push.scale(1.5D).add(0.0D, 0.6D, 0.0D));
                entity.hurtMarked = true;
            }
        }

        BlockPos origin = BlockPos.containing(point);
        int r = Mth.ceil(EXPLOSION_RADIUS);

        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-r, -r, -r), origin.offset(r, r, r))) {
            if (pos.getCenter().distanceToSqr(point) > EXPLOSION_RADIUS * EXPLOSION_RADIUS) continue;
            if (owner == null || !HelperMethods.isDestroyable(level, owner, pos)) continue;

            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }

        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, point.x, point.y, point.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);

        for (int i = 0; i < 40; i++) {
            level.sendParticles(new CursedEnergyParticle.CursedEnergyParticleOptions(COLOR, 1.0F + this.random.nextFloat() * 1.5F, 1.0F, 12),
                    point.x + (this.random.nextDouble() - 0.5D) * EXPLOSION_RADIUS * 2.0D,
                    point.y + (this.random.nextDouble() - 0.5D) * EXPLOSION_RADIUS * 2.0D,
                    point.z + (this.random.nextDouble() - 0.5D) * EXPLOSION_RADIUS * 2.0D,
                    0, 0.0D, 0.0D, 0.0D, 0.0D);
        }

        level.playSound(null, point.x, point.y, point.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 4.0F, 0.7F);
    }

    @Override
    protected @Nullable Ability getSource() {
        return JJKAbilities.MIRACLE_CANNON.get();
    }
}
