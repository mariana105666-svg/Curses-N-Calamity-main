package radon.jujutsu_kaisen.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;

public class AddRefinementCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("jjkaddrefinement")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.argument("amount", FloatArgumentType.floatArg())
                                .executes(ctx -> addRefinement(ctx.getSource(),
                                        ctx.getSource().getPlayerOrException(),
                                        FloatArgumentType.getFloat(ctx, "amount")))
                        )
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.argument("amount", FloatArgumentType.floatArg())
                                        .executes(ctx -> {
                                            float amount = FloatArgumentType.getFloat(ctx, "amount");

                                            for (ServerPlayer player : EntityArgument.getPlayers(ctx, "players")) {
                                                addRefinement(ctx.getSource(), player, amount);
                                            }

                                            return 1;
                                        })
                                )
                        )
        );
    }

    private static int addRefinement(CommandSourceStack source, ServerPlayer player, float amount) {
        ISorcererData cap = player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        if (cap == null) return 0;

        cap.addRefinement(amount);

        source.sendSuccess(() -> Component.literal(String.format(
                "%s: Refinement %.2f",
                player.getGameProfile().getName(), cap.getRefinement())), true);

        return 1;
    }
}
