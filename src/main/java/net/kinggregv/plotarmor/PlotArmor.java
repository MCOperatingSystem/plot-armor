package net.kinggregv.plotarmor;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Players with plot armor get out of deadly trouble by luck, but only once a minute for each kind. Mobs bother them less too. */
public final class PlotArmor implements ModInitializer {
	public static final Logger LOG = LoggerFactory.getLogger("Plot Armor");

	@Override
	public void onInitialize() {
		ServerLifecycleEvents.SERVER_STARTING.register(server -> {
			PlotArmorData.load(server);
			Luck.reset();
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> PlotArmorCommand.register(dispatcher));
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
				!(entity instanceof ServerPlayer player && PlotArmorData.get().has(player.getUUID())
						&& (Mobs.misses(player, source) || Luck.avoids(player, source, amount))));
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) ->
				!(entity instanceof ServerPlayer player && PlotArmorData.get().has(player.getUUID()) && Luck.survives(player, source)));
	}
}
