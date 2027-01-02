package dev.gogleoxfoundry.nightshift.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

public final class LoadedChunkScanner {
    private LoadedChunkScanner() {
    }

    public static List<LevelChunk> collectNearbyChunks(AdvancementContext context) {
        if (context == null || context.sleeperPositions().isEmpty()) {
            return List.of();
        }

        ArrayList<LevelChunk> chunks = new ArrayList<>();
        LinkedHashSet<ChunkPos> seen = new LinkedHashSet<>();
        int radius = Math.max(0, context.processingRadius());

        for (BlockPos sleeperPos : context.sleeperPositions()) {
            ChunkPos origin = new ChunkPos(sleeperPos);
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    ChunkPos chunkPos = new ChunkPos(origin.x + dx, origin.z + dz);
                    if (!seen.add(chunkPos)) {
                        continue;
                    }

                    LevelChunk chunk = context.level().getChunkSource().getChunkNow(chunkPos.x, chunkPos.z);
                    if (chunk != null) {
                        chunks.add(chunk);
                    }
                }
            }
        }

        return chunks;
    }

    /** Matching block entities in range, in the order they should be helped. */
    public static <T extends BlockEntity> List<T> collectNearest(
        AdvancementContext context,
        Class<T> type,
        Predicate<T> filter
    ) {
        ArrayList<T> found = new ArrayList<>();
        for (LevelChunk chunk : collectNearbyChunks(context)) {
            for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                if (type.isInstance(blockEntity) && filter.test(type.cast(blockEntity))) {
                    found.add(type.cast(blockEntity));
                }
            }
        }

        List<BlockPos> sleepers = context.sleeperPositions();
        found.sort(Comparator.comparingDouble(blockEntity -> {
            BlockPos pos = blockEntity.getBlockPos();
            return sleepers.get(nearestSleeper(sleepers, pos)).distSqr(pos);
        }));
        return takeTurns(context, found, BlockEntity::getBlockPos);
    }

    /**
     * Gives each target to its nearest sleeper, then takes one per sleeper in turns, so a big base cannot use up the
     * night for everyone else. Keeps the given order within each sleeper's share.
     */
    public static <T> List<T> takeTurns(AdvancementContext context, List<T> targets, Function<? super T, BlockPos> position) {
        List<BlockPos> sleepers = context.sleeperPositions();
        if (sleepers.size() < 2) {
            return targets;
        }

        List<List<T>> shares = new ArrayList<>();
        for (int i = 0; i < sleepers.size(); i++) {
            shares.add(new ArrayList<>());
        }
        for (T target : targets) {
            shares.get(nearestSleeper(sleepers, position.apply(target))).add(target);
        }
        // With more sleepers than slots, a different one should miss out each night.
        shuffle(shares, context.random());

        List<T> ordered = new ArrayList<>(targets.size());
        for (int turn = 0; ordered.size() < targets.size(); turn++) {
            for (List<T> share : shares) {
                if (turn < share.size()) {
                    ordered.add(share.get(turn));
                }
            }
        }
        return ordered;
    }

    public static void shuffle(List<?> list, RandomSource random) {
        for (int i = list.size() - 1; i > 0; i--) {
            Collections.swap(list, i, random.nextInt(i + 1));
        }
    }

    private static int nearestSleeper(List<BlockPos> sleepers, BlockPos pos) {
        int nearest = 0;
        for (int i = 1; i < sleepers.size(); i++) {
            if (sleepers.get(i).distSqr(pos) < sleepers.get(nearest).distSqr(pos)) {
                nearest = i;
            }
        }
        return nearest;
    }
}
