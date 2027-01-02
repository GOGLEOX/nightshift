# Changelog

## Unreleased
- Furnaces and campfires nearest the beds go first. In a base with more than 16 of either, the ones beside you could be skipped.
- When several players sleep, they take turns. One big base no longer uses up the night for everyone else.
- Every growing crop in range can be picked now. Small fields were mostly missed, and crops deep under a roof or underground were never found.
- Modded crops built on Minecraft's normal crop code grow overnight too, within the same limit. Crops with fully custom code may still be skipped.
- Furnaces with a full output slot are skipped, so they no longer burn extra fuel for nothing.
- Config edits apply at the next sleep without a restart, however your editor saves the file. A typo keeps the previous settings and logs a warning.
- New configs cook campfire food all the way in one sleep (`campfireBonusTicks` 600, was 40). Existing configs keep their value.
- Clearer comments in the config file. All names and your values stay the same.
- `debugLogging` now writes one line per sleep to the normal server log.
- Players without the mod no longer see a server running it marked as incompatible.

## 0.0.2-alpha
- Fixed crops never growing overnight in open fields. Only crops with a block above them were being picked up.
- Fixed one furnace using up the whole sleep budget. `maxTotalOperationsPerSleep` now counts each furnace, campfire or crop once instead of counting every tick.
- Furnaces with nothing to smelt, or no fuel, are skipped.
- Fixed furnaces and campfires being missed on one side of the bed. Every loaded chunk in `processingRadius` is checked now.

## 0.0.1-alpha
- Renamed project from Blink to Nightshift due to name conflict.
- No gameplay behavior changed.
