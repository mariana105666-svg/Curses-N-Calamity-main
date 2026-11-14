package radon.jujutsu_kaisen.construction;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class ConstructionDataLoader extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new Gson();

    public ConstructionDataLoader() {
        super(GSON, "jujutsu_kaisen/construction");
    }

    @Override
    protected void apply(@NotNull Map<ResourceLocation, JsonElement> objects, @NotNull ResourceManager manager, @NotNull ProfilerFiller profiler) {
        Map<ResourceLocation, Float> overrides = new HashMap<>();
        Map<ResourceLocation, Float> enchantments = new HashMap<>();
        Map<String, Float> potions = new HashMap<>();
        Set<ResourceLocation> denied = new HashSet<>();

        for (JsonElement element : objects.values()) {
            if (!element.isJsonObject()) continue;

            JsonObject root = element.getAsJsonObject();

            if (root.has("values") && root.get("values").isJsonObject()) {
                for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("values").entrySet()) {
                    ResourceLocation key = ResourceLocation.tryParse(entry.getKey());

                    if (key == null) continue;

                    overrides.put(key, entry.getValue().getAsFloat());
                }
            }

            if (root.has("enchantments") && root.get("enchantments").isJsonObject()) {
                for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("enchantments").entrySet()) {
                    ResourceLocation key = ResourceLocation.tryParse(entry.getKey());

                    if (key == null) continue;

                    enchantments.put(key, entry.getValue().getAsFloat());
                }
            }

            if (root.has("potions") && root.get("potions").isJsonObject()) {
                for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("potions").entrySet()) {
                    potions.put(entry.getKey(), entry.getValue().getAsFloat());
                }
            }

            if (root.has("denied") && root.get("denied").isJsonArray()) {
                for (JsonElement entry : root.getAsJsonArray("denied")) {
                    ResourceLocation key = ResourceLocation.tryParse(entry.getAsString());

                    if (key == null) continue;

                    denied.add(key);
                }
            }
        }
        ConstructionValues.accept(overrides, enchantments, potions, denied);
    }
}
