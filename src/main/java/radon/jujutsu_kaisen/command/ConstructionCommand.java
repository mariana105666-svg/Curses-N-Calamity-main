package radon.jujutsu_kaisen.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.construction.ConstructionValues;

public class ConstructionCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("jjkconstruction")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("price")
                        .then(Commands.argument("item", ResourceLocationArgument.id())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggestResource(ForgeRegistries.ITEMS.getKeys(), builder))
                                .executes(ctx -> price(ctx.getSource(), ResourceLocationArgument.getId(ctx, "item")))))
                .then(Commands.literal("set")
                        .then(Commands.argument("item", ResourceLocationArgument.id())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggestResource(ForgeRegistries.ITEMS.getKeys(), builder))
                                .then(Commands.argument("value", FloatArgumentType.floatArg(0.0F))
                                        .executes(ctx -> set(ctx.getSource(), ResourceLocationArgument.getId(ctx, "item"),
                                                FloatArgumentType.getFloat(ctx, "value"))))))
                .then(Commands.literal("clear")
                        .then(Commands.argument("item", ResourceLocationArgument.id())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggestResource(ForgeRegistries.ITEMS.getKeys(), builder))
                                .executes(ctx -> clear(ctx.getSource(), ResourceLocationArgument.getId(ctx, "item"))))));
    }

    private static int price(CommandSourceStack source, ResourceLocation key) {
        Item item = ForgeRegistries.ITEMS.getValue(key);

        if (item == null) return 0;

        float value = ConstructionValues.get(item, source.getServer().getRecipeManager(), source.getServer().registryAccess());

        if (value <= 0.0F) {
            source.sendSuccess(() -> Component.translatable(String.format("command.%s.construction_denied", JujutsuKaisen.MOD_ID),
                    key.toString()), false);

            return 0;
        }

        source.sendSuccess(() -> Component.translatable(String.format("command.%s.construction_price", JujutsuKaisen.MOD_ID),
                key.toString(), Math.round(value)), false);

        return 1;
    }

    private static int set(CommandSourceStack source, ResourceLocation key, float value) {
        if (!ForgeRegistries.ITEMS.containsKey(key)) return 0;

        ConstructionValues.setOverride(key, value);

        source.sendSuccess(() -> Component.translatable(String.format("command.%s.construction_set", JujutsuKaisen.MOD_ID),
                key.toString(), Math.round(value)), true);

        return 1;
    }

    private static int clear(CommandSourceStack source, ResourceLocation key) {
        ConstructionValues.clearOverride(key);

        source.sendSuccess(() -> Component.translatable(String.format("command.%s.construction_clear", JujutsuKaisen.MOD_ID),
                key.toString()), true);

        return 1;
    }
}
