package radon.jujutsu_kaisen.client.ability;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.loading.FMLPaths;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.ability.base.Ability;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public class AbilityKeybinds {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE = "cnc-ability-keybinds.json";

    private static final Map<ResourceLocation, InputConstants.Key> BINDS = new LinkedHashMap<>();

    private static boolean loaded;

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve(FILE);
    }

    private static void load() {
        if (loaded) return;

        loaded = true;

        Path path = file();

        if (!Files.exists(path)) return;

        try (Reader reader = Files.newBufferedReader(path)) {
            JsonObject json = GSON.fromJson(reader, JsonObject.class);

            if (json == null) return;

            for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
                ResourceLocation identifier = ResourceLocation.tryParse(entry.getKey());

                if (identifier == null) continue;

                try {
                    BINDS.put(identifier, InputConstants.getKey(entry.getValue().getAsString()));
                } catch (Exception ignored) {
                }
            }
        } catch (Exception exception) {
            LOGGER.warn("Failed to load ability keybinds", exception);
        }
    }

    private static void save() {
        JsonObject json = new JsonObject();

        for (Map.Entry<ResourceLocation, InputConstants.Key> entry : BINDS.entrySet()) {
            json.addProperty(entry.getKey().toString(), entry.getValue().getName());
        }

        try (Writer writer = Files.newBufferedWriter(file())) {
            GSON.toJson(json, writer);
        } catch (Exception exception) {
            LOGGER.warn("Failed to save ability keybinds", exception);
        }
    }

    public static @Nullable InputConstants.Key get(Ability ability) {
        load();

        return BINDS.get(JJKAbilities.getKey(ability));
    }

    public static void set(Ability ability, @Nullable InputConstants.Key key) {
        load();

        ResourceLocation identifier = JJKAbilities.getKey(ability);

        if (key == null || key == InputConstants.UNKNOWN) {
            BINDS.remove(identifier);
        } else {
            BINDS.values().removeIf(existing -> existing.equals(key));
            BINDS.put(identifier, key);
        }
        save();
    }

    public static @Nullable Ability find(InputConstants.Key key) {
        load();

        for (Map.Entry<ResourceLocation, InputConstants.Key> entry : BINDS.entrySet()) {
            if (!entry.getValue().equals(key)) continue;

            return JJKAbilities.getValue(entry.getKey());
        }
        return null;
    }
}
