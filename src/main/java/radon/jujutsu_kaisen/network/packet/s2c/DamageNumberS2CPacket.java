package radon.jujutsu_kaisen.network.packet.s2c;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import radon.jujutsu_kaisen.client.damage.DamageNumberHandler;

import java.util.function.Supplier;

public class DamageNumberS2CPacket {
    private final double x;
    private final double y;
    private final double z;
    private final float amount;

    public DamageNumberS2CPacket(double x, double y, double z, float amount) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.amount = amount;
    }

    public DamageNumberS2CPacket(FriendlyByteBuf buf) {
        this(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeDouble(this.x);
        buf.writeDouble(this.y);
        buf.writeDouble(this.z);
        buf.writeFloat(this.amount);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();

        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                DamageNumberHandler.add(this.x, this.y, this.z, this.amount)));
        ctx.setPacketHandled(true);
    }
}
