package com.pixygaming.handcombat.client.animation;

import com.pixygaming.handcombat.animation.Bone;
import com.pixygaming.handcombat.animation.BonePose;
import com.pixygaming.handcombat.animation.Pose;
import com.pixygaming.handcombat.client.ClientConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.math.RotationAxis;

/** Positions the bare hands in first person while a combat animation plays. */
public final class FirstPersonHands {
	/** Roughly where vanilla draws an empty hand, in view space; rotations pivot here. */
	private static final float PIVOT_X = 0.64f;
	private static final float PIVOT_Y = -0.6f;
	private static final float PIVOT_Z = -0.72f;

	private FirstPersonHands() {
	}

	/** The pose to use for the local player's hands, or {@code null} to render them as usual. */
	public static Pose pose(float tickProgress) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null || !ClientConfig.get().firstPersonAnimations) {
			return null;
		}
		Pose pose = ClientAnimations.pose(client.player.getId(), tickProgress);
		if (pose == null || (pose.get(Bone.FP_RIGHT) == null && pose.get(Bone.FP_LEFT) == null)) {
			return null;
		}
		return pose;
	}

	/** How strongly the animation controls this hand, 0 to 1. */
	public static float weight(Pose pose, Arm arm) {
		BonePose bone = pose.get(bone(arm));
		return bone == null ? 0 : Math.min(1, bone.weight());
	}

	/** @param slideIn true for the off hand, which vanilla hides: it rises into view with the pose */
	public static void apply(Pose pose, Arm arm, boolean slideIn, MatrixStack matrices) {
		if (slideIn) {
			matrices.translate(0, -0.7f * (1 - weight(pose, arm)), 0);
		}
		BonePose bone = pose.get(bone(arm));
		if (bone == null) {
			return;
		}
		float w = bone.weight();
		float side = arm == Arm.RIGHT ? 1 : -1;
		matrices.translate(bone.x() * w, bone.y() * w, bone.z() * w);
		matrices.translate(side * PIVOT_X, PIVOT_Y, PIVOT_Z);
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(bone.yaw() * w));
		matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-bone.pitch() * w));
		matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(bone.roll() * w));
		matrices.translate(-side * PIVOT_X, -PIVOT_Y, -PIVOT_Z);
	}

	private static Bone bone(Arm arm) {
		return arm == Arm.RIGHT ? Bone.FP_RIGHT : Bone.FP_LEFT;
	}
}
