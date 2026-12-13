package de.jurassicjan.advorder;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

/** Der Durchgang eines Spielers: geschaffte Vorgaben und die noch offenen in ihrer Reihenfolge. */
public final class Progress {
	public record Run(int total, List<String> queue, long ticks) {
		Run with(int newTotal, List<String> newQueue) {
			return new Run(newTotal, List.copyOf(newQueue), ticks);
		}

		static final Codec<Run> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.INT.fieldOf("total").forGetter(Run::total),
				Codec.STRING.listOf().fieldOf("queue").forGetter(Run::queue),
				Codec.LONG.optionalFieldOf("ticks", 0L).forGetter(Run::ticks)
		).apply(instance, Run::new));
	}

	/** Wird mit dem Spieler gespeichert und bleibt beim Tod erhalten. Fehlt bis /start. */
	public static final AttachmentType<Run> RUN = AttachmentRegistry.create(
			Identifier.fromNamespaceAndPath(AdvancementOrderMod.MOD_ID, "run"),
			builder -> builder.persistent(Run.CODEC).copyOnDeath());

	private Progress() {
	}

	static void init() {
		// Laedt die Klasse, damit der Speicher-Typ beim Start registriert wird.
	}

	public static boolean isRunning(ServerPlayer player) {
		Run run = player.getAttached(RUN);
		return run != null && !run.queue().isEmpty();
	}

	public static int done(ServerPlayer player) {
		Run run = player.getAttached(RUN);
		return run == null ? 0 : run.total() - run.queue().size();
	}

	/** 0, solange nicht gestartet wurde. */
	public static int total(ServerPlayer player) {
		Run run = player.getAttached(RUN);
		return run == null ? 0 : run.total();
	}

	/** Gespielte Zeit seit /start in Sekunden (20 Ticks). Steht still, wenn das Spiel pausiert. */
	public static int seconds(ServerPlayer player) {
		Run run = player.getAttached(RUN);
		return run == null ? 0 : (int) (run.ticks() / 20);
	}

	/** Die ID der aktuellen Vorgabe oder leer. */
	public static String current(ServerPlayer player) {
		return isRunning(player) ? player.getAttached(RUN).queue().get(0) : "";
	}

	static void start(MinecraftServer server, ServerPlayer player) {
		List<String> queue = AdvancementOrder.newQueue();
		player.setAttached(RUN, new Run(queue.size(), List.copyOf(queue), 0L));
		reset(server, player);
	}

	/** Stellt die aktuelle Vorgabe ans Ende. Der Zaehler bleibt gleich. */
	static String skip(MinecraftServer server, ServerPlayer player) {
		if (!isRunning(player)) {
			return "not_running";
		}

		Run run = player.getAttached(RUN);

		if (run.queue().size() < 2) {
			return "last";
		}

		List<String> queue = new ArrayList<>(run.queue());
		queue.add(queue.remove(0));
		player.setAttached(RUN, run.with(run.total(), queue));
		reset(server, player);
		return "done";
	}

	/** true, wenn dieses Kriterium ein Advancement abschliessen wuerde, das nicht an der Reihe ist. */
	public static boolean isLocked(ServerPlayer player, PlayerAdvancements advancements, AdvancementHolder holder, String criterion) {
		if (!AdvancementOrder.contains(holder.id())) {
			return false; // Rezepte usw. bleiben unberuehrt
		}

		if (!isRunning(player) || current(player).equals(holder.id().toString())) {
			return false; // vor /start ist alles normal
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
		if (!isRunning(player)) {
			return;
		}

		Run run = player.getAttached(RUN);
		run = new Run(run.total(), run.queue(), run.ticks() + 1);
		player.setAttached(RUN, run);
		Identifier id = Identifier.parse(run.queue().get(0));
		AdvancementHolder current = server.getAdvancements().get(id);

		if (current == null) {
			// Gibt es nicht mehr (z. B. Datapack entfernt)
			List<String> queue = new ArrayList<>(run.queue());
			queue.remove(0);
			player.setAttached(RUN, run.with(run.total() - 1, queue));
			return;
		}

		if (!player.getAdvancements().getOrStartProgress(current).isDone()) {
			return;
		}

		List<String> queue = new ArrayList<>(run.queue());
		queue.remove(0);
		String twin = twin(id);
		boolean twinOpen = twin != null && queue.remove(twin);

		if (twinOpen) {
			queue.add(0, twin);
		}

		player.setAttached(RUN, run.with(run.total(), queue));

		if (twinOpen) {
			complete(server, player); // zaehlt im naechsten Tick
		} else {
			reset(server, player);
		}
	}

	/** Diese Paare werden von derselben Aktion ausgeloest (Nether bzw. End betreten). */
	private static String twin(Identifier id) {
		return switch (id.toString()) {
			case "minecraft:story/enter_the_nether" -> "minecraft:nether/root";
			case "minecraft:nether/root" -> "minecraft:story/enter_the_nether";
			case "minecraft:story/enter_the_end" -> "minecraft:end/root";
			case "minecraft:end/root" -> "minecraft:story/enter_the_end";
			default -> null;
		};
	}

	private static AdvancementHolder currentHolder(MinecraftServer server, ServerPlayer player) {
		return isRunning(player) ? server.getAdvancements().get(Identifier.parse(current(player))) : null;
	}

	private static void complete(MinecraftServer server, ServerPlayer player) {
		AdvancementHolder holder = currentHolder(server, player);

		if (holder == null) {
			return;
		}

		List<String> remaining = new ArrayList<>();
		player.getAdvancements().getOrStartProgress(holder).getRemainingCriteria().forEach(remaining::add);
		remaining.forEach(criterion -> player.getAdvancements().award(holder, criterion));
	}

	/** War die neue Vorgabe schon vorher erledigt, muss sie erneut gemacht werden. */
	private static void reset(MinecraftServer server, ServerPlayer player) {
		AdvancementHolder holder = currentHolder(server, player);

		if (holder == null || !player.getAdvancements().getOrStartProgress(holder).isDone()) {
			return;
		}

		List<String> completed = new ArrayList<>();
		player.getAdvancements().getOrStartProgress(holder).getCompletedCriteria().forEach(completed::add);
		completed.forEach(criterion -> player.getAdvancements().revoke(holder, criterion));
	}
}
