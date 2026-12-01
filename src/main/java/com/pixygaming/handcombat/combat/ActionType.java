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
	RAGE,
	/** Dodge or air dash in a random direction. */
	RANDOM_DODGE,
	/** The jump key was pressed on the ground; becomes a Combat Jump in the middle of a fight. */
	SPACE_JUMP,
	/** The jump key was pressed in mid-air. */
	AIR_JUMP,
	/** Grab and Throw, appearing behind the opponent first when possible. */
	SHADOW_GRAB,
	/** The charge was abandoned, e.g. a screen opened; nothing is struck. */
	CHARGE_CANCEL;

	public static ActionType byId(int id) {
		ActionType[] values = values();
		return id >= 0 && id < values.length ? values[id] : null;
	}
}
