package com.pixygaming.handcombat.client.mixin;

import com.pixygaming.handcombat.animation.Pose;
import com.pixygaming.handcombat.client.animation.PosedRenderState;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
public abstract class LivingEntityRenderStateMixin implements PosedRenderState {
	@Unique
	private Pose pixyhandcombat$pose;

	@Override
	public Pose pixyhandcombat$getPose() {
		return pixyhandcombat$pose;
	}

	@Override
	public void pixyhandcombat$setPose(Pose pose) {
		pixyhandcombat$pose = pose;
	}
}
