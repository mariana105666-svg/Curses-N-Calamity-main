package radon.jujutsu_kaisen.ability.puppet_manipulation;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.ability.MenuType;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.ability.base.ITransformation;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.entity.PuppetEntity;
import radon.jujutsu_kaisen.item.JJKItems;
import radon.jujutsu_kaisen.puppet.PuppetRecord;
import radon.jujutsu_kaisen.puppet.UltraSpinHandler;

import java.util.UUID;

public class UltraSpin extends Ability implements Ability.IToggled, ITransformation {
    public static final float COST = 60.0F;

    private static final int COOLDOWN = 3 * 20;

    @Override
    public boolean isScalable(LivingEntity owner) {
        return false;
    }

    @Override
    public boolean shouldTrigger(PathfinderMob owner, @Nullable LivingEntity target) {
        return false;
    }

    @Override
    public boolean isTechnique() {
        return true;
    }

    @Override
    public boolean usesHands() {
        return false;
    }

    @Override
    public ActivationType getActivationType(LivingEntity owner) {
        return ActivationType.INSTANT;
    }

    @Override
    public MenuType getMenuType() {
        return MenuType.J2TSU;
    }

    @Override
    public boolean isValid(LivingEntity owner) {
        if (!super.isValid(owner)) return false;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        return cap != null && cap.isPossessing();
    }

    @Override
    public Status isTriggerable(LivingEntity owner) {
        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        if (cap == null || cap.hasToggled(this)) return Status.FAILURE;

        if (!JJKAbilities.hasToggled(owner, JJKAbilities.SWORD_ARMS.get())) return Status.FAILURE;

        return super.isTriggerable(owner);
    }

    @Override
    public Status isStillUsable(LivingEntity owner) {
        if (UltraSpinHandler.expired(owner)) return Status.FAILURE;

        if (!possessing(owner)) return Status.FAILURE;

        return Status.SUCCESS;
    }

    private static boolean possessing(LivingEntity owner) {
        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        return cap != null && cap.isPossessing();
    }

    @Override
    public boolean requiresPuppet() {
        return true;
    }

    @Override
    public boolean isReplacement() {
        return false;
    }

    @Override
    public Item getItem() {
        return JJKItems.ULTRA_SPIN.get();
    }

    @Override
    public Part getBodyPart() {
        return Part.BODY;
    }

    @Override
    public boolean hidesArms() {
        return true;
    }

    @Override
    public void run(LivingEntity owner) {
        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        if (cap == null) return;

        if (!cap.hasToggled(this)) {
            cap.toggle(this);
            return;
        }

        UltraSpinHandler.tick(owner);
    }

    @Override
    public void onEnabled(LivingEntity owner) {
        UltraSpinHandler.start(owner);

        sync(owner, true);
    }

    @Override
    public void onDisabled(LivingEntity owner) {
        UltraSpinHandler.stop(owner);

        sync(owner, false);
    }

    private static void sync(LivingEntity owner, boolean enabled) {
        if (!(owner instanceof ServerPlayer player)) return;
        if (!(player.level() instanceof ServerLevel level)) return;

        ISorcererData cap = player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        if (cap == null || !cap.hasPuppetRegister()) return;

        if (cap.isPossessing()) return;

        for (PuppetRecord record : cap.getPuppets()) {
            UUID id = record.getEntity();

            if (id == null) continue;
            if (!(level.getEntity(id) instanceof PuppetEntity puppet)) continue;

            puppet.setUltraSpin(enabled);
        }
    }

    @Override
    protected int getCooldown() {
        return COOLDOWN;
    }

    @Override
    public float getCost(LivingEntity owner) {
        return COST;
    }
}
