package radon.jujutsu_kaisen.network.packet.c2s;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import radon.jujutsu_kaisen.construction.ConstructionEntry;
import radon.jujutsu_kaisen.construction.ConstructionHandler;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

public class ConstructItemC2SPacket {
    private final ConstructionEntry entry;
    private final int count;
    private final Map<ResourceLocation, Integer> enchantments;

    public ConstructItemC2SPacket(ConstructionEntry entry, int count, Map<ResourceLocation, Integer> enchantments) {
        this.entry = entry;
        this.count = count;
        this.enchantments = enchantments;
    }

    public ConstructItemC2SPacket(FriendlyByteBuf buf) {
        this.entry = ConstructionEntry.read(buf);
        this.count = buf.readVarInt();

        int size = buf.readVarInt();

        this.enchantments = new LinkedHashMap<>();

        for (int i = 0; i < size; i++) {
            this.enchantments.put(buf.readResourceLocation(), buf.readVarInt());
        }
    }

    public void encode(FriendlyByteBuf buf) {
        this.entry.write(buf);
        buf.writeVarInt(this.count);
        buf.writeVarInt(this.enchantments.size());

        for (Map.Entry<ResourceLocation, Integer> entry : this.enchantments.entrySet()) {
            buf.writeResourceLocation(entry.getKey());
            buf.writeVarInt(entry.getValue());
        }
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();

        ctx.enqueueWork(() -> {
            ServerPlayer sender = ctx.getSender();

            if (sender == null) return;
            if (this.entry == null) return;

            ConstructionHandler.construct(sender, this.entry, this.count, this.enchantments);
        });
        ctx.setPacketHandled(true);
    }
}
