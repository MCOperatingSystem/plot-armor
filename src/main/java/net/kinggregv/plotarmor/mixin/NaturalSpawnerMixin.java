package net.kinggregv.plotarmor.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.kinggregv.plotarmor.Luck;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Luck that spawn by themselves in the dark (not from spawners or eggs). */
@Mixin(NaturalSpawner.class)
abstract class NaturalSpawnerMixin {
	@ModifyReturnValue(method = "isValidSpawnPostitionForType", at = @At("RETURN"))
	private static boolean plotarmor$fewerLuck(boolean valid, @Local(argsOnly = true) ServerLevel level,
			@Local(argsOnly = true) MobCategory category, @Local(argsOnly = true) BlockPos.MutableBlockPos pos) {
		return valid && !Luck.stopsSpawn(level, category, pos.getX(), pos.getY(), pos.getZ());
	}
}
