package com.pixygaming.handcombat.combat;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class MoveSelectorTest {
	private final MoveSelector selector = new MoveSelector();

	private static InputFlags flags(boolean back, boolean left, boolean sneak, boolean sprint) {
		return new InputFlags(false, back, left, false, sneak, sprint);
	}

	private MoveId use(ActionType action, InputFlags input, boolean airborne, long now) {
		MoveId move = selector.select(action, input, airborne, now, m -> true);
		selector.onStarted(move, now, 30);
		return move;
	}

	@Test
	public void neutralPunchChainAlternatesAndFinishesWithFlurry() {
		MoveId[] expected = {MoveId.LEFT_PUNCH, MoveId.RIGHT_PUNCH, MoveId.LEFT_PUNCH, MoveId.RIGHT_PUNCH,
				MoveId.FLURRY, MoveId.LEFT_PUNCH};
		long now = 0;
		for (MoveId move : expected) {
			assertEquals(move, use(ActionType.PUNCH, InputFlags.NONE, false, now));
			now += move.duration();
		}
	}

	@Test
	public void chainRestartsAfterAPause() {
		use(ActionType.PUNCH, InputFlags.NONE, false, 0);
		assertEquals(MoveId.LEFT_PUNCH, use(ActionType.PUNCH, InputFlags.NONE, false, 500));
	}

	@Test
	public void chainWrapsWhenNextMoveIsCoolingDown() {
		use(ActionType.KICK, InputFlags.NONE, false, 0);
		assertEquals(MoveId.FRONT_KICK, selector.select(ActionType.KICK, InputFlags.NONE, false, 5,
				m -> m != MoveId.ROUNDHOUSE_KICK));
	}

	@Test
	public void movementKeysChooseVariants() {
		assertEquals(MoveId.UPPERCUT, use(ActionType.PUNCH, flags(false, false, true, false), false, 0));
		assertEquals(MoveId.HOOK_PUNCH, use(ActionType.PUNCH, flags(false, true, false, false), false, 0));
		assertEquals(MoveId.DOUBLE_PUNCH, use(ActionType.PUNCH, flags(true, false, false, false), false, 0));
		assertEquals(MoveId.QUICK_PUNCH, use(ActionType.PUNCH, flags(false, false, false, true), false, 0));
		assertEquals(MoveId.HEAVY_PUNCH, use(ActionType.HEAVY, InputFlags.NONE, false, 0));
		assertEquals(MoveId.HEAVY_KICK, use(ActionType.HEAVY, flags(false, false, true, false), false, 0));
		assertEquals(MoveId.DOUBLE_KICK, use(ActionType.KICK, flags(false, false, true, false), false, 0));
		assertEquals(MoveId.SIDE_KICK, use(ActionType.KICK, flags(false, true, false, false), false, 0));
		assertEquals(MoveId.SPINNING_KICK, use(ActionType.KICK, flags(true, false, false, false), false, 0));
		assertEquals(MoveId.ROUNDHOUSE_KICK, use(ActionType.KICK, flags(false, false, false, true), false, 0));
		assertEquals(MoveId.JUMP_KICK, use(ActionType.KICK, InputFlags.NONE, true, 0));
	}

	@Test
	public void everyStrikeIsReachable() {
		java.util.Set<MoveId> seen = java.util.EnumSet.noneOf(MoveId.class);
		for (ActionType action : new ActionType[]{ActionType.PUNCH, ActionType.HEAVY, ActionType.KICK}) {
			for (int bits = 0; bits < 64; bits++) {
				for (boolean airborne : new boolean[]{false, true}) {
					seen.add(selector.select(action, InputFlags.unpack(bits), airborne, 0, m -> true));
				}
			}
		}
		long now = 0;
		for (int i = 0; i < 6; i++) {
			seen.add(use(ActionType.PUNCH, InputFlags.NONE, false, now));
			seen.add(use(ActionType.KICK, InputFlags.NONE, false, now));
			now += 25;
		}
		for (MoveId move : MoveId.values()) {
			if (move.category() != MoveCategory.SPECIAL && move != MoveId.FLYING_KICK) {
				assertTrue(move + " cannot be performed", seen.contains(move));
			}
		}
	}

	@Test
	public void nonStrikeInputsSelectNothing() {
		assertNull(selector.select(ActionType.GRAB, InputFlags.NONE, false, 0, m -> true));
	}

	@Test
	public void inputFlagsSurviveTheNetworkEncoding() {
		for (int bits = 0; bits < 64; bits++) {
			assertEquals(bits, InputFlags.unpack(bits).pack());
		}
	}
}
