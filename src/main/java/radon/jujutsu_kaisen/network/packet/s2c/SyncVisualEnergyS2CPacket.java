package radon.jujutsu_kaisen.network.packet.s2c;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import radon.jujutsu_kaisen.client.visual.ClientVisualHandler;

import java.util.UUID;
import java.util.function.Supplier;

public class SyncVisualEnergyS2CPacket {
    private final UUID identifier;
    private final float energy;

    public SyncVisualEnergyS2CPacket(UUID identifier, float energy) {
        this.identifier = identifier;
        this.energy = energy;
    }

    public SyncVisualEnergyS2CPacket(FriendlyByteBuf buf) {
        this(buf.readUUID(), buf.readFloat());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(this.identifier);
        buf.writeFloat(this.energy);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();

        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientVisualHandler.energy(this.identifier, this.energy)));
        ctx.setPacketHandled(true);
    }
}
