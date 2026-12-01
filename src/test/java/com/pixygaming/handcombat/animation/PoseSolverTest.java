package com.pixygaming.handcombat.animation;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class PoseSolverTest {
	private static final float EPSILON = 0.001f;

	@Test
	public void emptyPoseChangesNothing() {
		PoseSolver.Skeleton skeleton = PoseSolver.Skeleton.standing();
		PoseSolver.apply(new Pose(), skeleton);
		assertEquals(-5, skeleton.rightArm().x, EPSILON);
		assertEquals(0, skeleton.torso().pitch, EPSILON);
	}

	@Test
	public void limbsUseTheAuthoredAngle() {
		Pose pose = new Pose();
		pose.put(Bone.RIGHT_LEG, new BonePose(-90, 0, 0, 0, 0, 0, 1));
		PoseSolver.Skeleton skeleton = PoseSolver.Skeleton.standing();
		PoseSolver.apply(pose, skeleton);
		assertEquals((float) (-Math.PI / 2), skeleton.rightLeg().pitch, EPSILON);
		assertEquals(0, skeleton.leftLeg().pitch, EPSILON);
	}

	@Test
	public void leaningKeepsTheHipsInPlaceAndCarriesHeadAndArms() {
		Pose pose = new Pose();
		pose.put(Bone.TORSO, new BonePose(90, 0, 0, 0, 0, 0, 1));
		PoseSolver.Skeleton skeleton = PoseSolver.Skeleton.standing();
		PoseSolver.apply(pose, skeleton);
		// The neck swings from above the hips to in front of them (model space: y down, -z forward).
		assertEquals(12, skeleton.torso().y, EPSILON);
		assertEquals(-12, skeleton.torso().z, EPSILON);
		assertEquals(skeleton.torso().z, skeleton.head().z, EPSILON);
		assertEquals(-5, skeleton.rightArm().x, EPSILON);
		assertEquals(12, skeleton.rightLeg().y, EPSILON);
	}

	@Test
	public void zeroWeightHasNoEffect() {
		Pose pose = new Pose();
		pose.put(Bone.TORSO, new BonePose(45, 45, 45, 1, 1, 1, 0));
		pose.put(Bone.LEFT_ARM, new BonePose(45, 45, 45, 1, 1, 1, 0));
		PoseSolver.Skeleton skeleton = PoseSolver.Skeleton.standing();
		PoseSolver.apply(pose, skeleton);
		assertEquals(0, skeleton.torso().yaw, EPSILON);
		assertEquals(0, skeleton.leftArm().pitch, EPSILON);
		assertEquals(5, skeleton.leftArm().x, EPSILON);
	}
}
