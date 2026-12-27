package net.kinggregv.plotarmor.mixin;

import net.kinggregv.plotarmor.Clutch;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Called for each movement a player's game sends, before the fall damage. */
@Mixin(Entity.class)
abstract class FallMixin {
	//? if >=26.4 {
	/*@Inject(method = "updateFallDistanceAndCheckFallDamageForClientControlledEntity", at = @At("HEAD"))
	private void plotarmor$moved(Vec3 movement, boolean landed, CallbackInfo ci) {
		if ((Object) this instanceof ServerPlayer player) Clutch.moved(player, movement, landed);
	}
	*///?} else {
	@Inject(method = "doCheckFallDamage", at = @At("HEAD"))
	private void plotarmor$moved(double x, double y, double z, boolean landed, CallbackInfo ci) {
		if ((Object) this instanceof ServerPlayer player) Clutch.moved(player, new Vec3(x, y, z), landed);
	}
	//?}
}
