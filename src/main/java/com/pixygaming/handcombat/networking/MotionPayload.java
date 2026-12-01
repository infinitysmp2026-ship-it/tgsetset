package com.pixygaming.handcombat.networking;

import com.pixygaming.handcombat.PixyHandCombat;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

/**
 * Server to the moving player: carry out a movement. The client drives it with normal player physics,
 * so it is smooth and cannot pass through blocks.
 *
 * @param mode  see {@link Mode}
 * @param ticks how long to sustain the movement
 */
public record MotionPayload(int mode, float vx, float vy, float vz, int ticks) implements CustomPayload {
	public enum Mode {
		/** Hold the horizontal velocity; vertical speed is set once and then follows gravity. */
		DASH,
		/** Hold the horizontal velocity and keep vertical speed close to {@code vy}. */
		GLIDE,
		/** Slow the fall, keeping player control. */
		HOVER,
		/** End any running movement and apply the velocity once. */
		STOP;

		public static Mode byId(int id) {
			Mode[] values = values();
			return id >= 0 && id < values.length ? values[id] : STOP;
		}
	}

	public static final CustomPayload.Id<MotionPayload> ID = new CustomPayload.Id<>(PixyHandCombat.id("motion"));
	public static final PacketCodec<RegistryByteBuf, MotionPayload> CODEC =
			PacketCodec.of(MotionPayload::write, MotionPayload::read);

	private static MotionPayload read(RegistryByteBuf buf) {
		return new MotionPayload(buf.readVarInt(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readVarInt());
	}

	private void write(RegistryByteBuf buf) {
		buf.writeVarInt(mode);
		buf.writeFloat(vx);
		buf.writeFloat(vy);
		buf.writeFloat(vz);
		buf.writeVarInt(ticks);
	}

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
