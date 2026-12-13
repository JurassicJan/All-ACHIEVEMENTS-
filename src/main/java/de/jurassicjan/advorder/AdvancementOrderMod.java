package de.jurassicjan.advorder;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public class AdvancementOrderMod implements ModInitializer {
	public static final String MOD_ID = "advancement_order";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static final Map<UUID, String> SENT = new HashMap<>();

	@Override
	public void onInitialize() {
		Progress.init();
		PayloadTypeRegistry.clientboundPlay().register(StatePayload.TYPE, StatePayload.CODEC);

		ServerLifecycleEvents.SERVER_STARTED.register(AdvancementOrder::load);
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> {
			AdvancementOrder.load(server);
			SENT.clear();
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			SENT.remove(handler.getPlayer().getUUID());

			if (!Progress.isRunning(handler.getPlayer())) {
				handler.getPlayer().sendSystemMessage(Component.translatable("advancement_order.hint"));
			}
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			dispatcher.register(Commands.literal("start").executes(context -> start(context.getSource().getPlayerOrException())));
			dispatcher.register(Commands.literal("skip").executes(context -> skip(context.getSource().getPlayerOrException())));
		});

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (AdvancementOrder.size() == 0) {
				return;
			}

			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				Progress.tick(server, player);
				sync(server, player);
			}
		});
	}

	private static int start(ServerPlayer player) {
		if (Progress.isRunning(player)) {
			player.sendSystemMessage(Component.translatable("advancement_order.start.running"));
			return 0;
		}

		Progress.start(player.level().getServer(), player);
		player.sendSystemMessage(Component.translatable("advancement_order.start.done"));
		return 1;
	}

	private static int skip(ServerPlayer player) {
		String key = Progress.skip(player.level().getServer(), player);
		player.sendSystemMessage(Component.translatable("advancement_order.skip." + key));
		return key.equals("done") ? 1 : 0;
	}

	private static void sync(MinecraftServer server, ServerPlayer player) {
		int done = Progress.done(player);
		int total = Progress.total(player);
		String id = Progress.current(player);
		int seconds = Progress.seconds(player);
		String signature = done + "/" + total + " " + seconds + " " + id;

		if (signature.equals(SENT.get(player.getUUID())) || !ServerPlayNetworking.canSend(player, StatePayload.TYPE)) {
			return;
		}

		ItemStack icon = ItemStack.EMPTY;
		Component title = Component.empty();
		Component description = Component.empty();
		AdvancementHolder holder = id.isEmpty() ? null : server.getAdvancements().get(Identifier.parse(id));

		if (holder != null) {
			DisplayInfo display = holder.value().display().orElseThrow();
			icon = display.icon().create();
			title = display.title();
			description = display.description();
		}

		ServerPlayNetworking.send(player, new StatePayload(done, total, id, icon, title, description, seconds));
		SENT.put(player.getUUID(), signature);
	}
}
