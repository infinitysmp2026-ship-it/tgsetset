package com.pixygaming.handcombat.config;

/**
 * Personal visual settings, stored in {@code config/pixyhandcombat-client.json}.
 * They never affect gameplay.
 */
public final class ClientSettings {
	/** Whether combat controls are active when you join (toggle in game with the stance key). */
	public boolean combatStanceEnabled = true;
	/** 0 disables mod particles, 1 is default, 2 is double. */
	public double particleIntensity = 1.0;
	public boolean cameraShake = true;
	public double cameraShakeStrength = 1.0;
	public boolean impactFlash = true;
	public double impactFlashStrength = 1.0;
	public boolean animations = true;
	/** Multiplies how long animations take to blend in and out. Higher is softer. */
	public double blendScale = 1.0;
	public boolean firstPersonAnimations = true;
	/** Briefly switch to third person while a big ability plays. */
	public boolean autoThirdPerson = false;
	public boolean showHud = true;

	public void sanitize() {
		particleIntensity = clamp(particleIntensity, 0, 2, 1);
		cameraShakeStrength = clamp(cameraShakeStrength, 0, 2, 1);
		impactFlashStrength = clamp(impactFlashStrength, 0, 1, 1);
		blendScale = clamp(blendScale, 0.25, 3, 1);
	}

	private static double clamp(double value, double min, double max, double fallback) {
		if (Double.isNaN(value) || Double.isInfinite(value)) {
			return fallback;
		}
		return Math.max(min, Math.min(max, value));
	}
}
