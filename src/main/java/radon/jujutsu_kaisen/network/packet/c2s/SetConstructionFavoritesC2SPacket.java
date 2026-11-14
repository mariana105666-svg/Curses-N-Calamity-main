package radon.jujutsu_kaisen.network.packet.c2s;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.construction.ConstructionFavorite;
import radon.jujutsu_kaisen.construction.ConstructionHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class SetConstructionFavoritesC2SPacket {
    private final List<ConstructionFavorite> favorites;

    public SetConstructionFavoritesC2SPacket(List<ConstructionFavorite> favorites) {
        this.favorites = favorites;
    }

    public SetConstructionFavoritesC2SPacket(FriendlyByteBuf buf) {
        int size = buf.readVarInt();

        this.favorites = new ArrayList<>();

        for (int i = 0; i < size; i++) {
            ConstructionFavorite favorite = ConstructionFavorite.read(buf);

            if (favorite == null) continue;

            this.favorites.add(favorite);
        }
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.favorites.size());

        for (ConstructionFavorite favorite : this.favorites) {
            favorite.write(buf);
        }
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();

        ctx.enqueueWork(() -> {
            ServerPlayer sender = ctx.getSender();

            if (sender == null) return;
            if (!ConstructionHandler.hasTechnique(sender)) return;

            List<ConstructionFavorite> valid = new ArrayList<>();

            for (ConstructionFavorite favorite : this.favorites) {
                if (!ConstructionHandler.isKnown(sender, favorite.getEntry())) continue;

                valid.add(favorite);
            }

            ISorcererData cap = sender.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();
            cap.setFavoriteItems(valid);
            cap.syncFull();
        });
        ctx.setPacketHandled(true);
    }
}
