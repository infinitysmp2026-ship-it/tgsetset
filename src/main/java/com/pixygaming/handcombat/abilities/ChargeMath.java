package com.pixygaming.handcombat.abilities;

/** Charge level calculations for the Charged Punch. */
public final class ChargeMath {
	/** How long a full charge may be held before it fires on its own. */
	public static final int OVERHOLD_TICKS = 60;

	private ChargeMath() {
	}

	/** Charge from 0 to 1, or -1 if released before the minimum hold time. */
	public static float level(int heldTicks, int minTicks, int maxTicks) {
		if (heldTicks < minTicks) {
			return -1;
		}
		if (maxTicks <= minTicks) {
			return 1;
		}
		return Math.min(1f, (heldTicks - minTicks) / (float) (maxTicks - minTicks));
	}

	/** Visual stage 1 to 3. */
	public static int stage(float level) {
		return level >= 0.999f ? 3 : level >= 0.5f ? 2 : 1;
	}

	public static float interpolate(float uncharged, float full, float level) {
		return uncharged + (full - uncharged) * level;
	}
}
