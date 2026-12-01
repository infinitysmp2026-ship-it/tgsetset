package com.pixygaming.handcombat.client.animation;

import com.pixygaming.handcombat.animation.Pose;
import com.pixygaming.handcombat.animation.PoseSolver;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;

/**
 * Copies a solved pose onto a humanoid model. Skin layers are children of these parts and armor uses
 * its own humanoid models, so both follow automatically and the skin itself is never touched.
 */
public final class ModelPoser {
	private ModelPoser() {
	}

	public static void apply(Pose pose, BipedEntityModel<?> model) {
		PoseSolver.Skeleton skeleton = new PoseSolver.Skeleton(read(model.head), read(model.body),
				read(model.rightArm), read(model.leftArm), read(model.rightLeg), read(model.leftLeg));
		PoseSolver.apply(pose, skeleton);
		write(skeleton.head(), model.head);
		write(skeleton.torso(), model.body);
		write(skeleton.rightArm(), model.rightArm);
		write(skeleton.leftArm(), model.leftArm);
		write(skeleton.rightLeg(), model.rightLeg);
		write(skeleton.leftLeg(), model.leftLeg);
	}

	private static PoseSolver.Part read(ModelPart part) {
		return new PoseSolver.Part(part.originX, part.originY, part.originZ, part.pitch, part.yaw, part.roll);
	}

	private static void write(PoseSolver.Part from, ModelPart to) {
		to.originX = from.x;
		to.originY = from.y;
		to.originZ = from.z;
		to.pitch = from.pitch;
		to.yaw = from.yaw;
		to.roll = from.roll;
	}
}
