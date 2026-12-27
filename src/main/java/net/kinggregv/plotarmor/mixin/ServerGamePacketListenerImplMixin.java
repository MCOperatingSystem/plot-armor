package net.kinggregv.plotarmor.mixin;

import net.kinggregv.plotarmor.Clutch;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
abstract class ServerGamePacketListenerImplMixin {
	@Shadow
	public ServerPlayer player;

	@Inject(method = "handleClientTickEnd", at = @At("TAIL"))
	private void plotarmor$tick(ServerboundClientTickEndPacket packet, CallbackInfo ci) {
		Clutch.tick(player);
	}
}
