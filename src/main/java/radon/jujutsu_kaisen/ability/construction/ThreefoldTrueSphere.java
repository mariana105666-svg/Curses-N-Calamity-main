package radon.jujutsu_kaisen.ability.construction;

import net.minecraft.world.entity.LivingEntity;

public class ThreefoldTrueSphere extends ThreefoldSureHit {
    private static final float DRAIN = 400.0F / 20.0F;

    @Override
    public float getCost(LivingEntity owner) {
        return DRAIN;
    }
}
