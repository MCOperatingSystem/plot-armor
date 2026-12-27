package net.kinggregv.plotarmor;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** The lucky escapes. */
final class Luck {
	/** Slow dangers are dealt with once they'd leave a player with less than this (two hearts). */
	private static final float CLOSE_CALL = 4;
	private static final int LAVA_TICKS = 10 * 20;
	/** After surviving a deadly hit, other hits miss for this long. */
	private static final int MISS_TICKS = 2 * 20;

	enum Danger {
		FIRE("The fire went out just in time"),
		LAVA("The lava isn't burning you yet, get out"),
		DROWNING("You found one last breath of air"),
		SUFFOCATION("The block on your head gave way"),
		FREEZING("You warmed up just in time"),
		WITHER("The wither wore off just in time"),
		STARVING("You found some crumbs in your pocket"),
		FALL("You landed just right"),
		HIT("That just missed your heart");

		final String message;

		Danger(String message) {
			this.message = message;
		}
	}

	/** The tick each player last escaped each danger. */
	private static final Map<UUID, Map<Danger, Integer>> LAST = new HashMap<>();

	private Luck() {
	}

	static void reset() {
		LAST.clear();
	}

	/** Damage about to be dealt: true if luck ends the danger instead. */
	static boolean avoids(ServerPlayer player, DamageSource source, float amount) {
		Danger danger = dangerOf(source);
		if (danger == null || danger == Danger.FALL) return false;
		if (danger == Danger.HIT) return ticksSince(player, danger) < MISS_TICKS;
		float left = player.getHealth() + player.getAbsorptionAmount() - amount;
		// starving only counts when it kills, or going hungry would be a source of free food
		if (danger == Danger.STARVING ? left > 0 : left >= CLOSE_CALL) return false;
		if (!ready(player, danger) || !end(player, danger)) return false;
		used(player, danger);
		return true;
	}

	/** Damage that just took a player's last health: true if they live, with half a heart. */
	static boolean survives(ServerPlayer player, DamageSource source) {
		Danger danger = dangerOf(source);
		if (danger != Danger.FALL && danger != Danger.HIT || !ready(player, danger)) return false;
		player.setHealth(1);
		used(player, danger);
		return true;
	}

	/** Null for what luck can't help with: the void, /kill and the world border. */
	private static Danger dangerOf(DamageSource source) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(DamageTypes.OUTSIDE_BORDER)) return null;
		if (source.is(DamageTypes.ON_FIRE) || source.is(DamageTypes.IN_FIRE) || source.is(DamageTypes.CAMPFIRE)) return Danger.FIRE;
		if (source.is(DamageTypes.LAVA) || source.is(DamageTypes.HOT_FLOOR)) return Danger.LAVA;
		if (source.is(DamageTypes.DROWN)) return Danger.DROWNING;
		if (source.is(DamageTypes.IN_WALL)) return Danger.SUFFOCATION;
		if (source.is(DamageTypes.FREEZE)) return Danger.FREEZING;
		if (source.is(DamageTypes.WITHER)) return Danger.WITHER;
		if (source.is(DamageTypes.STARVE)) return Danger.STARVING;
		if (source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypes.FLY_INTO_WALL)) return Danger.FALL;
		return Danger.HIT;
	}

	/** Ends a slow danger; false if there's no way out of it. */
	private static boolean end(ServerPlayer player, Danger danger) {
		switch (danger) {
			case FIRE -> putOutFire(player);
			case LAVA -> player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, LAVA_TICKS, 0, false, false, false));
			case DROWNING -> player.setAirSupply(player.getMaxAirSupply());
			case SUFFOCATION -> {
				// sand and gravel fall away; being stuck in solid stone has no lucky way out
				BlockPos head = BlockPos.containing(player.getEyePosition());
				if (!(player.level().getBlockState(head).getBlock() instanceof FallingBlock)) return false;
				for (BlockPos pos = head; player.level().getBlockState(pos).getBlock() instanceof FallingBlock; pos = pos.above()) {
					player.level().destroyBlock(pos, true);
				}
			}
			case FREEZING -> player.setTicksFrozen(0);
			case WITHER -> player.removeEffect(MobEffects.WITHER);
			case STARVING -> player.getFoodData().setFoodLevel(6);
			default -> {
				return false;
			}
		}
		return true;
	}

	/** The player stops burning, and so does what's burning around their feet. */
	private static void putOutFire(ServerPlayer player) {
		ServerLevel level = player.level();
		player.clearFire();
		BlockPos feet = player.blockPosition();
		for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-1, -1, -1), feet.offset(1, 2, 1))) {
			BlockState state = level.getBlockState(pos);
			if (state.getBlock() instanceof BaseFireBlock) {
				level.removeBlock(pos, false);
			} else if (state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT)) {
				level.setBlockAndUpdate(pos, state.setValue(CampfireBlock.LIT, false));
			}
		}
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.7F, 1.6F);
	}

	private static boolean ready(ServerPlayer player, Danger danger) {
		// lava's luck lasts a while, so its wait starts after that (or a short wait would let a player live in lava)
		int lasts = danger == Danger.LAVA ? LAVA_TICKS : 0;
		return ticksSince(player, danger) >= lasts + PlotArmorData.get().cooldownSeconds * 20L;
	}

	private static long ticksSince(ServerPlayer player, Danger danger) {
		Integer last = LAST.getOrDefault(player.getUUID(), Map.of()).get(danger);
		return last == null ? Long.MAX_VALUE : player.level().getServer().getTickCount() - last;
	}

	private static void used(ServerPlayer player, Danger danger) {
		LAST.computeIfAbsent(player.getUUID(), id -> new EnumMap<>(Danger.class)).put(danger, player.level().getServer().getTickCount());
		if (PlotArmorData.get().messages) player.sendSystemMessage(Component.literal(danger.message), true);
	}
}
