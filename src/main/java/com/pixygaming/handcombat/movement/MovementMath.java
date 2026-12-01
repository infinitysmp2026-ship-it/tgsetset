package com.pixygaming.handcombat.movement;

import com.pixygaming.handcombat.combat.InputFlags;
import com.pixygaming.handcombat.utility.Vec3;

/** Direction selection for dashes and dodges. */
public final class MovementMath {
	/** Which way a dash goes relative to the fighter. */
	public enum Direction {
		FORWARD, BACKWARD, LEFT, RIGHT
	}

	private MovementMath() {
	}

	public static Direction direction(InputFlags input, Direction fallback) {
		if (input.strafing()) {
			// Forward wins over a diagonal; backward with strafe is treated as a side step.
			if (!input.forward()) {
				return input.left() ? Direction.LEFT : Direction.RIGHT;
			}
		}
		if (input.forward() && !input.back()) return Direction.FORWARD;
		if (input.back() && !input.forward()) return Direction.BACKWARD;
		return fallback;
	}

	/** Horizontal unit vector for the held keys, including diagonals. */
	public static Vec3 vector(InputFlags input, float yaw, Direction fallback) {
		double ahead = (input.forward() ? 1 : 0) - (input.back() ? 1 : 0);
		double side = (input.right() ? 1 : 0) - (input.left() ? 1 : 0);
		if (ahead == 0 && side == 0) {
			ahead = fallback == Direction.FORWARD ? 1 : fallback == Direction.BACKWARD ? -1 : 0;
			side = fallback == Direction.RIGHT ? 1 : fallback == Direction.LEFT ? -1 : 0;
		}
		return Vec3.forward(yaw).scale(ahead).add(Vec3.right(yaw).scale(side)).normalize();
	}
}
