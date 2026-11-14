package radon.jujutsu_kaisen.blood;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.config.ConfigHolder;
import radon.jujutsu_kaisen.entity.projectile.base.JujutsuProjectile;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = JujutsuKaisen.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class HomingProjectileHandler {
    private static final Map<ResourceKey<Level>, Set<UUID>> MARKED = new HashMap<>();

    private static Set<UUID> marked(Entity entity) {
        return MARKED.getOrDefault(entity.level().dimension(), Set.of());
    }

    public static boolean isMarked(Entity entity) {
        return marked(entity).contains(entity.getUUID());
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide) return;
        if (!(event.getEntity() instanceof Projectile projectile)) return;
        if (projectile instanceof JujutsuProjectile) return;
        if (!(projectile.getOwner() instanceof LivingEntity owner)) return;
        if (!owner.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        if (!cap.hasToggled(JJKAbilities.HOMING_PROJECTILES.get())) return;

        if (BloodManipulationHandler.isRestricted(owner)) return;

        float cost = BloodManipulationHandler.energyCost(owner, ConfigHolder.SERVER.bloodHomingCost.get().floatValue());

        if (cap.getEnergy() < cost) return;

        float health = ConfigHolder.SERVER.bloodHomingHealth.get().floatValue();

        if (!BloodManipulationHandler.canPay(owner, health)) return;

        cap.useEnergy(cost);

        BloodManipulationHandler.pay(owner, health);

        MARKED.computeIfAbsent(projectile.level().dimension(), ignored -> new HashSet<>()).add(projectile.getUUID());
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide) return;

        Entity direct = event.getSource().getDirectEntity();

        if (direct == null || !isMarked(direct)) return;

        Set<UUID> ids = MARKED.get(direct.level().dimension());

        if (ids != null) ids.remove(direct.getUUID());

        event.setAmount(event.getAmount() * ConfigHolder.SERVER.bloodHomingDamage.get().floatValue());
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.level instanceof ServerLevel level)) return;

        Set<UUID> ids = MARKED.get(level.dimension());

        if (ids == null || ids.isEmpty()) return;

        double range = ConfigHolder.SERVER.bloodHomingRange.get();
        double strength = ConfigHolder.SERVER.bloodHomingStrength.get();

        Iterator<UUID> iterator = ids.iterator();

        while (iterator.hasNext()) {
            UUID identifier = iterator.next();

            Entity entity = level.getEntity(identifier);

            if (entity == null || entity.isRemoved() || !(entity instanceof Projectile projectile)) {
                iterator.remove();
                continue;
            }

            steer(projectile, range, strength);
        }
    }

    private static void steer(Projectile projectile, double range, double strength) {
        Vec3 motion = projectile.getDeltaMovement();

        double speed = motion.length();

        if (speed < 0.05D) return;

        Vec3 heading = motion.scale(1.0D / speed);

        Entity owner = projectile.getOwner();

        AABB area = projectile.getBoundingBox().inflate(range);

        LivingEntity best = null;
        double bestScore = 0.35D;

        for (LivingEntity candidate : projectile.level().getEntitiesOfClass(LivingEntity.class, area)) {
            if (candidate == owner) continue;
            if (candidate.isDeadOrDying()) continue;

            Vec3 toward = candidate.position().add(0.0D, candidate.getBbHeight() * 0.5D, 0.0D)
                    .subtract(projectile.position());

            double distance = toward.length();

            if (distance < 1.0E-4D) continue;

            double alignment = heading.dot(toward.scale(1.0D / distance));

            if (alignment <= bestScore) continue;

            bestScore = alignment;
            best = candidate;
        }

        if (best == null) return;

        Vec3 toward = best.position().add(0.0D, best.getBbHeight() * 0.5D, 0.0D)
                .subtract(projectile.position()).normalize();

        Vec3 steered = heading.add(toward.subtract(heading).scale(strength)).normalize().scale(speed);

        projectile.setDeltaMovement(steered);
        projectile.hasImpulse = true;
    }
}
