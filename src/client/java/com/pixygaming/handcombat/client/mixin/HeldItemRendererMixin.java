package com.pixygaming.handcombat.client.mixin;

import com.pixygaming.handcombat.animation.Pose;
import com.pixygaming.handcombat.client.animation.FirstPersonHands;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Shows both bare hands moving in first person during combat animations. */
@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
	@Shadow
	private void renderArmHoldingItem(MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
			float equipProgress, float swingProgress, Arm arm) {
		throw new AssertionError();
	}

	@Inject(method = "renderFirstPersonItem", at = @At("HEAD"), cancellable = true)
	private void pixyhandcombat$animateHands(AbstractClientPlayerEntity player, float tickProgress, float pitch,
			Hand hand, float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
			OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
		if (!item.isEmpty() || !player.getMainHandStack().isEmpty() || player.isInvisible()
				|| player.isUsingSpyglass()) {
			return;
		}
		Pose pose = FirstPersonHands.pose(tickProgress);
		if (pose == null) {
			return;
		}
		boolean offHand = hand == Hand.OFF_HAND;
		Arm arm = offHand ? player.getMainArm().getOpposite() : player.getMainArm();
		float weight = FirstPersonHands.weight(pose, arm);
		if (offHand && weight <= 0.01f) {
			return;
		}
		matrices.push();
		FirstPersonHands.apply(pose, arm, offHand, matrices);
		renderArmHoldingItem(matrices, queue, light, equipProgress * (1 - weight), swingProgress * (1 - weight), arm);
		matrices.pop();
		ci.cancel();
	}
}
