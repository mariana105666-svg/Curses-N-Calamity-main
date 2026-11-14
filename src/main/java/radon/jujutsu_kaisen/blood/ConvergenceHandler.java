package radon.jujutsu_kaisen.blood;

import net.minecraft.world.entity.LivingEntity;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.entity.effect.ConvergenceOrbEntity;

import java.util.List;

public class ConvergenceHandler {
    public static List<ConvergenceOrbEntity> orbs(LivingEntity owner) {
        if (!owner.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return List.of();

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        return cap.getSummonsByClass(ConvergenceOrbEntity.class);
    }

    public static int count(LivingEntity owner) {
        return orbs(owner).size();
    }

    public static boolean hasRoom(LivingEntity owner) {
        return true;
    }

    public static boolean spawn(LivingEntity owner) {
        if (owner.level().isClientSide) return false;
        if (!owner.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return false;
        if (!hasRoom(owner)) return false;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        ConvergenceOrbEntity orb = new ConvergenceOrbEntity(owner, slot(owner), BloodManipulationHandler.type(owner));

        owner.level().addFreshEntity(orb);

        cap.addSummon(orb);

        return true;
    }

    private static int slot(LivingEntity owner) {
        java.util.Set<Integer> taken = new java.util.HashSet<>();

        for (ConvergenceOrbEntity orb : orbs(owner)) taken.add(orb.getSlot());

        for (int slot = 0; ; slot++) {
            if (!taken.contains(slot)) return slot;
        }
    }

    public static List<ConvergenceOrbEntity> following(LivingEntity owner) {
        List<ConvergenceOrbEntity> free = new java.util.ArrayList<>();

        for (ConvergenceOrbEntity orb : orbs(owner)) {
            if (!orb.isCarried()) free.add(orb);
        }
        return free;
    }

    public static List<ConvergenceOrbEntity> detached(LivingEntity owner) {
        List<ConvergenceOrbEntity> loose = new java.util.ArrayList<>();

        for (ConvergenceOrbEntity orb : orbs(owner)) {
            if (orb.isAnchored() || orb.isLaunched()) loose.add(orb);
        }
        return loose;
    }

    public static ConvergenceOrbEntity looking(LivingEntity owner, double range, double tolerance) {
        net.minecraft.world.phys.Vec3 eye = owner.getEyePosition();
        net.minecraft.world.phys.Vec3 look = owner.getLookAngle();

        ConvergenceOrbEntity best = null;

        double closest = Double.MAX_VALUE;

        for (ConvergenceOrbEntity orb : detached(owner)) {
            net.minecraft.world.phys.Vec3 toward = orb.position().subtract(eye);

            double along = toward.dot(look);

            if (along <= 0.0D || along > range) continue;

            double offset = toward.subtract(look.scale(along)).length();

            if (offset > tolerance) continue;
            if (along >= closest) continue;

            closest = along;
            best = orb;
        }
        return best;
    }

    public static boolean consume(LivingEntity owner) {
        if (owner.level().isClientSide) return false;

        List<ConvergenceOrbEntity> orbs = following(owner);

        if (orbs.isEmpty()) return false;

        orbs.get(orbs.size() - 1).burst();

        return true;
    }
}
