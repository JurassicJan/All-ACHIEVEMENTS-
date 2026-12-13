package de.jurassicjan.advorder.test;

import java.util.List;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import de.jurassicjan.advorder.AdvancementOrder;
import de.jurassicjan.advorder.Progress;
import de.jurassicjan.advorder.client.AdvancementHud;

public class OrderClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			game.getConnection().waitForChunksRender();
			context.waitTicks(20);
			check(AdvancementOrder.size() == 127, "erwartet 127, ist " + AdvancementOrder.size());
			expect(context, game, 0, 0);

			command(context, game, "execute as @a run start");
			expect(context, game, 0, 127);
			context.takeScreenshot("start");

			// Timer laeuft ab /start und kommt in der Anzeige an
			int before = seconds(game);
			context.waitTicks(100);
			check(seconds(game) >= before + 4, "Timer laeuft nicht: " + before + " -> " + seconds(game));
			int shown = context.computeOnClient(c -> AdvancementHud.state().seconds());
			check(Math.abs(seconds(game) - shown) <= 1, "Anzeige zeigt " + shown + " s statt " + seconds(game));

			// Nicht an der Reihe: zaehlt nicht
			String locked = queued(game, 5);
			command(context, game, "advancement grant @a only " + locked);
			expect(context, game, 0, 127);
			check(!isDone(game, locked), "gesperrtes Advancement wurde abgeschlossen");

			// Skip: neue Aufgabe, gleicher Zaehler
			String skipped = queued(game, 0);
			String next = queued(game, 1);
			command(context, game, "execute as @a run skip");
			expect(context, game, 0, 127);
			check(queued(game, 0).equals(next) && queued(game, 126).equals(skipped), "skip hat nicht verschoben");

			// Feste Testfaelle: Nether betreten zaehlt fuer beide
			game.getServer().runOnServer(server -> server.getPlayerList().getPlayers().get(0).setAttached(Progress.RUN,
					new Progress.Run(4, List.of("minecraft:story/enter_the_nether", "minecraft:story/mine_stone",
							"minecraft:nether/root", "minecraft:story/upgrade_tools"), 0L)));
			command(context, game, "advancement grant @a only minecraft:story/enter_the_nether");
			expect(context, game, 2, 4);

			// Alles auf einmal: es zaehlt trotzdem nur die naechste Vorgabe
			command(context, game, "advancement grant @a everything");
			expect(context, game, 3, 4);
			check(!isDone(game, "minecraft:story/upgrade_tools"), "uebernaechstes Advancement wurde abgeschlossen");
			context.waitTicks(100);
			context.takeScreenshot("after_three");
		}
	}

	private static void command(ClientGameTestContext context, TestSingleplayerContext game, String command) {
		game.getServer().runCommand(command);
		context.waitTicks(10);
	}

	private static int seconds(TestSingleplayerContext game) {
		return game.getServer().computeOnServer(server -> Progress.seconds(server.getPlayerList().getPlayers().get(0)));
	}

	private static String queued(TestSingleplayerContext game, int index) {
		return game.getServer().computeOnServer(server ->
				server.getPlayerList().getPlayers().get(0).getAttached(Progress.RUN).queue().get(index));
	}

	private static boolean isDone(TestSingleplayerContext game, String id) {
		return game.getServer().computeOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().get(0);
			return player.getAdvancements().getOrStartProgress(server.getAdvancements().get(Identifier.parse(id))).isDone();
		});
	}

	private static void expect(ClientGameTestContext context, TestSingleplayerContext game, int done, int total) {
		String server = game.getServer().computeOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().get(0);
			return Progress.done(player) + "/" + Progress.total(player);
		});
		check(server.equals(done + "/" + total), "Server zaehlt " + server + " statt " + done + "/" + total);
		String client = context.computeOnClient(c -> AdvancementHud.state() == null ? "-"
				: AdvancementHud.state().done() + "/" + AdvancementHud.state().total());
		check(client.equals(done + "/" + total), "Anzeige zeigt " + client + " statt " + done + "/" + total);
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
