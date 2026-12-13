package de.jurassicjan.advorder.client;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;

import de.jurassicjan.advorder.AdvancementOrderMod;
import de.jurassicjan.advorder.StatePayload;

/** Die Anzeige oben: Zaehler, Symbol, englischer Name, Name in der Spielsprache, Timer, Aufgabe. */
public class AdvancementHud implements ClientModInitializer {
	private static final int WHITE = 0xFFFFFFFF;
	private static final int GRAY = 0xFFBBBBBB;

	private static final JsonObject ENGLISH = loadEnglishTitles();
	private static volatile StatePayload state;

	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(StatePayload.TYPE, (payload, context) -> state = payload);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> state = null);
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(AdvancementOrderMod.MOD_ID, "bar"), AdvancementHud::draw);
	}

	public static StatePayload state() {
		return state;
	}

	private static JsonObject loadEnglishTitles() {
		try (InputStream in = AdvancementHud.class.getResourceAsStream("/assets/advancement_order/english_titles.json");
				Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}

	private static void draw(GuiGraphicsExtractor graphics) {
		StatePayload current = state;

		if (current == null || current.total() == 0) {
			return;
		}

		Font font = Minecraft.getInstance().font;
		boolean finished = current.done() >= current.total();

		Component count = Component.literal(Integer.toString(current.done()));
		Component of = Component.translatable("advancement_order.hud.of");
		Component total = Component.literal(Integer.toString(current.total()));

		Component name;
		String subtitle = "";

		if (finished) {
			name = Component.translatable("advancement_order.hud.finished");
		} else {
			name = ENGLISH.has(current.advancement())
					? Component.literal(ENGLISH.get(current.advancement()).getAsString())
					: current.title();
			String localized = current.title().getString();

			if (!localized.equals(name.getString())) {
				subtitle = localized;
			}
		}

		int seconds = current.seconds();
		Component timer = Component.literal(String.format("%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60));
		// Breite aus lauter Nullen, damit die Anzeige nicht jede Sekunde wackelt
		int timerWidth = font.width("00:00:00");

		// Alles in normaler Schriftgroesse und ohne Hintergrund (Text hat einen Schatten)
		int countWidth = Math.max(font.width(of), Math.max(font.width(count), font.width(total)));
		int iconWidth = finished ? 0 : 22;
		int nameWidth = Math.max(font.width(name), font.width(subtitle));
		int width = countWidth + 6 + iconWidth + nameWidth + 10 + timerWidth;
		int left = (graphics.guiWidth() - width) / 2;
		int top = 3;

		// Zaehler
		int countCenter = left + countWidth / 2;
		graphics.text(font, count, countCenter - font.width(count) / 2, top, WHITE);
		graphics.text(font, of, countCenter - font.width(of) / 2, top + 9, GRAY);
		graphics.text(font, total, countCenter - font.width(total) / 2, top + 18, WHITE);

		int x = left + countWidth + 6;

		// Symbol
		if (!finished) {
			graphics.item(current.icon(), x, top + 5);
			x += iconWidth;
		}

		graphics.text(font, name, x, subtitle.isEmpty() ? top + 9 : top + 4, WHITE);

		if (!subtitle.isEmpty()) {
			graphics.text(font, subtitle, x, top + 15, GRAY);
		}

		graphics.text(font, timer, left + width - timerWidth, top + 9, finished ? 0xFF55FF55 : WHITE);

		// Aufgabe darunter
		if (!finished) {
			int y = top + 30;

			for (var line : font.split(current.description(), Math.max(width, 220))) {
				graphics.text(font, line, (graphics.guiWidth() - font.width(line)) / 2, y, GRAY);
				y += 10;
			}
		}
	}
}
