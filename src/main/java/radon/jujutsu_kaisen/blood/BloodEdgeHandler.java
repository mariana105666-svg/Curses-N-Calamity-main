package radon.jujutsu_kaisen.blood;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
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
