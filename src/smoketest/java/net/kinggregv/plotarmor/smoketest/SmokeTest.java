package net.kinggregv.plotarmor.smoketest;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

/** Every danger happens to two players at once: NAME has plot armor and lives, xNAME has none and dies. */
public final class SmokeTest implements ModInitializer {
	private static final String[] DANGERS = {"burn", "infire", "lava", "drown", "sand", "wither", "starve", "freeze", "fall", "hit", "void", "kill", "stone", "taken"};
	private final Map<String, TestKit.Fake> players = new HashMap<>();
	private final TestKit t = new TestKit();

	@Override
	public void onInitialize() {
		t.step(20, s -> {
			t.command(null, "difficulty hard");
			t.command(null, "gamerule natural_health_regeneration false");
			t.command(null, "gamerule spawn_mobs false");
			for (int i = 0; i < DANGERS.length; i++) {
				// the flat world's floor is at -60
				players.put(DANGERS[i], t.join(DANGERS[i], i * 8 + 0.5, -60, 0.5));
				players.put("x" + DANGERS[i], t.join("x" + DANGERS[i], i * 8 + 0.5, -60, 12.5));
				t.command(null, "plotarmor give " + DANGERS[i]);
			}
			t.command(null, "plotarmor messages on");
			t.command(null, "plotarmor take taken");
			String saved = Files.readString(s.getWorldPath(LevelResource.ROOT).resolve("plot-armor.json"));
			t.sees(saved, "\"burn\"", "the saved file");
			t.doesntSee(saved, "\"taken\"", "the saved file");
		});
		// new players can't be hurt for their first 3 seconds
		t.step(100, s -> {
			both("burn", p -> {
				p.setHealth(6);
				p.setRemainingFireTicks(400);
			});
			both("infire", p -> {
				p.setHealth(6);
				block(p, 0, Blocks.FIRE);
			});
			both("lava", p -> {
				p.setHealth(9);
				block(p, 0, Blocks.LAVA);
				block(p, 1, Blocks.LAVA);
			});
			both("drown", p -> {
				p.setHealth(5);
				p.setAirSupply(0);
				block(p, 0, Blocks.WATER);
				block(p, 1, Blocks.WATER);
			});
			both("sand", p -> {
				p.setHealth(5);
				block(p, 0, Blocks.SAND);
				block(p, 1, Blocks.SAND);
			});
			both("stone", p -> {
				p.setHealth(5);
				block(p, 0, Blocks.STONE);
				block(p, 1, Blocks.STONE);
			});
			t.command(null, "effect give wither wither 60 1");
			t.command(null, "effect give xwither wither 60 1");
			both("wither", p -> p.setHealth(5));
			both("starve", p -> {
				p.setHealth(1);
				p.getFoodData().setFoodLevel(0);
				p.getFoodData().setSaturation(0);
			});
			damage("freeze", 30, "freeze");
			damage("fall", 100, "fall");
			damage("hit", 100, "mob_attack");
			damage("void", 1000, "out_of_world");
			damage("taken", 100, "mob_attack");
			t.command(null, "kill kill");
			t.command(null, "kill xkill");
			t.check(get("fall").getHealth() == 1, "a deadly fall leaves half a heart");
			t.check(get("hit").getHealth() == 1, "a deadly hit leaves half a heart");
			t.check(get("freeze").getHealth() == 20, "freezing should have been stopped");
			for (String who : new String[]{"void", "xvoid", "kill", "xkill", "taken", "xfall", "xhit", "xfreeze"}) dead(who);
		});
		t.step(25, s -> {
			// the next hit misses
			t.command(null, "damage hit 100 minecraft:mob_attack");
			lives("hit");
		});
		t.step(115, s -> {
			for (String who : new String[]{"burn", "infire", "lava", "drown", "sand", "wither", "starve"}) {
				lives(who);
				dead("x" + who);
			}
			dead("stone");
			t.check(get("burn").getRemainingFireTicks() <= 0, "burn is still on fire");
			t.check(get("infire").getRemainingFireTicks() <= 0, "infire is still on fire");
			t.check(get("starve").getFoodData().getFoodLevel() > 0, "starve has no food");
			t.sees(players.get("burn").seen(), "The fire went out just in time", "burn");
			// not immortal: the same luck doesn't come twice in a minute
			t.command(null, "damage hit 100 minecraft:mob_attack");
			dead("hit");
			t.command(null, "damage fall 100 minecraft:fall");
			dead("fall");
			get("burn").setRemainingFireTicks(400);
			// a shorter cooldown brings it back
			t.command(null, "plotarmor cooldown 5");
			t.command(null, "damage freeze 100 minecraft:freeze");
			lives("freeze");
		});
		t.step(160, s -> {
			dead("lava");
			lives("burn");
			t.command(null, "plotarmor cooldown 1000");
			get("burn").setRemainingFireTicks(400);
		});
		t.step(160, s -> {
			dead("burn");
			t.command(null, "time set midnight");
			// far from the world's spawn, where nothing spawns
			players.put("seen", t.join("seen", 3000.5, -60, 0.5));
			players.put("xseen", t.join("xseen", 3000.5, -60, 1000.5));
			t.command(null, "plotarmor give seen");
		});
		t.step(100, s -> {
			// a zombie notices players within 35 blocks; without data of its own a summoned one can randomly see much further
			both("seen", p -> t.command(null, "summon zombie " + (p.getX() + 25) + " -60 " + p.getZ() + " {PersistenceRequired:1b}"));
		});
		t.step(80, s -> {
			t.check(zombie("xseen").getTarget() == get("xseen"), "the zombie should have noticed xseen");
			t.check(zombie("seen").getTarget() == null, "the zombie shouldn't have noticed seen");
			int hits = hits("seen");
			t.check(hits > 200 && hits < 330, "about 267 of 400 attacks should hit seen, not " + hits);
			t.check(hits("xseen") == 400, "every attack should hit xseen");
			t.command(null, "kill @e[type=!player]");
			int with = spawns("seen");
			int without = spawns("xseen");
			t.check(without > 100, "only " + without + " mobs spawned around xseen");
			t.check(with > 0 && with < without * 0.4, with + " mobs spawned around seen, " + without + " around xseen");
		});
		t.start();
	}

	private Zombie zombie(String near) {
		ServerPlayer player = get(near);
		return player.level().getEntitiesOfClass(Zombie.class, player.getBoundingBox().inflate(40)).getFirst();
	}

	/** How many of 400 zombie attacks hurt the player. */
	private int hits(String who) {
		ServerPlayer player = get(who);
		Zombie zombie = zombie(who);
		int hits = 0;
		for (int i = 1; i <= 400; i++) {
			player.setHealth(20);
			// each hit is a bit harder than the last, or the short safe time after a hit would block it
			if (player.hurtServer(player.level(), player.damageSources().mobAttack(zombie), 1 + i * 0.001F)) hits++;
		}
		return hits;
	}

	/** How many monsters spawn in 2000 tries, 32 blocks from the player. */
	private int spawns(String who) {
		ServerPlayer player = get(who);
		int spawned = 0;
		for (int i = 0; i < 2000; i++) {
			NaturalSpawner.spawnCategoryForPosition(MobCategory.MONSTER, player.level(), player.blockPosition().offset(32, 0, 0));
			for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(100))) {
				spawned++;
				mob.discard();
			}
		}
		return spawned;
	}

	private interface Setup {
		void run(ServerPlayer player);
	}

	private void both(String danger, Setup setup) {
		setup.run(get(danger));
		setup.run(get("x" + danger));
	}

	private void damage(String who, int amount, String type) {
		t.command(null, "damage " + who + " " + amount + " minecraft:" + type);
		t.command(null, "damage x" + who + " " + amount + " minecraft:" + type);
	}

	private static void block(ServerPlayer player, int up, net.minecraft.world.level.block.Block block) {
		player.level().setBlockAndUpdate(BlockPos.containing(player.getX(), -60 + up, player.getZ()), block.defaultBlockState());
	}

	private ServerPlayer get(String who) {
		return players.get(who).player;
	}

	private void lives(String who) {
		t.check(get(who).isAlive(), who + " should be alive");
	}

	private void dead(String who) {
		t.check(!get(who).isAlive(), who + " should be dead but has " + get(who).getHealth() + " health");
	}
}
