package radon.jujutsu_kaisen.effect;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import radon.jujutsu_kaisen.ability.AbilityHandler;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;

import java.util.ArrayList;
import java.util.List;

public final class TechniqueSeal {
    private TechniqueSeal() {

    }

    public static boolean isSealed(LivingEntity entity) {
        return entity.hasEffect(JJKEffects.TECHNIQUE_SEAL.get());
    }

    public static void seal(LivingEntity target, int duration) {
        target.addEffect(new MobEffectInstance(JJKEffects.TECHNIQUE_SEAL.get(), duration, 0, false, true, true));

        ISorcererData cap = target.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        if (cap == null) return;

        List<Ability> active = new ArrayList<>(cap.getToggled());

        for (Ability ability : active) {
            if (ability.isTechnique()) {
                AbilityHandler.untrigger(target, ability);
            }
        }

        Ability channeled = cap.getChanneled();

        if (channeled != null && channeled.isTechnique()) {
            AbilityHandler.untrigger(target, channeled);
        }
    }
}
