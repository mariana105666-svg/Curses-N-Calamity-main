package radon.jujutsu_kaisen.entity;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.entity.base.DomainExpansionEntity;

@Mod.EventBusSubscriber(modid = JujutsuKaisen.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class UltimatePuppetEvents {
    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        LivingEntity target = event.getNewTarget();

        if (target == null) return;
        if (!(target.getVehicle() instanceof UltimatePuppetEntity puppet)) return;
        if (event.getEntity() == puppet) return;

        event.setNewTarget(puppet);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingAttack(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();

        if (victim.level().isClientSide) return;
        if (!(victim.getVehicle() instanceof UltimatePuppetEntity puppet) || !puppet.isAlive()) return;

        DamageSource source = event.getSource();
        Entity attacker = source.getEntity();

        if (attacker == null || attacker == victim || attacker == puppet) return;
        if (source.getDirectEntity() instanceof DomainExpansionEntity) return;
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;

        event.setCanceled(true);

        puppet.hurt(source, event.getAmount());
    }
}
