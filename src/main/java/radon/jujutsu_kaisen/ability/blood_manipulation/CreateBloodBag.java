package radon.jujutsu_kaisen.ability.blood_manipulation;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.MenuType;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.blood.BloodManipulationHandler;
import radon.jujutsu_kaisen.config.ConfigHolder;
import radon.jujutsu_kaisen.item.BloodBagItem;

public class CreateBloodBag extends Ability {
    @Override
    public boolean isScalable(LivingEntity owner) {
        return false;
    }

    @Override
    public boolean usesHands() {
        return true;
    }

    @Override
    public boolean shouldTrigger(PathfinderMob owner, @Nullable LivingEntity target) {
        return false;
    }

    @Override
    public ActivationType getActivationType(LivingEntity owner) {
        return ActivationType.INSTANT;
    }

    private static float health() {
        return ConfigHolder.SERVER.bloodBagHealthCost.get().floatValue();
    }

    @Override
    public Status getStatus(LivingEntity owner) {
        if (!(owner instanceof Player)) return Status.FAILURE;
        if (BloodManipulationHandler.isRestricted(owner)) return Status.FAILURE;

        if (!BloodManipulationHandler.canPay(owner, health())) return Status.FAILURE;

        return super.getStatus(owner);
    }

    @Override
    public void run(LivingEntity owner) {
        if (owner.level().isClientSide) return;
        if (!(owner instanceof Player player)) return;

        if (!BloodManipulationHandler.canPay(owner, health())) return;

        BloodManipulationHandler.pay(owner, health());

        ItemStack stack = BloodBagItem.create(BloodManipulationHandler.type(owner));

        if (!player.addItem(stack)) player.drop(stack, false);

        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.HONEY_DRINK, SoundSource.PLAYERS, 0.7F, 0.6F);
    }

    @Override
    public float getCost(LivingEntity owner) {
        return 0.0F;
    }

    @Override
    public int getCooldown() {
        return 200;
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
