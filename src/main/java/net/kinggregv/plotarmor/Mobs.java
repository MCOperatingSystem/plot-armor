package net.kinggregv.plotarmor;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;

/** Mobs bother players with plot armor less. */
public final class Mobs {
	/** Mobs notice them from half as far away. */
	public static final double VISIBILITY = 0.5;
	/** One in this many mob attacks misses. */
	private static final int MISS_ONE_IN = 3;
	/** One in this many hostile mobs still spawns within this many blocks of them. */
	private static final int SPAWN_ONE_IN = 4;
	private static final double SPAWN_DISTANCE = 64;

	private Mobs() {
	}

	static boolean misses(ServerPlayer player, DamageSource source) {
		return source.getEntity() instanceof Mob && !source.is(DamageTypeTags.IS_EXPLOSION) && player.getRandom().nextInt(MISS_ONE_IN) == 0;
	}

	public static boolean stopsSpawn(ServerLevel level, MobCategory category, double x, double y, double z) {
		if (category != MobCategory.MONSTER) return false;
		for (ServerPlayer player : level.players()) {
			if (PlotArmorData.get().has(player.getUUID()) && player.distanceToSqr(x, y, z) < SPAWN_DISTANCE * SPAWN_DISTANCE) {
				return level.getRandom().nextInt(SPAWN_ONE_IN) != 0;
			}
		}
		return false;
	}
}
