# Plot Armor

Give players plot armor: when they're about to die, they get lucky. It looks like ordinary luck, and
they can still die.

Fabric mod for Minecraft 1.21.11, 26.1, 26.1.1, 26.1.2, 26.2, 26.3 and 26.4. Requires Fabric API.
On a server only the server needs it. It also works in singleplayer (with cheats on).

Nothing changes until they're about to die: at three hearts or less, or when the next hit or fall would kill them.

- Half of mob attacks miss. Explosions don't.
- When they're on fire it soon goes out.
- At three hearts or less, mobs notice them from half as far away, and only a quarter of the usual hostile
  mobs spawn within 64 blocks of them. Spawners aren't affected.
- Deadly falls are easy to clutch: looking down and holding right click places a water bucket at the right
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
