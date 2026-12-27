package net.kinggregv.plotarmor.smoketest;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Files;

/** Everything happens to two players, far from each other: Lucky has plot armor, Plain doesn't. */
public final class SmokeTest implements ModInitializer {
	private final TestKit t = new TestKit();
	private ServerPlayer lucky;
	private ServerPlayer plain;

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
			t.command(null, "plotarmor give Lucky");
			t.command(null, "plotarmor give Plain");
			t.command(null, "plotarmor take Plain");
			String saved = Files.readString(s.getWorldPath(LevelResource.ROOT).resolve("plot-armor.json"));
			t.sees(saved, "\"Lucky\"", "the saved file");
			t.doesntSee(saved, "\"Plain\"", "the saved file");
		});
		// a zombie notices players within 35 blocks; without data of its own a summoned one can randomly see much further
		t.step(100, s -> {
			for (ServerPlayer p : new ServerPlayer[]{lucky, plain}) {
				t.command(null, "summon zombie " + (p.getX() + 25) + " -60 " + p.getZ() + " {PersistenceRequired:1b}");
			}
		});
		t.step(80, s -> {
			t.check(zombie(plain).getTarget() == plain, "the zombie should have noticed Plain");
			t.check(zombie(lucky).getTarget() == null, "the zombie shouldn't have noticed Lucky");

			DamageSource bite = lucky.damageSources().mobAttack(zombie(lucky));
			about(hurts(lucky, bite, 20), 667, "attacks on Lucky");
			about(hurts(lucky, bite, 5), 500, "attacks on Lucky with low health");
			t.check(hurts(plain, plain.damageSources().mobAttack(zombie(plain)), 5) == 1000, "every attack should hit Plain");
			DamageSource fire = lucky.damageSources().onFire();
			about(hurts(lucky, fire, 20), 667, "burns of Lucky");
			about(hurts(lucky, fire, 5), 250, "burns of Lucky with low health");
			t.check(hurts(plain, fire, 5) == 1000, "every burn should hurt Plain");
			for (DamageSource sure : new DamageSource[]{lucky.damageSources().lava(), lucky.damageSources().drown(), lucky.damageSources().fall()}) {
				t.check(hurts(lucky, sure, 20) == 1000, "luck shouldn't help with " + sure);
			}
			lucky.setRemainingFireTicks(4000);
			lucky.setHealth(20);
			for (int i = 0; i < 100 && lucky.getRemainingFireTicks() > 0; i++) lucky.hurtServer(lucky.level(), fire, 0.01F);
			t.check(lucky.getRemainingFireTicks() <= 0, "the fire never went out");
			t.command(null, "kill @e[type=!player]");

			int with = spawns(lucky);
			int without = spawns(plain);
			t.check(without > 100, "only " + without + " mobs spawned around Plain");
			t.check(with > 0 && with < without * 0.4, with + " mobs spawned around Lucky, " + without + " around Plain");

			ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
			about(mines(lucky, Blocks.DIAMOND_ORE, pickaxe), 1250, "diamonds for Lucky");
			t.check(mines(plain, Blocks.DIAMOND_ORE, pickaxe) == 1000, "diamonds for Plain");
			t.check(mines(lucky, Blocks.DIAMOND_BLOCK, pickaxe) == 1000, "a placed block mustn't become two");
			with = kills(lucky);
			without = kills(plain);
			t.check(with > without + 60, with + " drops for Lucky, " + without + " for Plain");
			t.check(lucky.getLuck() == plain.getLuck() + 1, "the game's own luck");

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

	/** How many items 1000 of the block drop. */
	private static int mines(ServerPlayer player, Block block, ItemStack tool) {
		int items = 0;
		for (int i = 0; i < 1000; i++) {
			for (ItemStack drop : Block.getDrops(block.defaultBlockState(), player.level(), BlockPos.ZERO, null, player, tool)) items += drop.getCount();
		}
		return items;
	}

	/** How many items 1000 zombies killed by the player drop. */
	private int kills(ServerPlayer player) {
		int items = 0;
		for (int i = 0; i < 1000; i++) {
			t.command(null, "summon zombie " + (player.getX() + 3) + " -60 " + player.getZ() + " {PersistenceRequired:1b}");
			Zombie zombie = zombie(player);
			zombie.hurtServer(player.level(), player.damageSources().playerAttack(player), 1000);
			zombie.discard();
			for (ItemEntity item : player.level().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(40))) {
				items += item.getItem().getCount();
				item.discard();
			}
		}
		return items;
	}
}
