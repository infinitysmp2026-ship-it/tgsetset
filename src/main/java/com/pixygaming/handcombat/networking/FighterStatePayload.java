package com.pixygaming.handcombat.networking;

import com.pixygaming.handcombat.PixyHandCombat;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

/**
 * Server to everyone who can see a fighter: its lasting states. Durations count down on the client, so
 * a state can never stay on forever even if a later packet is lost.
 *
 * @param rageTicks   remaining Rage Mode time
 * @param chargeTicks remaining time a punch may stay charging; 0 when not charging
 * @param chargeHeld  how long the current charge has already been held
 * @param grabTicks   remaining time the entity may stay grabbed
 */
public record FighterStatePayload(int entityId, int rageTicks, int chargeTicks, int chargeHeld, int grabTicks)
		implements CustomPayload {
	public static final CustomPayload.Id<FighterStatePayload> ID =
			new CustomPayload.Id<>(PixyHandCombat.id("fighter_state"));
	public static final PacketCodec<RegistryByteBuf, FighterStatePayload> CODEC =
			PacketCodec.of(FighterStatePayload::write, FighterStatePayload::read);

	private static FighterStatePayload read(RegistryByteBuf buf) {
		return new FighterStatePayload(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
				buf.readVarInt());
	}

	private void write(RegistryByteBuf buf) {
		buf.writeVarInt(entityId);
		buf.writeVarInt(rageTicks);
		buf.writeVarInt(chargeTicks);
		buf.writeVarInt(chargeHeld);
		buf.writeVarInt(grabTicks);
	}

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
