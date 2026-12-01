package com.pixygaming.handcombat.animation;

import com.pixygaming.handcombat.combat.MoveId;

import java.util.ArrayList;
import java.util.List;

/** Names of animations that are triggered outside the move table. */
public final class AnimationIds {
	/** Sent to clients to blend an entity back to its normal pose. */
	public static final String STOP = "";

	public static final String GRAB_REACH = "grab_reach";
	public static final String GRAB_MISS = "grab_miss";
	public static final String GRAB_LIFT = "grab_lift";
	public static final String THROW = "throw";
	public static final String GRABBED = "grabbed";
	public static final String THROWN = "thrown";
	public static final String LAUNCHED = "launched";
	public static final String SLAMMED = "slammed";
	public static final String KNOCKDOWN = "knockdown";
	public static final String HIT_REACT = "hit_react";
	public static final String CHARGE_HOLD = "charge_hold";
	public static final String RAGE_ACTIVATE = "rage_activate";
	public static final String DASH_FORWARD = "dash_forward";
	public static final String DASH_BACK = "dash_back";
	public static final String DASH_LEFT = "dash_left";
	public static final String DASH_RIGHT = "dash_right";
	public static final String DODGE = "dodge";
	public static final String AIR_DASH = "air_dash";
	public static final String COMBAT_JUMP = "combat_jump";
	public static final String AIR_JUMP = "air_jump";
	public static final String AERIAL_IDLE = "aerial_idle";
	public static final String LAND = "land";

	private AnimationIds() {
	}

	/** Every animation the mod can request; each needs a JSON file. */
	public static List<String> all() {
		List<String> ids = new ArrayList<>(List.of(GRAB_REACH, GRAB_MISS, GRAB_LIFT, THROW, GRABBED, THROWN,
				LAUNCHED, SLAMMED, KNOCKDOWN, HIT_REACT, CHARGE_HOLD, RAGE_ACTIVATE, DASH_FORWARD, DASH_BACK,
				DASH_LEFT, DASH_RIGHT, DODGE, AIR_DASH, COMBAT_JUMP, AIR_JUMP, AERIAL_IDLE, LAND));
		for (MoveId move : MoveId.values()) {
			if (!ids.contains(move.animation())) {
				ids.add(move.animation());
			}
		}
		return ids;
	}
}
