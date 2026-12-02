package radon.jujutsu_kaisen.ability.puppet_manipulation;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.ability.AbilityHandler;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.ability.MenuType;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.ability.base.ITransformation;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.damage.JJKDamageSources;
import radon.jujutsu_kaisen.entity.PuppetEntity;
import radon.jujutsu_kaisen.item.JJKItems;
import radon.jujutsu_kaisen.puppet.PuppetRecord;
import radon.jujutsu_kaisen.util.HelperMethods;

import java.util.UUID;

public class ShieldArms extends Ability implements Ability.IToggled, ITransformation {
    public static final float REDUCTION = 0.15F;
    public static final float THORNS = 4.0F;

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
        return ActivationType.TOGGLED;
    }

    @Override
    public MenuType getMenuType() {
        return MenuType.RADIAL;
    }

    @Override
    public boolean isValid(LivingEntity owner) {
        if (!super.isValid(owner)) return false;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        return cap != null && cap.hasPuppetRegister() && !cap.getPuppets().isEmpty();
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
        return JJKItems.SHIELD_ARMS.get();
    }

    @Override
    public Part getBodyPart() {
        return Part.BODY;
    }

    @Override
    public void run(LivingEntity owner) {
    }

    @Override
    public void onEnabled(LivingEntity owner) {
        AbilityHandler.untrigger(owner, JJKAbilities.SWORD_ARMS.get());

        sync(owner, true);
    }

    @Override
    public void onDisabled(LivingEntity owner) {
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

            puppet.setShieldArms(enabled);
        }
    }

    @Override
    public float getCost(LivingEntity owner) {
        return 0.0F;
    }

    public static boolean isShielded(LivingEntity entity) {
        if (entity instanceof PuppetEntity puppet) return puppet.hasShieldArms();

        ISorcererData cap = entity.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        return cap != null && cap.isPossessing() && cap.hasToggled(JJKAbilities.SHIELD_ARMS.get());
    }

    @Mod.EventBusSubscriber(modid = JujutsuKaisen.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class ShieldArmsForgeEvents {
        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void onLivingDamage(LivingDamageEvent event) {
            LivingEntity victim = event.getEntity();

            if (victim.level().isClientSide) return;

            if (!isShielded(victim)) return;

            DamageSource source = event.getSource();

            if (source.is(JJKDamageSources.SELF) || JJKDamageSources.isBlood(source)) return;

            event.setAmount(event.getAmount() * (1.0F - REDUCTION));

            if (!HelperMethods.isMelee(source)) return;

            if (!(source.getEntity() instanceof LivingEntity attacker) || attacker == victim) return;

            attacker.hurt(JJKDamageSources.jujutsuAttack(victim, JJKAbilities.SHIELD_ARMS.get()), THORNS);
        }
    }
}
