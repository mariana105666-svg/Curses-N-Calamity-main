package radon.jujutsu_kaisen.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import radon.jujutsu_kaisen.debug.JJKProfiler;

public class ProfilerCommand {
    private static final int DEFAULT_SECONDS = 30;
    private static final int DEFAULT_HZ = 100;

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("jjkprofiler")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.literal("start")
                                .executes(ctx -> start(ctx.getSource(), DEFAULT_SECONDS, DEFAULT_HZ))
                                .then(Commands.argument("seconds", IntegerArgumentType.integer(0, 600))
                                        .executes(ctx -> start(ctx.getSource(),
                                                IntegerArgumentType.getInteger(ctx, "seconds"), DEFAULT_HZ))
                                        .then(Commands.argument("hz", IntegerArgumentType.integer(10, 1000))
                                                .executes(ctx -> start(ctx.getSource(),
                                                        IntegerArgumentType.getInteger(ctx, "seconds"),
                                                        IntegerArgumentType.getInteger(ctx, "hz"))))))
                        .then(Commands.literal("stop")
                                .executes(ctx -> stop(ctx.getSource())))
                        .then(Commands.literal("status")
                                .executes(ctx -> status(ctx.getSource())))
        );
    }

    private static int start(CommandSourceStack source, int seconds, int hz) {
        ServerPlayer player = source.getPlayer();

        if (player == null) {
            source.sendFailure(Component.literal("This command can only be used by a player."));
            return 0;
        }

        if (!JJKProfiler.start(player, seconds, hz)) {
            source.sendFailure(Component.literal("A profile is already running."));
            return 0;
        }

        source.sendSuccess(() -> Component.literal(seconds == 0
                ? String.format("Profiling at %d Hz until stopped.", hz)
                : String.format("Profiling for %d seconds at %d Hz.", seconds, hz)), true);

        return 1;
    }

    private static int stop(CommandSourceStack source) {
        if (!JJKProfiler.stop(source.getServer())) {
            source.sendFailure(Component.literal("No profile is running."));
            return 0;
        }
        return 1;
    }

    private static int status(CommandSourceStack source) {
        String status = JJKProfiler.status();

        source.sendSuccess(() -> Component.literal(status == null ? "No profile is running." : status), false);

        return 1;
    }
}
