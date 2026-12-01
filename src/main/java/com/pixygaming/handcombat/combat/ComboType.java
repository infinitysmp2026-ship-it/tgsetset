package com.pixygaming.handcombat.combat;

import java.util.List;
import java.util.function.Predicate;

/** The named combos. Each is a sequence of landed moves; the last one receives the bonus. */
public enum ComboType {
	/** Left Punch, Right Punch, Uppercut. */
	RISING_FANG(1.35f, 1.10f, 0.35f,
			is(MoveId.LEFT_PUNCH), is(MoveId.RIGHT_PUNCH), is(MoveId.UPPERCUT)),
	/** Punch, Punch, Front Kick. */
	BREAKER(1.20f, 1.50f, 0.0f,
			lightPunch(), lightPunch(), is(MoveId.FRONT_KICK)),
	/** Flying Kick, Punch, Heavy Punch. */
	METEOR_RUSH(1.40f, 1.25f, 0.10f,
			is(MoveId.FLYING_KICK), lightPunch(), is(MoveId.HEAVY_PUNCH)),
	/** Grab, Throw, then any follow-up strike on the same target. */
	AFTERSHOCK(1.35f, 1.20f, 0.10f,
			is(MoveId.GRAB), m -> m != MoveId.GRAB);

	private final float damageScale;
	private final float knockbackScale;
	private final float bonusLift;
	private final List<Predicate<MoveId>> steps;

	@SafeVarargs
	@SuppressWarnings("varargs")
	ComboType(float damageScale, float knockbackScale, float bonusLift, Predicate<MoveId>... steps) {
		this.damageScale = damageScale;
		this.knockbackScale = knockbackScale;
		this.bonusLift = bonusLift;
		this.steps = List.of(steps);
	}

	private static Predicate<MoveId> is(MoveId move) {
		return m -> m == move;
	}

	private static Predicate<MoveId> lightPunch() {
		return m -> m.category() == MoveCategory.PUNCH && m != MoveId.HEAVY_PUNCH;
	}

	public float damageScale() {
		return damageScale;
	}

	public float knockbackScale() {
		return knockbackScale;
	}

	public float bonusLift() {
		return bonusLift;
	}

	public List<Predicate<MoveId>> steps() {
		return steps;
	}

	/** Translation key of the on-screen name. */
	public String translationKey() {
		return "combo.pixyhandcombat." + name().toLowerCase(java.util.Locale.ROOT);
	}
}
