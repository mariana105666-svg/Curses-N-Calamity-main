package radon.jujutsu_kaisen.event;

import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.entity.TestDummyEntity;
import radon.jujutsu_kaisen.network.PacketHandler;
import radon.jujutsu_kaisen.network.packet.s2c.DamageNumberS2CPacket;

@Mod.EventBusSubscriber(modid = JujutsuKaisen.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class TestDummyEventHandler {
    private TestDummyEventHandler() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof TestDummyEntity dummy)) return;
        if (dummy.level().isClientSide) return;

        float amount = event.getAmount();

        if (amount <= 0.0F) return;

        dummy.addDamage(amount);

        PacketHandler.sendToTracking(new DamageNumberS2CPacket(dummy.getX(),
                dummy.getY() + dummy.getBbHeight(), dummy.getZ(), amount), dummy);
    }
}
