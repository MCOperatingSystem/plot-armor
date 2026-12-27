package net.kinggregv.plotarmor;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.players.NameAndId;

import java.util.Collection;
import java.util.stream.Collectors;

//? if >=26.4 {
/*import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.arguments.IntegerArgument;
*///?} else {
import com.mojang.brigadier.arguments.IntegerArgumentType;
//?}

/** /plotarmor (operators): gives and takes plot armor, and changes the settings. */
final class PlotArmorCommand {
	/** Any shorter and a player would hardly be able to die. */
	private static final int MIN_COOLDOWN = 5;

	private PlotArmorCommand() {
	}

	static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("plotarmor")
				//? if >=26.4 {
				/*.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
				*///?} else {
				.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
				//?}
				.executes(c -> show(c.getSource()))
				.then(Commands.literal("give").then(Commands.argument("players", GameProfileArgument.gameProfile())
						.executes(c -> give(c.getSource(), GameProfileArgument.getGameProfiles(c, "players")))))
				.then(Commands.literal("take").then(Commands.argument("players", GameProfileArgument.gameProfile())
						.executes(c -> take(c.getSource(), GameProfileArgument.getGameProfiles(c, "players")))))
				.then(Commands.literal("cooldown").then(
						//? if >=26.4 {
						/*Commands.argument("seconds", IntegerArgument.integer(MIN_COOLDOWN)).executes(c ->
								cooldown(c.getSource(), IntegerArgument.getInteger(c, "seconds")))))
						*///?} else {
						Commands.argument("seconds", IntegerArgumentType.integer(MIN_COOLDOWN)).executes(c ->
								cooldown(c.getSource(), IntegerArgumentType.getInteger(c, "seconds")))))
						//?}
				.then(Commands.literal("messages")
						.then(Commands.literal("on").executes(c -> messages(c.getSource(), true)))
						.then(Commands.literal("off").executes(c -> messages(c.getSource(), false)))));
	}

	private static int give(CommandSourceStack source, Collection<NameAndId> who) {
		PlotArmorData data = PlotArmorData.get();
		for (NameAndId player : who) data.players.put(player.id().toString(), player.name());
		data.save();
		return say(source, names(who) + " now " + (who.size() == 1 ? "has" : "have") + " plot armor", who.size());
	}

	private static int take(CommandSourceStack source, Collection<NameAndId> who) {
		PlotArmorData data = PlotArmorData.get();
		Collection<NameAndId> had = who.stream().filter(player -> data.players.remove(player.id().toString()) != null).toList();
		if (had.isEmpty()) {
			source.sendFailure(Component.literal(names(who) + (who.size() == 1 ? " doesn't" : " don't") + " have plot armor"));
			return 0;
		}
		data.save();
		return say(source, names(had) + " no longer " + (had.size() == 1 ? "has" : "have") + " plot armor", had.size());
	}

	private static int cooldown(CommandSourceStack source, int seconds) {
		PlotArmorData.get().cooldownSeconds = seconds;
		PlotArmorData.get().save();
		return say(source, "Each kind of luck now comes back after " + seconds + " seconds", 1);
	}

	private static int messages(CommandSourceStack source, boolean on) {
		PlotArmorData.get().messages = on;
		PlotArmorData.get().save();
		return say(source, on ? "Players are now told when plot armor saves them" : "Players are no longer told when plot armor saves them", 1);
	}

	private static int show(CommandSourceStack source) {
		PlotArmorData data = PlotArmorData.get();
		String who = data.players.isEmpty() ? "nobody, use /plotarmor give <player>" : String.join(", ", data.players.values());
		source.sendSuccess(() -> Component.literal("Plot armor: " + who + "\nEach kind of luck comes back after " + data.cooldownSeconds
				+ " seconds, messages are " + (data.messages ? "on" : "off")), false);
		return data.players.size();
	}

	private static String names(Collection<NameAndId> who) {
		return who.stream().map(NameAndId::name).collect(Collectors.joining(", "));
	}

	private static int say(CommandSourceStack source, String text, int result) {
		source.sendSuccess(() -> Component.literal(text), true);
		return result;
	}
}
