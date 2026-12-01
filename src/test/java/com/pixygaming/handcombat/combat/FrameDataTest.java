package com.pixygaming.handcombat.combat;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class FrameDataTest {
	@Test
	public void timingsAreConsistent() {
		for (MoveId move : MoveId.values()) {
			assertTrue(move.name(), move.cancelTick() <= move.duration());
			int previous = 0;
			for (int hit : move.hitTicks()) {
				assertTrue(move + " hit order", hit > previous);
				assertTrue(move + " hits after it ends", hit < move.duration());
				// An attack must not be cancellable before its last hit has happened.
				assertTrue(move + " cancels before hitting", hit < move.cancelTick());
				previous = hit;
			}
			assertEquals(move, MoveId.byKey(move.key()));
		}
	}

	@Test
	public void cooldownsBlockRepeatsUntilTheyExpire() {
		CooldownTracker cooldowns = new CooldownTracker();
		assertTrue(cooldowns.isReady("x", 0));
		cooldowns.start("x", 10, 5);
		assertEquals(5, cooldowns.remaining("x", 10));
		assertTrue(!cooldowns.isReady("x", 14));
		assertTrue(cooldowns.isReady("x", 15));
		cooldowns.start("x", 20, 0);
		assertTrue(cooldowns.isReady("x", 20));
	}
}
