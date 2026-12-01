package com.pixygaming.handcombat.combat;

import java.util.function.Predicate;

/**
 * Turns the generic "punch", "heavy" and "kick" inputs into a concrete move, based on held movement
 * keys, whether the fighter is airborne, and where they are in the neutral attack chain.
 *
 * <p>Priority: airborne, sneak, strafe, backward, sprint, neutral chain.
 */
public final class MoveSelector {
	private static final MoveId[] PUNCH_CHAIN = {
			MoveId.LEFT_PUNCH, MoveId.RIGHT_PUNCH, MoveId.LEFT_PUNCH, MoveId.RIGHT_PUNCH, MoveId.FLURRY};
	private static final MoveId[] KICK_CHAIN = {MoveId.FRONT_KICK, MoveId.ROUNDHOUSE_KICK, MoveId.DOUBLE_KICK};

	private int punchStage;
	private int kickStage;
	private long punchExpires;
	private long kickExpires;

	/**
	 * Picks the move for an input. Does not advance any chain; call {@link #onStarted} once the move
	 * has really begun.
	 *
	 * @param ready tells whether a move is off cooldown; used to wrap a chain rather than stall on it
	 * @return the move, or {@code null} if {@code action} is not a strike input
	 */
	public MoveId select(ActionType action, InputFlags input, boolean airborne, long now, Predicate<MoveId> ready) {
		return switch (action) {
			case PUNCH -> selectPunch(input, airborne, now, ready);
			case HEAVY -> input.sneak() ? MoveId.HEAVY_KICK : MoveId.HEAVY_PUNCH;
			case KICK -> selectKick(input, airborne, now, ready);
			default -> null;
		};
	}

	private MoveId selectPunch(InputFlags input, boolean airborne, long now, Predicate<MoveId> ready) {
		if (!airborne) {
			if (input.sneak()) return MoveId.UPPERCUT;
			if (input.strafing()) return MoveId.HOOK_PUNCH;
			if (input.backward()) return MoveId.DOUBLE_PUNCH;
			if (input.sprint()) return MoveId.QUICK_PUNCH;
		}
		int stage = now > punchExpires ? 0 : punchStage;
		MoveId move = PUNCH_CHAIN[stage];
		return ready.test(move) ? move : PUNCH_CHAIN[0];
	}

	private MoveId selectKick(InputFlags input, boolean airborne, long now, Predicate<MoveId> ready) {
		if (airborne) return MoveId.JUMP_KICK;
		if (input.sneak()) return MoveId.DOUBLE_KICK;
		if (input.strafing()) return MoveId.SIDE_KICK;
		if (input.backward()) return MoveId.SPINNING_KICK;
		if (input.sprint()) return MoveId.ROUNDHOUSE_KICK;
		int stage = now > kickExpires ? 0 : kickStage;
		MoveId move = KICK_CHAIN[stage];
		return ready.test(move) ? move : KICK_CHAIN[0];
	}

	/** Advances the neutral chain after {@code move} has started. */
	public void onStarted(MoveId move, long now, int windowTicks) {
		long expires = now + move.duration() + windowTicks;
		if (move.category() == MoveCategory.PUNCH) {
			int stage = now > punchExpires ? 0 : punchStage;
			punchStage = PUNCH_CHAIN[stage] == move ? (stage + 1) % PUNCH_CHAIN.length
					: (move == PUNCH_CHAIN[0] ? 1 : 0);
			punchExpires = expires;
		} else if (move.category() == MoveCategory.KICK && move != MoveId.FLYING_KICK) {
			int stage = now > kickExpires ? 0 : kickStage;
			kickStage = KICK_CHAIN[stage] == move ? (stage + 1) % KICK_CHAIN.length
					: (move == KICK_CHAIN[0] ? 1 : 0);
			kickExpires = expires;
		}
	}

	public void reset() {
		punchStage = 0;
		kickStage = 0;
		punchExpires = 0;
		kickExpires = 0;
	}
}
