package radon.jujutsu_kaisen.blood;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.block.JJKBlocks;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.config.ConfigHolder;
import radon.jujutsu_kaisen.damage.JJKDamageSources;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = JujutsuKaisen.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class BloodWavesHandler {
    private static final int SPREAD_INTERVAL = 2;
    private static final int STRIKE_INTERVAL = 10;

    private static final int RADIUS = 12;
    private static final int CLIMB = 1;
    private static final int VERTICAL = 12;
    private static final int REACH = 48;
    private static final int BUDGET = (int) (Math.PI * RADIUS * RADIUS);

    private static final int EVAPORATE = 16;
    private static final int FLAGS = 3;

    private static final double PUSH = 0.42D;

    private static final Map<UUID, Set<BlockPos>> POOLS = new HashMap<>();
    private static final Map<ResourceKey<Level>, Deque<BlockPos>> FADING = new HashMap<>();

    public static boolean isBlood(BlockState state) {
        return state.is(JJKBlocks.BLOOD.get());
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Player player = event.player;

        if (player.level().isClientSide) return;
        if (!player.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return;

        ISorcererData cap = player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        if (!cap.hasToggled(JJKAbilities.BLOOD_WAVES.get())) {
            retire(player);
            return;
        }

        if (player.tickCount % SPREAD_INTERVAL == 0) flood(player);
        if (player.tickCount % STRIKE_INTERVAL == 0) strike(player);
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.level instanceof ServerLevel level)) return;

        Deque<BlockPos> queue = FADING.get(level.dimension());

        if (queue == null || queue.isEmpty()) return;

        for (int index = 0; index < EVAPORATE && !queue.isEmpty(); index++) {
            BlockPos pos = queue.poll();

            if (!level.isLoaded(pos)) continue;
            if (!isBlood(level.getBlockState(pos))) continue;

            level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);

            level.sendParticles(ParticleTypes.FALLING_DRIPSTONE_LAVA, pos.getX() + 0.5D, pos.getY() + 0.6D, pos.getZ() + 0.5D,
                    2, 0.25D, 0.1D, 0.25D, 0.0D);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;

        retire(player);
    }

    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        retire(event.getEntity());
    }

    private static void retire(Player player) {
        Set<BlockPos> pool = POOLS.remove(player.getUUID());

        if (pool == null || pool.isEmpty()) return;

        FADING.computeIfAbsent(player.level().dimension(), key -> new ArrayDeque<>()).addAll(pool);
    }

    private static boolean footing(Level level, BlockPos pos) {
        BlockState under = level.getBlockState(pos.below());

        if (isBlood(under)) return false;

        return under.isFaceSturdy(level, pos.below(), Direction.UP);
    }

    private static boolean open(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);

        if (isBlood(state)) return true;
        if (state.isAir()) return true;

        return state.canBeReplaced() && state.getFluidState().isEmpty();
    }

    private static void flood(Player player) {
        Level level = player.level();

        Set<BlockPos> pool = POOLS.computeIfAbsent(player.getUUID(), key -> new HashSet<>());

        BlockPos feet = player.blockPosition();

        if (!open(level, feet)) feet = feet.above();

        drain(level, pool, feet);

        boolean anchored = false;

        for (BlockPos pos : pool) {
            if (!pos.closerThan(feet, 2.5D)) continue;

            anchored = true;
            break;
        }

        if (!anchored) {
            if (!open(level, feet) || !footing(level, feet)) return;

            place(level, pool, feet);
        }

        int room = BUDGET - pool.size();

        if (room <= 0) return;

        Set<BlockPos> frontier = new HashSet<>();

        for (BlockPos pos : pool) {
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos side = pos.relative(direction);

                boolean stepped = false;

                for (int drop = 0; drop <= CLIMB; drop++) {
                    BlockPos step = side.below(drop);

                    if (!valid(level, pool, feet, step)) continue;

                    frontier.add(step);

                    stepped = true;
                    break;
                }

                if (stepped) continue;

                BlockPos rise = side.above();

                if (!valid(level, pool, feet, rise)) continue;

                frontier.add(rise);
            }
        }

        for (BlockPos pos : frontier) {
            if (room-- <= 0) break;

            place(level, pool, pos);
        }
    }

    private static void place(Level level, Set<BlockPos> pool, BlockPos pos) {
        level.setBlock(pos, JJKBlocks.BLOOD.get().defaultBlockState(), FLAGS);

        pool.add(pos);
    }

    private static void drain(Level level, Set<BlockPos> pool, BlockPos feet) {
        if (pool.isEmpty()) return;

        Map<BlockPos, Integer> depth = new HashMap<>();
        Deque<BlockPos> queue = new ArrayDeque<>();

        for (BlockPos pos : pool) {
            if (!pos.closerThan(feet, 2.5D)) continue;

            depth.put(pos, 0);
            queue.add(pos);
        }

        while (!queue.isEmpty()) {
            BlockPos current = queue.poll();

            int next = depth.get(current) + 1;

            if (next > REACH) continue;

            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos side = current.relative(direction);

                for (int step = -CLIMB; step <= CLIMB; step++) {
                    BlockPos at = side.above(step);

                    if (!pool.contains(at)) continue;
                    if (depth.containsKey(at)) continue;

                    depth.put(at, next);
                    queue.add(at);
                }
            }
        }

        Set<BlockPos> stale = new HashSet<>();

        for (BlockPos pos : pool) {
            if (!isBlood(level.getBlockState(pos))) {
                stale.add(pos);
                continue;
            }
            if (depth.containsKey(pos)) continue;

            stale.add(pos);
        }

        int excess = pool.size() - stale.size() - BUDGET;

        if (excess > 0) {
            List<BlockPos> ranked = new ArrayList<>(depth.keySet());

            ranked.sort((first, second) -> Integer.compare(depth.get(second), depth.get(first)));

            for (BlockPos pos : ranked) {
                if (excess <= 0) break;
                if (!stale.add(pos)) continue;

                excess--;
            }
        }

        if (stale.isEmpty()) return;

        pool.removeAll(stale);

        FADING.computeIfAbsent(level.dimension(), key -> new ArrayDeque<>()).addAll(stale);
    }

    private static boolean valid(Level level, Set<BlockPos> pool, BlockPos feet, BlockPos pos) {
        if (pool.contains(pos)) return false;
        if (Math.abs(pos.getY() - feet.getY()) > VERTICAL) return false;
        if (!open(level, pos)) return false;

        return footing(level, pos);
    }

    private static void strike(Player player) {
        Set<BlockPos> pool = POOLS.get(player.getUUID());

        if (pool == null || pool.isEmpty()) return;

        float damage = ConfigHolder.SERVER.bloodWavesDamage.get().floatValue();

        AABB area = null;

        for (BlockPos pos : pool) {
            AABB cell = new AABB(pos).inflate(0.5D);

            area = area == null ? cell : area.minmax(cell);
        }

        if (area == null) return;

        for (Entity entity : player.level().getEntities(player, area)) {
            if (entity == player) continue;
            if (!(entity instanceof LivingEntity living)) continue;
            if (!pool.contains(entity.blockPosition()) && !pool.contains(entity.blockPosition().below())) continue;

            Vec3 away = entity.position().subtract(player.position());

            if (away.lengthSqr() < 1.0E-4D) away = new Vec3(0.0D, 1.0D, 0.0D);

            away = away.normalize();

            entity.hurt(JJKDamageSources.indirectJujutsuAttack(player, player, JJKAbilities.BLOOD_WAVES.get()), damage);

            entity.push(away.x * PUSH, 0.28D, away.z * PUSH);
            entity.hurtMarked = true;

            BloodManipulationHandler.poison(player, living);
        }

        float self = ConfigHolder.SERVER.bloodWavesSelfDamage.get().floatValue();

        if (self <= 0.0F) return;
        if (BloodManipulationHandler.tier(player) != BloodManipulationHandler.Tier.HEALTH) return;

        player.hurt(JJKDamageSources.bloodLoss(player), self);
    }
}
