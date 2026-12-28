package net.kinggregv.plotarmor;

import net.kinggregv.plotarmor.mixin.LivingEntityAccess;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** All the ways things go a bit better for players with plot armor when they're about to die. */
public final class Luck {
	/** Mobs notice them from half as far away. */
	public static final double VISIBILITY = 0.5;

	/** With this little health (three hearts) they're about to die. */
	private static final float LOW_HEALTH = 6;
	/** The chance, each second, that the fire they're burning with goes out. */
	private static final float FIRE = 3 / 4F;
	/** The chance that a mob's attack misses. */
	private static final float MISS = 1 / 2F;
	/** The chance that a hostile mob doesn't spawn, within this many blocks of them. */
	private static final float NO_SPAWN = 3 / 4F;
	private static final double SPAWN_DISTANCE = 64;

	private Luck() {
	}

	/** Has plot armor and is about to die. */
	public static boolean helps(ServerPlayer player) {
		return PlotArmorData.get().has(player.getUUID()) && player.getHealth() + player.getAbsorptionAmount() <= LOW_HEALTH;
	}

	/** Damage about to be dealt: true if it isn't. */
	static boolean avoids(ServerPlayer player, DamageSource source, float amount) {
		boolean burning = source.is(DamageTypes.ON_FIRE);
		if (!burning && (!(source.getEntity() instanceof Mob) || source.is(DamageTypeTags.IS_EXPLOSION))) return false;
		if (!helps(player) && !kills(player, source, amount)) return false;
		if (player.getRandom().nextFloat() >= (burning ? FIRE : MISS)) return false;
		if (burning) player.clearFire();
		return true;
	}

	/** Whether this much damage would kill them, after their armor. */
	static boolean kills(ServerPlayer player, DamageSource source, float amount) {
		if (!source.is(DamageTypeTags.BYPASSES_ARMOR)) {
			amount = CombatRules.getDamageAfterAbsorb(player, amount, source, player.getArmorValue(), (float) player.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
		}
		return ((LivingEntityAccess) player).plotarmor$afterEnchantments(source, amount) >= player.getHealth() + player.getAbsorptionAmount();
	}

	/** Whether landing after falling this far would kill them. */
	static boolean fallKills(ServerPlayer player, double distance) {
		return kills(player, player.damageSources().fall(), ((LivingEntityAccess) player).plotarmor$fallDamage(distance, 1));
	}

	public static boolean stopsSpawn(ServerLevel level, MobCategory category, double x, double y, double z) {
		if (category != MobCategory.MONSTER) return false;
		for (ServerPlayer player : level.players()) {
			if (helps(player) && player.distanceToSqr(x, y, z) < SPAWN_DISTANCE * SPAWN_DISTANCE) {
				return level.getRandom().nextFloat() < NO_SPAWN;
			}
		}
		return false;
	}
}
