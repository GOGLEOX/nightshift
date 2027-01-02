package dev.gogleoxfoundry.nightshift.processor;

import dev.gogleoxfoundry.nightshift.config.NightshiftConfig;
import dev.gogleoxfoundry.nightshift.util.AdvancementContext;
import dev.gogleoxfoundry.nightshift.util.LoadedChunkScanner;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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

        List<BlockPos> crops = findGrowingCrops(context);
        RandomSource random = context.random();
        int processedCrops = 0;

        for (int i = 0; i < crops.size() && processedCrops < maxCrops && !context.budget().exhausted(); i++) {
            // Draw at random so every field in range gets a share.
            Collections.swap(crops, i, i + random.nextInt(crops.size() - i));
            if (advanceCrop(context.level(), crops.get(i), random, growthAttempts, context)) {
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
            Block block = state.getBlock();
            if (!isSupportedCrop(block) || !state.isRandomlyTicking()) {
                break;
            }

            if (block instanceof CropBlock cropBlock) {
                cropBlock.randomTick(state, level, pos, random);
                advanced = true;
                continue;
            }

            if (block instanceof PitcherCropBlock pitcherCropBlock) {
                pitcherCropBlock.randomTick(state, level, pos, random);
                advanced = true;
                continue;
            }

            break;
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
        return isSupportedCrop(state.getBlock()) && state.isRandomlyTicking();
    }

    private static boolean isSupportedCrop(Block block) {
        return block == Blocks.WHEAT
            || block == Blocks.CARROTS
            || block == Blocks.POTATOES
            || block == Blocks.BEETROOTS
            || block == Blocks.TORCHFLOWER_CROP
            || block == Blocks.PITCHER_CROP;
    }
}
