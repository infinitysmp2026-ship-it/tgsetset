package com.pixygaming.handcombat.combat;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Turns the generic attack inputs into concrete moves.
 *
 * <ul>
 * <li><b>Light</b> (left click) walks through predefined punch and kick chains, one move per click.</li>
 * <li><b>Heavy</b> (Alt) offers heavy moves in order of how well they suit the situation.</li>
 * <li><b>Kick</b> (optional key) picks a kick from the held movement keys.</li>
 * </ul>
 *
 * <p>Selecting never changes any state; call {@link #onStarted} once a move has really begun.
 */
public final class MoveSelector {
	/** Played one after another. Each chain flows into the next one. */
	private static final MoveId[][] LIGHT_CHAINS = {
			{MoveId.LEFT_PUNCH, MoveId.RIGHT_PUNCH, MoveId.UPPERCUT},
			{MoveId.LEFT_PUNCH, MoveId.RIGHT_PUNCH, MoveId.FRONT_KICK},
			{MoveId.QUICK_PUNCH, MoveId.HOOK_PUNCH, MoveId.ROUNDHOUSE_KICK},
			{MoveId.FRONT_KICK, MoveId.LEFT_PUNCH, MoveId.SIDE_KICK},
			{MoveId.DOUBLE_PUNCH, MoveId.DOUBLE_KICK, MoveId.FLURRY}};
	private static final MoveId[] AIR_CHAIN = {MoveId.JUMP_KICK, MoveId.LEFT_PUNCH, MoveId.RIGHT_PUNCH};
	/** Fallbacks when everything planned is cooling down. */
	private static final MoveId[] JABS = {MoveId.LEFT_PUNCH, MoveId.RIGHT_PUNCH, MoveId.QUICK_PUNCH};
	private static final MoveId[] HEAVY_ROTATION = {
			MoveId.HEAVY_PUNCH, MoveId.HEAVY_KICK, MoveId.SKY_UPPERCUT, MoveId.SPINNING_KICK, MoveId.RAPID_PUNCH};
	private static final MoveId[] KICK_CHAIN = {MoveId.FRONT_KICK, MoveId.ROUNDHOUSE_KICK, MoveId.DOUBLE_KICK};
	/** The heavy rotation starts over after this long without a heavy attack. */
	private static final int HEAVY_MEMORY_TICKS = 200;

	private int chain;
	private int step;
	private long lightExpires;
	private int airStep;
	private long airExpires;
	private int kickStage;
	private long kickExpires;
	private int heavyIndex;
	private long heavyExpires;
	/** Progress through "Flying Kick, punch, Heavy Punch": 1 after the kick, 2 after the punch. */
	private int meteor;
	private long meteorExpires;

	/**
	 * The move for a left click.
	 *
	 * @param ready tells whether a move is enabled and off cooldown
	 * @return the move, or {@code null} if no light attack is available
	 */
	public MoveId selectLight(boolean airborne, long now, Predicate<MoveId> ready) {
		MoveId move = null;
		if (meteor == 1 && now <= meteorExpires) {
			move = firstReady(JABS, 0, ready);
		}
		if (move == null && airborne) {
			move = firstReady(AIR_CHAIN, now > airExpires ? 0 : airStep, ready);
		}
		if (move == null && !airborne) {
			int current = currentChain(now);
			// The rest of this chain, then the following chains.
			for (int i = currentStep(now); i < LIGHT_CHAINS[current].length && move == null; i++) {
				move = ready.test(LIGHT_CHAINS[current][i]) ? LIGHT_CHAINS[current][i] : null;
			}
			for (int i = 1; i <= LIGHT_CHAINS.length && move == null; i++) {
				MoveId first = LIGHT_CHAINS[(current + i) % LIGHT_CHAINS.length][0];
				move = ready.test(first) ? first : null;
			}
		}
		return move != null ? move : firstReady(JABS, 0, ready);
	}

	/**
	 * Heavy attacks that suit the situation, best first. The caller starts the first one that works.
	 */
	public List<MoveId> heavyCandidates(HeavyContext context, long now, Predicate<MoveId> ready) {
		Set<MoveId> wanted = new LinkedHashSet<>();
		if (meteor == 2 && now <= meteorExpires) {
			wanted.add(MoveId.HEAVY_PUNCH);
		}
		// In the air, or against an opponent who is: hammer them down.
		if (context.slamTarget() && (context.airborne() || context.airborneTarget())) {
			wanted.add(MoveId.SKY_SLAM);
		}
		if (!context.airborne()) {
			if (context.sneaking()) {
				wanted.add(MoveId.HEAVY_KICK);
			} else if (!context.meleeTarget() && context.farTarget()) {
				// Close the gap.
				wanted.add(context.sprinting() ? MoveId.FLYING_KICK : MoveId.TELEPORT_STRIKE);
				wanted.add(context.sprinting() ? MoveId.TELEPORT_STRIKE : MoveId.FLYING_KICK);
			} else if (context.sprinting()) {
				wanted.add(MoveId.FLYING_KICK);
			}
		}
		int start = now > heavyExpires ? 0 : heavyIndex;
		for (int i = 0; i < HEAVY_ROTATION.length; i++) {
			MoveId move = HEAVY_ROTATION[(start + i) % HEAVY_ROTATION.length];
			if (!context.airborne() || move != MoveId.SKY_UPPERCUT) {
				wanted.add(move);
			}
		}
		List<MoveId> out = new ArrayList<>();
		for (MoveId move : wanted) {
			if (ready.test(move)) {
				out.add(move);
			}
		}
		return out;
	}

	/** The move for the optional kick key. */
	public MoveId selectKick(InputFlags input, boolean airborne, long now, Predicate<MoveId> ready) {
		if (airborne) return MoveId.JUMP_KICK;
		if (input.sneak()) return MoveId.DOUBLE_KICK;
		if (input.strafing()) return MoveId.SIDE_KICK;
		if (input.backward()) return MoveId.SPINNING_KICK;
		if (input.sprint()) return MoveId.ROUNDHOUSE_KICK;
		int stage = now > kickExpires ? 0 : kickStage;
		MoveId move = KICK_CHAIN[stage];
		return ready.test(move) ? move : KICK_CHAIN[0];
	}

	/** Advances the chains after {@code move} has started. */
	public void onStarted(MoveId move, long now, int windowTicks) {
		long expires = now + move.duration() + windowTicks;
		advanceMeteor(move, now, expires);
		advanceLight(move, now, expires);

		int air = now > airExpires ? 0 : airStep;
		for (int i = 0; i < AIR_CHAIN.length; i++) {
			int index = (air + i) % AIR_CHAIN.length;
			if (AIR_CHAIN[index] == move) {
				airStep = (index + 1) % AIR_CHAIN.length;
				airExpires = expires;
				break;
			}
		}
		for (int i = 0; i < HEAVY_ROTATION.length; i++) {
			if (HEAVY_ROTATION[i] == move) {
				heavyIndex = (i + 1) % HEAVY_ROTATION.length;
				heavyExpires = now + HEAVY_MEMORY_TICKS;
			}
		}
		if (move.category() == MoveCategory.KICK && move != MoveId.FLYING_KICK) {
			int stage = now > kickExpires ? 0 : kickStage;
			kickStage = KICK_CHAIN[stage] == move ? (stage + 1) % KICK_CHAIN.length
					: (move == KICK_CHAIN[0] ? 1 : 0);
			kickExpires = expires;
		}
	}

	private void advanceMeteor(MoveId move, long now, long expires) {
		if (move == MoveId.FLYING_KICK) {
			meteor = 1;
		} else if (meteor == 1 && now <= meteorExpires && move.category() == MoveCategory.PUNCH
				&& move != MoveId.HEAVY_PUNCH) {
			meteor = 2;
		} else {
			meteor = 0;
		}
		meteorExpires = expires;
	}

	private void advanceLight(MoveId move, long now, long expires) {
		int current = currentChain(now);
		int from = currentStep(now);
		// Look in the rest of this chain first, then at the start of the others.
		for (int i = from; i < LIGHT_CHAINS[current].length; i++) {
			if (LIGHT_CHAINS[current][i] == move) {
				moveTo(current, i + 1);
				lightExpires = expires;
				return;
			}
		}
		for (int i = 1; i <= LIGHT_CHAINS.length; i++) {
			int next = (current + i) % LIGHT_CHAINS.length;
			if (LIGHT_CHAINS[next][0] == move) {
				moveTo(next, 1);
				lightExpires = expires;
				return;
			}
		}
	}

	private void moveTo(int newChain, int newStep) {
		boolean finished = newStep >= LIGHT_CHAINS[newChain].length;
		chain = finished ? (newChain + 1) % LIGHT_CHAINS.length : newChain;
		step = finished ? 0 : newStep;
	}

	/** A chain abandoned half way is followed by the next one, from its first move. */
	private int currentChain(long now) {
		return now > lightExpires && step > 0 ? (chain + 1) % LIGHT_CHAINS.length : chain;
	}

	private int currentStep(long now) {
		return now > lightExpires ? 0 : step;
	}

	private static MoveId firstReady(MoveId[] moves, int start, Predicate<MoveId> ready) {
		for (int i = 0; i < moves.length; i++) {
			MoveId move = moves[(start + i) % moves.length];
			if (ready.test(move)) {
				return move;
			}
		}
		return null;
	}

	public void reset() {
		chain = 0;
		step = 0;
		lightExpires = 0;
		airStep = 0;
		airExpires = 0;
		kickStage = 0;
		kickExpires = 0;
		heavyIndex = 0;
		heavyExpires = 0;
		meteor = 0;
		meteorExpires = 0;
	}
}
