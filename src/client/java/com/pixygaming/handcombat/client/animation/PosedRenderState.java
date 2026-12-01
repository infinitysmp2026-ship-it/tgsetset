package com.pixygaming.handcombat.client.animation;

import com.pixygaming.handcombat.animation.Pose;

/** Added to every living entity render state so the pose travels from entity to model. */
public interface PosedRenderState {
	/** The combat pose for this frame, or {@code null}. */
	Pose pixyhandcombat$getPose();

	void pixyhandcombat$setPose(Pose pose);
}
