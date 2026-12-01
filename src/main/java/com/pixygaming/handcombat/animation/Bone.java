package com.pixygaming.handcombat.animation;

import java.util.Locale;

/** Animatable parts. {@code FP_*} drive the first-person hands. */
public enum Bone {
	/** The whole model: used for spins, leans, flips and body offsets. */
	ROOT,
	/** Added on top of where the player is looking. */
	HEAD,
	/** Upper body twist and lean around the hips. Head and arms follow it. */
	TORSO,
	RIGHT_ARM,
	LEFT_ARM,
	RIGHT_LEG,
	LEFT_LEG,
	FP_RIGHT,
	FP_LEFT;

	public String key() {
		return name().toLowerCase(Locale.ROOT);
	}

	public static Bone byKey(String key) {
		for (Bone bone : values()) {
			if (bone.key().equals(key)) {
				return bone;
			}
		}
		return null;
	}
}
