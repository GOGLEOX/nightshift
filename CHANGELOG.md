# Changelog

## Unreleased
- Fixed crops never growing overnight in open fields. Only crops with a block above them were being picked up.
- Fixed one furnace using up the whole sleep budget. `maxTotalOperationsPerSleep` now counts each furnace, campfire or crop once instead of counting every tick.
- Furnaces with nothing to smelt, or no fuel, are skipped.

## 0.0.1-alpha
- Renamed project from Blink to Nightshift due to name conflict.
- No gameplay behavior changed.
