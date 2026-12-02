package radon.jujutsu_kaisen.ability.construction;

import net.minecraft.world.entity.LivingEntity;

public class ThreefoldMetalCage extends ThreefoldSureHit {
    private static final float DRAIN = 20.0F;

    @Override
    public float getCost(LivingEntity owner) {
        return DRAIN;
    }
}
