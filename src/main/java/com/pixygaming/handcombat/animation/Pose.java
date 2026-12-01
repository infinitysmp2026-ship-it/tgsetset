package com.pixygaming.handcombat.animation;

import java.util.EnumMap;
import java.util.Map;

/** A full-body pose. Bones that are absent keep their vanilla animation. */
public final class Pose {
	private final Map<Bone, BonePose> bones = new EnumMap<>(Bone.class);
	private boolean faceLook;

	public BonePose get(Bone bone) {
		return bones.get(bone);
	}

	public void put(Bone bone, BonePose pose) {
		if (pose == null) {
			bones.remove(bone);
		} else {
			bones.put(bone, pose);
		}
	}

	/** Whether the body should turn to face where the player is looking. */
	public boolean faceLook() {
		return faceLook;
	}

	public void setFaceLook(boolean value) {
		faceLook = value;
	}

	/** Largest bone weight, i.e. how "active" the pose is. */
	public float strength() {
		float max = 0;
		for (BonePose p : bones.values()) {
			max = Math.max(max, p.weight());
		}
		return max;
	}

	public static Pose blend(Pose a, Pose b, float t) {
		Pose out = new Pose();
		for (Bone bone : Bone.values()) {
			out.put(bone, BonePose.blend(a == null ? null : a.get(bone), b == null ? null : b.get(bone), t));
		}
		out.faceLook = (a != null && a.faceLook && t < 1) || (b != null && b.faceLook);
		return out;
	}

	public Pose wrapped() {
		Pose out = new Pose();
		bones.forEach((bone, pose) -> out.put(bone, pose.wrapped()));
		out.faceLook = faceLook;
		return out;
	}

	public Pose faded(float factor) {
		Pose out = new Pose();
		bones.forEach((bone, pose) -> out.put(bone, pose.withWeight(pose.weight() * factor)));
		out.faceLook = faceLook;
		return out;
	}
}
