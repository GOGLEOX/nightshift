package dev.gogleoxfoundry.nightshift.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.electronwill.nightconfig.core.file.FileNotFoundAction;
import com.electronwill.nightconfig.core.io.WritingMode;
import com.electronwill.nightconfig.toml.TomlFormat;
import dev.gogleoxfoundry.nightshift.Nightshift;
import dev.gogleoxfoundry.nightshift.util.NightshiftLog;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;

@Mod.EventBusSubscriber(modid = Nightshift.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class NightshiftConfig {
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.BooleanValue ENABLE_NIGHTSHIFT;
    public static final ForgeConfigSpec.IntValue PROCESSING_RADIUS;
    public static final ForgeConfigSpec.IntValue MAX_TOTAL_OPERATIONS_PER_SLEEP;
    public static final ForgeConfigSpec.BooleanValue ENABLE_FURNACES;
    public static final ForgeConfigSpec.IntValue MAX_FURNACE_OPERATIONS;
    public static final ForgeConfigSpec.IntValue FURNACE_BONUS_TICKS;
    public static final ForgeConfigSpec.BooleanValue ENABLE_CAMPFIRES;
    public static final ForgeConfigSpec.IntValue MAX_CAMPFIRE_OPERATIONS;
    public static final ForgeConfigSpec.IntValue CAMPFIRE_BONUS_TICKS;
    public static final ForgeConfigSpec.BooleanValue ENABLE_CROPS;
    public static final ForgeConfigSpec.IntValue MAX_CROP_OPERATIONS;
    public static final ForgeConfigSpec.IntValue CROP_GROWTH_ATTEMPTS;
    public static final ForgeConfigSpec.BooleanValue DEBUG_LOGGING;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        ENABLE_NIGHTSHIFT = builder
            .comment("Master switch. Set to false to turn off everything Nightshift does overnight.", "Changes to this file apply at the next sleep, no restart needed. Default: true")
            .define("enableNightshift", true);
        PROCESSING_RADIUS = builder
            .comment("How far from each sleeping player to look, in chunks. 0 is only the chunk with the bed, 2 is a 5x5 area.", "Only loaded chunks are checked. Default: 2")
            .defineInRange("processingRadius", 2, 0, 8);
        MAX_TOTAL_OPERATIONS_PER_SLEEP = builder
            .comment("Most furnaces, campfires and crops helped in one sleep, all together. Each one counts once.", "Furnaces go first, then campfires, then crops. Lower it if mornings stutter. Default: 128")
            .defineInRange("maxTotalOperationsPerSleep", 128, 0, 4096);
        ENABLE_FURNACES = builder
            .comment("Furnaces, smokers and blast furnaces get extra progress overnight. Default: true")
            .define("enableFurnaces", true);
        MAX_FURNACE_OPERATIONS = builder
            .comment("Most furnaces helped in one sleep. The ones nearest to a sleeping player go first. Default: 16")
            .defineInRange("maxFurnaceOperations", 16, 0, 512);
        FURNACE_BONUS_TICKS = builder
            .comment("Extra ticks for each furnace. They burn fuel as usual.", "200 smelts one item in a furnace, or two in a smoker or blast furnace. Default: 200")
            .defineInRange("furnaceBonusTicks", 200, 0, 1200);
        ENABLE_CAMPFIRES = builder
            .comment("Lit campfires with food on them get extra progress overnight. Default: true")
            .define("enableCampfires", true);
        MAX_CAMPFIRE_OPERATIONS = builder
            .comment("Most campfires helped in one sleep. The ones nearest to a sleeping player go first. Default: 16")
            .defineInRange("maxCampfireOperations", 16, 0, 512);
        CAMPFIRE_BONUS_TICKS = builder
            .comment("Extra ticks for each campfire. 600 cooks food from raw to done. Default: 600")
            .defineInRange("campfireBonusTicks", 600, 0, 1200);
        ENABLE_CROPS = builder
            .comment("Crops get a chance to grow overnight. Default: true")
            .define("enableCrops", true);
        MAX_CROP_OPERATIONS = builder
            .comment("Most crop plants helped in one sleep, picked at random from every field in range. Default: 32")
            .defineInRange("maxCropOperations", 32, 0, 1024);
        CROP_GROWTH_ATTEMPTS = builder
            .comment("Chances to grow for each of those plants. Light and water matter as usual,", "so most chances do not add a stage. Default: 1")
            .defineInRange("cropGrowthAttempts", 1, 0, 16);
        DEBUG_LOGGING = builder
            .comment("Writes one line to the server log after each sleep with what was helped. Default: false")
            .define("debugLogging", false);

        SPEC = builder.build();
    }

    private static volatile ModConfig loadedConfig;
    private static volatile FileTime loadedFileTime;

    private NightshiftConfig() {
    }

    public static int processingRadius() {
        return Math.max(0, PROCESSING_RADIUS.get());
    }

    public static int maxTotalOperationsPerSleep() {
        return Math.max(0, MAX_TOTAL_OPERATIONS_PER_SLEEP.get());
    }

    public static int maxFurnaceOperations() {
        return Math.max(0, MAX_FURNACE_OPERATIONS.get());
    }

    public static int furnaceBonusTicks() {
        return Math.max(0, FURNACE_BONUS_TICKS.get());
    }

    public static int maxCampfireOperations() {
        return Math.max(0, MAX_CAMPFIRE_OPERATIONS.get());
    }

    public static int campfireBonusTicks() {
        return Math.max(0, CAMPFIRE_BONUS_TICKS.get());
    }

    public static int maxCropOperations() {
        return Math.max(0, MAX_CROP_OPERATIONS.get());
    }

    public static int cropGrowthAttempts() {
        return Math.max(0, CROP_GROWTH_ATTEMPTS.get());
    }

    @SubscribeEvent
    public static void onConfigLoading(ModConfigEvent.Loading event) {
        if (event.getConfig().getSpec() == SPEC) {
            loadedConfig = event.getConfig();
            loadedFileTime = fileTime(loadedConfig);
        }
    }

    /**
     * Forge misses edits from editors that save by replacing the file, and can read one that is still being written.
     * Look for a newer file before using the values.
     */
    public static void reloadIfFileChanged() {
        ModConfig config = loadedConfig;
        if (config == null || !(config.getConfigData() instanceof CommentedFileConfig file)) {
            return;
        }

        FileTime time = fileTime(config);
        if (time == null || time.equals(loadedFileTime)) {
            return;
        }
        loadedFileTime = time;

        try {
            // Parse a copy first, so a typo leaves the working settings alone.
            CommentedConfig parsed = TomlFormat.instance().createParser()
                .parse(file.getNioPath(), FileNotFoundAction.THROW_ERROR);
            if (!SPEC.isCorrect(parsed)) {
                SPEC.correct(parsed);
                // Swap the corrected file in whole, so Forge's file watcher never reads a half-written one.
                Path corrected = file.getNioPath().resolveSibling(config.getFileName() + ".tmp");
                TomlFormat.instance().createWriter().write(parsed, corrected, WritingMode.REPLACE);
                Files.move(corrected, file.getNioPath(), StandardCopyOption.REPLACE_EXISTING);
                loadedFileTime = fileTime(config);
            }
            file.load();
            SPEC.afterReload();
            NightshiftLog.LOGGER.info("Nightshift picked up changes in {}", config.getFileName());
        } catch (IOException | RuntimeException exception) {
            NightshiftLog.LOGGER.warn(
                "Nightshift could not read {}, keeping the previous settings: {}",
                config.getFileName(),
                exception.getMessage()
            );
        }
    }

    private static FileTime fileTime(ModConfig config) {
        try {
            return Files.getLastModifiedTime(config.getFullPath());
        } catch (IOException exception) {
            return null;
        }
    }
}
