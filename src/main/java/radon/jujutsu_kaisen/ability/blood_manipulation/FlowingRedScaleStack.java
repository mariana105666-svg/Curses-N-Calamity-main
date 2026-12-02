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

public class FlowingRedScaleStack extends Ability implements Ability.IToggled {
    private static final UUID SPEED_UUID = UUID.fromString("7e2f1b45-6a83-49d0-9c51-38b2d7e0af16");
    private static final UUID DAMAGE_UUID = UUID.fromString("a93c05d8-4f27-41be-8e6a-15c7d9b320fe");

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
    public boolean isValid(LivingEntity owner) {
        if (!super.isValid(owner)) return false;
        if (!owner.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return false;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        return cap.hasToggled(JJKAbilities.FLOWING_RED_SCALE.get()) || cap.hasToggled(this);
    }

    @Override
    public Status getStatus(LivingEntity owner) {
        if (!owner.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return Status.FAILURE;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        if (!cap.hasToggled(this) && !cap.hasToggled(JJKAbilities.FLOWING_RED_SCALE.get())) return Status.FAILURE;

        return super.getStatus(owner);
    }

    @Override
    public void run(LivingEntity owner) {

    }

    @Override
    public void applyModifiers(LivingEntity owner) {
        EntityUtil.applyModifier(owner, Attributes.MOVEMENT_SPEED, SPEED_UUID, "Flowing red scale stack speed",
                ConfigHolder.SERVER.bloodStackSpeed.get(), AttributeModifier.Operation.MULTIPLY_TOTAL);
        EntityUtil.applyModifier(owner, Attributes.ATTACK_DAMAGE, DAMAGE_UUID, "Flowing red scale stack damage",
                ConfigHolder.SERVER.bloodStackDamage.get(), AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    @Override
    public void removeModifiers(LivingEntity owner) {
        EntityUtil.removeModifier(owner, Attributes.MOVEMENT_SPEED, SPEED_UUID);
        EntityUtil.removeModifier(owner, Attributes.ATTACK_DAMAGE, DAMAGE_UUID);
    }

    @Override
    public void onEnabled(LivingEntity owner) {
        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.0F, 0.6F);
    }

    @Override
    public void onDisabled(LivingEntity owner) {
        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.7F, 0.6F);
    }

    @Override
    public float getCost(LivingEntity owner) {
        return BloodManipulationHandler.energyCost(owner, ConfigHolder.SERVER.bloodStackDrain.get().floatValue());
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
