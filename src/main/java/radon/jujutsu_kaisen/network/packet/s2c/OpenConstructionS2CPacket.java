package radon.jujutsu_kaisen.network.packet.s2c;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.registries.ForgeRegistries;
import radon.jujutsu_kaisen.client.ClientWrapper;
import radon.jujutsu_kaisen.construction.ConstructionEntry;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public class OpenConstructionS2CPacket {
    private final Map<ConstructionEntry, Float> catalogue;
    private final Map<Enchantment, Integer> levels;
    private final Map<Enchantment, Float> prices;

    public OpenConstructionS2CPacket(Map<ConstructionEntry, Float> catalogue, Map<Enchantment, Integer> levels, Map<Enchantment, Float> prices) {
        this.catalogue = catalogue;
        this.levels = levels;
        this.prices = prices;
    }

    public OpenConstructionS2CPacket(FriendlyByteBuf buf) {
        int entries = buf.readVarInt();

        this.catalogue = new HashMap<>();

        for (int i = 0; i < entries; i++) {
            ConstructionEntry entry = ConstructionEntry.read(buf);
            float price = buf.readFloat();

            if (entry == null) continue;

            this.catalogue.put(entry, price);
        }

        int enchantments = buf.readVarInt();

        this.levels = new HashMap<>();
        this.prices = new HashMap<>();

        for (int i = 0; i < enchantments; i++) {
            ResourceLocation key = buf.readResourceLocation();
            int level = buf.readVarInt();
            float price = buf.readFloat();

            Enchantment enchantment = ForgeRegistries.ENCHANTMENTS.getValue(key);

            if (enchantment == null) continue;

            this.levels.put(enchantment, level);
            this.prices.put(enchantment, price);
        }
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.catalogue.size());

        for (Map.Entry<ConstructionEntry, Float> entry : this.catalogue.entrySet()) {
            entry.getKey().write(buf);
            buf.writeFloat(entry.getValue());
        }

        buf.writeVarInt(this.levels.size());

        for (Map.Entry<Enchantment, Integer> entry : this.levels.entrySet()) {
            ResourceLocation key = ForgeRegistries.ENCHANTMENTS.getKey(entry.getKey());

            buf.writeResourceLocation(key == null ? new ResourceLocation("air") : key);
            buf.writeVarInt(entry.getValue());
            buf.writeFloat(this.prices.getOrDefault(entry.getKey(), 0.0F));
        }
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();

        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientWrapper.openConstruction(this.catalogue, this.levels, this.prices)));

        ctx.setPacketHandled(true);
    }
}
