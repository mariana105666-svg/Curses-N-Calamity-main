package radon.jujutsu_kaisen.entity;

import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;

public final class SpawnPressure {
    public static final float THRESHOLD = 6500.0F;
    public static final double RADIUS = 128.0D;

    public static final float MAX_EXPERIENCE = 20000.0F;
    private static final float BASE_MIN_EXPERIENCE = 10000.0F;

    private static final float SPECIAL_MISS = 0.4F;
    private static final float CURSE_SUPPRESSION = 0.5F;

    private SpawnPressure() {
    }

    public static boolean applies(MobSpawnType reason) {
        return reason == MobSpawnType.NATURAL || reason == MobSpawnType.CHUNK_GENERATION;
    }

    public static int count(LevelAccessor level, Vec3 pos) {
        int count = 0;

        for (Player player : level.players()) {
            if (player.isSpectator()) continue;
            if (player.distanceToSqr(pos) > RADIUS * RADIUS) continue;

            ISorcererData cap = player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

            if (cap != null && cap.getExperience() >= THRESHOLD) count++;
        }
        return count;
    }

    private static float halve(int pressure) {
        return (float) Math.pow(0.5D, Math.max(0, pressure - 1));
    }

    public static float specialChance(int pressure) {
        if (pressure <= 0) return 0.0F;

        return 1.0F - SPECIAL_MISS * halve(pressure);
    }

    public static float minExperience(int pressure) {
        return MAX_EXPERIENCE - (MAX_EXPERIENCE - BASE_MIN_EXPERIENCE) * halve(pressure);
    }

    public static int curseBoost(int pressure) {
        return pressure <= 0 ? 1 : 1 << Math.min(pressure + 1, 10);
    }

    public static float curseSuppression(int pressure) {
        if (pressure <= 0) return 0.0F;

        return 1.0F - CURSE_SUPPRESSION * halve(pressure);
    }
}
