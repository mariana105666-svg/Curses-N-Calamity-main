package radon.jujutsu_kaisen.network.packet.s2c;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncBloodClotS2CPacket {
    private final float clot;
    private final float max;

    public SyncBloodClotS2CPacket(float clot, float max) {
        this.clot = clot;
        this.max = max;
    }

    public SyncBloodClotS2CPacket(FriendlyByteBuf buf) {
        this(buf.readFloat(), buf.readFloat());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeFloat(this.clot);
        buf.writeFloat(this.max);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();

        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                radon.jujutsu_kaisen.client.ClientBloodClotHandler.set(this.clot, this.max)));
        ctx.setPacketHandled(true);
    }
}
