package radon.jujutsu_kaisen.ability.blood_manipulation;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.MenuType;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.blood.FlowingRedScaleHandler;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class BloodHardening extends Ability implements Ability.IToggled {
    private static final float CLOT_LIMIT = 0.45F;
    private static final float CLOT_RESUME = 0.15F;
    private static final double CLOSE_RANGE = 5.0D;
    private static final double HOLD_RANGE = 7.0D;

    private static final Set<UUID> COOLING = new HashSet<>();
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
        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        if (cap == null) return false;

        float ratio = FlowingRedScaleHandler.clotRatio(cap);
        UUID identifier = owner.getUUID();

        if (ratio >= CLOT_LIMIT) COOLING.add(identifier);

        if (COOLING.contains(identifier)) {
            if (ratio > CLOT_RESUME) return false;

            COOLING.remove(identifier);
        }

        if (target == null || target.isDeadOrDying()) return false;

        double range = cap.hasToggled(this) ? HOLD_RANGE : CLOSE_RANGE;

        return owner.distanceTo(target) < range;
    }

    @Override
    public ActivationType getActivationType(LivingEntity owner) {
        return ActivationType.TOGGLED;
    }

    @Override
    public Status getStatus(LivingEntity owner) {
        if (!owner.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return Status.FAILURE;

        return super.getStatus(owner);
    }

    @Override
    public void run(LivingEntity owner) {

    }

    @Override
    public void onEnabled(LivingEntity owner) {
        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.PLAYERS, 0.8F, 0.6F);
    }

    @Override
    public void onDisabled(LivingEntity owner) {
        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.HONEY_BLOCK_BREAK, SoundSource.PLAYERS, 0.7F, 0.7F);
    }

    @Override
    public float getCost(LivingEntity owner) {
        return 0.0F;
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
