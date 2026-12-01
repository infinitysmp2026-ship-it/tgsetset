package com.pixygaming.handcombat.animation;

import java.util.Locale;

/** Timing curves applied to the segment that ends at a keyframe. */
public enum Easing {
	LINEAR,
	IN_QUAD,
	OUT_QUAD,
	IN_OUT_QUAD,
	IN_CUBIC,
	OUT_CUBIC,
	/** Overshoots slightly and settles: gives strikes their snap. */
	OUT_BACK;

	public float apply(float t) {
		return switch (this) {
			case LINEAR -> t;
			case IN_QUAD -> t * t;
			case OUT_QUAD -> 1 - (1 - t) * (1 - t);
			case IN_OUT_QUAD -> t < 0.5f ? 2 * t * t : 1 - 2 * (1 - t) * (1 - t);
			case IN_CUBIC -> t * t * t;
			case OUT_CUBIC -> 1 - (1 - t) * (1 - t) * (1 - t);
			case OUT_BACK -> {
				float c = 1.4f;
				float u = t - 1;
				yield 1 + (c + 1) * u * u * u + c * u * u;
			}
		};
	}

	public static Easing byKey(String key) {
		return valueOf(key.toUpperCase(Locale.ROOT));
	}
}
