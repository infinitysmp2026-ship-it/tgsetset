package com.pixygaming.handcombat.combat;

import java.util.ArrayList;
import java.util.List;

/**
 * Remembers the most recent landed moves of one fighter and detects combos.
 * A chain breaks when its time window runs out, on a whiffed attack, or on interruption.
 */
public final class ComboTracker {
	private static final int HISTORY = 8;

	private record Entry(MoveId move, int targetId, long expires) {
	}

	private final List<Entry> history = new ArrayList<>();
	private int count;

	/** The combo that {@code move} would complete if it hit {@code targetId} now, or {@code null}. */
	public ComboType preview(MoveId move, int targetId, long now) {
		expire(now);
		for (ComboType combo : ComboType.values()) {
			int needed = combo.steps().size() - 1;
			if (history.size() < needed || !combo.steps().get(needed).test(move)) {
				continue;
			}
			boolean matches = true;
			for (int i = 0; i < needed && matches; i++) {
				matches = combo.steps().get(i).test(history.get(history.size() - needed + i).move());
			}
			if (matches && combo == ComboType.AFTERSHOCK && history.get(history.size() - 1).targetId() != targetId) {
				matches = false;
			}
			if (matches) {
				return combo;
			}
		}
		return null;
	}

	/**
	 * Records a landed move. Call once per move, not once per hit.
	 *
	 * @param windowTicks how long the fighter has to land the next move
	 */
	public void record(MoveId move, int targetId, long now, int windowTicks) {
		expire(now);
		// A throw leaves the attacker further from the target, so the follow-up gets twice as long.
		int window = move == MoveId.GRAB ? windowTicks * 2 : windowTicks;
		history.add(new Entry(move, targetId, now + window));
		if (history.size() > HISTORY) {
			history.remove(0);
		}
		count++;
	}

	private void expire(long now) {
		if (!history.isEmpty() && now > history.get(history.size() - 1).expires()) {
			reset();
		}
	}

	/** Number of moves landed in the current chain. */
	public int count(long now) {
		expire(now);
		return count;
	}

	public void reset() {
		history.clear();
		count = 0;
	}
}
