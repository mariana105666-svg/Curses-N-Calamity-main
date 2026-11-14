package radon.jujutsu_kaisen.network.packet.c2s;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import radon.jujutsu_kaisen.construction.InsectArmorHandler;

import java.util.function.Supplier;

public class InsectFlightC2SPacket {
    public InsectFlightC2SPacket() {
    }

    public InsectFlightC2SPacket(FriendlyByteBuf buf) {
        this();
    }

    public void encode(FriendlyByteBuf buf) {
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();

        ctx.enqueueWork(() -> {
            ServerPlayer sender = ctx.getSender();

            if (sender != null) InsectArmorHandler.toggleFlight(sender);
        });
        ctx.setPacketHandled(true);
    }
}
