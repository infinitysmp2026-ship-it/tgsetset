package com.pixygaming.handcombat.effects;

/** Visual effects the server asks clients to draw. Ordinals are part of the protocol: append only. */
public enum EffectType {
	PUNCH_IMPACT,
	KICK_IMPACT,
	HEAVY_IMPACT,
	WHOOSH,
	TELEPORT_VANISH,
	TELEPORT_APPEAR,
	TELEPORT_TRAIL,
	DASH,
	AIR_DASH,
	JUMP_BURST,
	GROUND_IMPACT,
	LAUNCH,
	CHARGE_RELEASE,
	RAGE_BURST,
	GRAB_CATCH,
	THROW_RELEASE,
	COMBO_FINISH;

	public static EffectType byId(int id) {
		EffectType[] values = values();
		return id >= 0 && id < values.length ? values[id] : null;
	}
}
