package radon.jujutsu_kaisen.ability.blood_manipulation;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.MenuType;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.blood.BloodManipulationHandler;
import radon.jujutsu_kaisen.blood.BloodType;
import radon.jujutsu_kaisen.config.ConfigHolder;
import radon.jujutsu_kaisen.entity.effect.CrimsonBindingEntity;
import radon.jujutsu_kaisen.item.BloodBagItem;
import radon.jujutsu_kaisen.item.JJKItems;
import radon.jujutsu_kaisen.util.RotationUtil;

public class CrimsonBinding extends Ability {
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
        return target != null && !target.isDeadOrDying() && owner.distanceTo(target) < 16.0F;
    }

    @Override
    public ActivationType getActivationType(LivingEntity owner) {
        return ActivationType.INSTANT;
    }

    private static float health() {
        return ConfigHolder.SERVER.bloodBindingHealth.get().floatValue();
    }

    private static int findBag(Player player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot).is(JJKItems.BLOOD_BAG.get())) return slot;
        }
        return -1;
    }

    @Override
    public Status getStatus(LivingEntity owner) {
        if (owner instanceof Player player && findBag(player) != -1) return super.getStatus(owner);

        if (BloodManipulationHandler.isRestricted(owner)) return Status.FAILURE;
        if (!BloodManipulationHandler.canPay(owner, health())) return Status.FAILURE;

        return super.getStatus(owner);
    }

    @Override
    public float getCost(LivingEntity owner) {
        if (owner instanceof Player player && findBag(player) != -1) return 0.0F;

        return BloodManipulationHandler.energyCost(owner, ConfigHolder.SERVER.bloodBindingCost.get().floatValue());
    }

    @Override
    public void run(LivingEntity owner) {
        if (owner.level().isClientSide) return;

        BloodType blood = BloodManipulationHandler.type(owner);

        boolean thrown = false;

        if (owner instanceof Player player) {
            int slot = findBag(player);

            if (slot != -1) {
                ItemStack stack = player.getInventory().getItem(slot);

                blood = BloodBagItem.getType(stack);

                stack.shrink(1);

                thrown = true;
            }
        }

        if (!thrown) BloodManipulationHandler.pay(owner, health());

        Vec3 look = RotationUtil.getTargetAdjustedLookAngle(owner);

        Vec3 origin = owner.getEyePosition().add(look.scale(1.5D));

        owner.level().addFreshEntity(new CrimsonBindingEntity(owner, origin, look, blood));

        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                thrown ? SoundEvents.HONEY_BLOCK_BREAK : SoundEvents.HONEY_BLOCK_SLIDE,
                SoundSource.PLAYERS, 0.8F, 0.6F);
    }

    @Override
    public int getCooldown() {
        return 220;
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
