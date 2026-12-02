package radon.jujutsu_kaisen.debug;

import com.mojang.logging.LogUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import radon.jujutsu_kaisen.JujutsuKaisen;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = JujutsuKaisen.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class JJKProfiler {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final String PREFIX = "radon.jujutsu_kaisen.";

    private static final int MIN_HZ = 10;
    private static final int MAX_HZ = 1000;

    private static final int CHAT_ROWS = 5;
    private static final int FILE_ROWS = 40;

    private static final double MEGABYTE = 1024.0D * 1024.0D;

    @Nullable
    private static com.sun.management.ThreadMXBean allocation;

    static {
        ThreadMXBean bean = ManagementFactory.getThreadMXBean();

        if (bean instanceof com.sun.management.ThreadMXBean sun && sun.isThreadAllocatedMemorySupported()) {
            sun.setThreadAllocatedMemoryEnabled(true);

            allocation = sun;
        }
    }

    @Nullable
    private static Run active;

    private JJKProfiler() {
    }

    public static boolean isRunning() {
        return active != null;
    }

    @Nullable
    public static String status() {
        Run run = active;

        if (run == null) return null;

        return String.format("profiling for %.1fs, %d samples, %d ticks",
                (System.nanoTime() - run.started) / 1.0E9D, run.samples, run.ticks);
    }

    public static boolean start(ServerPlayer requester, int seconds, int hz) {
        if (active != null) return false;

        Run run = new Run(Thread.currentThread(), Math.max(MIN_HZ, Math.min(MAX_HZ, hz)),
                seconds <= 0 ? 0L : seconds * 1_000_000_000L, requester.getUUID());

        active = run;

        run.sampler.start();

        return true;
    }

    public static boolean stop(MinecraftServer server) {
        Run run = active;

        if (run == null) return false;

        finish(server, run);

        return true;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        Run run = active;

        if (run == null) return;

        if (event.phase == TickEvent.Phase.END) {
            run.ticks++;

            if (run.expired) finish(ServerLifecycleHooks.getCurrentServer(), run);
        }
    }

    private static void finish(@Nullable MinecraftServer server, Run run) {
        active = null;

        run.alive = false;

        try {
            run.sampler.join(1000L);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }

        List<String> report = run.report();

        Path file = write(report);

        if (server == null) return;

        ServerPlayer player = server.getPlayerList().getPlayer(run.requester);

        for (String line : run.summary(file)) {
            if (player != null) player.sendSystemMessage(Component.literal(line));
        }

        for (String line : report) {
            LOGGER.info(line);
        }
    }

    @Nullable
    private static Path write(List<String> report) {
        try {
            Path directory = FMLPaths.GAMEDIR.get().resolve("jjk-profiles");

            Files.createDirectories(directory);

            Path file = directory.resolve("profile-"
                    + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".txt");

            Files.write(file, report);

            return file;
        } catch (IOException exception) {
            LOGGER.error("Could not write profile", exception);

            return null;
        }
    }

    private static final class Frame {
        private final String name;

        private long self;
        private long total;
        private long bytes;

        private Frame(String name) {
            this.name = name;
        }
    }

    private static final class Run {
        private final Thread target;
        private final long targetId;
        private final int hz;
        private final long limit;
        private final UUID requester;
        private final long started;
        private final Thread sampler;

        private final Map<String, Frame> mod = new HashMap<>();
        private final Map<String, Frame> leaves = new HashMap<>();

        private volatile boolean alive = true;
        private volatile boolean expired;

        private volatile int samples;
        private volatile int inside;
        private volatile int ticks;

        private long modBytes;
        private long totalBytes;

        private Run(Thread target, int hz, long limit, UUID requester) {
            this.target = target;
            this.targetId = target.getId();
            this.hz = hz;
            this.limit = limit;
            this.requester = requester;
            this.started = System.nanoTime();

            this.sampler = new Thread(this::loop, "jjk-profiler");
            this.sampler.setDaemon(true);
            this.sampler.setPriority(Thread.MAX_PRIORITY);
        }

        private void loop() {
            long period = 1_000_000_000L / this.hz;
            long next = System.nanoTime();
            long previous = allocated();

            while (this.alive) {
                long now = System.nanoTime();

                if (this.limit > 0L && now - this.started >= this.limit) {
                    this.expired = true;
                    return;
                }

                StackTraceElement[] stack = this.target.getStackTrace();

                long current = allocated();
                long delta = current < previous ? 0L : current - previous;

                previous = current;

                this.record(stack, delta);

                next += period;

                long sleep = next - System.nanoTime();

                if (sleep <= 0L) {
                    next = System.nanoTime();
                    continue;
                }

                try {
                    Thread.sleep(sleep / 1_000_000L, (int) (sleep % 1_000_000L));
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }

        private long allocated() {
            return allocation == null ? 0L : allocation.getThreadAllocatedBytes(this.targetId);
        }

        private void record(StackTraceElement[] stack, long delta) {
            this.samples++;
            this.totalBytes += delta;

            if (stack.length == 0) return;

            String deepest = null;
            Set<String> seen = null;

            for (StackTraceElement element : stack) {
                if (!element.getClassName().startsWith(PREFIX)) continue;

                String name = describe(element);

                if (deepest == null) deepest = name;

                if (seen == null) seen = new HashSet<>();

                if (seen.add(name)) frame(this.mod, name).total++;
            }

            if (deepest == null) return;

            this.inside++;
            this.modBytes += delta;

            Frame owner = frame(this.mod, deepest);

            owner.self++;
            owner.bytes += delta;

            frame(this.leaves, describe(stack[0])).self++;
        }

        private static Frame frame(Map<String, Frame> target, String name) {
            return target.computeIfAbsent(name, Frame::new);
        }

        private static String describe(StackTraceElement element) {
            String type = element.getClassName();

            int dot = type.lastIndexOf('.');

            return (dot == -1 ? type : type.substring(dot + 1)) + '.' + element.getMethodName();
        }

        private double seconds() {
            return (System.nanoTime() - this.started) / 1.0E9D;
        }

        private double share(long count) {
            return this.samples == 0 ? 0.0D : count * 100.0D / this.samples;
        }

        private double perTick(long count) {
            return this.ticks == 0 ? 0.0D : count * (1000.0D / this.hz) / this.ticks;
        }

        private List<String> summary(@Nullable Path file) {
            List<String> lines = new ArrayList<>();

            lines.add(String.format("JJK profiler: %.1fs, %d samples, %d ticks. Mod on stack %.1f%% of server thread.",
                    this.seconds(), this.samples, this.ticks, this.share(this.inside)));

            if (allocation != null) {
                lines.add(String.format("  allocation: %.1f MB by mod of %.1f MB total (%.1f MB/s)",
                        this.modBytes / MEGABYTE, this.totalBytes / MEGABYTE,
                        this.modBytes / MEGABYTE / Math.max(0.001D, this.seconds())));
            }

            List<Frame> ranked = this.rank(this.mod, frame -> frame.self);

            for (int i = 0; i < Math.min(CHAT_ROWS, ranked.size()); i++) {
                Frame frame = ranked.get(i);

                lines.add(String.format("  %d. %.1f%% %.2f ms/tick  %s",
                        i + 1, this.share(frame.self), this.perTick(frame.self), frame.name));
            }

            lines.add(file == null ? "  (full report could not be written)" : "  full report: " + file);

            return lines;
        }

        private List<Frame> rank(Map<String, Frame> source, java.util.function.ToLongFunction<Frame> key) {
            List<Frame> ranked = new ArrayList<>(source.values());

            ranked.sort(Comparator.comparingLong(key).reversed());

            return ranked;
        }

        private List<String> report() {
            List<String> lines = new ArrayList<>();

            lines.add("Jujutsu Kaisen profiler report");
            lines.add(String.format("  duration      %.1f s", this.seconds()));
            lines.add(String.format("  samples       %d at %d Hz", this.samples, this.hz));
            lines.add(String.format("  server ticks  %d", this.ticks));
            lines.add(String.format("  mod on stack  %d samples (%.1f%% of server thread time)",
                    this.inside, this.share(this.inside)));

            if (allocation != null) {
                lines.add(String.format("  allocation    %.1f MB by mod of %.1f MB on this thread (%.1f%%, %.1f MB/s)",
                        this.modBytes / MEGABYTE, this.totalBytes / MEGABYTE,
                        this.totalBytes == 0L ? 0.0D : this.modBytes * 100.0D / this.totalBytes,
                        this.modBytes / MEGABYTE / Math.max(0.001D, this.seconds())));
            } else {
                lines.add("  allocation    unavailable on this JVM");
            }

            lines.add("");
            lines.add("SELF TIME - mod frame nearest the work, including vanilla calls it makes");
            lines.add(String.format("  %8s %8s %10s %9s  %s", "%thread", "%mod", "ms/tick", "samples", "method"));

            for (Frame frame : this.head(this.rank(this.mod, value -> value.self))) {
                if (frame.self == 0L) continue;

                lines.add(String.format("  %7.2f%% %7.2f%% %10.3f %9d  %s",
                        this.share(frame.self),
                        this.inside == 0 ? 0.0D : frame.self * 100.0D / this.inside,
                        this.perTick(frame.self), frame.self, frame.name));
            }

            lines.add("");
            lines.add("INCLUSIVE TIME - samples with this frame anywhere on the stack");
            lines.add(String.format("  %8s %10s %9s  %s", "%thread", "ms/tick", "samples", "method"));

            for (Frame frame : this.head(this.rank(this.mod, value -> value.total))) {
                if (frame.total == 0L) continue;

                lines.add(String.format("  %7.2f%% %10.3f %9d  %s",
                        this.share(frame.total), this.perTick(frame.total), frame.total, frame.name));
            }

            if (allocation != null) {
                lines.add("");
                lines.add("ALLOCATION - bytes charged to the mod frame nearest the work");
                lines.add(String.format("  %12s %9s  %s", "MB", "MB/s", "method"));

                for (Frame frame : this.head(this.rank(this.mod, value -> value.bytes))) {
                    if (frame.bytes <= 0L) continue;

                    lines.add(String.format("  %12.2f %9.2f  %s", frame.bytes / MEGABYTE,
                            frame.bytes / MEGABYTE / Math.max(0.001D, this.seconds()), frame.name));
                }
            }

            lines.add("");
            lines.add("HOTTEST LEAF FRAMES while mod code was on the stack (vanilla included)");
            lines.add(String.format("  %8s %9s  %s", "%thread", "samples", "method"));

            for (Frame frame : this.head(this.rank(this.leaves, value -> value.self))) {
                if (frame.self == 0L) continue;

                lines.add(String.format("  %7.2f%% %9d  %s", this.share(frame.self), frame.self, frame.name));
            }

            return lines;
        }

        private List<Frame> head(List<Frame> ranked) {
            return ranked.subList(0, Math.min(FILE_ROWS, ranked.size()));
        }
    }
}
