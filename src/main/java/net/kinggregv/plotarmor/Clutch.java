package net.kinggregv.plotarmor;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Easy clutches: a player in a deadly fall who looks down and holds right click with a water bucket (or something else that
 * breaks a fall) places it at the right moment, and doesn't pick the water up again until they click anew.
 */
public final class Clutch {
	/** While right click is held, the game uses the item again after exactly this many of its ticks. */
	private static final int REPEAT_TICKS = 4;

	/** Items that break a fall, and how much of the fall's damage they still take. */
	private static final Map<Item, Double> ITEMS = Map.of(
			Items.WATER_BUCKET, 0.0,
			Items.POWDER_SNOW_BUCKET, 0.0,
			Items.SLIME_BLOCK, 0.0,
			Items.COBWEB, 0.0,
			Items.SCAFFOLDING, 0.0,
			Items.TWISTING_VINES, 0.0,
			Items.SWEET_BERRIES, 0.0,
			Items.HAY_BLOCK, 0.2,
			Items.HONEY_BLOCK, 0.2);

	private static final class Hands {
		/** Ticks of the player's own game, so lag doesn't matter. */
		int tick;
		int lastUse = -1000;
		/** This click placed water to survive a fall, so it doesn't take it back. */
		boolean keepWater;
		/** What was placed for the fall going on now. */
		BlockPos placed;
		BlockState placedState;
		double falls;
	}

	private static final Map<UUID, Hands> HANDS = new HashMap<>();
	/** True while this class uses an item, which isn't a click. */
	private static boolean placing;

	private Clutch() {
	}

	static void reset() {
		HANDS.clear();
	}

	private static Hands hands(ServerPlayer player) {
		return HANDS.computeIfAbsent(player.getUUID(), id -> new Hands());
	}

	private static boolean has(ServerPlayer player) {
		return PlotArmorData.get().has(player.getUUID());
	}

	/** The player's game finished a tick. */
	public static void tick(ServerPlayer player) {
		if (has(player)) hands(player).tick++;
	}

	/** The player's game used an item. False if it shouldn't work: refilling the bucket that this same click emptied. */
	public static boolean use(ServerPlayer player, ItemStack stack) {
		if (placing || !has(player)) return true;
		Hands hands = hands(player);
		int since = hands.tick - hands.lastUse;
		hands.lastUse = hands.tick;
		// 0: one click can try the block first and then the item
		if (since != 0 && since != REPEAT_TICKS) hands.keepWater = false;
		if (isFullBucket(stack) && player.fallDistance > 0) {
			// the game may place it by itself with this use
			BlockHitResult hit = lookAt(player, player.blockInteractionRange());
			if (hit.getType() == HitResult.Type.BLOCK && Luck.fallKills(player, fall(player, hit.getLocation().y))) hands.keepWater = true;
		}
		if (!stack.is(Items.BUCKET) || !hands.keepWater) return true;
		// their game already shows it full
		player.containerMenu.sendAllDataToRemote();
		return false;
	}

	private static BlockHitResult lookAt(ServerPlayer player, double reach) {
		Vec3 eyes = player.getEyePosition();
		return player.level().clip(new ClipContext(eyes, eyes.add(player.getLookAngle().scale(reach)),
				ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
	}

	/** How far they'll have fallen once they land at this height. */
	private static double fall(ServerPlayer player, double ground) {
		return player.fallDistance + Math.max(0, player.getY() - ground);
	}

	private static boolean isFullBucket(ItemStack stack) {
		return stack.is(Items.WATER_BUCKET) || stack.is(Items.LAVA_BUCKET) || stack.is(Items.POWDER_SNOW_BUCKET)
				|| stack.getItem() instanceof MobBucketItem;
	}

	/** The player moved, and the game is about to add that to their fall and hurt them if they landed. */
	public static void moved(ServerPlayer player, Vec3 movement, boolean landed) {
		if (!has(player)) return;
		Hands hands = hands(player);
		if (player.fallDistance <= 0 && movement.y >= 0) hands.placed = null;
		if (hands.placed == null && shouldPlace(player, hands, movement)) place(player, hands, movement, landed);
		if (!landed || hands.placed == null) return;
		// Standing on it is up to the game, except on scaffolding, which only breaks the falls of players who sneak. A player
		// whose game doesn't show it yet because of lag lands on the ground under it (or, inside a solid block, gets moved back).
		double above = player.getY() - hands.placed.getY();
		boolean standing = above > 0.5 && above < 1.1 && !hands.placedState.is(Blocks.SCAFFOLDING);
		if (!standing && player.level().getBlockState(hands.placed).is(hands.placedState.getBlock())
				&& player.getBoundingBox().inflate(0.5, 5, 0.5).intersects(new AABB(hands.placed))) {
			// the game adds this last movement itself
			double last = Math.min(movement.y, 0);
			double safe = player.getAttributeValue(Attributes.SAFE_FALL_DISTANCE);
			double fall = hands.falls == 0 ? 0 : safe + (player.fallDistance - last - safe) * hands.falls;
			player.fallDistance = fall + last;
		}
		hands.placed = null;
	}

	private static boolean shouldPlace(ServerPlayer player, Hands hands, Vec3 movement) {
		return hands.tick - hands.lastUse < REPEAT_TICKS
				&& movement.y < 0
				&& player.fallDistance - movement.y > player.getAttributeValue(Attributes.SAFE_FALL_DISTANCE)
				&& !player.getAbilities().invulnerable && !player.isPassenger() && !player.isFallFlying() && !player.isInWater();
	}

	private static void place(ServerPlayer player, Hands hands, Vec3 movement, boolean landed) {
		InteractionHand hand = InteractionHand.MAIN_HAND;
		if (falls(player.getItemInHand(hand)) == null) hand = InteractionHand.OFF_HAND;
		ItemStack stack = player.getItemInHand(hand);
		Double falls = falls(stack);
		if (falls == null || player.getCooldowns().isOnCooldown(stack)) return;

		ServerLevel level = player.level();
		boolean water = stack.is(Items.WATER_BUCKET) || stack.getItem() instanceof MobBucketItem;
		// solid blocks can't be placed once the player stands there, so they get the reach of where the player is a tick later
		double reach = player.blockInteractionRange() + (water ? 0 : -movement.y + 0.1);
		BlockHitResult hit = lookAt(player, reach);
		if (hit.getType() != HitResult.Type.BLOCK || !level.mayInteract(player, hit.getBlockPos())) return;
		// only falls they wouldn't survive; the game hasn't added this last movement to the fall yet
		if (!Luck.fallKills(player, fall(player, hit.getLocation().y) - movement.y)) return;
		BlockPos beside = hit.getBlockPos().relative(hit.getDirection());

		// it has to be where the player lands
		double ticks = landed ? 0 : Math.max(0, player.getY() - beside.getY()) / -movement.y;
		AABB landing = player.getBoundingBox().move(movement.x * ticks, 0, movement.z * ticks);
		if (landing.maxX <= beside.getX() || landing.minX >= beside.getX() + 1
				|| landing.maxZ <= beside.getZ() || landing.minZ >= beside.getZ() + 1) return;

		Item item = stack.getItem();
		placing = true;
		try {
			if (water) {
				player.gameMode.useItem(player, level, stack, hand);
			} else {
				stack.useOn(new UseOnContext(player, hand, hit));
			}
		} finally {
			placing = false;
		}
		if (water && player.getItemInHand(hand).is(item)) return;
		// water can also go into the block that was looked at, and blocks replace grass
		for (BlockPos pos : new BlockPos[]{beside, hit.getBlockPos()}) {
			BlockState state = level.getBlockState(pos);
			if (water ? !state.getFluidState().is(FluidTags.WATER) : !isBlockOf(state, item)) continue;
			hands.placed = pos.immutable();
			hands.placedState = state;
			hands.falls = falls;
			hands.keepWater = true;
			//? if >=26.3 {
			player.swing(hand, item.getDefaultInstance().getInteractAnimation(), true);
			//?} else {
			/*player.swing(hand, true);
			*///?}
			return;
		}
	}

	private static boolean isBlockOf(BlockState state, Item item) {
		return state.getBlock().asItem() == item;
	}

	/** Null if the item doesn't break falls. */
	private static Double falls(ItemStack stack) {
		return stack.getItem() instanceof MobBucketItem ? Double.valueOf(0) : ITEMS.get(stack.getItem());
	}
}
