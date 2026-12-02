package radon.jujutsu_kaisen.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.logging.LogUtils;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;
import net.minecraftforge.server.command.EnumArgument;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.ability.base.DomainExpansion;
import radon.jujutsu_kaisen.capability.data.sorcerer.CursedTechnique;
import radon.jujutsu_kaisen.capability.data.sorcerer.DomainConfiguration;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.JujutsuType;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererGrade;
import radon.jujutsu_kaisen.entity.JJKEntities;
import radon.jujutsu_kaisen.entity.TestDummyEntity;
import radon.jujutsu_kaisen.entity.base.DomainExpansionEntity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = JujutsuKaisen.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class DebugStressTestCommand {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final float REFINEMENT = 400.0F;

    private static final int MAX_DOMAINS = 256;

    private static final double MIN_SPACING = 2.0D;
    private static final double MAX_RING = 64.0D;

    private static final int SAMPLE_LIMIT = 24000;
    private static final float TICK_BUDGET = 50.0F;

    private static final List<Session> SESSIONS = new ArrayList<>();

    private static long started;

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("jjkdebugstresstest")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.literal("DOMAINS")
                                .then(Commands.argument("domain_type", ResourceLocationArgument.id())
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggestResource(domains().stream()
                                                .map(DebugStressTestCommand::identify), builder))
                                        .then(Commands.argument("domain_number", IntegerArgumentType.integer(1, MAX_DOMAINS))
                                                .then(Commands.argument("how_long_it_last", IntegerArgumentType.integer(1))
                                                        .executes(ctx -> start(ctx.getSource(),
                                                                ResourceLocationArgument.getId(ctx, "domain_type"),
                                                                IntegerArgumentType.getInteger(ctx, "domain_number"),
                                                                IntegerArgumentType.getInteger(ctx, "how_long_it_last"),
                                                                Form.CLOSED))
                                                        .then(Commands.argument("form", EnumArgument.enumArgument(Form.class))
                                                                .executes(ctx -> start(ctx.getSource(),
                                                                        ResourceLocationArgument.getId(ctx, "domain_type"),
                                                                        IntegerArgumentType.getInteger(ctx, "domain_number"),
                                                                        IntegerArgumentType.getInteger(ctx, "how_long_it_last"),
                                                                        ctx.getArgument("form", Form.class))))))))
                        .then(Commands.literal("stop")
                                .executes(ctx -> stop(ctx.getSource())))
        );
    }

    private static List<DomainExpansion> domains() {
        List<DomainExpansion> result = new ArrayList<>();

        JJKAbilities.ABILITIES.getEntries().forEach(entry -> {
            Ability ability = entry.get();

            if (ability instanceof DomainExpansion domain) result.add(domain);
        });

        return result;
    }

    private static ResourceLocation identify(Ability ability) {
        return JJKAbilities.getKey(ability);
    }

    private static int start(CommandSourceStack source, ResourceLocation id, int count, int duration, Form form) {
        ServerPlayer player = source.getPlayer();

        if (player == null) {
            source.sendFailure(Component.literal("This command can only be used by a player."));
            return 0;
        }

        DomainExpansion ability = null;

        for (DomainExpansion candidate : domains()) {
            if (id.equals(identify(candidate))) {
                ability = candidate;
                break;
            }
        }

        if (ability == null) {
            source.sendFailure(Component.literal(String.format("%s is not a domain expansion.", id)));
            return 0;
        }

        ServerLevel level = player.serverLevel();

        CursedTechnique technique = null;

        for (CursedTechnique candidate : CursedTechnique.values()) {
            if (candidate.getDomain() == ability) {
                technique = candidate;
                break;
            }
        }

        boolean enclosed = form == Form.CLOSED && ability instanceof DomainExpansion.IClosedDomain;

        double spread = Math.min(MAX_RING, Math.max(MIN_SPACING, count * MIN_SPACING / (Math.PI * 2.0D)));

        double ring = enclosed
                ? Math.max(MIN_SPACING, ((DomainExpansion.IClosedDomain) ability).getSize() - DomainExpansionEntity.OFFSET)
                : spread;

        Vec3 centre = player.position();

        List<UUID> owners = new ArrayList<>();

        int failed = 0;
        int inside = 0;

        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2.0D * i / count;

            Vec3 position = centre.add(Math.cos(angle) * ring, 0.0D, Math.sin(angle) * ring);

            Vec3 toward = centre.subtract(position);

            float yaw = (float) (Math.atan2(-toward.x, toward.z) * (180.0D / Math.PI));

            TestDummyEntity dummy = new TestDummyEntity(JJKEntities.TEST_DUMMY.get(), level);

            dummy.moveTo(position.x, position.y, position.z, yaw, 0.0F);
            dummy.setNoGravity(true);
            dummy.setInvulnerable(true);
            dummy.setInvisible(true);

            level.addFreshEntity(dummy);

            ISorcererData cap = dummy.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

            if (cap == null) {
                dummy.discard();
                failed++;
                continue;
            }

            cap.setType(JujutsuType.SORCERER);
            cap.setGrade(SorcererGrade.SPECIAL_GRADE);
            cap.setExperience(SorcererGrade.SPECIAL_GRADE.getRequiredExperience());

            if (technique != null) cap.setTechnique(technique);

            cap.setRefinement(REFINEMENT);
            cap.setEnergy(cap.getMaxEnergy());

            if (form == Form.OPEN) {
                cap.unlockNode(ISorcererData.OPEN_DOMAIN_NODE);
                cap.setDomainConfig(DomainConfiguration.OPEN_DOMAIN, true);
                cap.setDomainConfig(DomainConfiguration.OPEN_DOMAIN_SIZE, 1.0F);
            } else {
                cap.setDomainConfig(DomainConfiguration.OPEN_DOMAIN, false);
            }

            try {
                ability.onEnabled(dummy);
            } catch (Throwable throwable) {
                LOGGER.error(String.format("Stress test failed to expand %s", id), throwable);
            }

            DomainExpansionEntity domain = cap.getSummonByClass(DomainExpansionEntity.class);

            if (domain == null) {
                dummy.discard();
                failed++;
                continue;
            }

            domain.setEndless(true);

            if (domain.isInsideBarrier(player.blockPosition())) inside++;

            owners.add(dummy.getUUID());
        }

        if (owners.isEmpty()) {
            source.sendFailure(Component.literal(String.format("Could not expand any %s.", id)));
            return 0;
        }

        SESSIONS.add(new Session(level.dimension().location(), owners, duration, player.getUUID(),
                id, (float) ring, form));

        int total = owners.size();
        int broken = failed;
        int covering = inside;

        source.sendSuccess(() -> Component.literal(String.format(
                "Stress test: %d x %s (%s) for %d ticks, ring %.1f blocks, %d covering you%s.",
                total, id, form.name().toLowerCase(), duration, ring, covering,
                broken == 0 ? "" : String.format(" (%d failed)", broken))), true);

        return 1;
    }

    private static int stop(CommandSourceStack source) {
        if (SESSIONS.isEmpty()) {
            source.sendFailure(Component.literal("No stress test is running."));
            return 0;
        }

        MinecraftServer server = source.getServer();

        int count = SESSIONS.size();

        for (Session session : new ArrayList<>(SESSIONS)) {
            session.finish(server);
        }

        SESSIONS.clear();

        source.sendSuccess(() -> Component.literal(String.format("Stopped %d stress test(s).", count)), true);

        return 1;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();

        if (event.phase == TickEvent.Phase.START) {
            started = System.nanoTime();

            if (server != null) {
                for (Session session : SESSIONS) {
                    session.refill(server);
                }
            }
            return;
        }

        if (SESSIONS.isEmpty()) return;

        float elapsed = (System.nanoTime() - started) / 1000000.0F;

        if (server == null) {
            SESSIONS.clear();
            return;
        }

        Iterator<Session> iterator = SESSIONS.iterator();

        while (iterator.hasNext()) {
            Session session = iterator.next();

            session.sample(elapsed);

            if (--session.remaining > 0) continue;

            session.finish(server);

            iterator.remove();
        }
    }

    private enum Form {
        CLOSED,
        OPEN
    }

    private static class Session {
        private final ResourceLocation dimension;
        private final List<UUID> owners;
        private final UUID requester;
        private final ResourceLocation ability;
        private final float ring;
        private final Form form;
        private final int duration;

        private final float[] timings;

        private int remaining;
        private int samples;

        private Session(ResourceLocation dimension, List<UUID> owners, int duration, UUID requester,
                        ResourceLocation ability, float ring, Form form) {
            this.dimension = dimension;
            this.owners = owners;
            this.duration = duration;
            this.remaining = duration;
            this.requester = requester;
            this.ability = ability;
            this.ring = ring;
            this.form = form;
            this.timings = new float[Math.min(duration, SAMPLE_LIMIT)];
        }

        private void sample(float elapsed) {
            if (this.samples >= this.timings.length) return;

            this.timings[this.samples++] = elapsed;
        }

        private float percentile(float[] sorted, double fraction) {
            if (sorted.length == 0) return 0.0F;

            int index = (int) Math.round(fraction * (sorted.length - 1));

            return sorted[Math.max(0, Math.min(sorted.length - 1, index))];
        }

        @Nullable
        private ServerLevel level(MinecraftServer server) {
            for (ServerLevel candidate : server.getAllLevels()) {
                if (candidate.dimension().location().equals(this.dimension)) return candidate;
            }
            return null;
        }

        private void refill(MinecraftServer server) {
            ServerLevel level = this.level(server);

            if (level == null) return;

            for (UUID identifier : this.owners) {
                if (!(level.getEntity(identifier) instanceof TestDummyEntity dummy)) continue;

                ISorcererData cap = dummy.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

                if (cap == null) continue;

                cap.setEnergy(cap.getMaxEnergy());

                DomainExpansionEntity domain = cap.getSummonByClass(DomainExpansionEntity.class);

                if (domain != null) domain.setEndless(true);
            }
        }

        private void finish(MinecraftServer server) {
            ServerLevel level = server == null ? null : this.level(server);

            int alive = 0;

            if (level != null) {
                for (UUID identifier : this.owners) {
                    Entity entity = level.getEntity(identifier);

                    if (!(entity instanceof TestDummyEntity dummy)) continue;

                    ISorcererData cap = dummy.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

                    if (cap != null) {
                        if (cap.getSummonByClass(DomainExpansionEntity.class) != null) alive++;

                        cap.unsummonByClass(DomainExpansionEntity.class);
                    }
                    dummy.discard();
                }
            }

            float[] sorted = Arrays.copyOf(this.timings, this.samples);

            Arrays.sort(sorted);

            float total = 0.0F;

            for (float timing : sorted) {
                total += timing;
            }

            float average = this.samples == 0 ? 0.0F : total / this.samples;

            int heavy = 0;

            for (float timing : sorted) {
                if (timing > TICK_BUDGET) heavy++;
            }

            String message = String.format(
                    "Stress test done: %d x %s (%s), ring %.1f, %d ticks, %d still standing.%n"
                            + "  tick ms: avg %.2f | median %.2f | p95 %.2f | p99 %.2f | max %.2f%n"
                            + "  ticks over %.0f ms: %d of %d (%.1f%%)",
                    this.owners.size(), this.ability, this.form.name().toLowerCase(), this.ring,
                    this.duration - this.remaining, alive,
                    average, this.percentile(sorted, 0.5D), this.percentile(sorted, 0.95D),
                    this.percentile(sorted, 0.99D), this.percentile(sorted, 1.0D),
                    TICK_BUDGET, heavy, this.samples, this.samples == 0 ? 0.0F : heavy * 100.0F / this.samples);

            if (server != null) {
                ServerPlayer player = server.getPlayerList().getPlayer(this.requester);

                if (player != null) player.sendSystemMessage(Component.literal(message));
            }

            LOGGER.info(message);
        }
    }
}
