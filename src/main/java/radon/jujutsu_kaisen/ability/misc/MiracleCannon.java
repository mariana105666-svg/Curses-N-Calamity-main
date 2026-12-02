package radon.jujutsu_kaisen.ability.misc;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.ability.MenuType;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.client.ClientWrapper;
import radon.jujutsu_kaisen.entity.UltimatePuppetEntity;

public class MiracleCannon extends Ability implements Ability.ICharged {
    private static final int COOLDOWN = 12 * 20;
    private static final float COST = 2000.0F;

    @Override
    public boolean shouldTrigger(PathfinderMob owner, @Nullable LivingEntity target) {
        return false;
    }

    @Override
    public boolean isTechnique() {
        return false;
    }

    @Override
    public boolean isScalable(LivingEntity owner) {
        return false;
    }

    @Override
    public ActivationType getActivationType(LivingEntity owner) {
        return ActivationType.CHANNELED;
    }

    @Override
    public MenuType getMenuType() {
        return MenuType.J2TSU;
    }

    @Override
    public boolean isValid(LivingEntity owner) {
        return owner.getVehicle() instanceof UltimatePuppetEntity && super.isValid(owner);
    }

    @Override
    public void run(LivingEntity owner) {
        if (!(owner.getVehicle() instanceof UltimatePuppetEntity puppet)) return;

        if (owner.level().isClientSide) {
            if (owner instanceof Player && puppet.isMiracleCharging()) {
                ClientWrapper.setOverlayMessage(Component.translatable(String.format("chat.%s.charge", JujutsuKaisen.MOD_ID),
                        Math.round(puppet.getMiracleCharge() * 100)), false);
            }
            return;
        }

        puppet.chargeMiracle(owner);
    }

    @Override
    public boolean onRelease(LivingEntity owner) {
        if (owner.getVehicle() instanceof UltimatePuppetEntity puppet) {
            if (owner.level().isClientSide) return !puppet.isMiracleCharging();

            return puppet.releaseMiracle();
        }
        return false;
    }

    @Override
    public float getCost(LivingEntity owner) {
        return COST;
    }

    @Override
    public int getCooldown() {
        return COOLDOWN;
    }
}
