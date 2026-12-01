package com.pixygaming.handcombat.client.effects;

import com.pixygaming.handcombat.client.ClientConfig;
import com.pixygaming.handcombat.client.state.ClientCombatState;

/** Short, decaying view wobble. Can be turned off or scaled in the client settings. */
public final class CameraShake {
	private static final float MAX_DEGREES = 3.5f;
	private static final float DECAY_PER_TICK = 0.09f;

	private static float trauma;

	private CameraShake() {
	}

	/** @param amount 0 to 1 */
	public static void add(float amount) {
		if (ClientConfig.get().cameraShake) {
			trauma = Math.min(1, trauma + amount);
		}
	}

	public static void tick() {
		trauma = Math.max(0, trauma - DECAY_PER_TICK);
	}

	public static boolean active() {
		return trauma > 0 && ClientConfig.get().cameraShake;
	}

	public static float yaw(float tickProgress) {
		return wave(tickProgress, 2.3f, 0);
	}

	public static float pitch(float tickProgress) {
		return wave(tickProgress, 3.1f, 1.7f);
	}

	private static float wave(float tickProgress, float frequency, float phase) {
		double time = ClientCombatState.clock() + tickProgress;
		float strength = trauma * trauma * MAX_DEGREES * (float) ClientConfig.get().cameraShakeStrength;
		return (float) Math.sin(time * frequency + phase) * strength;
	}

	public static void clear() {
		trauma = 0;
	}
}
