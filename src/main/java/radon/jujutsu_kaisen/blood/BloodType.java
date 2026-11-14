package radon.jujutsu_kaisen.blood;

import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.JujutsuType;
import radon.jujutsu_kaisen.capability.data.sorcerer.Trait;

public enum BloodType {
    SORCERER,
    CURSE,
    DEATH_PAINTING;

    public static BloodType of(ISorcererData cap) {
        if (cap.hasTrait(Trait.DEATH_PAINTING)) return DEATH_PAINTING;

        return cap.getType() == JujutsuType.CURSE ? CURSE : SORCERER;
    }

    public boolean poisons(BloodType victim) {
        if (this == DEATH_PAINTING) return victim != DEATH_PAINTING;

        return victim != DEATH_PAINTING && victim != this;
    }
}
