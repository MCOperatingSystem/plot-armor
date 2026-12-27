# Plot Armor

Give players plot armor: they just get lucky. It looks like ordinary luck, and they can still die.

Fabric mod for Minecraft 1.21.11, 26.1, 26.1.1, 26.1.2, 26.2, 26.3 and 26.4. Requires Fabric API.
On a server only the server needs it. It also works in singleplayer (with cheats on).

- Mobs notice them from half as far away, and a third of mob attacks miss (half when they're down to three
  hearts). Explosions don't miss.
- Only a quarter of the usual hostile mobs spawn within 64 blocks of them, so their mob farms are slower
  too. Spawners aren't affected.
- When they're on fire it goes out sooner, especially at low health.
- Mobs they kill and ores they mine drop one more a quarter of the time. Fishing and some chests are a bit
  better.
- Clutches are easy: looking down and holding right click while falling places a water bucket at the right
  moment, and the same click doesn't pick it up again. This also works with fish buckets, powder snow, slime,
  hay and honey blocks, cobwebs, scaffolding, twisting vines and sweet berries.

Nothing helps against lava, drowning or a fall without a clutch.

## Commands (operators)

| Command | |
| --- | --- |
| `/plotarmor` | Who has plot armor |
| `/plotarmor give <players>` | Give plot armor |
| `/plotarmor take <players>` | Take it away |

It's saved with the world, in `plot-armor.json`.

## Building

`./gradlew build` builds a jar for every Minecraft version into `versions/<mc>/build/libs` (JDK 25).
`./smoketest.sh 26.3 1.21.11` starts a real server for each version and checks the mod in it.
`./clutchtest.sh 26.3 1.21.11` starts a real game for each version and falls down with clutch items.
Every merge to `main` publishes a release with all jars and `builds.json`.

## License

GPL-3.0-or-later
