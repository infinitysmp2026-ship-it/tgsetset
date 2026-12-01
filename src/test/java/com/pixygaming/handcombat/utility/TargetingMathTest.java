package com.pixygaming.handcombat.utility;

import com.pixygaming.handcombat.abilities.ChargeMath;
import com.pixygaming.handcombat.combat.InputFlags;
import com.pixygaming.handcombat.movement.MovementMath;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class TargetingMathTest {
	private static final Vec3 EYE = new Vec3(0, 1.62, 0);
	private static final Vec3 SOUTH = Vec3.forward(0);

	private static double score(double x, double z, double range, double halfAngle) {
		return TargetGeometry.score(EYE, SOUTH, new Vec3(x - 0.3, 0, z - 0.3), new Vec3(x + 0.3, 1.8, z + 0.3),
				range, halfAngle);
	}

	@Test
	public void hitsOnlyTargetsInFrontAndInRange() {
		assertTrue(score(0, 2, 3, 45) >= 0);
		assertTrue("behind", score(0, -2, 3, 45) < 0);
		assertTrue("beside", score(2.5, 0, 3, 45) < 0);
		assertTrue("too far", score(0, 6, 3, 45) < 0);
		assertTrue("spin attacks reach behind", score(0, -2, 3, 180) >= 0);
	}

	@Test
	public void prefersTheCentredTarget() {
		assertTrue(score(0, 2, 3, 60) < score(1.2, 1.7, 3, 60));
	}

	@Test
	public void ignoresTargetsFarBelowTheAim() {
		assertTrue(TargetGeometry.score(EYE, SOUTH, new Vec3(-0.3, -5, 1.7), new Vec3(0.3, -3.2, 2.3), 8, 45) < 0);
	}

	@Test
	public void teleportSpotsAreAllBehindTheTarget() {
		for (float yaw : new float[]{0, 90, 217, -45}) {
			Vec3 facing = Vec3.forward(yaw);
			for (Vec3 spot : TeleportCandidates.behind(Vec3.ZERO, yaw, 0.6)) {
				assertTrue(spot.horizontal().dot(facing) < 0);
				assertTrue(spot.horizontalLength() >= 0.6);
			}
		}
	}

	@Test
	public void yawAndPitchRoundTrip() {
		Vec3 direction = Vec3.forward(73);
		assertEquals(73, direction.yaw(), 0.001);
		assertEquals(0, direction.pitch(), 0.001);
	}

	@Test
	public void rightIsClockwiseFromForward() {
		// Facing south (+z), the right hand side is west (-x).
		assertEquals(-1, Vec3.right(0).x(), 0.0001);
	}

	@Test
	public void dashDirectionFollowsTheKeys() {
		InputFlags left = new InputFlags(false, false, true, false, false, false);
		assertEquals(MovementMath.Direction.LEFT, MovementMath.direction(left, MovementMath.Direction.FORWARD));
		assertEquals(1, MovementMath.vector(left, 0, MovementMath.Direction.FORWARD).x(), 0.0001);
		assertEquals(-1, MovementMath.vector(InputFlags.NONE, 0, MovementMath.Direction.BACKWARD).z(), 0.0001);
		InputFlags diagonal = new InputFlags(true, false, false, true, false, false);
		assertEquals(1, MovementMath.vector(diagonal, 0, MovementMath.Direction.FORWARD).length(), 0.0001);
	}

	@Test
	public void chargeLevelsGrowWithHoldTime() {
		assertEquals(-1, ChargeMath.level(3, 6, 40), 0);
		assertEquals(0, ChargeMath.level(6, 6, 40), 0);
		assertEquals(1, ChargeMath.level(100, 6, 40), 0);
		assertEquals(1, ChargeMath.stage(0.2f));
		assertEquals(2, ChargeMath.stage(0.7f));
		assertEquals(3, ChargeMath.stage(1));
		assertEquals(9.5f, ChargeMath.interpolate(5, 14, 0.5f), 0.001);
	}
}
