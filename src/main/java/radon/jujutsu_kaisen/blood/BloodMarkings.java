package radon.jujutsu_kaisen.blood;

import net.minecraft.world.entity.LivingEntity;

import java.util.UUID;

public class BloodMarkings {
    public static int variant(LivingEntity owner) {
        UUID identifier = owner.getUUID();

        long mixed = identifier.getMostSignificantBits() ^ identifier.getLeastSignificantBits();

        mixed ^= mixed >>> 33;
        mixed *= 0xFF51AFD7ED558CCDL;
        mixed ^= mixed >>> 33;

        return (mixed & 1L) == 0L ? 1 : 2;
    }

    public static String name(LivingEntity owner, boolean scaled, boolean stacked) {
        String base = "marking_" + variant(owner);

        if (stacked) return base + "_scale_stack";
        if (scaled) return base + "_scale";

        return base;
    }
}
