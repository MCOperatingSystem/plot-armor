# Plot Armor

Give players plot armor: when they're about to die, they get lucky. It doesn't make them immortal.

Fabric mod for Minecraft 1.21.11, 26.1, 26.1.1, 26.1.2, 26.2, 26.3 and 26.4. Requires Fabric API.
On a server only the server needs it. It also works in singleplayer (with cheats on).

| Danger | What happens |
| --- | --- |
| Burning | The fire goes out when they're down to two hearts |
| Lava, magma | It doesn't burn them for 10 seconds, enough to get out |
| Drowning | They get one more breath of air |
| Sand or gravel on their head | It breaks |
| Freezing, wither | It wears off |
| Starving to death | They get a little food |
| A deadly fall | They land with half a heart left |
| A deadly hit, arrow or explosion | They survive with half a heart, and hits miss them for 2 seconds |

Each kind of luck works once a minute, so staying in danger still kills them. Nothing helps against the
void, `/kill`, the world border or being stuck inside solid blocks.

Mobs also bother them less, all the time:

- Mobs notice them from half as far away.
- One in three mob attacks misses (not explosions).
- Only a quarter of the usual hostile mobs spawn within 64 blocks of them, so their mob farms are slower
  too. Spawners aren't affected.

## Commands (operators)

| Command | |
| --- | --- |
| `/plotarmor` | Who has plot armor, and the settings |
| `/plotarmor give <players>` | Give plot armor |
| `/plotarmor take <players>` | Take it away |
| `/plotarmor cooldown <seconds>` | How long each kind of luck takes to come back (default 60, at least 5) |
| `/plotarmor messages <on\|off>` | Tell players what just saved them (default off) |

It's all saved with the world, in `plot-armor.json`.

## Building

`./gradlew build` builds a jar for every Minecraft version into `versions/<mc>/build/libs` (JDK 25).
`./smoketest.sh 26.3 1.21.11` starts a real server for each version and checks the mod in it.
Every merge to `main` publishes a release with all jars and `builds.json`.

## License

GPL-3.0-or-later
