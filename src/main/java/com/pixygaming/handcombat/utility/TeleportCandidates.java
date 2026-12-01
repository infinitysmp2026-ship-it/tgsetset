package com.pixygaming.handcombat.utility;

import java.util.ArrayList;
import java.util.List;

/** Ordered list of places "behind the opponent" to try for a teleport strike. */
public final class TeleportCandidates {
	private static final double[] ANGLES = {0, 30, -30, 60, -60};
	private static final double[] EXTRA_DISTANCE = {0.35, 0.9, 0.05};
	private static final double[] HEIGHTS = {0, 0.5, 1.0, -0.5, -1.0};

	private TeleportCandidates() {
	}

	/**
	 * @param target       target feet position
	 * @param targetYaw    direction the target faces, in Minecraft degrees
	 * @param combinedHalf half the target width plus half the attacker width
	 * @return candidates, best first; every one is in the rear arc of the target
	 */
	public static List<Vec3> behind(Vec3 target, float targetYaw, double combinedHalf) {
		List<Vec3> out = new ArrayList<>();
		for (double height : HEIGHTS) {
			for (double angle : ANGLES) {
				Vec3 back = Vec3.forward((float) (targetYaw + 180 + angle));
				for (double extra : EXTRA_DISTANCE) {
					double distance = combinedHalf + extra;
					out.add(target.add(back.x() * distance, height, back.z() * distance));
				}
			}
		}
		return out;
	}
}
