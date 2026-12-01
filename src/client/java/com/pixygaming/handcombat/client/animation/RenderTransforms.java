package com.pixygaming.handcombat.client.animation;

import com.pixygaming.handcombat.animation.Bone;
import com.pixygaming.handcombat.animation.BonePose;
import com.pixygaming.handcombat.animation.Pose;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

/** Whole-body adjustments made while an entity is rendered. */
public final class RenderTransforms {
	/** Height of the pivot for whole-body rotation, in blocks. */
	private static final float PIVOT = 0.9f;

	private RenderTransforms() {
	}

	/** Turns the body toward where the entity is looking, so attacks go where the crosshair is. */
	public static void faceLook(Pose pose, LivingEntityRenderState state) {
		if (!pose.faceLook()) {
			return;
		}
		float turn = state.relativeHeadYaw * Math.min(1, pose.strength());
		state.bodyYaw += turn;
		state.relativeHeadYaw -= turn;
	}

	/** Applies the ROOT bone: spins, leans, flips and offsets. Matches tools/preview. */
	public static void root(Pose pose, MatrixStack matrices) {
		BonePose root = pose.get(Bone.ROOT);
		if (root == null) {
			return;
		}
		float w = root.weight();
		matrices.translate(root.x() * w / 16f, root.y() * w / 16f, -root.z() * w / 16f);
		matrices.translate(0, PIVOT, 0);
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(root.yaw() * w));
		matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-root.pitch() * w));
		matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(root.roll() * w));
		matrices.translate(0, -PIVOT, 0);
	}
}
