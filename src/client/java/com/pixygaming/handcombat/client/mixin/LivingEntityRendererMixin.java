package com.pixygaming.handcombat.client.mixin;

import com.pixygaming.handcombat.animation.Pose;
import com.pixygaming.handcombat.client.animation.ClientAnimations;
import com.pixygaming.handcombat.client.animation.PosedRenderState;
import com.pixygaming.handcombat.client.animation.RenderTransforms;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Attaches the pose to the render state and applies whole-body movement. */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
	@Inject(method = "updateRenderState(Lnet/minecraft/entity/LivingEntity;"
			+ "Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
	private void pixyhandcombat$attachPose(LivingEntity entity, LivingEntityRenderState state, float tickProgress,
			CallbackInfo ci) {
		// Render states are reused, so the pose must be cleared as well as set.
		Pose pose = ClientAnimations.pose(entity.getId(), tickProgress);
		((PosedRenderState) state).pixyhandcombat$setPose(pose);
		if (pose != null) {
			RenderTransforms.faceLook(pose, state);
		}
	}

	@Inject(method = "setupTransforms(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;"
			+ "Lnet/minecraft/client/util/math/MatrixStack;FF)V", at = @At("TAIL"))
	private void pixyhandcombat$moveBody(LivingEntityRenderState state, MatrixStack matrices, float bodyYaw,
			float baseHeight, CallbackInfo ci) {
		Pose pose = ((PosedRenderState) state).pixyhandcombat$getPose();
		if (pose != null) {
			RenderTransforms.root(pose, matrices);
		}
	}
}
