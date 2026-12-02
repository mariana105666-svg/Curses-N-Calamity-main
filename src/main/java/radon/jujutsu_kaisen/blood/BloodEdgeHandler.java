package radon.jujutsu_kaisen.blood;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import radon.jujutsu_kaisen.util.HelperMethods;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.item.JJKItems;

@Mod.EventBusSubscriber(modid = JujutsuKaisen.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class BloodEdgeHandler {
    private static final int CHECK_INTERVAL = 20;

    public static void give(Player player) {
        if (has(player)) return;

        ItemStack stack = new ItemStack(JJKItems.BLOOD_EDGE.get());

        Inventory inventory = player.getInventory();

        if (player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty()) {
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            return;
        }

        if (!inventory.add(stack)) player.drop(stack, false);
    }

    public static void give(Mob mob) {
        if (mob.getMainHandItem().is(JJKItems.BLOOD_EDGE.get())) return;
        if (!mob.getMainHandItem().isEmpty()) return;

        mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(JJKItems.BLOOD_EDGE.get()));
        mob.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    public static void remove(LivingEntity owner) {
        if (owner.getMainHandItem().is(JJKItems.BLOOD_EDGE.get())) owner.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity owner = event.getEntity();

        if (owner instanceof Player) return;
        if (owner.level().isClientSide) return;
        if (owner.tickCount % CHECK_INTERVAL != 0) return;
        if (!owner.getMainHandItem().is(JJKItems.BLOOD_EDGE.get())) return;
        if (JJKAbilities.hasToggled(owner, JJKAbilities.BLOOD_EDGE.get())) return;

        remove(owner);
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getSource().getDirectEntity() instanceof LivingEntity attacker)) return;
        if (attacker instanceof Player) return;
        if (attacker.level().isClientSide) return;
        if (!attacker.getMainHandItem().is(JJKItems.BLOOD_EDGE.get())) return;
        if (!HelperMethods.isMelee(event.getSource())) return;

        BloodManipulationHandler.poison(attacker, event.getEntity());
    }

    public static boolean has(Player player) {
        Inventory inventory = player.getInventory();

        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (inventory.getItem(slot).is(JJKItems.BLOOD_EDGE.get())) return true;
        }
        return false;
    }

    public static void remove(Player player) {
        Inventory inventory = player.getInventory();

        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (inventory.getItem(slot).is(JJKItems.BLOOD_EDGE.get())) inventory.setItem(slot, ItemStack.EMPTY);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Player player = event.player;

        if (player.level().isClientSide) return;
        if (player.tickCount % CHECK_INTERVAL != 0) return;
        if (!player.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return;

        ISorcererData cap = player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        if (cap.hasToggled(JJKAbilities.BLOOD_EDGE.get())) return;

        remove(player);
    }
}
