package com.pixygaming.handcombat.utility;

/** The shape test behind melee hit detection: a range-limited cone in front of the attacker. */
public final class TargetGeometry {
	private TargetGeometry() {
	}

	/** Closest point of an axis-aligned box to {@code point}. */
	public static Vec3 closestPoint(Vec3 point, Vec3 min, Vec3 max) {
		return new Vec3(clamp(point.x(), min.x(), max.x()), clamp(point.y(), min.y(), max.y()),
				clamp(point.z(), min.z(), max.z()));
	}

	/**
	 * Scores a target box against an attack cone.
	 *
	 * @param eye       attacker eye position
	 * @param look      attacker look direction
	 * @param min       target box minimum corner
	 * @param max       target box maximum corner
	 * @param range     maximum reach measured to the closest point of the box
	 * @param halfAngle half of the horizontal cone in degrees; 180 hits all around
	 * @return a score where lower is a better target, or -1 if the box cannot be hit
	 */
	public static double score(Vec3 eye, Vec3 look, Vec3 min, Vec3 max, double range, double halfAngle) {
		Vec3 near = closestPoint(eye, min, max);
		double distance = near.subtract(eye).length();
		if (distance > range) {
			return -1;
		}
		Vec3 center = new Vec3((min.x() + max.x()) / 2, (min.y() + max.y()) / 2, (min.z() + max.z()) / 2);
		Vec3 toCenter = center.subtract(eye);
		double radius = Math.max(max.x() - min.x(), max.z() - min.z()) / 2;

		// Horizontal angle, widened by the apparent size of the target so big mobs are not unfairly hard to hit.
		double angle = 0;
		double flat = toCenter.horizontalLength();
		Vec3 flatLook = look.horizontal().normalize();
		if (flat > radius && flatLook.length() > 0) {
			double cos = clamp(flatLook.dot(toCenter.horizontal().normalize()), -1, 1);
			double apparent = Math.toDegrees(Math.asin(Math.min(1.0, radius / flat)));
			angle = Math.max(0, Math.toDegrees(Math.acos(cos)) - apparent);
			if (angle > halfAngle) {
				return -1;
			}
		}

		// Vertical check: the look ray, at the target's horizontal distance, must pass near its height.
		// Skipped for all-round attacks and when looking almost straight up or down.
		if (halfAngle < 180 && look.horizontalLength() > 0.2) {
			double lookY = eye.y() + look.y() / look.horizontalLength() * near.subtract(eye).horizontalLength();
			double slack = 1.4;
			if (lookY < min.y() - slack || lookY > max.y() + slack) {
				return -1;
			}
		}
		return distance + angle / 45.0;
	}

	private static double clamp(double value, double min, double max) {
		return Math.max(min, Math.min(max, value));
	}
}
