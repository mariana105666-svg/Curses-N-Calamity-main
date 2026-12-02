package radon.jujutsu_kaisen.ability.construction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.ability.MenuType;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.client.ClientWrapper;
import radon.jujutsu_kaisen.construction.LiquidMetalHandler;
import radon.jujutsu_kaisen.entity.effect.MetalSpikeEntity;

public class MetalSpikes extends Ability {
    private static final double AHEAD = 4.0D;
    private static final double GAP = 3.5D;
    private static final int SEARCH = 12;

    @Override
    public boolean isScalable(LivingEntity owner) {
        return true;
    }

    @Override
    public boolean usesHands() {
        return false;
    }

    @Override
    public boolean shouldTrigger(PathfinderMob owner, @Nullable LivingEntity target) {
        return target != null && !target.isDeadOrDying() && owner.distanceTo(target) < 10.0F;
    }

    @Override
    public ActivationType getActivationType(LivingEntity owner) {
        return ActivationType.INSTANT;
    }

    @Override
    public boolean isValid(LivingEntity owner) {
        if (!super.isValid(owner)) return false;
        if (!owner.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return false;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        return cap.getMetalFormingMastery() >= ISorcererData.METAL_SPIKES_MASTERY;
    }

    @Override
    public Status getStatus(LivingEntity owner) {
        if (!owner.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return Status.FAILURE;

        if (ThreefoldSureHit.inDomain(owner)) return super.getStatus(owner);

        boolean ready = owner.level().isClientSide
                ? ClientWrapper.isLiquidMetalReady(owner)
                : LiquidMetalHandler.isAvailable(owner);

        if (!ready) return Status.FAILURE;

        return super.getStatus(owner);
    }

    @Override
    public void run(LivingEntity owner) {
        if (ThreefoldSureHit.deploy(owner, JJKAbilities.THREEFOLD_METAL_SPIKES.get())) return;

        if (owner.level().isClientSide) return;

        Vec3 look = owner.getLookAngle();

        Vec3 forward = new Vec3(look.x, 0.0D, look.z);

        if (forward.lengthSqr() < 1.0E-4D) forward = new Vec3(0.0D, 0.0D, 1.0D);

        forward = forward.normalize();

        int spawned = 0;

        for (int slot = 0; slot < 3; slot++) {
            Vec3 spot = owner.position().add(forward.scale(AHEAD + slot * GAP));

            Double ground = ground(owner.level(), spot.x, spot.z, owner.getY());

            if (ground == null) continue;

            owner.level().addFreshEntity(new MetalSpikeEntity(owner, this.getPower(owner),
                    spot.x, ground, spot.z, slot == 1));

            spawned++;
        }

        if (spawned == 0) return;

        LiquidMetalHandler.ensure(owner);
        LiquidMetalHandler.deploy(owner, spawned);

        owner.getCapability(SorcererDataHandler.INSTANCE).ifPresent(cap ->
                cap.addMetalFormingMastery(ISorcererData.METAL_SPIKES_PER_USE));

        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.PLAYERS, 1.0F, 0.5F);
    }

    @Nullable
    private static Double ground(Level level, double x, double z, double from) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(Mth.floor(x), Mth.floor(from) + 4, Mth.floor(z));

        for (int step = 0; step < SEARCH; step++) {
            BlockPos below = pos.below();

            BlockState state = level.getBlockState(below);

            if (!state.isAir() && state.getFluidState().isEmpty() && !state.getCollisionShape(level, below).isEmpty()) {
                return (double) pos.getY();
            }
            pos.move(Direction.DOWN);
        }
        return null;
    }

    @Override
    public float getCost(LivingEntity owner) {
        if (ThreefoldSureHit.inDomain(owner)) return 0.0F;

        return 230.0F + LiquidMetalHandler.surcharge(owner);
    }

    @Override
    public int getCooldown() {
        return 220;
    }

    @Override
    public int getRealCooldown(LivingEntity owner) {
        return ThreefoldSureHit.inDomain(owner) ? 0 : super.getRealCooldown(owner);
    }

    @Override
    public MenuType getMenuType() {
        return MenuType.RADIAL;
    }

    @Override
    public Classification getClassification() {
        return Classification.NONE;
    }
}
