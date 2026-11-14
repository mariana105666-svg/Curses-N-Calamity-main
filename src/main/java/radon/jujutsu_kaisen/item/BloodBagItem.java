package radon.jujutsu_kaisen.item;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.blood.BloodType;

import java.util.List;

public class BloodBagItem extends Item {
    private static final String KEY = "blood_type";

    public BloodBagItem(Properties pProperties) {
        super(pProperties);
    }

    public static ItemStack create(BloodType type) {
        ItemStack stack = new ItemStack(JJKItems.BLOOD_BAG.get());

        setType(stack, type);

        return stack;
    }

    public static void setType(ItemStack stack, BloodType type) {
        stack.getOrCreateTag().putString(KEY, type.name());
    }

    public static BloodType getType(ItemStack stack) {
        CompoundTag tag = stack.getTag();

        if (tag == null || !tag.contains(KEY)) return BloodType.SORCERER;

        try {
            return BloodType.valueOf(tag.getString(KEY));
        } catch (IllegalArgumentException ignored) {
            return BloodType.SORCERER;
        }
    }

    @Override
    public void appendHoverText(@NotNull ItemStack pStack, @Nullable Level pLevel, @NotNull List<Component> pTooltipComponents, @NotNull TooltipFlag pIsAdvanced) {
        super.appendHoverText(pStack, pLevel, pTooltipComponents, pIsAdvanced);

        pTooltipComponents.add(Component.translatable(String.format("tooltip.%s.blood_bag_type", JujutsuKaisen.MOD_ID),
                Component.translatable(String.format("blood_type.%s.%s", JujutsuKaisen.MOD_ID,
                        getType(pStack).name().toLowerCase()))).withStyle(ChatFormatting.GRAY));
    }
}
