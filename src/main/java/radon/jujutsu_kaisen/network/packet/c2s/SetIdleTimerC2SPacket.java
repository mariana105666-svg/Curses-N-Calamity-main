package radon.jujutsu_kaisen.network.packet.c2s;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import radon.jujutsu_kaisen.ability.idle_transfiguration.SoulDecimation;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;

import java.util.function.Supplier;

public class SetIdleTimerC2SPacket {
    private final int seconds;

    public SetIdleTimerC2SPacket(int seconds) {
        this.seconds = seconds;
    }

    public SetIdleTimerC2SPacket(FriendlyByteBuf buf) {
        this.seconds = buf.readVarInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.seconds);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();

        ctx.enqueueWork(() -> {
            ServerPlayer sender = ctx.getSender();

            if (sender == null || !SoulDecimation.isValidTimer(this.seconds)) return;

            ISorcererData cap = sender.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

            if (cap == null) return;

            cap.setIdleTimer(this.seconds);
        });

        ctx.setPacketHandled(true);
    }
}
