package com.pixygaming.handcombat.networking;

import com.pixygaming.handcombat.PixyHandCombat;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

/**
 * Server to one player: information for the HUD.
 *
 * @param kind  see {@link Kind}
 * @param key   a cooldown key or a combo translation key
 * @param value cooldown ticks, or the combo hit count
 */
public record HudPayload(int kind, String key, int value) implements CustomPayload {
	public enum Kind {
		COOLDOWN,
		COMBO;

		public static Kind byId(int id) {
			return id == COMBO.ordinal() ? COMBO : COOLDOWN;
		}
	}

	public static final CustomPayload.Id<HudPayload> ID = new CustomPayload.Id<>(PixyHandCombat.id("hud"));
	public static final PacketCodec<RegistryByteBuf, HudPayload> CODEC =
			PacketCodec.of(HudPayload::write, HudPayload::read);

	private static HudPayload read(RegistryByteBuf buf) {
		return new HudPayload(buf.readVarInt(), buf.readString(), buf.readVarInt());
	}

	private void write(RegistryByteBuf buf) {
		buf.writeVarInt(kind);
		buf.writeString(key);
		buf.writeVarInt(value);
	}

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
