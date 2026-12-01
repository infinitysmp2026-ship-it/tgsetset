package com.pixygaming.handcombat.networking;

import com.pixygaming.handcombat.PixyHandCombat;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

/** Client to server: "I pressed this". Carries no gameplay results. */
public record ActionPayload(int action, int flags) implements CustomPayload {
	public static final CustomPayload.Id<ActionPayload> ID = new CustomPayload.Id<>(PixyHandCombat.id("action"));
	public static final PacketCodec<RegistryByteBuf, ActionPayload> CODEC =
			PacketCodec.of(ActionPayload::write, ActionPayload::read);

	private static ActionPayload read(RegistryByteBuf buf) {
		return new ActionPayload(buf.readVarInt(), buf.readVarInt());
	}

	private void write(RegistryByteBuf buf) {
		buf.writeVarInt(action);
		buf.writeVarInt(flags);
	}

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
