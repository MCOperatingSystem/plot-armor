package net.kinggregv.plotarmor;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/** plot-armor.json in the world's folder: who has plot armor in this world, and the settings. */
public final class PlotArmorData {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static PlotArmorData instance = new PlotArmorData();
	private static Path file;

	/** How long the same kind of luck takes to come back. */
	public int cooldownSeconds = 60;
	/** Tells the player what just saved them. Off: it looks like ordinary luck. */
	public boolean messages = false;
	/** UUID to name (the name is only for reading). */
	public Map<String, String> players = new TreeMap<>();

	public static PlotArmorData get() {
		return instance;
	}

	static void load(MinecraftServer server) {
		instance = new PlotArmorData();
		file = server.getWorldPath(LevelResource.ROOT).resolve("plot-armor.json");
		if (!Files.exists(file)) return;
		try {
			PlotArmorData d = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), PlotArmorData.class);
			if (d == null) return;
			if (d.players == null) d.players = new TreeMap<>();
			instance = d;
		} catch (Exception e) {
			PlotArmor.LOG.warn("Couldn't read {}, nobody has plot armor until it's given again", file, e);
		}
	}

	void save() {
		try {
			Files.writeString(file, GSON.toJson(this), StandardCharsets.UTF_8);
		} catch (Exception e) {
			PlotArmor.LOG.warn("Couldn't save {}", file, e);
		}
	}

	public boolean has(UUID player) {
		return !players.isEmpty() && players.containsKey(player.toString());
	}
}
