package com.pixygaming.handcombat.movement;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;

/** Chooses the direction of a random dodge. */
public final class DodgePicker {
	private DodgePicker() {
	}

	/**
	 * @param last the previous direction, which is not repeated unless nothing else is safe; may be null
	 * @param safe whether there is room and footing that way
	 * @return a random safe direction, or {@code null} if none is safe
	 */
	public static MovementMath.Direction pick(Random random, MovementMath.Direction last,
			Predicate<MovementMath.Direction> safe) {
		List<MovementMath.Direction> order = new ArrayList<>(List.of(MovementMath.Direction.values()));
		Collections.shuffle(order, random);
		if (last != null) {
			order.remove(last);
			order.add(last);
		}
		for (MovementMath.Direction direction : order) {
			if (safe.test(direction)) {
				return direction;
			}
		}
		return null;
	}
}
