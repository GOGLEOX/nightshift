package dev.gogleoxfoundry.nightshift.processor;

import dev.gogleoxfoundry.nightshift.config.NightshiftConfig;
import dev.gogleoxfoundry.nightshift.util.AdvancementContext;
import dev.gogleoxfoundry.nightshift.util.LoadedChunkScanner;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

public final class FurnaceProcessor implements NightshiftProcessor {
    private static final String ID = "furnace";
    private static final int INPUT_SLOT = 0;
    private static final int FUEL_SLOT = 1;

    @Override
    public String id() {
        return ID;
    }

    @Override
    public ProcessorResult process(AdvancementContext context) {
        if (!NightshiftConfig.ENABLE_FURNACES.get()) {
            return ProcessorResult.none(ID);
        }

        int maxFurnaces = NightshiftConfig.maxFurnaceOperations();
        int bonusTicks = NightshiftConfig.furnaceBonusTicks();
        if (maxFurnaces <= 0 || bonusTicks <= 0 || context.sleeperPositions().isEmpty()) {
            return ProcessorResult.none(ID);
        }

        int processedFurnaces = 0;
        List<LevelChunk> candidateChunks = LoadedChunkScanner.collectNearbyChunks(context, maxFurnaces);

        for (LevelChunk chunk : candidateChunks) {
            if (processedFurnaces >= maxFurnaces || context.budget().exhausted()) {
                break;
            }

            for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                if (processedFurnaces >= maxFurnaces || context.budget().exhausted()) {
                    break;
                }
                if (!(blockEntity instanceof AbstractFurnaceBlockEntity furnace)) {
                    continue;
                }

                BlockPos pos = furnace.getBlockPos();
                BlockState state = context.level().getBlockState(pos);

                if (isIdle(furnace, state)) {
                    continue;
                }
                if (!context.budget().tryConsume()) {
                    break;
                }

                for (int tick = 0; tick < bonusTicks; tick++) {
                    AbstractFurnaceBlockEntity.serverTick(context.level(), pos, state, furnace);
                }
                processedFurnaces++;
            }
        }

        return new ProcessorResult(ID, processedFurnaces);
    }

    private static boolean isIdle(AbstractFurnaceBlockEntity furnace, BlockState state) {
        if (furnace.getItem(INPUT_SLOT).isEmpty()) {
            return true;
        }
        boolean lit = state.hasProperty(AbstractFurnaceBlock.LIT) && state.getValue(AbstractFurnaceBlock.LIT);
        return !lit && furnace.getItem(FUEL_SLOT).isEmpty();
    }
}
