package com.pixygaming.handcombat.client.mixin;

import com.pixygaming.handcombat.client.state.ClientCombatState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import net.minecraft.util.PlayerInput;
import net.minecraft.util.math.Vec2f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A grabbed player cannot walk or jump. The lock expires by itself with the grab. */
@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin extends Input {
	@Inject(method = "tick", at = @At("TAIL"))
	private void pixyhandcombat$holdStill(CallbackInfo ci) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player != null && ClientCombatState.isGrabbed(client.player.getId())) {
			playerInput = PlayerInput.DEFAULT;
			movementVector = Vec2f.ZERO;
		}
	}
}
