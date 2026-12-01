package com.pixygaming.handcombat.animation;

/** Tiny 3x3 rotation matrix using the same Z-Y-X order as Minecraft model parts (radians). */
public final class Mat3 {
	private final float[] m;

	private Mat3(float[] m) {
		this.m = m;
	}

	/** Equivalent to rotating by X (pitch), then Y (yaw), then Z (roll). */
	public static Mat3 fromEuler(float pitch, float yaw, float roll) {
		float ca = (float) Math.cos(pitch), sa = (float) Math.sin(pitch);
		float cb = (float) Math.cos(yaw), sb = (float) Math.sin(yaw);
		float cc = (float) Math.cos(roll), sc = (float) Math.sin(roll);
		return new Mat3(new float[]{
				cc * cb, cc * sb * sa - sc * ca, cc * sb * ca + sc * sa,
				sc * cb, sc * sb * sa + cc * ca, sc * sb * ca - cc * sa,
				-sb, cb * sa, cb * ca});
	}

	public Mat3 multiply(Mat3 o) {
		float[] r = new float[9];
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 3; col++) {
				r[row * 3 + col] = m[row * 3] * o.m[col] + m[row * 3 + 1] * o.m[3 + col] + m[row * 3 + 2] * o.m[6 + col];
			}
		}
		return new Mat3(r);
	}

	/** Inverse of a rotation. */
	public Mat3 transpose() {
		return new Mat3(new float[]{m[0], m[3], m[6], m[1], m[4], m[7], m[2], m[5], m[8]});
	}

	public float[] apply(float x, float y, float z) {
		return new float[]{
				m[0] * x + m[1] * y + m[2] * z,
				m[3] * x + m[4] * y + m[5] * z,
				m[6] * x + m[7] * y + m[8] * z};
	}

	/** @return {pitch, yaw, roll} in radians */
	public float[] toEuler() {
		float sb = -m[6];
		if (sb > 0.9999f || sb < -0.9999f) {
			// Gimbal lock: put the whole remaining rotation into pitch.
			float yaw = (float) Math.copySign(Math.PI / 2, sb);
			float pitch = (float) Math.atan2(-m[5], m[4]);
			return new float[]{pitch, yaw, 0};
		}
		return new float[]{
				(float) Math.atan2(m[7], m[8]),
				(float) Math.asin(sb),
				(float) Math.atan2(m[3], m[0])};
	}
}
