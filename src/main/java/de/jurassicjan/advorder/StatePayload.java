package de.jurassicjan.advorder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Server -> Client: was die Anzeige zeigen soll. */
public record StatePayload(int done, int total, String advancement, ItemStack icon, Component title, Component description, int seconds)
		implements CustomPacketPayload {
	public static final Type<StatePayload> TYPE =
			new Type<>(Identifier.fromNamespaceAndPath(AdvancementOrderMod.MOD_ID, "state"));

	public static final StreamCodec<RegistryFriendlyByteBuf, StatePayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, StatePayload::done,
			ByteBufCodecs.VAR_INT, StatePayload::total,
			ByteBufCodecs.STRING_UTF8, StatePayload::advancement,
			ItemStack.OPTIONAL_STREAM_CODEC, StatePayload::icon,
			ComponentSerialization.STREAM_CODEC, StatePayload::title,
			ComponentSerialization.STREAM_CODEC, StatePayload::description,
			ByteBufCodecs.VAR_INT, StatePayload::seconds,
			StatePayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
