package com.pixygaming.handcombat.combat;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class ComboTrackerTest {
	private static final int WINDOW = 30;
	private final ComboTracker tracker = new ComboTracker();

	private ComboType land(MoveId move, int target, long now) {
		ComboType combo = tracker.preview(move, target, now);
		tracker.record(move, target, now, WINDOW);
		return combo;
	}

	@Test
	public void leftRightUppercutIsRisingFang() {
		assertNull(land(MoveId.LEFT_PUNCH, 1, 0));
		assertNull(land(MoveId.RIGHT_PUNCH, 1, 10));
		assertEquals(ComboType.RISING_FANG, land(MoveId.UPPERCUT, 1, 20));
		assertEquals(3, tracker.count(20));
	}

	@Test
	public void twoPunchesThenFrontKickIsBreaker() {
		land(MoveId.RIGHT_PUNCH, 1, 0);
		land(MoveId.QUICK_PUNCH, 1, 8);
		assertEquals(ComboType.BREAKER, land(MoveId.FRONT_KICK, 1, 16));
	}

	@Test
	public void flyingKickPunchHeavyIsMeteorRush() {
		land(MoveId.FLYING_KICK, 1, 0);
		land(MoveId.LEFT_PUNCH, 1, 20);
		assertEquals(ComboType.METEOR_RUSH, land(MoveId.HEAVY_PUNCH, 1, 30));
	}

	@Test
	public void followUpAfterThrowIsAftershock() {
		land(MoveId.GRAB, 7, 0);
		// The follow-up window after a throw is doubled.
		assertEquals(ComboType.AFTERSHOCK, land(MoveId.FLYING_KICK, 7, WINDOW * 2));
	}

	@Test
	public void aftershockNeedsTheThrownTarget() {
		land(MoveId.GRAB, 7, 0);
		assertNull(land(MoveId.HEAVY_PUNCH, 8, 10));
	}

	@Test
	public void chainExpires() {
		land(MoveId.LEFT_PUNCH, 1, 0);
		land(MoveId.RIGHT_PUNCH, 1, 10);
		assertNull(land(MoveId.UPPERCUT, 1, 10 + WINDOW + 1));
		assertEquals(1, tracker.count(10 + WINDOW + 1));
	}

	@Test
	public void interruptionResetsTheChain() {
		land(MoveId.LEFT_PUNCH, 1, 0);
		land(MoveId.RIGHT_PUNCH, 1, 5);
		tracker.reset();
		assertNull(land(MoveId.UPPERCUT, 1, 10));
	}
}
