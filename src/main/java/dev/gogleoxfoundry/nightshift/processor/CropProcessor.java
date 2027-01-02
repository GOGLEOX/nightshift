package dev.gogleoxfoundry.nightshift.processor;

import dev.gogleoxfoundry.nightshift.config.NightshiftConfig;
import dev.gogleoxfoundry.nightshift.util.AdvancementContext;
import dev.gogleoxfoundry.nightshift.util.LoadedChunkScanner;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.PitcherCropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

public final class CropProcessor implements NightshiftProcessor {
    private static final String ID = "crop";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public ProcessorResult process(AdvancementContext context) {
        if (!NightshiftConfig.ENABLE_CROPS.get()) {
            return ProcessorResult.none(ID);
        }

        int maxCrops = NightshiftConfig.maxCropOperations();
        int growthAttempts = NightshiftConfig.cropGrowthAttempts();
        if (maxCrops <= 0 || growthAttempts <= 0 || context.sleeperPositions().isEmpty()) {
            return ProcessorResult.none(ID);
        }

        // Random order, so every field in range gets a share.
        List<BlockPos> crops = findGrowingCrops(context);
        LoadedChunkScanner.shuffle(crops, context.random());
        crops = LoadedChunkScanner.takeTurns(context, crops, pos -> pos);
        RandomSource random = context.random();
        int processedCrops = 0;

        for (BlockPos pos : crops) {
            if (processedCrops >= maxCrops || context.budget().exhausted()) {
                break;
            }
            if (advanceCrop(context.level(), pos, random, growthAttempts, context)) {
                processedCrops++;
            }
        }

        return new ProcessorResult(ID, processedCrops);
    }

    private static boolean advanceCrop(
        ServerLevel level,
        BlockPos pos,
        RandomSource random,
        int growthAttempts,
        AdvancementContext context
    ) {
        if (!context.budget().tryConsume()) {
            return false;
        }

        boolean advanced = false;

        for (int attempt = 0; attempt < growthAttempts; attempt++) {
            BlockState state = level.getBlockState(pos);
            if (!isGrowingCrop(state)) {
                break;
            }

            state.randomTick(level, pos, random);
            advanced = true;
        }

        return advanced;
    }

    private static List<BlockPos> findGrowingCrops(AdvancementContext context) {
        List<BlockPos> crops = new ArrayList<>();
        for (LevelChunk chunk : LoadedChunkScanner.collectNearbyChunks(context)) {
            LevelChunkSection[] sections = chunk.getSections();
            for (int index = 0; index < sections.length; index++) {
                LevelChunkSection section = sections[index];
                // Checks the section's short list of block types, so sections without crops cost next to nothing.
                if (!section.maybeHas(CropProcessor::isGrowingCrop)) {
                    continue;
                }

                BlockPos origin = new BlockPos(
                    chunk.getPos().getMinBlockX(),
                    SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(index)),
                    chunk.getPos().getMinBlockZ()
                );
                for (int y = 0; y < 16; y++) {
                    for (int z = 0; z < 16; z++) {
                        for (int x = 0; x < 16; x++) {
                            if (isGrowingCrop(section.getBlockState(x, y, z))) {
                                crops.add(origin.offset(x, y, z));
                            }
                        }
                    }
                }
            }
        }
        return crops;
    }

    private static boolean isGrowingCrop(BlockState state) {
        Block block = state.getBlock();
        // Most modded crops extend CropBlock, and so do all vanilla ones except the pitcher plant.
        return (block instanceof CropBlock || block instanceof PitcherCropBlock) && state.isRandomlyTicking();
    }
}
