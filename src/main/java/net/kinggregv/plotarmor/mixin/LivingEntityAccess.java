package net.kinggregv.plotarmor.mixin;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The game's own damage sums. */
@Mixin(LivingEntity.class)
public interface LivingEntityAccess {
	@Invoker("getDamageAfterMagicAbsorb")
	float plotarmor$afterEnchantments(DamageSource source, float amount);

	@Invoker("calculateFallDamage")
	int plotarmor$fallDamage(double distance, float multiplier);
}
