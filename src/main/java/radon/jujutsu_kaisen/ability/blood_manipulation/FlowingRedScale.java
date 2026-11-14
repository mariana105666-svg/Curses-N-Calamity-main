package radon.jujutsu_kaisen.ability.blood_manipulation;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.ability.MenuType;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.blood.BloodManipulationHandler;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.config.ConfigHolder;
import radon.jujutsu_kaisen.util.EntityUtil;

import java.util.UUID;

public class FlowingRedScale extends Ability implements Ability.IToggled {
    private static final UUID SPEED_UUID = UUID.fromString("2b7d4e51-9c38-4a16-8f05-61d9a3b7c204");
    private static final UUID DAMAGE_UUID = UUID.fromString("c41a8d62-0e75-4b93-a2d8-57f3e6190bca");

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
        return target != null && !target.isDeadOrDying();
    }

    @Override
    public ActivationType getActivationType(LivingEntity owner) {
        return ActivationType.TOGGLED;
    }

    @Override
    public Status getStatus(LivingEntity owner) {
        if (!owner.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return Status.FAILURE;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        if (!cap.hasToggled(this) && !BloodManipulationHandler.canPay(owner, health())) return Status.FAILURE;

        return super.getStatus(owner);
    }

    private static float health() {
        return ConfigHolder.SERVER.bloodFlowingRedScaleHealth.get().floatValue();
    }

    @Override
    public void run(LivingEntity owner) {

    }

    @Override
    public void applyModifiers(LivingEntity owner) {
        EntityUtil.applyModifier(owner, Attributes.MOVEMENT_SPEED, SPEED_UUID, "Flowing red scale speed",
                ConfigHolder.SERVER.bloodFlowingRedScaleSpeed.get(), AttributeModifier.Operation.MULTIPLY_TOTAL);
        EntityUtil.applyModifier(owner, Attributes.ATTACK_DAMAGE, DAMAGE_UUID, "Flowing red scale damage",
                ConfigHolder.SERVER.bloodFlowingRedScaleDamage.get(), AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    @Override
    public void removeModifiers(LivingEntity owner) {
        EntityUtil.removeModifier(owner, Attributes.MOVEMENT_SPEED, SPEED_UUID);
        EntityUtil.removeModifier(owner, Attributes.ATTACK_DAMAGE, DAMAGE_UUID);
    }

    @Override
    public void onEnabled(LivingEntity owner) {
        if (!owner.level().isClientSide) BloodManipulationHandler.pay(owner, health());

        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.7F, 0.7F);
    }

    @Override
    public void onDisabled(LivingEntity owner) {
        if (!owner.level().isClientSide) {
            owner.getCapability(SorcererDataHandler.INSTANCE).ifPresent(cap -> {
                if (cap.hasToggled(JJKAbilities.FLOWING_RED_SCALE_STACK.get())) {
                    cap.toggle(JJKAbilities.FLOWING_RED_SCALE_STACK.get());
                }
            });
        }

        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.6F, 0.8F);
    }

    @Override
    public float getCost(LivingEntity owner) {
        return BloodManipulationHandler.energyCost(owner, ConfigHolder.SERVER.bloodFlowingRedScaleDrain.get().floatValue());
    }

    @Override
    public MenuType getMenuType() {
        return MenuType.RADIAL;
    }

    @Override
    public Classification getClassification() {
        return Classification.NONE;
    }
}
