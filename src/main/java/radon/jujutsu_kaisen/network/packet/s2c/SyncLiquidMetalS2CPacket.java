package radon.jujutsu_kaisen.network.packet.s2c;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import radon.jujutsu_kaisen.client.ClientWrapper;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

public class SyncLiquidMetalS2CPacket {
    private final UUID owner;
    private final boolean away;
    private final List<Vec3> sources;

    public SyncLiquidMetalS2CPacket(UUID owner, boolean away, List<Vec3> sources) {
        this.owner = owner;
        this.away = away;
        this.sources = sources;
    }

    public SyncLiquidMetalS2CPacket(FriendlyByteBuf buf) {
        this.owner = buf.readUUID();
        this.away = buf.readBoolean();

        int count = buf.readVarInt();

        this.sources = new ArrayList<>(count);

        for (int i = 0; i < count; i++) {
            this.sources.add(new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()));
        }
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(this.owner);
        buf.writeBoolean(this.away);
        buf.writeVarInt(this.sources.size());

        for (Vec3 source : this.sources) {
            buf.writeDouble(source.x);
            buf.writeDouble(source.y);
            buf.writeDouble(source.z);
        }
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();

        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientWrapper.receiveLiquidMetal(this.owner, this.away, this.sources)));

        ctx.setPacketHandled(true);
    }
}
