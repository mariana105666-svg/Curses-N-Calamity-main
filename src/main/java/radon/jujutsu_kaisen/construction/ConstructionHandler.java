package radon.jujutsu_kaisen.construction;

import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraftforge.registries.ForgeRegistries;
import radon.jujutsu_kaisen.capability.data.sorcerer.CursedTechnique;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.config.ConfigHolder;
import radon.jujutsu_kaisen.tags.JJKItemTags;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

public class ConstructionHandler {
    public static boolean hasTechnique(Player player) {
        if (!player.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return false;

        ISorcererData cap = player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        return cap.getTechniques().contains(CursedTechnique.CONSTRUCTION);
    }

    public static boolean isInRecipeBook(ServerPlayer player, Item item) {
        RecipeManager manager = player.server.getRecipeManager();
        RegistryAccess access = player.server.registryAccess();

        for (Recipe<?> recipe : ConstructionValues.recipes(item, manager, access)) {
            if (player.getRecipeBook().contains(recipe.getId())) return true;
        }
        return false;
    }

    public static boolean isKnown(ServerPlayer player, Item item) {
        ISorcererData cap = player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);

        if (key == null) return false;
        if (cap.hasLearnedItem(key)) return true;
        if (!ConfigHolder.SERVER.constructionRequireRecipeBook.get()) return false;

        return isInRecipeBook(player, item);
    }

    public static float price(ServerPlayer player, Item item) {
        return ConstructionValues.get(item, player.server.getRecipeManager(), player.server.registryAccess());
    }

    public static float experienceToMake(float price) {
        return (float) (ConfigHolder.SERVER.constructionMakeExperience.get() * price);
    }

    public static boolean hasExperienceToMake(ISorcererData cap, float price) {
        float required = experienceToMake(price);

        return required <= 0.0F || cap.getExperience() >= required;
    }

    public static boolean hasExperienceToLearn(ISorcererData cap, float price) {
        float required = (float) (ConfigHolder.SERVER.constructionLearnExperience.get() * price);

        return required <= 0.0F || cap.getExperience() >= required;
    }

    public static Map<Item, Float> catalogue(ServerPlayer player) {
        Map<Item, Float> result = new HashMap<>();

        if (!hasTechnique(player)) return result;

        RecipeManager manager = player.server.getRecipeManager();
        RegistryAccess access = player.server.registryAccess();

        ISorcererData cap = player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        boolean book = ConfigHolder.SERVER.constructionRequireRecipeBook.get();

        for (Item item : ForgeRegistries.ITEMS) {
            if (ConstructionValues.isDenied(item)) continue;

            ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);

            if (key == null) continue;

            if (!cap.hasLearnedItem(key) && !(book && isInRecipeBook(player, item))) continue;

            float price = ConstructionValues.get(item, manager, access);

            if (price <= 0.0F) continue;

            result.put(item, price);
        }
        return result;
    }

    public static String potionKey(ConstructionEntry entry) {
        ResourceLocation item = ForgeRegistries.ITEMS.getKey(entry.getItem());
        Potion potion = entry.getPotion();

        if (item == null || potion == null) return "";

        ResourceLocation key = ForgeRegistries.POTIONS.getKey(potion);

        return key == null ? "" : item + " " + key;
    }

    public static float price(ServerPlayer player, ConstructionEntry entry) {
        if (entry.isPotion()) {
            return ConstructionValues.potionPrice(entry, player.server.getRecipeManager(), player.server.registryAccess());
        }
        return price(player, entry.getItem());
    }

    public static boolean isKnown(ServerPlayer player, ConstructionEntry entry) {
        if (!entry.isPotion()) {
            if (ConstructionValues.isDenied(entry.getItem())) return false;

            return isKnown(player, entry.getItem());
        }

        ISorcererData cap = player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        String key = potionKey(entry);

        return !key.isEmpty() && cap.hasLearnedPotion(key);
    }

    public static Map<ConstructionEntry, Float> potionCatalogue(ServerPlayer player) {
        Map<ConstructionEntry, Float> result = new HashMap<>();

        if (!hasTechnique(player)) return result;

        ISorcererData cap = player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        Map<ConstructionEntry, Float> all = ConstructionValues.potions(player.server.getRecipeManager(), player.server.registryAccess());

        for (Map.Entry<ConstructionEntry, Float> entry : all.entrySet()) {
            String key = potionKey(entry.getKey());

            if (key.isEmpty()) continue;
            if (!cap.hasLearnedPotion(key)) continue;

            float price = ConstructionValues.potionPrice(entry.getKey(), player.server.getRecipeManager(), player.server.registryAccess());

            if (price <= 0.0F) continue;

            result.put(entry.getKey(), price);
        }
        return result;
    }

    public static boolean learnPotion(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) return false;

        Potion potion = PotionUtils.getPotion(stack);

        if (potion == Potions.EMPTY) return false;

        ConstructionEntry entry = new ConstructionEntry(stack.getItem(), potion);

        float price = ConstructionValues.potionPrice(entry, player.server.getRecipeManager(), player.server.registryAccess());

        if (price <= 0.0F) return false;

        ISorcererData cap = player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        String key = potionKey(entry);

        if (key.isEmpty()) return false;
        if (cap.hasLearnedPotion(key)) return false;
        if (!hasExperienceToLearn(cap, price)) return false;

        return cap.learnPotion(key);
    }

    public static boolean construct(ServerPlayer player, ConstructionEntry entry, int count, Map<ResourceLocation, Integer> enchantments) {
        if (!hasTechnique(player)) return false;
        if (!isKnown(player, entry)) return false;

        float unit = price(player, entry);

        if (unit <= 0.0F) return false;

        ISorcererData cap = player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        count = Math.max(1, Math.min(count, entry.getItem().getMaxStackSize()));

        ItemStack stack = entry.toStack(count);

        Map<Enchantment, Integer> applied = new LinkedHashMap<>();

        for (Map.Entry<ResourceLocation, Integer> requested : enchantments.entrySet()) {
            Enchantment enchantment = ForgeRegistries.ENCHANTMENTS.getValue(requested.getKey());

            if (enchantment == null) continue;

            int level = requested.getValue();

            if (level <= 0) continue;
            if (cap.getLearnedEnchantmentLevel(requested.getKey()) < level) return false;
            if (!enchantment.canEnchant(stack)) return false;

            for (Enchantment other : applied.keySet()) {
                if (!other.isCompatibleWith(enchantment)) return false;
            }

            applied.put(enchantment, level);

            unit += ConstructionValues.enchantmentPrice(enchantment, level);
        }

        if (!applied.isEmpty() && count > 1) {
            count = 1;
            stack = entry.toStack(1);
        }

        if (!hasExperienceToMake(cap, unit)) {
            player.sendSystemMessage(Component.translatable(String.format("chat.%s.construction_experience", JujutsuKaisen.MOD_ID),
                    Math.round(experienceToMake(unit)), Math.round(cap.getExperience())));
            return false;
        }

        float total = unit * count;

        if (cap.getEnergy() < total) {
            player.sendSystemMessage(Component.translatable(String.format("chat.%s.construction_energy", JujutsuKaisen.MOD_ID)));
            return false;
        }

        for (Map.Entry<Enchantment, Integer> applying : applied.entrySet()) {
            stack.enchant(applying.getKey(), applying.getValue());
        }

        if (stack.is(JJKItemTags.LIQUID_METAL_SOURCE)) {
            cap.addConstructedMetal(count);
            cap.addMetalFormingMastery(ISorcererData.METAL_FORMING_PER_ITEM * count);
        }

        if (!player.addItem(stack)) {
            player.drop(stack, false);
        }

        cap.useEnergy(total);
        cap.syncFull();

        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                applied.isEmpty() ? SoundEvents.AMETHYST_BLOCK_RESONATE : SoundEvents.ENCHANTMENT_TABLE_USE,
                SoundSource.PLAYERS, 0.7F, 1.2F);

        return true;
    }

    public static Map<Enchantment, Integer> enchantments(ServerPlayer player) {
        Map<Enchantment, Integer> result = new HashMap<>();

        if (!hasTechnique(player)) return result;

        ISorcererData cap = player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        for (Map.Entry<ResourceLocation, Integer> entry : cap.getLearnedEnchantments().entrySet()) {
            Enchantment enchantment = ForgeRegistries.ENCHANTMENTS.getValue(entry.getKey());

            if (enchantment == null) continue;
            if (entry.getValue() <= 0) continue;

            result.put(enchantment, entry.getValue());
        }
        return result;
    }

    public static boolean learnEnchantments(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) return false;

        Map<Enchantment, Integer> found = EnchantmentHelper.getEnchantments(stack);

        if (found.isEmpty()) return false;

        ISorcererData cap = player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        boolean changed = false;

        for (Map.Entry<Enchantment, Integer> entry : found.entrySet()) {
            ResourceLocation key = ForgeRegistries.ENCHANTMENTS.getKey(entry.getKey());

            if (key == null) continue;

            int level = entry.getValue();

            if (level <= 0) continue;
            if (cap.getLearnedEnchantmentLevel(key) >= level) continue;
            if (!hasExperienceToLearn(cap, ConstructionValues.enchantmentPrice(entry.getKey(), level))) continue;

            changed |= cap.learnEnchantment(key, level);
        }
        return changed;
    }

    public static boolean learn(ServerPlayer player, Item item) {
        if (ConstructionValues.isDenied(item)) return false;

        ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);

        if (key == null) return false;

        ISorcererData cap = player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        if (cap.hasLearnedItem(key)) return false;

        float price = price(player, item);

        if (price <= 0.0F) return false;
        if (!hasExperienceToLearn(cap, price)) return false;

        return cap.learnItem(key);
    }
}
