package com.pixygaming.handcombat.client.mixin;

import com.pixygaming.handcombat.animation.Pose;
import com.pixygaming.handcombat.client.animation.ModelPoser;
import com.pixygaming.handcombat.client.animation.PosedRenderState;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Poses humanoid models (players, their armor, and humanoid mobs) after vanilla has posed them. */
@Mixin(BipedEntityModel.class)
public abstract class BipedEntityModelMixin {
	@Inject(method = "setAngles(Lnet/minecraft/client/render/entity/state/BipedEntityRenderState;)V",
			at = @At("TAIL"))
	private void pixyhandcombat$applyPose(BipedEntityRenderState state, CallbackInfo ci) {
		Pose pose = ((PosedRenderState) state).pixyhandcombat$getPose();
		if (pose != null) {
			ModelPoser.apply(pose, (BipedEntityModel<?>) (Object) this);
		}
	}
}
