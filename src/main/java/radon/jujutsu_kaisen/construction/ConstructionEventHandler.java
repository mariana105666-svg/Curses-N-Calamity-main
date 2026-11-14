package radon.jujutsu_kaisen.construction;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.config.ConfigHolder;
import radon.jujutsu_kaisen.util.RotationUtil;

@Mod.EventBusSubscriber(modid = JujutsuKaisen.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ConstructionEventHandler {
    private static final int INTERVAL = 20;

    @SubscribeEvent
    public static void onAddReloadListener(AddReloadListenerEvent event) {
        event.addListener(new ConstructionDataLoader());
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % INTERVAL != 0) return;
        if (!ConstructionHandler.hasTechnique(player)) return;

        boolean learned = false;

        for (ItemStack stack : player.getInventory().items) {
            if (stack.isEmpty()) continue;

            learned |= study(player, stack);
        }

        for (ItemStack stack : player.getInventory().armor) {
            if (stack.isEmpty()) continue;

            learned |= study(player, stack);
        }

        ItemStack seen = look(player);

        if (seen != null && !seen.isEmpty()) {
            learned |= study(player, seen);
        }

        if (!learned) return;

        ISorcererData cap = player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();
        cap.syncFull();
    }

    private static boolean study(ServerPlayer player, ItemStack stack) {
        boolean learned = ConstructionHandler.learn(player, stack.getItem());

        learned |= ConstructionHandler.learnEnchantments(player, stack);
        learned |= ConstructionHandler.learnPotion(player, stack);

        return learned;
    }

    private static ItemStack look(ServerPlayer player) {
        double range = ConfigHolder.SERVER.constructionLearnRange.get();

        Vec3 start = player.getEyePosition();
        Vec3 end = start.add(player.getLookAngle().scale(range));

        HitResult result = RotationUtil.getHitResult(player, start, end);

        if (result.getType() == HitResult.Type.ENTITY) {
            Entity entity = ((EntityHitResult) result).getEntity();

            if (entity instanceof ItemEntity item) {
                return item.getItem();
            }

            if (entity instanceof ItemFrame frame && !frame.getItem().isEmpty()) {
                return frame.getItem();
            }
            return null;
        }

        if (result.getType() != HitResult.Type.BLOCK) return null;

        BlockPos pos = ((BlockHitResult) result).getBlockPos();
        BlockState state = player.level().getBlockState(pos);

        return state.getBlock().getCloneItemStack(player.level(), pos, state);
    }
}
