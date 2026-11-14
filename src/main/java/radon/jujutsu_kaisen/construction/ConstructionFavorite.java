package radon.jujutsu_kaisen.construction;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import org.jetbrains.annotations.Nullable;

public class ConstructionFavorite {
    private final ConstructionEntry entry;
    private final int count;

    public ConstructionFavorite(ConstructionEntry entry, int count) {
        this.entry = entry;
        this.count = Math.max(1, count);
    }

    public static @Nullable ConstructionFavorite read(FriendlyByteBuf buf) {
        ConstructionEntry entry = ConstructionEntry.read(buf);
        int count = buf.readVarInt();

        if (entry == null) return null;

        return new ConstructionFavorite(entry, count);
    }

    public void write(FriendlyByteBuf buf) {
        this.entry.write(buf);
        buf.writeVarInt(this.count);
    }

    public static @Nullable ConstructionFavorite load(CompoundTag nbt) {
        ConstructionEntry entry = ConstructionEntry.load(nbt);

        if (entry == null) return null;

        return new ConstructionFavorite(entry, nbt.getInt("count"));
    }

    public CompoundTag save() {
        CompoundTag nbt = this.entry.save();
        nbt.putInt("count", this.count);

        return nbt;
    }

    public ConstructionEntry getEntry() {
        return this.entry;
    }

    public int getCount() {
        return this.count;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof ConstructionFavorite favorite)) return false;

        return this.entry.equals(favorite.entry);
    }

    @Override
    public int hashCode() {
        return this.entry.hashCode();
    }
}
