package radon.jujutsu_kaisen.item.crafting;

import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import radon.jujutsu_kaisen.item.JJKItems;
import radon.jujutsu_kaisen.item.JJKRecipeSerializers;
import radon.jujutsu_kaisen.item.JujutsuRebirthItem;

public class JujutsuRebirthRecipe extends ShapedRecipe {
    private static final int SIZE = 3;

    public JujutsuRebirthRecipe(ResourceLocation pId, CraftingBookCategory pCategory) {
        super(pId, "", pCategory, SIZE, SIZE, pattern(), new ItemStack(JJKItems.JUJUTSU_REBIRTH.get()));
    }

    private static NonNullList<Ingredient> pattern() {
        Ingredient diamond = Ingredient.of(Items.DIAMOND);
        Ingredient gold = Ingredient.of(Items.GOLD_INGOT);
        Ingredient star = Ingredient.of(Items.NETHER_STAR);

        return NonNullList.of(Ingredient.EMPTY,
                diamond, diamond, diamond,
                gold, star, gold,
                gold, gold, gold);
    }

    @Override
    public boolean matches(@NotNull CraftingContainer pContainer, @NotNull Level pLevel) {
        return JujutsuRebirthItem.isEnabled() && super.matches(pContainer, pLevel);
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return JJKRecipeSerializers.JUJUTSU_REBIRTH.get();
    }
}
