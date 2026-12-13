package de.jurassicjan.advorder.test;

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
			expect(context, game, 0);
			check(AdvancementOrder.size() == 127, "erwartet 127, ist " + AdvancementOrder.size());
			context.takeScreenshot("start");

			// Gemischt: nicht die ersten Eintraege der Liste
			check(!(AdvancementOrder.get(0).getPath().equals("story/root")
					&& AdvancementOrder.get(1).getPath().equals("story/mine_stone")), "Reihenfolge ist nicht gemischt");

			// Nicht an der Reihe: zaehlt nicht
			game.getServer().runCommand("advancement grant @a only " + id(5));
			context.waitTicks(10);
			expect(context, game, 0);
			check(!isDone(game, 5), "gesperrtes Advancement wurde abgeschlossen");

			// An der Reihe: zaehlt
			game.getServer().runCommand("advancement grant @a only " + id(0));
			context.waitTicks(10);
			expect(context, game, 1);

			// Alles auf einmal: es zaehlt trotzdem nur die naechste Vorgabe
			game.getServer().runCommand("advancement grant @a everything");
			context.waitTicks(10);
			expect(context, game, 2);
			check(!isDone(game, 2), "uebernaechstes Advancement wurde abgeschlossen");
			context.waitTicks(100);
			context.takeScreenshot("after_two");
		}
	}

	private static String id(int index) {
		return AdvancementOrder.get(index).toString();
	}

	private static boolean isDone(TestSingleplayerContext game, int index) {
		return game.getServer().computeOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().get(0);
			return player.getAdvancements().getOrStartProgress(server.getAdvancements().get(AdvancementOrder.get(index))).isDone();
		});
	}

	private static void expect(ClientGameTestContext context, TestSingleplayerContext game, int done) {
		int server = game.getServer().computeOnServer(s -> Progress.done(s.getPlayerList().getPlayers().get(0)));
		check(server == done, "Server zaehlt " + server + " statt " + done);
		int client = context.computeOnClient(c -> AdvancementHud.state() == null ? -1 : AdvancementHud.state().done());
		check(client == done, "Anzeige zeigt " + client + " statt " + done);
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
