package radon.jujutsu_kaisen.construction;

import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererGrade;
import radon.jujutsu_kaisen.config.ConfigHolder;
import radon.jujutsu_kaisen.item.JJKItems;
import radon.jujutsu_kaisen.item.CursedEnergyFleshItem;
import radon.jujutsu_kaisen.item.CursedSpiritOrbItem;
import radon.jujutsu_kaisen.item.JJKTiers;
import radon.jujutsu_kaisen.item.armor.InventoryCurseItem;
import radon.jujutsu_kaisen.item.base.CursedObjectItem;
import radon.jujutsu_kaisen.item.base.CursedToolItem;
import radon.jujutsu_kaisen.tags.JJKItemTags;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ConstructionValues {
    public static final float UNRESOLVED = -1.0F;

    private static final Map<ResourceLocation, Float> OVERRIDES = new HashMap<>();
    private static final Map<ResourceLocation, Float> ENCHANTMENTS = new HashMap<>();
    private static final Map<String, Float> POTION_OVERRIDES = new HashMap<>();
    private static final Set<ResourceLocation> DENIED = new HashSet<>();

    private static final Map<Item, Float> CACHE = new HashMap<>();
    private static final Map<Item, List<Recipe<?>>> OUTPUTS = new HashMap<>();
    private static final Map<ConstructionEntry, Float> POTIONS = new HashMap<>();

    private static boolean indexed;
    private static boolean brewed;

    public static void accept(Map<ResourceLocation, Float> overrides, Map<ResourceLocation, Float> enchantments,
                              Map<String, Float> potions, Set<ResourceLocation> denied) {
        OVERRIDES.clear();
        OVERRIDES.putAll(overrides);

        ENCHANTMENTS.clear();
        ENCHANTMENTS.putAll(enchantments);

        POTION_OVERRIDES.clear();
        POTION_OVERRIDES.putAll(potions);

        DENIED.clear();
        DENIED.addAll(denied);

        invalidate();
    }

    public static float enchantmentBase(Enchantment enchantment) {
        ResourceLocation key = ForgeRegistries.ENCHANTMENTS.getKey(enchantment);

        if (key != null) {
            Float override = ENCHANTMENTS.get(key);

            if (override != null) return override;
        }

        int weight = Math.max(1, enchantment.getRarity().getWeight());

        return ConfigHolder.SERVER.constructionEnchantmentCost.get().floatValue() * (10.0F / weight);
    }

    public static float enchantmentPrice(Enchantment enchantment, int level) {
        if (level <= 0) return 0.0F;

        return enchantmentBase(enchantment) * level * level;
    }

    public static void setOverride(ResourceLocation item, float value) {
        OVERRIDES.put(item, value);

        invalidate();
    }

    public static void clearOverride(ResourceLocation item) {
        OVERRIDES.remove(item);

        invalidate();
    }

    public static void invalidate() {
        CACHE.clear();
        OUTPUTS.clear();
        POTIONS.clear();

        indexed = false;
        brewed = false;
    }

    public static SorcererGrade maxToolGrade() {
        return SorcererGrade.GRADE_2;
    }

    public static float gradeMultiplier(Item item) {
        if (!(item instanceof CursedToolItem tool)) return 1.0F;

        float step = ConfigHolder.SERVER.constructionCursedToolGradeCost.get().floatValue();

        return (float) Math.pow(step, tool.getGrade().ordinal());
    }

    public static boolean isDenied(Item item) {
        if (item instanceof SpawnEggItem) return true;

        if (isCursed(item)) return true;

        ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);

        if (key != null && DENIED.contains(key)) return true;

        return new ItemStack(item).is(JJKItemTags.CONSTRUCTION_DENIED);
    }

    public static boolean isCursed(Item item) {
        if (item instanceof CursedToolItem tool) {
            return tool.getGrade().ordinal() > radon.jujutsu_kaisen.capability.data.sorcerer.SorcererGrade.GRADE_2.ordinal();
        }
        if (item == JJKItems.GREEN_HANDLE_KATANA.get()) return false;
        if (item instanceof CursedObjectItem) return true;
        if (item instanceof CursedEnergyFleshItem) return true;
        if (item instanceof CursedSpiritOrbItem) return true;
        if (item instanceof InventoryCurseItem) return true;
        if (item instanceof TieredItem tiered && tiered.getTier() == JJKTiers.CURSED_TOOL) return true;

        ItemStack stack = new ItemStack(item);

        return stack.is(JJKItemTags.CURSED_TOOL) || stack.is(JJKItemTags.CURSED_OBJECT);
    }

    private static void index(RecipeManager manager, RegistryAccess access) {
        if (indexed) return;

        indexed = true;

        for (Recipe<?> recipe : manager.getRecipes()) {
            if (recipe.isSpecial()) continue;

            ItemStack result;

            try {
                result = recipe.getResultItem(access);
            } catch (Throwable ignored) {
                continue;
            }

            if (result == null || result.isEmpty()) continue;

            OUTPUTS.computeIfAbsent(result.getItem(), ignored -> new ArrayList<>()).add(recipe);
        }
    }

    public static List<Recipe<?>> recipes(Item item, RecipeManager manager, RegistryAccess access) {
        index(manager, access);

        return OUTPUTS.getOrDefault(item, List.of());
    }

    public static Map<ConstructionEntry, Float> potions(RecipeManager manager, RegistryAccess access) {
        brew(manager, access);

        return POTIONS;
    }

    public static float potionPrice(ConstructionEntry entry, RecipeManager manager, RegistryAccess access) {
        if (!entry.isPotion()) return UNRESOLVED;

        Potion potion = entry.getPotion();

        if (potion == null) return UNRESOLVED;

        ResourceLocation key = ForgeRegistries.POTIONS.getKey(potion);

        if (key != null && DENIED.contains(key)) return UNRESOLVED;

        brew(manager, access);

        return POTIONS.getOrDefault(entry, UNRESOLVED);
    }

    private static void brew(RecipeManager manager, RegistryAccess access) {
        if (brewed) return;

        brewed = true;

        float markup = 1.0F + ConfigHolder.SERVER.constructionMarkup.get().floatValue() / 100.0F;

        float bottle = get(Items.GLASS_BOTTLE, manager, access);

        if (bottle == UNRESOLVED) return;

        List<ItemStack> reagents = new ArrayList<>();
        Map<Item, Float> reagentPrices = new HashMap<>();

        for (Item item : ForgeRegistries.ITEMS) {
            ItemStack stack = new ItemStack(item);

            if (!BrewingRecipeRegistry.isValidIngredient(stack)) continue;

            float price = get(item, manager, access);

            if (price == UNRESOLVED) continue;

            reagents.add(stack);
            reagentPrices.put(item, price);
        }

        ConstructionEntry water = new ConstructionEntry(Items.POTION, Potions.WATER);

        POTIONS.put(water, bottle * markup);

        boolean changed = true;

        while (changed) {
            changed = false;

            for (Map.Entry<ConstructionEntry, Float> entry : new ArrayList<>(POTIONS.entrySet())) {
                ItemStack input = entry.getKey().toStack(1);

                for (ItemStack reagent : reagents) {
                    ItemStack output = BrewingRecipeRegistry.getOutput(input, reagent);

                    if (output.isEmpty()) continue;

                    Potion brewed = PotionUtils.getPotion(output);

                    if (brewed == Potions.EMPTY) continue;

                    ConstructionEntry result = new ConstructionEntry(output.getItem(), brewed);

                    if (result.equals(entry.getKey())) continue;

                    float price = (entry.getValue() + reagentPrices.getOrDefault(reagent.getItem(), 0.0F)) * markup;

                    Float known = POTIONS.get(result);

                    if (known != null && known <= price) continue;

                    POTIONS.put(result, price);

                    changed = true;
                }
            }
        }

        float scale = ConfigHolder.SERVER.constructionPotionMultiplier.get().floatValue();
        float flat = ConfigHolder.SERVER.constructionPotionBase.get().floatValue();

        for (Map.Entry<ConstructionEntry, Float> entry : POTIONS.entrySet()) {
            if (entry.getKey().getPotion() == Potions.WATER) continue;

            entry.setValue(entry.getValue() * scale + flat);
        }

        float arrow = get(Items.ARROW, manager, access);

        if (arrow != UNRESOLVED) {
            for (Map.Entry<ConstructionEntry, Float> entry : new ArrayList<>(POTIONS.entrySet())) {
                if (entry.getKey().getItem() != Items.LINGERING_POTION) continue;

                Potion potion = entry.getKey().getPotion();

                if (potion == null) continue;

                POTIONS.put(new ConstructionEntry(Items.TIPPED_ARROW, potion),
                        (entry.getValue() + arrow * 8.0F) * markup / 8.0F);
            }
        }

        for (Map.Entry<String, Float> entry : POTION_OVERRIDES.entrySet()) {
            ConstructionEntry parsed = parse(entry.getKey());

            if (parsed == null) continue;

            POTIONS.put(parsed, entry.getValue());
        }

        POTIONS.entrySet().removeIf(entry -> {
            Potion potion = entry.getKey().getPotion();

            if (potion == null) return true;

            ResourceLocation key = ForgeRegistries.POTIONS.getKey(potion);

            return key != null && DENIED.contains(key);
        });
    }

    private static @Nullable ConstructionEntry parse(String key) {
        String[] parts = key.split(" ");

        if (parts.length != 2) return null;

        ResourceLocation container = ResourceLocation.tryParse(parts[0]);
        ResourceLocation potion = ResourceLocation.tryParse(parts[1]);

        if (container == null || potion == null) return null;

        Item item = ForgeRegistries.ITEMS.getValue(container);
        Potion value = ForgeRegistries.POTIONS.getValue(potion);

        if (item == null || value == null) return null;

        return new ConstructionEntry(item, value);
    }

    public static float get(Item item, RecipeManager manager, RegistryAccess access) {
        if (isDenied(item)) return UNRESOLVED;

        if (item == JJKItems.GREEN_HANDLE_KATANA.get()) {
            return ConfigHolder.SERVER.constructionCursedToolBaseValue.get().floatValue();
        }

        index(manager, access);

        float value = resolve(item, access, new HashSet<>());

        if (value == UNRESOLVED) return UNRESOLVED;

        return value * gradeMultiplier(item);
    }

    private static float base(Item item) {
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);

        if (key != null) {
            Float override = OVERRIDES.get(key);

            if (override != null) return override;
        }

        if (item instanceof CursedToolItem) {
            return ConfigHolder.SERVER.constructionCursedToolBaseValue.get().floatValue();
        }
        return ConfigHolder.SERVER.constructionBaseValue.get().floatValue();
    }

    private static float resolve(Item item, RegistryAccess access, Set<Item> path) {
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);

        if (key != null) {
            Float override = OVERRIDES.get(key);

            if (override != null) return override;
        }

        Float cached = CACHE.get(item);

        if (cached != null) return cached;

        if (!path.add(item)) return UNRESOLVED;

        List<Recipe<?>> recipes = OUTPUTS.getOrDefault(item, List.of());

        float best = UNRESOLVED;

        for (Recipe<?> recipe : recipes) {
            float value = cost(recipe, access, path);

            if (value == UNRESOLVED) continue;
            if (best != UNRESOLVED && value >= best) continue;

            best = value;
        }

        path.remove(item);

        if (best == UNRESOLVED) {
            if (!recipes.isEmpty()) return UNRESOLVED;

            best = base(item);
        }

        CACHE.put(item, best);

        return best;
    }

    private static float cost(Recipe<?> recipe, RegistryAccess access, Set<Item> path) {
        float total = 0.0F;

        for (Ingredient ingredient : recipe.getIngredients()) {
            if (ingredient.isEmpty()) continue;

            ItemStack[] options = ingredient.getItems();

            if (options.length == 0) continue;

            float cheapest = UNRESOLVED;

            for (ItemStack option : options) {
                if (option.isEmpty()) continue;

                float value = resolve(option.getItem(), access, path);

                if (value == UNRESOLVED) continue;
                if (cheapest != UNRESOLVED && value >= cheapest) continue;

                cheapest = value;
            }

            if (cheapest == UNRESOLVED) return UNRESOLVED;

            total += cheapest;
        }

        if (total <= 0.0F) return UNRESOLVED;

        int count = Math.max(1, recipe.getResultItem(access).getCount());

        float markup = 1.0F + ConfigHolder.SERVER.constructionMarkup.get().floatValue() / 100.0F;

        return total * markup / count;
    }
}
