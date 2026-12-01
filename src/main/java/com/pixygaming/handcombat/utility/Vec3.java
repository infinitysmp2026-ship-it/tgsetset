package com.pixygaming.handcombat.utility;

/** Minimal immutable vector for game-independent math, so it can be unit tested without Minecraft. */
public record Vec3(double x, double y, double z) {
	public static final Vec3 ZERO = new Vec3(0, 0, 0);

	public Vec3 add(double dx, double dy, double dz) {
		return new Vec3(x + dx, y + dy, z + dz);
	}

	public Vec3 add(Vec3 other) {
		return add(other.x, other.y, other.z);
	}

	public Vec3 subtract(Vec3 other) {
		return new Vec3(x - other.x, y - other.y, z - other.z);
	}

	public Vec3 scale(double factor) {
		return new Vec3(x * factor, y * factor, z * factor);
	}

	public double dot(Vec3 other) {
		return x * other.x + y * other.y + z * other.z;
	}

	public double length() {
		return Math.sqrt(x * x + y * y + z * z);
	}

	public double horizontalLength() {
		return Math.sqrt(x * x + z * z);
	}

	/** Unit vector, or zero if this vector is (almost) zero. */
	public Vec3 normalize() {
		double len = length();
		return len < 1.0e-8 ? ZERO : scale(1.0 / len);
	}

	public Vec3 horizontal() {
		return new Vec3(x, 0, z);
	}

	/** Horizontal unit vector a Minecraft entity with this yaw faces. */
	public static Vec3 forward(float yawDegrees) {
		double r = Math.toRadians(yawDegrees);
		return new Vec3(-Math.sin(r), 0, Math.cos(r));
	}

	/** Horizontal unit vector to the right of an entity with this yaw. */
	public static Vec3 right(float yawDegrees) {
		double r = Math.toRadians(yawDegrees);
		return new Vec3(-Math.cos(r), 0, -Math.sin(r));
	}

	/** Minecraft yaw (degrees) that looks along this vector. */
	public float yaw() {
		return (float) Math.toDegrees(Math.atan2(-x, z));
	}

	/** Minecraft pitch (degrees, positive looks down) that looks along this vector. */
	public float pitch() {
		return (float) -Math.toDegrees(Math.atan2(y, horizontalLength()));
	}
}
