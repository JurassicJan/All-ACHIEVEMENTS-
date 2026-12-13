package de.jurassicjan.advorder;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

/** Fortschritt eines Spielers: die Zahl der geschafften Vorgaben. */
public final class Progress {
	/** Wird mit dem Spieler gespeichert und bleibt beim Tod erhalten. */
	public static final AttachmentType<Integer> DONE = AttachmentRegistry.create(
			Identifier.fromNamespaceAndPath(AdvancementOrderMod.MOD_ID, "done"),
			builder -> builder.persistent(Codec.INT).copyOnDeath());

	private Progress() {
	}

	static void init() {
		// Laedt die Klasse, damit der Speicher-Typ beim Start registriert wird.
	}

	public static int done(ServerPlayer player) {
		return Math.min(player.getAttachedOrElse(DONE, 0), AdvancementOrder.size());
	}

	/** true, wenn dieses Kriterium ein Advancement abschliessen wuerde, das nicht an der Reihe ist. */
	public static boolean isLocked(ServerPlayer player, PlayerAdvancements advancements, AdvancementHolder holder, String criterion) {
		if (!AdvancementOrder.contains(holder.id())) {
			return false; // Rezepte usw. bleiben unberuehrt
		}

		int done = done(player);

		if (done < AdvancementOrder.size() && AdvancementOrder.get(done).equals(holder.id())) {
			return false;
		}

		// Teilfortschritt (z. B. einzelne Biome) ist erlaubt, nur der letzte Schritt ist gesperrt.
		AdvancementProgress progress = advancements.getOrStartProgress(holder);

		for (List<String> group : holder.value().requirements().requirements()) {
			boolean satisfied = group.contains(criterion) || group.stream().anyMatch(name ->
					progress.getCriterion(name) != null && progress.getCriterion(name).isDone());

			if (!satisfied) {
				return false;
			}
		}

		return true;
	}

	/** Prueft einmal pro Tick, ob die aktuelle Vorgabe geschafft ist. */
	static void tick(MinecraftServer server, ServerPlayer player) {
		int size = AdvancementOrder.size();

		if (!player.hasAttached(DONE)) {
			player.setAttached(DONE, 0);
			reset(server, player, 0);
		}

		int done = done(player);

		if (done >= size) {
			return;
		}

		AdvancementHolder current = server.getAdvancements().get(AdvancementOrder.get(done));

		if (current == null || !player.getAdvancements().getOrStartProgress(current).isDone()) {
			return;
		}

		player.setAttached(DONE, done + 1);

		if (done + 1 < size) {
			if (sameEvent(current.id(), AdvancementOrder.get(done + 1))) {
				complete(server, player, done + 1);
			} else {
				reset(server, player, done + 1);
			}
		}
	}

	/** Diese Paare werden von derselben Aktion ausgeloest (Nether bzw. End betreten). */
	private static boolean sameEvent(Identifier first, Identifier second) {
		String pair = first.getPath() + " " + second.getPath();
		return pair.equals("story/enter_the_nether nether/root") || pair.equals("story/enter_the_end end/root");
	}

	private static void complete(MinecraftServer server, ServerPlayer player, int index) {
		AdvancementHolder holder = server.getAdvancements().get(AdvancementOrder.get(index));

		if (holder == null) {
			return;
		}

		List<String> remaining = new ArrayList<>();
		player.getAdvancements().getOrStartProgress(holder).getRemainingCriteria().forEach(remaining::add);
		remaining.forEach(criterion -> player.getAdvancements().award(holder, criterion));
	}

	/** War die neue Vorgabe schon vorher erledigt (alte Welt), muss sie erneut gemacht werden. */
	private static void reset(MinecraftServer server, ServerPlayer player, int index) {
		AdvancementHolder holder = server.getAdvancements().get(AdvancementOrder.get(index));

		if (holder == null || !player.getAdvancements().getOrStartProgress(holder).isDone()) {
			return;
		}

		List<String> completed = new ArrayList<>();
		player.getAdvancements().getOrStartProgress(holder).getCompletedCriteria().forEach(completed::add);
		completed.forEach(criterion -> player.getAdvancements().revoke(holder, criterion));
	}
}
