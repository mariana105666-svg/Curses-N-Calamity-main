package radon.jujutsu_kaisen.construction;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public class ConstructionEntry {
    private final Item item;
    private final @Nullable Potion potion;

    public ConstructionEntry(Item item, @Nullable Potion potion) {
        this.item = item;
        this.potion = potion;
    }

    public static ConstructionEntry of(Item item) {
        return new ConstructionEntry(item, null);
    }

    public static @Nullable ConstructionEntry read(FriendlyByteBuf buf) {
        Item item = Item.byId(buf.readVarInt());

        if (item == null) return null;

        if (!buf.readBoolean()) return new ConstructionEntry(item, null);

        Potion potion = ForgeRegistries.POTIONS.getValue(buf.readResourceLocation());

        if (potion == null) return null;

        return new ConstructionEntry(item, potion);
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(Item.getId(this.item));

        ResourceLocation potion = this.potion == null ? null : ForgeRegistries.POTIONS.getKey(this.potion);

        buf.writeBoolean(potion != null);

        if (potion != null) buf.writeResourceLocation(potion);
    }

    public static @Nullable ConstructionEntry load(CompoundTag nbt) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(nbt.getString("item")));

        if (item == null) return null;

        if (!nbt.contains("potion")) return new ConstructionEntry(item, null);

        Potion potion = ForgeRegistries.POTIONS.getValue(new ResourceLocation(nbt.getString("potion")));

        if (potion == null) return null;

        return new ConstructionEntry(item, potion);
    }

    public CompoundTag save() {
        CompoundTag nbt = new CompoundTag();

        ResourceLocation key = ForgeRegistries.ITEMS.getKey(this.item);

        nbt.putString("item", key == null ? "minecraft:air" : key.toString());

        if (this.potion != null) {
            ResourceLocation potion = ForgeRegistries.POTIONS.getKey(this.potion);

            if (potion != null) nbt.putString("potion", potion.toString());
        }
        return nbt;
    }

    public Item getItem() {
        return this.item;
    }

    public @Nullable Potion getPotion() {
        return this.potion;
    }

    public boolean isPotion() {
        return this.potion != null;
    }

    public ItemStack toStack(int count) {
        ItemStack stack = new ItemStack(this.item, count);

        if (this.potion != null) {
            PotionUtils.setPotion(stack, this.potion);
        }
        return stack;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof ConstructionEntry entry)) return false;

        return this.item == entry.item && this.potion == entry.potion;
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.item, this.potion);
    }
}
