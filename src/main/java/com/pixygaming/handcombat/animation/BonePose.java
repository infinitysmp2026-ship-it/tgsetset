package com.pixygaming.handcombat.animation;

/**
 * Pose of one bone. Rotation is in degrees using Minecraft model conventions, position is an offset,
 * and {@code weight} says how strongly this overrides the vanilla pose (0 to 1).
 */
public record BonePose(float pitch, float yaw, float roll, float x, float y, float z, float weight) {
	public BonePose withWeight(float newWeight) {
		return new BonePose(pitch, yaw, roll, x, y, z, newWeight);
	}

	/** Same orientation with every angle brought into (-180, 180], so blending never unwinds a spin. */
	public BonePose wrapped() {
		return new BonePose(wrap(pitch), wrap(yaw), wrap(roll), x, y, z, weight);
	}

	private static float wrap(float degrees) {
		float d = degrees % 360f;
		if (d > 180f) d -= 360f;
		if (d <= -180f) d += 360f;
		return d;
	}

	/**
	 * Blends from {@code a} to {@code b}. Either may be {@code null}, meaning "vanilla": the other pose
	 * then simply fades in or out.
	 */
	public static BonePose blend(BonePose a, BonePose b, float t) {
		if (a == null && b == null) return null;
		if (a == null) return b.withWeight(b.weight * t);
		if (b == null) return a.withWeight(a.weight * (1 - t));
		float wa = a.weight * (1 - t);
		float wb = b.weight * t;
		float total = wa + wb;
		if (total <= 1.0e-5f) return b.withWeight(0);
		float f = wb / total;
		return new BonePose(
				lerp(a.pitch, b.pitch, f), lerp(a.yaw, b.yaw, f), lerp(a.roll, b.roll, f),
				lerp(a.x, b.x, f), lerp(a.y, b.y, f), lerp(a.z, b.z, f), total);
	}

	private static float lerp(float a, float b, float t) {
		return a + (b - a) * t;
	}
}
