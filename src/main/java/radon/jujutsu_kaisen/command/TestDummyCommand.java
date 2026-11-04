package radon.jujutsu_kaisen.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import radon.jujutsu_kaisen.entity.BlockingTestDummyEntity;
import radon.jujutsu_kaisen.entity.JJKEntities;
import radon.jujutsu_kaisen.entity.TestDummyEntity;

public class TestDummyCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("jjkdummy")
                        .requires(src -> src.hasPermission(2))
                        .executes(ctx -> spawn(ctx.getSource(), 0.0F, false))
                        .then(Commands.argument("experience", FloatArgumentType.floatArg(0.0F))
                                .executes(ctx -> spawn(ctx.getSource(),
                                        FloatArgumentType.getFloat(ctx, "experience"), false))
                                .then(Commands.literal("blocking")
                                        .executes(ctx -> spawn(ctx.getSource(),
                                                FloatArgumentType.getFloat(ctx, "experience"), true)))
                        )
        );
    }

    private static int spawn(CommandSourceStack source, float experience, boolean blocking) {
        ServerPlayer player = source.getPlayer();

        if (player == null) {
            source.sendFailure(Component.literal("This command can only be used by a player."));
            return 0;
        }

        ServerLevel level = player.serverLevel();

        TestDummyEntity dummy = blocking
                ? new BlockingTestDummyEntity(JJKEntities.BLOCKING_TEST_DUMMY.get(), level)
                : new TestDummyEntity(JJKEntities.TEST_DUMMY.get(), level);

        Vec3 pos = player.position().add(player.getLookAngle().multiply(3.0D, 0.0D, 3.0D));

        dummy.moveTo(pos.x, pos.y, pos.z, player.getYRot() + 180.0F, 0.0F);
        dummy.setExperience(experience);

        level.addFreshEntity(dummy);

        dummy.setExperience(experience);

        source.sendSuccess(() -> Component.literal(String.format("Spawned %s test dummy with %.0f experience.",
                blocking ? "blocking" : "normal", experience)), true);

        return 1;
    }
}
