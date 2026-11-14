package radon.jujutsu_kaisen.ability.blood_manipulation;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.ability.MenuType;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.blood.BloodEdgeHandler;
import radon.jujutsu_kaisen.blood.BloodManipulationHandler;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.config.ConfigHolder;
import radon.jujutsu_kaisen.util.HelperMethods;

public class BloodEdge extends Ability implements Ability.IToggled {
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
        if (JJKAbilities.hasToggled(owner, this)) return false;

        return target != null && !target.isDeadOrDying() && HelperMethods.RANDOM.nextInt(5) == 0;
    }

    @Override
    public ActivationType getActivationType(LivingEntity owner) {
        return ActivationType.TOGGLED;
    }

    @Override
    public Status getStatus(LivingEntity owner) {
        if (!(owner instanceof Player)) return Status.FAILURE;
        if (!owner.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return Status.FAILURE;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        if (!cap.hasToggled(this)) {
            if (BloodManipulationHandler.isRestricted(owner)) return Status.FAILURE;
            if (!BloodManipulationHandler.canPay(owner, health())) return Status.FAILURE;
        }

        return super.getStatus(owner);
    }

    private static float health() {
        return ConfigHolder.SERVER.bloodEdgeHealth.get().floatValue();
    }

    @Override
    public void run(LivingEntity owner) {

    }

    @Override
    public void onEnabled(LivingEntity owner) {
        if (owner.level().isClientSide) return;
        if (!(owner instanceof Player player)) return;

        BloodManipulationHandler.pay(owner, health());

        BloodEdgeHandler.give(player);

        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.PLAYERS, 0.7F, 1.4F);
    }

    @Override
    public void onDisabled(LivingEntity owner) {
        if (owner.level().isClientSide) return;
        if (!(owner instanceof Player player)) return;

        BloodEdgeHandler.remove(player);

        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.HONEY_BLOCK_BREAK, SoundSource.PLAYERS, 0.6F, 1.2F);
    }

    @Override
    public float getCost(LivingEntity owner) {
        return BloodManipulationHandler.energyCost(owner, ConfigHolder.SERVER.bloodEdgeDrain.get().floatValue());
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
