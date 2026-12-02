package radon.jujutsu_kaisen.ability.construction;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.ability.MenuType;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.client.ClientWrapper;
import radon.jujutsu_kaisen.construction.LiquidMetalHandler;
import radon.jujutsu_kaisen.util.EntityUtil;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class MetalSurf extends Ability implements Ability.IToggled {
    public static final double HOVER = 0.42D;

    private static final Set<UUID> SURFING = new HashSet<>();

    private static final UUID STEP_UUID = UUID.fromString("5f1a9c74-2b8e-4d3c-9b61-7e40a5c8d217");

    private static final double PROBE = 2.6D;
    private static final double LIFT = 0.42D;
    private static final double RISE = 0.34D;
    private static final double DROP = 0.38D;
    private static final double CLIMB = 0.09D;
    private static final double CEILING = 0.52D;
    private static final double SETTLE = 0.72D;
    private static final double IDLE = 0.02D;
    private static final double RESPONSE = 0.16D;
    private static final double DRAG = 0.96D;
    private static final double TOP = 1.0D;
    private static final float DRAIN = 1.3F;
    private static final double STEP_HEIGHT = 1.0D;
    private static final double STEP_PROBE = 0.3D;
    private static final double STEP_REACH = 0.5D;
    private static final double STEP_INCREMENT = 0.125D;

    @Override
    public boolean isScalable(LivingEntity owner) {
        return false;
    }

    @Override
    public boolean usesHands() {
        return false;
    }

    @Override
    public boolean shouldTrigger(PathfinderMob owner, @Nullable LivingEntity target) {
        return false;
    }

    @Override
    public ActivationType getActivationType(LivingEntity owner) {
        return ActivationType.TOGGLED;
    }

    @Override
    public boolean isValid(LivingEntity owner) {
        if (!super.isValid(owner)) return false;
        if (!owner.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return false;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        return cap.getMetalFormingMastery() >= ISorcererData.METAL_SURF_MASTERY;
    }

    @Override
    public Status getStatus(LivingEntity owner) {
        if (!owner.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return Status.FAILURE;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        if (!cap.hasToggled(JJKAbilities.LIQUID_METAL.get())) return Status.FAILURE;

        if (!cap.hasToggled(this)) {
            boolean ready = owner.level().isClientSide
                    ? ClientWrapper.isLiquidMetalReady(owner)
                    : LiquidMetalHandler.isAvailable(owner);

            if (!ready) return Status.FAILURE;
        }
        return super.getStatus(owner);
    }

    @Override
    public void run(LivingEntity owner) {
        SURFING.add(owner.getUUID());

        owner.resetFallDistance();

        if (!owner.isNoGravity()) owner.setNoGravity(true);

        if (!owner.level().isClientSide) {
            if (owner.tickCount % 20 == 0) {
                owner.getCapability(SorcererDataHandler.INSTANCE).ifPresent(cap ->
                        cap.addMetalFormingMastery(ISorcererData.METAL_SURF_PER_SECOND));
            }
        }

        if (owner instanceof Player) {
            if (!owner.level().isClientSide) return;
            if (ClientWrapper.getPlayer() != owner) return;
        } else if (owner.level().isClientSide) {
            return;
        }
        this.ride(owner);
    }

    private void ride(LivingEntity owner) {
        Vec3 motion = owner.getDeltaMovement();

        boolean up = owner.level().isClientSide && ClientWrapper.isRising();
        boolean down = owner.level().isClientSide && ClientWrapper.isSinking();

        double vertical;

        Vec3 feet = owner.position();

        BlockHitResult result = owner.level().clip(new ClipContext(feet, feet.subtract(0.0D, PROBE, 0.0D),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, owner));

        if (up == down) {
            if (result.getType() != HitResult.Type.MISS && motion.y <= IDLE) {
                double delta = result.getLocation().y + HOVER - owner.getY();

                vertical = Mth.clamp(delta * LIFT, -DROP, RISE);
            } else {
                vertical = motion.y * SETTLE;
            }
        } else {
            vertical = Mth.clamp(motion.y + (up ? CLIMB : -CLIMB), -CEILING, CEILING);
        }

        if (!owner.level().isClientSide) {
            if (this.step(owner, result, new Vec3(motion.x, 0.0D, motion.z))) vertical = Math.max(vertical, 0.0D);
            owner.setDeltaMovement(motion.x, vertical, motion.z);
            return;
        }

        Vec3 input = ClientWrapper.getMoveInput();

        double yaw = owner.getYRot() * (Math.PI / 180.0D);

        double sin = Math.sin(yaw);
        double cos = Math.cos(yaw);

        Vec3 heading = new Vec3(input.x * cos - input.z * sin, 0.0D, input.z * cos + input.x * sin);

        Vec3 flat = new Vec3(motion.x, 0.0D, motion.z);

        if (heading.lengthSqr() > 1.0E-4D) {
            Vec3 desired = heading.normalize().scale(TOP);

            flat = flat.add(desired.subtract(flat).scale(RESPONSE));
        } else {
            flat = flat.scale(DRAG);
        }

        if (flat.lengthSqr() < IDLE * IDLE) flat = Vec3.ZERO;

        if (this.step(owner, result, heading.lengthSqr() > 1.0E-4D ? heading : flat)) vertical = Math.max(vertical, 0.0D);

        owner.setDeltaMovement(flat.x, vertical, flat.z);
    }

    private boolean step(LivingEntity owner, BlockHitResult ground, Vec3 direction) {
        if (ground.getType() == HitResult.Type.MISS) return false;
        if (direction.lengthSqr() < 1.0E-4D) return false;

        Vec3 forward = direction.normalize();
        Vec3 probe = forward.scale(STEP_PROBE);
        AABB box = owner.getBoundingBox();

        if (owner.level().noCollision(owner, box.move(probe.x, 0.0D, probe.z))) return false;

        double limit = ground.getLocation().y + STEP_HEIGHT + STEP_INCREMENT - owner.getY();

        for (double lift = STEP_INCREMENT; lift <= limit; lift += STEP_INCREMENT) {
            if (!owner.level().noCollision(owner, box.move(0.0D, lift, 0.0D))) return false;

            Vec3 ahead = forward.scale(STEP_REACH);

            if (!owner.level().noCollision(owner, box.move(ahead.x, lift, ahead.z))) continue;

            owner.setPos(owner.getX() + ahead.x, owner.getY() + lift, owner.getZ() + ahead.z);
            return true;
        }
        return false;
    }

    @Override
    public float getCost(LivingEntity owner) {
        return DRAIN;
    }

    @Override
    public int getCooldown() {
        return 20;
    }

    @Override
    public void onEnabled(LivingEntity owner) {
        SURFING.add(owner.getUUID());

        owner.setNoGravity(true);
        owner.resetFallDistance();

        LiquidMetalHandler.deploy(owner, 1);

        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.LAVA_AMBIENT, SoundSource.PLAYERS, 0.7F, 0.8F);
    }

    @Override
    public void onDisabled(LivingEntity owner) {
        SURFING.remove(owner.getUUID());

        owner.setNoGravity(false);
        owner.resetFallDistance();

        LiquidMetalHandler.retire(owner, owner.position());

        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.LAVA_EXTINGUISH, SoundSource.PLAYERS, 0.5F, 1.1F);
    }

    @Override
    public void applyModifiers(LivingEntity owner) {
        EntityUtil.applyModifier(owner, ForgeMod.STEP_HEIGHT_ADDITION.get(), STEP_UUID, "Metal surf step height",
                1.0D, AttributeModifier.Operation.ADDITION);
    }

    @Override
    public void removeModifiers(LivingEntity owner) {
        EntityUtil.removeModifier(owner, ForgeMod.STEP_HEIGHT_ADDITION.get(), STEP_UUID);
    }

    @Override
    public MenuType getMenuType() {
        return MenuType.J2TSU;
    }

    @net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = radon.jujutsu_kaisen.JujutsuKaisen.MOD_ID,
            bus = net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus.FORGE)
    public static class MetalSurfForgeEvents {
        @net.minecraftforge.eventbus.api.SubscribeEvent
        public static void onLivingTick(net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent event) {
            LivingEntity owner = event.getEntity();

            if (!SURFING.contains(owner.getUUID())) return;
            if (JJKAbilities.hasToggled(owner, JJKAbilities.METAL_SURF.get())) return;

            SURFING.remove(owner.getUUID());

            owner.setNoGravity(false);
            owner.resetFallDistance();

            if (!owner.level().isClientSide) LiquidMetalHandler.retire(owner, owner.position());
        }
    }

    @Override
    public Classification getClassification() {
        return Classification.NONE;
    }
}
