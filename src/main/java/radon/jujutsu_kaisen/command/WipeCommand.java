package radon.jujutsu_kaisen.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;

import java.util.Collection;
import java.util.List;

public class WipeCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("jjkwipe")
                        .requires(src -> src.hasPermission(2))
                        .executes(ctx -> wipe(ctx.getSource(), self(ctx.getSource())))
                        .then(Commands.argument("players", EntityArgument.players())
                                .executes(ctx -> wipe(ctx.getSource(),
                                        EntityArgument.getPlayers(ctx, "players")))
                        )
        );
    }

    private static Collection<ServerPlayer> self(CommandSourceStack source) throws CommandSyntaxException {
        return List.of(source.getPlayerOrException());
    }

    private static int wipe(CommandSourceStack source, Collection<ServerPlayer> targets) {
        int changed = 0;

        for (ServerPlayer player : targets) {
            ISorcererData cap = player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

            if (cap == null) continue;

            cap.wipe(player);

            changed++;
        }

        if (changed == 0) {
            source.sendFailure(Component.literal("No players could be wiped."));
            return 0;
        }

        int count = changed;

        source.sendSuccess(() -> Component.literal(String.format("Wiped %d player(s).", count)), true);

        return changed;
    }

    public static int wipe(ServerPlayer player) {
        ISorcererData cap = player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        if (cap == null) return 0;

        cap.wipe(player);

        return 1;
    }
}
