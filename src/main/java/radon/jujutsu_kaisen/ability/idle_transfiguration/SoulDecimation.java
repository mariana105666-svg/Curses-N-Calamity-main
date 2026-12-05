package radon.jujutsu_kaisen.ability.idle_transfiguration;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.limb.Limb;
import radon.jujutsu_kaisen.limb.Wound;

import java.util.List;
import java.util.Optional;

import org.joml.Vector3f;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.ability.base.IRMBAble;
import radon.jujutsu_kaisen.ability.base.IRMBAttack;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.damage.JJKDamageSources;
import radon.jujutsu_kaisen.effect.JJKEffects;
import radon.jujutsu_kaisen.entity.base.DomainExpansionEntity;
import radon.jujutsu_kaisen.entity.idle_transfiguration.base.TransfiguredSoulEntity;
import radon.jujutsu_kaisen.util.HelperMethods;
import radon.jujutsu_kaisen.util.RotationUtil;

public class SoulDecimation extends Ability implements Ability.IToggled, Ability.IAttack, IRMBAttack {
    public static final int[] TIMERS = {0, 5, 10, 15};
    public static final int LIMB_COOLDOWN = 10 * 20;

    private static final String COOLDOWN_TAG = "cnc:soul_decimation_limb";
    private static final String PENDING_TAG = "cnc:soul_decimation_pending";

    private static final double PART_SLACK = 0.5D;

    private static final Vector3f BLOOD = new Vector3f(0.6F, 0.02F, 0.02F);
    private static final Vector3f DARK_BLOOD = new Vector3f(0.3F, 0.0F, 0.0F);

    @Override
    public boolean shouldTrigger(PathfinderMob owner, @Nullable LivingEntity target) {
        return false;
    }


    @Override
    public ActivationType getActivationType(LivingEntity owner) {
        return ActivationType.TOGGLED;
    }

    @Override
    public boolean isScalable(LivingEntity owner) {
        return false;
    }

    @Override
    public void run(LivingEntity owner) {

    }

    @Override
    public Status isTriggerable(LivingEntity owner) {
        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        if (cap.hasToggled(JJKAbilities.IDLE_TRANSFIGURATION.get())) {
            cap.toggle(JJKAbilities.IDLE_TRANSFIGURATION.get());
        }
        return super.isTriggerable(owner);
    }

    @Override
    public float getCost(LivingEntity owner) {
        return 0.0F;
    }

    @Override
    public void onEnabled(LivingEntity owner) {

    }

    @Override
    public void onDisabled(LivingEntity owner) {

    }

    @Override
    public LivingEntity hitEntity(LivingEntity owner) {
        //if (JJKAbilities.hasToggled(owner, JJKAbilities.SELF_EMBODIMENT_OF_PERFECTION.get())) {
            LivingEntity domainTarget = RotationUtil.getExpandedLookAt(owner, getRange() * 20.0F);
            ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();
            DomainExpansionEntity domain = cap.getSummonByClass(DomainExpansionEntity.class);
            if ((domain != null && domain.sureHitTarget(domainTarget) == domain) && domain.ability == JJKAbilities.SELF_EMBODIMENT_OF_PERFECTION.get() ) {
                return domainTarget;
            }
        //}
        var hit = RotationUtil.getLookAtHit(owner, getRange());
        if (hit instanceof EntityHitResult ehr) {
            if (ehr.getEntity() instanceof LivingEntity target) {
                return target;
            }
        }
        return null;
    }

    public static boolean isValidTimer(int seconds) {
        for (int timer : TIMERS) {
            if (timer == seconds) return true;
        }
        return false;
    }

    private static void decimate(LivingEntity owner, LivingEntity target) {
        if (owner.level().isClientSide) return;
        if (!(target instanceof ServerPlayer victim)) return;

        long now = owner.level().getGameTime();

        CompoundTag data = owner.getPersistentData();

        if (data.contains(COOLDOWN_TAG)) {
            long last = data.getLong(COOLDOWN_TAG);

            if (now >= last && now - last < LIMB_COOLDOWN) return;
        }

        ISorcererData victimCap = victim.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        if (victimCap == null || victimCap.isPossessing()) return;

        Limb limb = aimed(owner, victim);

        if (limb == null || victimCap.getSoulCap(limb) <= 0.0F) return;

        CompoundTag pending = victim.getPersistentData().getCompound(PENDING_TAG);

        if (pending.contains(limb.name())) return;

        ISorcererData ownerCap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        int seconds = ownerCap == null ? 0 : ownerCap.getIdleTimer();

        data.putLong(COOLDOWN_TAG, now);

        if (seconds <= 0) {
            destroy(victim, victimCap, limb);
            return;
        }

        pending.putInt(limb.name(), seconds * 20);
        victim.getPersistentData().put(PENDING_TAG, pending);
    }

    private enum Part {
        HEAD(null, -4, 4, 24, 32, -4, 4),
        BODY(null, -4, 4, 12, 24, -2, 2),
        RIGHT_ARM(Limb.RIGHT_ARM, 4, 8, 12, 24, -2, 2),
        LEFT_ARM(Limb.LEFT_ARM, -8, -4, 12, 24, -2, 2),
        RIGHT_LEG(Limb.RIGHT_LEG, 0, 4, 0, 12, -2, 2),
        LEFT_LEG(Limb.LEFT_LEG, -4, 0, 0, 12, -2, 2);

        @Nullable
        private final Limb limb;
        private final double minX, maxX, minY, maxY, minZ, maxZ;

        Part(@Nullable Limb limb, double minX, double maxX, double minY, double maxY, double minZ, double maxZ) {
            this.limb = limb;
            this.minX = minX;
            this.maxX = maxX;
            this.minY = minY;
            this.maxY = maxY;
            this.minZ = minZ;
            this.maxZ = maxZ;
        }

        private AABB box(double pixel) {
            return new AABB(this.minX * pixel, this.minY * pixel, this.minZ * pixel,
                    this.maxX * pixel, this.maxY * pixel, this.maxZ * pixel).inflate(pixel * PART_SLACK);
        }

        @Nullable
        private static Part of(Limb limb) {
            for (Part part : values()) {
                if (part.limb == limb) return part;
            }
            return null;
        }
    }

    private static Vec3 right(LivingEntity victim) {
        float yaw = victim.yBodyRot * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.cos(yaw), 0.0D, -Mth.sin(yaw));
    }

    private static Vec3 forward(LivingEntity victim) {
        float yaw = victim.yBodyRot * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(yaw), 0.0D, Mth.cos(yaw));
    }

    private static Vec3 local(LivingEntity victim, Vec3 world) {
        Vec3 offset = world.subtract(victim.position());
        return new Vec3(offset.dot(right(victim)), offset.y, offset.dot(forward(victim)));
    }

    private static Vec3 world(LivingEntity victim, Vec3 local) {
        return victim.position().add(right(victim).scale(local.x)).add(0.0D, local.y, 0.0D).add(forward(victim).scale(local.z));
    }

    private static double pixel(LivingEntity victim) {
        return victim.getBbHeight() / 32.0D;
    }

    @Nullable
    private static Limb aimed(LivingEntity owner, LivingEntity victim) {
        Vec3 eye = owner.getEyePosition();
        double reach = owner.distanceTo(victim) + 3.0D;
        Vec3 end = eye.add(owner.getLookAngle().scale(reach));

        Vec3 from = local(victim, eye);
        Vec3 to = local(victim, end);

        double pixel = pixel(victim);

        Part nearest = null;
        double best = Double.MAX_VALUE;

        for (Part part : Part.values()) {
            Optional<Vec3> hit = part.box(pixel).clip(from, to);

            if (hit.isEmpty()) continue;

            double distance = hit.get().distanceToSqr(from);

            if (distance < best) {
                best = distance;
                nearest = part;
            }
        }
        return nearest == null ? null : nearest.limb;
    }

    private static void burst(ServerLevel level, ServerPlayer victim, Limb limb) {
        Part part = Part.of(limb);

        if (part == null) return;

        double pixel = pixel(victim);

        Vec3 center = world(victim, new Vec3((part.minX + part.maxX) * 0.5D * pixel,
                (part.minY + part.maxY) * 0.5D * pixel, 0.0D));

        level.sendParticles(new DustParticleOptions(BLOOD, 1.6F), center.x, center.y, center.z,
                60, 0.15D, 0.25D, 0.15D, 0.0D);
        level.sendParticles(new DustParticleOptions(DARK_BLOOD, 1.2F), center.x, center.y, center.z,
                40, 0.35D, 0.4D, 0.35D, 0.0D);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState()),
                center.x, center.y, center.z, 50, 0.1D, 0.15D, 0.1D, 0.35D);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.NETHER_WART_BLOCK.defaultBlockState()),
                center.x, center.y, center.z, 30, 0.1D, 0.15D, 0.1D, 0.25D);
        level.sendParticles(ParticleTypes.SOUL, center.x, center.y, center.z, 12, 0.2D, 0.2D, 0.2D, 0.03D);

        level.playSound(null, center.x, center.y, center.z, SoundEvents.SLIME_BLOCK_BREAK, SoundSource.PLAYERS, 1.5F, 0.5F);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.6F, 1.6F);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.SOUL_ESCAPE, SoundSource.PLAYERS, 1.5F, 0.6F);
    }

    private static void destroy(ServerPlayer victim, ISorcererData cap, Limb limb) {
        if (cap.isPossessing() || cap.getSoulCap(limb) <= 0.0F) return;

        ServerLevel level = (ServerLevel) victim.level();

        burst(level, victim, limb);

        cap.setSoulTimer(limb, 0);
        cap.setSoulCap(limb, 0.0F);
        cap.wound(limb, 0.0F, Wound.CLEAN);

        victim.sendSystemMessage(Component.translatable(
                String.format("chat.%s.limb_transfigured.%s", JujutsuKaisen.MOD_ID, limb.name().toLowerCase()))
                .withStyle(ChatFormatting.DARK_RED));
    }

    @Mod.EventBusSubscriber(modid = JujutsuKaisen.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class SoulDecimationForgeEvents {
        @SubscribeEvent
        public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            if (!(event.player instanceof ServerPlayer victim)) return;

            CompoundTag persistent = victim.getPersistentData();

            if (!persistent.contains(PENDING_TAG)) return;

            CompoundTag pending = persistent.getCompound(PENDING_TAG);

            ISorcererData cap = victim.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

            if (cap != null && cap.isPossessing()) return;

            for (String key : List.copyOf(pending.getAllKeys())) {
                int ticks = pending.getInt(key) - 1;

                if (ticks > 0) {
                    pending.putInt(key, ticks);
                    continue;
                }

                pending.remove(key);

                if (cap == null) continue;

                try {
                    destroy(victim, cap, Limb.valueOf(key));
                } catch (IllegalArgumentException ignored) {
                }
            }

            if (pending.isEmpty()) {
                persistent.remove(PENDING_TAG);
            } else {
                persistent.put(PENDING_TAG, pending);
            }
        }
    }

        @Override
        public void perform(LivingEntity owner, LivingEntity target) {
        if (target.hasEffect(JJKEffects.TRANSFIGURED_SOUL.get())) {
            decimate(owner, target);
        }

        MobEffectInstance existing = target.getEffect(JJKEffects.TRANSFIGURED_SOUL.get());
            int amplifier = 0;

            if (existing != null) {
                amplifier = existing.getAmplifier();
            }

        // float attackerStrength = IdleTransfiguration.calculateStrength(owner);
        // float victimStrength = IdleTransfiguration.calculateStrength(target);

            ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();
            int required = 1;//Math.round((victimStrength / Math.round(attackerStrength*2/10)) * 2);
            float cost = Math.min(4,amplifier)*50;
            float ownerXP = cap.getExperience();
            ISorcererData targetCap = target.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);
            float targetXP = targetCap != null ? targetCap.getExperience() : target.getMaxHealth();

            float ratio = Math.max(20.0f, ownerXP) / Math.max(20.0f, targetXP);
            if ((target instanceof TransfiguredSoulEntity || amplifier >= required) && cap.getEnergy() >= cost) {
                if (target.hurt(JJKDamageSources.soulAttack(owner), target.getMaxHealth()*Math.min(6,amplifier*1.5f)/10 * ratio )  ) {
                    target.removeEffect(JJKEffects.TRANSFIGURED_SOUL.get());
                    cap.useEnergy(cost);
                }
            /*} else {
                MobEffectInstance instance = new MobEffectInstance(JJKEffects.TRANSFIGURED_SOUL.get(), 30 * 20, amplifier, false, true, true);
                target.addEffect(instance);

                if (!owner.level().isClientSide) {
                    PacketDistributor.TRACKING_ENTITY.with(() -> target).send(new ClientboundUpdateMobEffectPacket(target.getId(), instance));
                }*/
            }
        }

    @Override
    public boolean attack(DamageSource source, LivingEntity owner, LivingEntity target) {
        if (owner.level().isClientSide) return false;
        if (!HelperMethods.isMelee(source)) return false;
        //if (!owner.getMainHandItem().isEmpty()) return false;
        this.perform(owner, target);
        return true;
    }
}
