package net.kinggregv.plotarmor.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.kinggregv.plotarmor.Luck;
import net.kinggregv.plotarmor.PlotArmorData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** How far away mobs notice someone (sneaking and invisibility work through this too). */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
	@ModifyReturnValue(method = "getVisibilityPercent", at = @At("RETURN"))
	private double plotarmor$harderToNotice(double visibility) {
		return (Object) this instanceof ServerPlayer player && PlotArmorData.get().has(player.getUUID()) ? visibility * Luck.VISIBILITY : visibility;
	}
}
