package radon.jujutsu_kaisen.effect;

import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.NotNull;
import radon.jujutsu_kaisen.config.ConfigHolder;
import radon.jujutsu_kaisen.effect.base.JJKEffect;

public class BloodPoisonEffect extends JJKEffect {
    private static final String SLOWNESS_UUID = "3f6c91ab-5d84-47e2-9b10-c4a7e5d2086f";
    private static final double SLOWNESS = -0.12D;

    private static final int INTERVAL = 20;

    public BloodPoisonEffect(MobEffectCategory pCategory, int pColor) {
        super(pCategory, pColor);

        this.addAttributeModifier(Attributes.MOVEMENT_SPEED, SLOWNESS_UUID, SLOWNESS,
                AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    @Override
    public boolean isDurationEffectTick(int pDuration, int pAmplifier) {
        return pDuration % INTERVAL == 0;
    }

    @Override
    public void applyEffectTick(@NotNull LivingEntity pLivingEntity, int pAmplifier) {
        super.applyEffectTick(pLivingEntity, pAmplifier);

        if (pLivingEntity.level().isClientSide) return;
        if (pLivingEntity.isDeadOrDying()) return;

        float damage = ConfigHolder.SERVER.bloodPoisonDamage.get().floatValue() * (pAmplifier + 1);

        if (damage <= 0.0F) return;

        pLivingEntity.hurt(pLivingEntity.level().damageSources().magic(), damage);
    }
}
