package radon.jujutsu_kaisen.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.entity.effect.SlicingExorcismStreamEntity;

@Mod.EventBusSubscriber(modid = JujutsuKaisen.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class BloodStreamLockHandler {
    private static SlicingExorcismStreamEntity firing(LocalPlayer player) {
        if (Minecraft.getInstance().level == null) return null;

        for (Entity entity : Minecraft.getInstance().level.entitiesForRendering()) {
            if (!(entity instanceof SlicingExorcismStreamEntity stream)) continue;
            if (stream.getStreamOwner() != player) continue;
            if (stream.getFade() < 1.0F) continue;

            return stream;
        }
        return null;
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (!(event.getEntity() instanceof LocalPlayer player)) return;

        SlicingExorcismStreamEntity stream = firing(player);

        if (stream == null) return;

        event.getInput().forwardImpulse = 0.0F;
        event.getInput().leftImpulse = 0.0F;
        event.getInput().up = false;
        event.getInput().down = false;
        event.getInput().left = false;
        event.getInput().right = false;
        event.getInput().jumping = false;

        player.setYRot(stream.getYRot());
        player.yRotO = stream.getYRot();
        player.setYHeadRot(stream.getYRot());
        player.yHeadRotO = stream.getYRot();
        player.setXRot(stream.getXRot());
        player.xRotO = stream.getXRot();
    }
}
