package com.pixygaming.handcombat.networking;

import com.pixygaming.handcombat.PixyHandCombat;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

/** Server to client: draw a combat effect. */
public record EffectPayload(int type, double x, double y, double z, float dx, float dy, float dz, float strength,
		int sourceId, int targetId) implements CustomPayload {
	public static final CustomPayload.Id<EffectPayload> ID = new CustomPayload.Id<>(PixyHandCombat.id("effect"));
	public static final PacketCodec<RegistryByteBuf, EffectPayload> CODEC =
			PacketCodec.of(EffectPayload::write, EffectPayload::read);

	private static EffectPayload read(RegistryByteBuf buf) {
		return new EffectPayload(buf.readVarInt(), buf.readDouble(), buf.readDouble(), buf.readDouble(),
				buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readInt(), buf.readInt());
	}

	private void write(RegistryByteBuf buf) {
		buf.writeVarInt(type);
		buf.writeDouble(x);
		buf.writeDouble(y);
		buf.writeDouble(z);
		buf.writeFloat(dx);
		buf.writeFloat(dy);
		buf.writeFloat(dz);
		buf.writeFloat(strength);
		buf.writeInt(sourceId);
		buf.writeInt(targetId);
	}

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
