package radon.jujutsu_kaisen.ability.construction;

import net.minecraft.world.entity.LivingEntity;

public class ThreefoldMetalSpikes extends ThreefoldSureHit {
    private static final float DRAIN = 10.0F;

    @Override
    public float getCost(LivingEntity owner) {
        return DRAIN;
    }
}
