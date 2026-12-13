package de.jurassicjan.advorder;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;

import net.fabricmc.loader.api.FabricLoader;

/** Die Advancements aus config/advancement_order.json, bei /start standardmaessig gemischt. */
public final class AdvancementOrder {
	private static final String DEFAULT = "/assets/advancement_order/default_order.json";
	private static List<Identifier> ids = List.of();
	private static Set<Identifier> idSet = Set.of();
	private static boolean random = true;

	private AdvancementOrder() {
	}

	public static void load(MinecraftServer server) {
		Path file = FabricLoader.getInstance().getConfigDir().resolve("advancement_order.json");
		List<Identifier> loaded;

		try {
			if (Files.notExists(file)) {
				Files.createDirectories(file.getParent());

				try (InputStream in = AdvancementOrder.class.getResourceAsStream(DEFAULT)) {
					Files.copy(in, file);
				}
			}

			try (Reader reader = Files.newBufferedReader(file)) {
				loaded = read(reader, server);
			}
		} catch (IOException | RuntimeException e) {
			AdvancementOrderMod.LOGGER.error("{} ist fehlerhaft, nutze die Standard-Reihenfolge", file, e);
			loaded = readDefault(server);
		}

		ids = loaded.isEmpty() ? readDefault(server) : loaded;
		idSet = Set.copyOf(ids);
		AdvancementOrderMod.LOGGER.info("{} Advancements in der Reihenfolge", ids.size());
	}

	private static List<Identifier> readDefault(MinecraftServer server) {
		try (Reader reader = new InputStreamReader(AdvancementOrder.class.getResourceAsStream(DEFAULT), StandardCharsets.UTF_8)) {
			return read(reader, server);
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}

	private static List<Identifier> read(Reader reader, MinecraftServer server) {
		JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
		Set<Identifier> result = new LinkedHashSet<>();

		for (JsonElement element : json.getAsJsonArray("order")) {
			Identifier id = Identifier.parse(element.getAsString());
			AdvancementHolder holder = server.getAdvancements().get(id);

			if (holder == null || holder.value().display().isEmpty()) {
				AdvancementOrderMod.LOGGER.warn("Unbekanntes Advancement wird uebersprungen: {}", id);
			} else {
				result.add(id);
			}
		}

		random = !json.has("zufaellig") || json.get("zufaellig").getAsBoolean();
		return new ArrayList<>(result);
	}

	/** Die Reihenfolge fuer einen neuen Durchgang. */
	public static List<String> newQueue() {
		List<String> queue = new ArrayList<>(ids.stream().map(Identifier::toString).toList());

		if (random) {
			Collections.shuffle(queue);
		}

		return queue;
	}

	public static int size() {
		return ids.size();
	}

	public static Identifier get(int index) {
		return ids.get(index);
	}

	public static boolean contains(Identifier id) {
		return idSet.contains(id);
	}
}
