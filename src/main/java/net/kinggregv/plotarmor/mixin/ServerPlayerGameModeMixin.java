package net.kinggregv.plotarmor.mixin;

import net.kinggregv.plotarmor.Clutch;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerGameMode.class)
abstract class ServerPlayerGameModeMixin {
	@Inject(method = "useItem", at = @At("HEAD"), cancellable = true)
	private void plotarmor$use(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand, CallbackInfoReturnable<InteractionResult> result) {
		if (!Clutch.use(player, stack)) result.setReturnValue(InteractionResult.FAIL);
	}

	@Inject(method = "useItemOn", at = @At("HEAD"))
	private void plotarmor$useOn(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand, BlockHitResult hit,
			CallbackInfoReturnable<InteractionResult> result) {
		if (!stack.isEmpty()) Clutch.use(player, stack);
	}
}
