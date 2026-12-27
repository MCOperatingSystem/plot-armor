package net.kinggregv.plotarmor.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.kinggregv.plotarmor.Luck;
import net.kinggregv.plotarmor.PlotArmorData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Player.class)
abstract class PlayerMixin {
	@ModifyReturnValue(method = "getLuck", at = @At("RETURN"))
	private float plotarmor$luck(float luck) {
		return (Object) this instanceof ServerPlayer player && PlotArmorData.get().has(player.getUUID()) ? luck + Luck.GAME_LUCK : luck;
	}
}
