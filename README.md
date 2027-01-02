# Nightshift

Nightshift is a small Forge mod for 1.20.1 that lets a few basic survival systems keep moving while players sleep.

## What it does right now

- furnaces can process part of a smelt during sleep
- smokers and blast furnaces can move forward too
- campfires keep cooking
- crops can get partial growth ticks, including most modded crops
- sleep processing values are configurable

That scope is narrow on purpose.

## Why it exists

Sleep mods usually drift one of two ways.

Vanilla leaves the world feeling oddly frozen.

The other direction is fake ticking, automation creep, machine boosting, weird sleep gadgets, or trying to simulate the whole skipped night. Nightshift is for the middle bit. Mostly survival servers. Mostly ordinary utility blocks. Mostly just making morning feel like at least a little time passed.

## Installation

1. Install Forge for Minecraft 1.20.1.
2. Drop Nightshift into the `mods` folder.
3. Launch once so config files generate.
4. Adjust the values in `config/nightshift-common.toml` if the defaults feel too loose for your world. Changes apply at the next sleep.

On a server, only the server needs the mod.

Optional compatibility with Configured is included if you want in-game config access.

## Compatibility

Works with vanilla furnaces, campfires and crops, and with modded crops that use the normal crop code. Farmer's Delight cabbages and onions grow; its tomatoes use their own code and do not.

Worth knowing:

- modded machines that are not built on the vanilla furnace are left alone
- when several players sleep, they take turns, so everyone's base gets some of the night
- very large farms only move a little per night on the default limits

## Known limitations

Nightshift does not try to process every possible block or world mechanic during sleep.

It only pushes a limited set of systems forward, and only partway. If something does not participate in the sleep pass, it may simply do nothing. If a server runs giant crop setups, those worlds probably need lower values than a smaller co-op world.

## Migration Note

The mod was previously developed under the working name Blink.
Nightshift is the public release name going forward.
Existing worlds or configs may need old config files renamed or regenerated because the mod ID changed from `blink` to `nightshift`.

## License

MIT License

## Links

- GitHub: https://github.com/GOGLEOX/nightshift
- Website: https://gogleox.github.io/gxfoundry
- CurseForge: https://curseforge.com/minecraft/mc-mods/nightshift
- Modrinth: [NOT UPLOADED YET]

---

GOGLEOX Foundry - Forged in fire, Crafted for utility.
