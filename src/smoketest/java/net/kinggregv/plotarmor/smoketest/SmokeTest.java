package net.kinggregv.plotarmor.smoketest;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Files;

/** Everything happens to players far from each other: Lucky has plot armor and little health, Healthy just plot armor, Plain just little health. */
public final class SmokeTest implements ModInitializer {
	private final TestKit t = new TestKit();
	private ServerPlayer lucky;
	private ServerPlayer plain;
	private ServerPlayer healthy;

	@Override
	public void onInitialize() {
		t.step(20, s -> {
			t.command(null, "difficulty normal");
			t.command(null, "gamerule natural_health_regeneration false");
			t.command(null, "gamerule spawn_mobs false");
			t.command(null, "time set midnight");
			// far from the world's spawn, where nothing spawns; the flat world's floor is at -60
			lucky = t.join("Lucky", 3000.5, -60, 0.5).player;
			plain = t.join("Plain", 3000.5, -60, 1000.5).player;
			healthy = t.join("Healthy", 3000.5, -60, 2000.5).player;
			t.command(null, "plotarmor give Lucky");
			t.command(null, "plotarmor give Healthy");
			t.command(null, "plotarmor give Plain");
			t.command(null, "plotarmor take Plain");
			String saved = Files.readString(s.getWorldPath(LevelResource.ROOT).resolve("plot-armor.json"));
			t.sees(saved, "\"Lucky\"", "the saved file");
			t.doesntSee(saved, "\"Plain\"", "the saved file");
		});
		// a zombie notices players within 35 blocks; without data of its own a summoned one can randomly see much further
		t.step(100, s -> {
			lucky.setHealth(6);
			plain.setHealth(6);
			for (ServerPlayer p : new ServerPlayer[]{lucky, plain, healthy}) {
				t.command(null, "summon zombie " + (p.getX() + 25) + " -60 " + p.getZ() + " {PersistenceRequired:1b}");
			}
		});
		t.step(80, s -> {
			t.check(zombie(plain).getTarget() == plain, "the zombie should have noticed Plain");
			t.check(zombie(lucky).getTarget() == null, "the zombie shouldn't have noticed Lucky");

			t.check(zombie(healthy).getTarget() == healthy, "the zombie should have noticed Healthy");

			DamageSource bite = lucky.damageSources().mobAttack(zombie(lucky));
			about(hurts(lucky, bite, 6), 500, "attacks on Lucky");
			t.check(hurts(lucky, bite, 7) == 1000, "every attack should hit when it isn't about to kill");
			t.check(hurts(plain, plain.damageSources().mobAttack(zombie(plain)), 6) == 1000, "every attack should hit Plain");
			DamageSource fire = lucky.damageSources().onFire();
			about(hurts(lucky, fire, 6), 250, "burns of Lucky");
			t.check(hurts(lucky, fire, 7) == 1000, "every burn should hurt when it isn't about to kill");
			t.check(hurts(plain, fire, 6) == 1000, "every burn should hurt Plain");
			about(allowed(healthy, 25), 500, "deadly attacks on Healthy");
			t.command(null, "item replace entity Healthy armor.chest with netherite_chestplate");
			t.command(null, "item replace entity Healthy armor.legs with netherite_leggings");
		});
		t.step(5, s -> {
			t.check(allowed(healthy, 25) == 1000, "with armor that attack isn't deadly");
			DamageSource fire = lucky.damageSources().onFire();
			for (DamageSource sure : new DamageSource[]{lucky.damageSources().lava(), lucky.damageSources().drown(), lucky.damageSources().fall()}) {
				t.check(hurts(lucky, sure, 6) == 1000, "luck shouldn't help with " + sure);
			}
			lucky.setRemainingFireTicks(4000);
			lucky.setHealth(6);
			for (int i = 0; i < 100 && lucky.getRemainingFireTicks() > 0; i++) lucky.hurtServer(lucky.level(), fire, 0.01F);
			t.check(lucky.getRemainingFireTicks() <= 0, "the fire never went out");
			t.command(null, "kill @e[type=!player]");

			lucky.setHealth(6);
			int with = spawns(lucky);
			int without = spawns(plain);
			t.check(without > 100, "only " + without + " mobs spawned around Plain");
			t.check(with > 0 && with < without * 0.4, with + " mobs spawned around Lucky, " + without + " around Plain");

			int whileHealthy = spawns(healthy);
			t.check(whileHealthy > without * 0.7, whileHealthy + " mobs spawned around Healthy, " + without + " around Plain");

			// not immortal
			lucky.setHealth(20);
			t.command(null, "damage Lucky 1000 minecraft:fall");
			t.check(!lucky.isAlive(), "Lucky survived a deadly fall");
		});
		t.start();
	}

	private void about(int count, int expected, String what) {
		// more than 5 standard deviations
		t.check(Math.abs(count - expected) < 85, count + " " + what + ", expected about " + expected);
	}

	private static Zombie zombie(ServerPlayer near) {
		return near.level().getEntitiesOfClass(Zombie.class, near.getBoundingBox().inflate(40)).getFirst();
	}

	/** How many of 1000 tries hurt the player. */
	private static int hurts(ServerPlayer player, DamageSource source, float health) {
		int hurts = 0;
		for (int i = 0; i < 1000; i++) {
			player.setHealth(health);
			// in the short safe time after a hit only the difference to it counts, so each is a bit harder than the last
			player.hurtServer(player.level(), source, 1 + (step++) * 0.0001F);
			if (player.getHealth() < health) hurts++;
		}
		return hurts;
	}

	/** How many of 1000 zombie attacks this hard a player with full health doesn't avoid. */
	private static int allowed(ServerPlayer player, float amount) {
		DamageSource bite = player.damageSources().mobAttack(zombie(player));
		int allowed = 0;
		for (int i = 0; i < 1000; i++) {
			if (ServerLivingEntityEvents.ALLOW_DAMAGE.invoker().allowDamage(player, bite, amount)) allowed++;
		}
		return allowed;
	}

	private static int step;

	/** How many monsters spawn in 2000 tries, 32 blocks from the player. */
	private static int spawns(ServerPlayer player) {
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
}
