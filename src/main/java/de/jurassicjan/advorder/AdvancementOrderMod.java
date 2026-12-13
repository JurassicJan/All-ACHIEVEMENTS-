package de.jurassicjan.advorder;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public class AdvancementOrderMod implements ModInitializer {
	public static final String MOD_ID = "advancement_order";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static final Map<UUID, Integer> SENT = new HashMap<>();

	@Override
	public void onInitialize() {
		Progress.init();
		PayloadTypeRegistry.clientboundPlay().register(StatePayload.TYPE, StatePayload.CODEC);

		ServerLifecycleEvents.SERVER_STARTED.register(AdvancementOrder::load);
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> {
			AdvancementOrder.load(server);
			SENT.clear();
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> SENT.remove(handler.getPlayer().getUUID()));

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

	private static void sync(MinecraftServer server, ServerPlayer player) {
		int done = Progress.done(player);

		if (Integer.valueOf(done).equals(SENT.get(player.getUUID())) || !ServerPlayNetworking.canSend(player, StatePayload.TYPE)) {
			return;
		}

		String id = "";
		ItemStack icon = ItemStack.EMPTY;
		Component title = Component.empty();
		Component description = Component.empty();

		if (done < AdvancementOrder.size()) {
			AdvancementHolder holder = server.getAdvancements().get(AdvancementOrder.get(done));
			DisplayInfo display = holder.value().display().orElseThrow();
			id = holder.id().toString();
			icon = display.getIcon().create();
			title = display.getTitle();
			description = display.getDescription();
		}

		ServerPlayNetworking.send(player, new StatePayload(done, AdvancementOrder.size(), id, icon, title, description));
		SENT.put(player.getUUID(), done);
	}
}
