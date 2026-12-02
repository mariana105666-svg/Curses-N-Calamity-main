package radon.jujutsu_kaisen.construction;

import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.ability.base.Ability;

import java.util.Set;

public class LiquidMetalAdaptation {
    private static Set<Ability> family;

    private static Set<Ability> family() {
        if (family == null) {
            family = Set.of(
                    JJKAbilities.LIQUID_METAL.get(),
                    JJKAbilities.METAL_SPEARS.get(),
                    JJKAbilities.METAL_SURF.get(),
                    JJKAbilities.LIQUID_CRUSH.get(),
                    JJKAbilities.LIQUID_SHIELD.get(),
                    JJKAbilities.METAL_SPIKES.get(),
                    JJKAbilities.TRUE_SPHERE.get(),
                    JJKAbilities.THREEFOLD_AFFLICTION.get(),
                    JJKAbilities.THREEFOLD_TRUE_SPHERE.get(),
                    JJKAbilities.THREEFOLD_METAL_SPIKES.get(),
                    JJKAbilities.THREEFOLD_METAL_CAGE.get());
        }
        return family;
    }

    public static boolean isLiquidMetal(Ability ability) {
        return ability != null && family().contains(ability);
    }

    public static boolean related(Ability first, Ability second) {
        return isLiquidMetal(first) && isLiquidMetal(second);
    }
}
