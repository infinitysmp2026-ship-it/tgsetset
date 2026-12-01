package com.pixygaming.handcombat.combat;

/** How heavy a hit feels. Drives particles, sound, camera shake and interruption. */
public enum ImpactLevel {
	LIGHT(0.35f),
	MEDIUM(0.65f),
	HEAVY(1.0f);

	private final float intensity;

	ImpactLevel(float intensity) {
		this.intensity = intensity;
	}

	public float intensity() {
		return intensity;
	}
}
