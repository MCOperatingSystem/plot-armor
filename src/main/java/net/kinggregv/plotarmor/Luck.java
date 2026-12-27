package net.kinggregv.plotarmor;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.List;

/** All the ways things go a bit better for players with plot armor. */
public final class Luck {
	/** Mobs notice them from half as far away. */
	public static final double VISIBILITY = 0.5;
	/** Added to the game's own luck, which makes fishing and some chests better. */
	public static final float GAME_LUCK = 1;

	/** With this little health (three hearts) they're luckier. */
	private static final float LOW_HEALTH = 6;
	/** The chance, each second, that the fire they're burning with goes out. */
	private static final float FIRE = 1 / 3F;
	private static final float FIRE_LOW_HEALTH = 3 / 4F;
	/** The chance that a mob's attack misses. */
	private static final float MISS = 1 / 3F;
	private static final float MISS_LOW_HEALTH = 1 / 2F;
	/** The chance that a mob or an ore drops one more. */
	private static final float DROP = 1 / 4F;
	/** The chance that a hostile mob doesn't spawn, within this many blocks of them. */
	private static final float NO_SPAWN = 3 / 4F;
	private static final double SPAWN_DISTANCE = 64;

	private Luck() {
	}

	/** Damage about to be dealt: true if it isn't. */
	static boolean avoids(ServerPlayer player, DamageSource source) {
		RandomSource random = player.getRandom();
		boolean low = player.getHealth() <= LOW_HEALTH;
		if (source.is(DamageTypes.ON_FIRE)) {
			if (random.nextFloat() >= (low ? FIRE_LOW_HEALTH : FIRE)) return false;
			player.clearFire();
			return true;
		}
		return source.getEntity() instanceof Mob && !source.is(DamageTypeTags.IS_EXPLOSION)
				&& random.nextFloat() < (low ? MISS_LOW_HEALTH : MISS);
	}

	public static boolean stopsSpawn(ServerLevel level, MobCategory category, double x, double y, double z) {
		if (category != MobCategory.MONSTER) return false;
		for (ServerPlayer player : level.players()) {
			if (PlotArmorData.get().has(player.getUUID()) && player.distanceToSqr(x, y, z) < SPAWN_DISTANCE * SPAWN_DISTANCE) {
				return level.getRandom().nextFloat() < NO_SPAWN;
			}
		}
		return false;
	}

	/** Now and then a mob they killed or an ore they mined drops one more of something. */
	static void addDrop(LootContext context, List<ItemStack> drops) {
		BlockState block = optional(context, LootContextParams.BLOCK_STATE);
		Entity who;
		if (block != null) {
			if (!block.is(ConventionalBlockTags.ORES)) return;
			who = optional(context, LootContextParams.THIS_ENTITY);
		} else {
			if (!(optional(context, LootContextParams.THIS_ENTITY) instanceof Mob)) return;
			who = optional(context, LootContextParams.LAST_DAMAGE_PLAYER);
		}
		if (!(who instanceof ServerPlayer player) || !PlotArmorData.get().has(player.getUUID()) || context.getRandom().nextFloat() >= DROP) return;
		for (ItemStack drop : drops) {
			// nothing special like nether stars, and no ore blocks from silk touch: those could be placed and mined again for more
			if (drop.isEmpty() || drop.getCount() >= drop.getMaxStackSize() || drop.getRarity() != Rarity.COMMON
					|| block != null && drop.is(block.getBlock().asItem())) continue;
			drop.grow(1);
			return;
		}
	}

	private static <T> T optional(LootContext context, ContextKey<T> key) {
		//? if >=26.3 {
		return context.getOptional(key);
		//?} else {
		/*return context.getOptionalParameter(key);
		*///?}
	}
}
