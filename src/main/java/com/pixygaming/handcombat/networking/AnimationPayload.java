package com.pixygaming.handcombat.networking;

import com.pixygaming.handcombat.PixyHandCombat;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

/** Server to client: play an animation on an entity. An empty id eases back to the normal pose. */
public record AnimationPayload(int entityId, String animation, float speed) implements CustomPayload {
	public static final CustomPayload.Id<AnimationPayload> ID = new CustomPayload.Id<>(PixyHandCombat.id("animation"));
	public static final PacketCodec<RegistryByteBuf, AnimationPayload> CODEC =
			PacketCodec.of(AnimationPayload::write, AnimationPayload::read);

	private static AnimationPayload read(RegistryByteBuf buf) {
		return new AnimationPayload(buf.readVarInt(), buf.readString(), buf.readFloat());
	}

	private void write(RegistryByteBuf buf) {
		buf.writeVarInt(entityId);
		buf.writeString(animation);
		buf.writeFloat(speed);
	}

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
