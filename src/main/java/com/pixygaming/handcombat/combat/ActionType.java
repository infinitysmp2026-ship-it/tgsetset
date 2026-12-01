package com.pixygaming.handcombat.combat;

/**
 * An input intent sent by a client. The server decides what (if anything) actually happens.
 * The ordinal is part of the network protocol, so only ever append new values.
 */
public enum ActionType {
	PUNCH,
	HEAVY,
	KICK,
	RAPID_PUNCH,
	DASH,
	DODGE,
	JUMP,
	GRAB,
	TELEPORT,
	SKY_UPPERCUT,
	SKY_SLAM,
	FLYING_KICK,
	CHARGE_START,
	CHARGE_RELEASE,
	RAGE;

	public static ActionType byId(int id) {
		ActionType[] values = values();
		return id >= 0 && id < values.length ? values[id] : null;
	}
}
