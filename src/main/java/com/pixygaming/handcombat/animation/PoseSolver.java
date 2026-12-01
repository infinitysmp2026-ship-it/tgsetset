package com.pixygaming.handcombat.animation;

/**
 * Applies a {@link Pose} to a humanoid skeleton. Works purely on numbers so it can be unit tested and
 * previewed outside the game.
 *
 * <p>Model space is in pixels with +y pointing down, -z forward and the right arm at negative x.
 */
public final class PoseSolver {
	/** Distance from the neck to the hips in model pixels. */
	private static final float TORSO_LENGTH = 12f;
	private static final float DEG = (float) (Math.PI / 180);

	/** Origin and rotation (radians) of one model part. */
	public static final class Part {
		public float x;
		public float y;
		public float z;
		public float pitch;
		public float yaw;
		public float roll;

		public Part(float x, float y, float z, float pitch, float yaw, float roll) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.pitch = pitch;
			this.yaw = yaw;
			this.roll = roll;
		}

		/** A part in its neutral standing position. */
		public static Part at(float x, float y, float z) {
			return new Part(x, y, z, 0, 0, 0);
		}
	}

	/** The six parts of a humanoid. */
	public record Skeleton(Part head, Part torso, Part rightArm, Part leftArm, Part rightLeg, Part leftLeg) {
		public static Skeleton standing() {
			return new Skeleton(Part.at(0, 0, 0), Part.at(0, 0, 0), Part.at(-5, 2, 0), Part.at(5, 2, 0),
					Part.at(-1.9f, 12, 0), Part.at(1.9f, 12, 0));
		}
	}

	private PoseSolver() {
	}

	/** Modifies {@code s}, which holds the vanilla pose on entry. */
	public static void apply(Pose pose, Skeleton s) {
		override(s.rightLeg(), pose.get(Bone.RIGHT_LEG));
		override(s.leftLeg(), pose.get(Bone.LEFT_LEG));
		override(s.rightArm(), pose.get(Bone.RIGHT_ARM));
		override(s.leftArm(), pose.get(Bone.LEFT_ARM));

		BonePose head = pose.get(Bone.HEAD);
		if (head != null) {
			float w = head.weight();
			s.head().pitch += head.pitch() * DEG * w;
			s.head().yaw += head.yaw() * DEG * w;
			s.head().roll += head.roll() * DEG * w;
		}

		BonePose torso = pose.get(Bone.TORSO);
		if (torso != null) {
			applyTorso(s, torso);
		}
	}

	private static void applyTorso(Skeleton s, BonePose torso) {
		Part body = s.torso();
		Mat3 vanilla = Mat3.fromEuler(body.pitch, body.yaw, body.roll);
		float[] spine = vanilla.apply(0, TORSO_LENGTH, 0);
		float hipX = body.x + spine[0];
		float hipY = body.y + spine[1];
		float hipZ = body.z + spine[2];

		float w = torso.weight();
		float pitch = lerpAngle(body.pitch, torso.pitch() * DEG, w);
		float yaw = lerpAngle(body.yaw, torso.yaw() * DEG, w);
		float roll = lerpAngle(body.roll, torso.roll() * DEG, w);
		// Everything above the hips receives the change relative to the vanilla torso.
		Mat3 delta = Mat3.fromEuler(pitch, yaw, roll).multiply(vanilla.transpose());

		for (Part part : new Part[]{body, s.head(), s.rightArm(), s.leftArm()}) {
			float[] p = delta.apply(part.x - hipX, part.y - hipY, part.z - hipZ);
			part.x = hipX + p[0] + torso.x() * w;
			part.y = hipY + p[1] + torso.y() * w;
			part.z = hipZ + p[2] + torso.z() * w;
		}
		body.pitch = pitch;
		body.yaw = yaw;
		body.roll = roll;
		for (Part arm : new Part[]{s.rightArm(), s.leftArm()}) {
			float[] e = delta.multiply(Mat3.fromEuler(arm.pitch, arm.yaw, arm.roll)).toEuler();
			arm.pitch = e[0];
			arm.yaw = e[1];
			arm.roll = e[2];
		}
		// The head keeps tracking where the player looks; only its position follows the torso.
	}

	private static void override(Part part, BonePose pose) {
		if (pose == null) {
			return;
		}
		float w = pose.weight();
		part.pitch = lerpAngle(part.pitch, pose.pitch() * DEG, w);
		part.yaw = lerpAngle(part.yaw, pose.yaw() * DEG, w);
		part.roll = lerpAngle(part.roll, pose.roll() * DEG, w);
		part.x += pose.x() * w;
		part.y += pose.y() * w;
		part.z += pose.z() * w;
	}

	/** Interpolates the short way round when blending, and keeps full turns authored in a keyframe. */
	private static float lerpAngle(float from, float to, float t) {
		if (t >= 1) {
			return to;
		}
		float full = (float) (Math.PI * 2);
		float diff = (to - from) % full;
		if (diff > Math.PI) diff -= full;
		if (diff < -Math.PI) diff += full;
		return from + diff * t;
	}
}
