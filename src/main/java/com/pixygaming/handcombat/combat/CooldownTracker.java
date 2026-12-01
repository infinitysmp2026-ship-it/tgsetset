package com.pixygaming.handcombat.combat;

import java.util.HashMap;
import java.util.Map;

/** Per-fighter cooldowns measured in server ticks. */
public final class CooldownTracker {
	private final Map<String, Long> readyAt = new HashMap<>();

	public boolean isReady(String key, long now) {
		return remaining(key, now) == 0;
	}

	public int remaining(String key, long now) {
		Long at = readyAt.get(key);
		return at == null ? 0 : (int) Math.max(0, at - now);
	}

	public void start(String key, long now, int ticks) {
		if (ticks > 0) {
			readyAt.put(key, now + ticks);
		} else {
			readyAt.remove(key);
		}
	}

	public void clear() {
		readyAt.clear();
	}
}
