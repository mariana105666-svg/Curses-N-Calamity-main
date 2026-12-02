package radon.jujutsu_kaisen.ability.misc;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.MenuType;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.entity.UltimatePuppetEntity;

public class PigeonViola extends Ability {
    private static final int COOLDOWN = 15 * 20;
    private static final float COST = 5000.0F;

    @Override
    public boolean shouldTrigger(PathfinderMob owner, @Nullable LivingEntity target) {
        return false;
    }

    @Override
    public boolean isTechnique() {
        return false;
    }

    @Override
    public boolean isScalable(LivingEntity owner) {
        return false;
    }

    @Override
    public ActivationType getActivationType(LivingEntity owner) {
        return ActivationType.INSTANT;
    }

    @Override
    public MenuType getMenuType() {
        return MenuType.RADIAL;
    }

    @Override
    public boolean isValid(LivingEntity owner) {
        return owner.getVehicle() instanceof UltimatePuppetEntity && super.isValid(owner);
    }

    @Override
    public void run(LivingEntity owner) {
        if (owner.level().isClientSide) return;

        if (owner.getVehicle() instanceof UltimatePuppetEntity puppet) {
            puppet.pigeonViola(owner);
        }
    }

    @Override
    public float getCost(LivingEntity owner) {
        return COST;
    }

    @Override
    public int getCooldown() {
        return COOLDOWN;
    }
}
