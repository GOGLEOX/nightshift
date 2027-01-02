package dev.gogleoxfoundry.nightshift.util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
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

    /** Matching block entities in range, closest to a sleeper first. */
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

        found.sort(Comparator.comparingDouble(blockEntity -> distanceToSleeper(context, blockEntity.getBlockPos())));
        return found;
    }

    private static double distanceToSleeper(AdvancementContext context, BlockPos pos) {
        double nearest = Double.MAX_VALUE;
        for (BlockPos sleeperPos : context.sleeperPositions()) {
            nearest = Math.min(nearest, sleeperPos.distSqr(pos));
        }
        return nearest;
    }
}
