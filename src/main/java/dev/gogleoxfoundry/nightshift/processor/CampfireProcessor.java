package dev.gogleoxfoundry.nightshift.processor;

import dev.gogleoxfoundry.nightshift.config.NightshiftConfig;
import dev.gogleoxfoundry.nightshift.util.AdvancementContext;
import dev.gogleoxfoundry.nightshift.util.LoadedChunkScanner;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class CampfireProcessor implements NightshiftProcessor {
    private static final String ID = "campfire";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public ProcessorResult process(AdvancementContext context) {
        if (!NightshiftConfig.ENABLE_CAMPFIRES.get()) {
            return ProcessorResult.none(ID);
        }

        int maxCampfires = NightshiftConfig.maxCampfireOperations();
        int bonusTicks = NightshiftConfig.campfireBonusTicks();
        if (maxCampfires <= 0 || bonusTicks <= 0 || context.sleeperPositions().isEmpty()) {
            return ProcessorResult.none(ID);
        }

        int processedCampfires = 0;
        List<CampfireBlockEntity> campfires = LoadedChunkScanner.collectNearest(
            context,
            CampfireBlockEntity.class,
            campfire -> isLit(campfire.getBlockState()) && !isEmpty(campfire)
        );

        for (CampfireBlockEntity campfire : campfires) {
            if (processedCampfires >= maxCampfires || !context.budget().tryConsume()) {
                break;
            }

            BlockPos pos = campfire.getBlockPos();
            BlockState state = campfire.getBlockState();
            for (int tick = 0; tick < bonusTicks; tick++) {
                CampfireBlockEntity.cookTick(context.level(), pos, state, campfire);
            }
            processedCampfires++;
        }

        return new ProcessorResult(ID, processedCampfires);
    }

    private static boolean isLit(BlockState state) {
        return state.hasProperty(CampfireBlock.LIT) && state.getValue(CampfireBlock.LIT);
    }

    private static boolean isEmpty(CampfireBlockEntity campfire) {
        for (ItemStack stack : campfire.getItems()) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }
}
