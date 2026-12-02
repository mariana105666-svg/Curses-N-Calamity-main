package radon.jujutsu_kaisen.puppet;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.damage.JJKDamageSources;
import radon.jujutsu_kaisen.sound.JJKSounds;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class UltraSpinHandler {
    public static final int DURATION = 16;

    public static final float SPEED = 1.5F;

    public static final float DAMAGE = 24.0F;

    private static final double REACH = 0.7D;

    private static final float DECAY = 0.94F;

    private static final Map<UUID, Integer> SPINNING = new HashMap<>();

    private UltraSpinHandler() {
    }

    public static boolean isSpinning(LivingEntity owner) {
        return SPINNING.containsKey(owner.getUUID());
    }

    public static boolean expired(LivingEntity owner) {
        Integer left = SPINNING.get(owner.getUUID());

        return left == null || left <= 0;
    }

    public static void start(LivingEntity owner) {
        SPINNING.put(owner.getUUID(), DURATION);

        launch(owner, SPEED);

        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                JJKSounds.SPARK.get(), SoundSource.MASTER, 1.0F, 0.7F);
    }

    public static void stop(LivingEntity owner) {
        SPINNING.remove(owner.getUUID());
    }

    private static void launch(LivingEntity owner, float power) {
        Vec3 look = owner.getLookAngle().normalize().scale(power);

        owner.setDeltaMovement(look.x, look.y * 0.5D + 0.1D, look.z);
        owner.hurtMarked = true;
    }

    public static void tick(LivingEntity owner) {
        Integer left = SPINNING.get(owner.getUUID());

        if (left == null || left <= 0) return;

        if (!(owner.level() instanceof ServerLevel level)) return;

        if (strike(owner, level)) {
            SPINNING.put(owner.getUUID(), 0);
            return;
        }

        SPINNING.put(owner.getUUID(), left - 1);

        launch(owner, SPEED * (float) Math.pow(DECAY, DURATION - left));

        Vec3 pos = owner.position();

        level.sendParticles(ParticleTypes.CRIT, pos.x, pos.y + owner.getBbHeight() * 0.5D, pos.z,
                3, 0.3D, 0.3D, 0.3D, 0.05D);
    }

    private static boolean strike(LivingEntity owner, ServerLevel level) {
        AABB bounds = owner.getBoundingBox().inflate(REACH);

        LivingEntity target = null;

        for (Entity entity : level.getEntities(owner, bounds)) {
            if (!(entity instanceof LivingEntity living)) continue;
            if (!living.isAlive() || living.isSpectator()) continue;
            if (living instanceof TamableAnimal tamable && tamable.isTame() && tamable.getOwner() == owner) continue;

            target = living;
            break;
        }

        if (target == null) return false;

        target.hurt(JJKDamageSources.ultraSpinAttack(owner, JJKAbilities.ULTRA_SPIN.get()), DAMAGE);

        owner.setDeltaMovement(Vec3.ZERO);
        owner.hurtMarked = true;

        Vec3 pos = target.position();

        level.sendParticles(ParticleTypes.CRIT, pos.x, pos.y + target.getBbHeight() * 0.5D, pos.z,
                24, 0.4D, 0.4D, 0.4D, 0.4D);

        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ANVIL_LAND, SoundSource.MASTER, 0.7F, 1.6F);

        return true;
    }
}
