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

/** Die Leiste oben: Zaehler, Symbol, englischer Name, Name in der Spielsprache, Timer, Aufgabe. */
public class AdvancementHud implements ClientModInitializer {
	private static final int WHITE = 0xFFFFFFFF;
	private static final int GRAY = 0xFFBBBBBB;
	private static final int BACKGROUND = 0x90000000;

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

		int countWidth = Math.max(32, Math.max(font.width(count) * 2, font.width(total)));
		int iconWidth = finished ? 0 : 38;
		int nameWidth = Math.max(font.width(name) * 2, font.width(subtitle));
		int seconds = current.seconds();
		Component timer = Component.literal(String.format("%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60));
		// Breite aus lauter Nullen, damit die Leiste nicht jede Sekunde wackelt
		int timerWidth = font.width("00:00:00");
		int width = 6 + countWidth + 6 + iconWidth + nameWidth + 12 + timerWidth + 6;
		int left = (graphics.guiWidth() - width) / 2;
		int top = 4;

		graphics.fill(left, top, left + width, top + 40, BACKGROUND);

		// Zaehler
		int countCenter = left + 6 + countWidth / 2;
		scaled(graphics, font, count, countCenter - font.width(count), top + 3, 2.0F, WHITE);
		graphics.text(font, of, countCenter - font.width(of) / 2, top + 21, GRAY);
		graphics.text(font, total, countCenter - font.width(total) / 2, top + 30, WHITE);

		int x = left + 6 + countWidth + 6;

		// Symbol, doppelt so gross
		if (!finished) {
			graphics.pose().pushMatrix();
			graphics.pose().translate(x, top + 4);
			graphics.pose().scale(2.0F, 2.0F);
			graphics.item(current.icon(), 0, 0);
			graphics.pose().popMatrix();
			x += iconWidth;
		}

		scaled(graphics, font, name, x, subtitle.isEmpty() ? top + 12 : top + 7, 2.0F, WHITE);

		if (!subtitle.isEmpty()) {
			graphics.text(font, subtitle, x, top + 27, GRAY);
		}

		graphics.text(font, timer, left + width - 6 - timerWidth, top + 16, finished ? 0xFF55FF55 : WHITE);

		// Aufgabe unter der Leiste
		if (!finished) {
			int y = top + 43;

			for (var line : font.split(current.description(), Math.max(width, 220))) {
				graphics.text(font, line, (graphics.guiWidth() - font.width(line)) / 2, y, WHITE);
				y += 10;
			}
		}
	}

	private static void scaled(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, float scale, int color) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale(scale, scale);
		graphics.text(font, text, 0, 0, color);
		graphics.pose().popMatrix();
	}
}
