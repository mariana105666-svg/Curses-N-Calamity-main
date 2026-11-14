package radon.jujutsu_kaisen.network.packet.c2s;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.construction.ConstructionFavorite;
import radon.jujutsu_kaisen.construction.ConstructionHandler;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class QuickConstructC2SPacket {
    private final int slot;

    public QuickConstructC2SPacket(int slot) {
        this.slot = slot;
    }

    public QuickConstructC2SPacket(FriendlyByteBuf buf) {
        this.slot = buf.readVarInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.slot);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();

        ctx.enqueueWork(() -> {
            ServerPlayer sender = ctx.getSender();

            if (sender == null) return;
            if (!ConstructionHandler.hasTechnique(sender)) return;

            ISorcererData cap = sender.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

            List<ConstructionFavorite> favorites = cap.getFavoriteItems();

            if (this.slot < 0 || this.slot >= favorites.size()) {
                sender.sendSystemMessage(Component.translatable(String.format("chat.%s.construction_no_favorite", JujutsuKaisen.MOD_ID),
                        this.slot + 1));
                return;
            }

            ConstructionFavorite favorite = favorites.get(this.slot);

            ConstructionHandler.construct(sender, favorite.getEntry(), favorite.getCount(), Map.of());
        });
        ctx.setPacketHandled(true);
    }
}
