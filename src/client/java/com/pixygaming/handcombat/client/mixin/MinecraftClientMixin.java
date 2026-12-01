package com.pixygaming.handcombat.client.mixin;

import com.pixygaming.handcombat.client.input.CombatControls;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Routes attack, and use with the heavy key, to combat while the player's hands are empty. */
@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
	@Inject(method = "doAttack", at = @At("HEAD"), cancellable = true)
	private void pixyhandcombat$punch(CallbackInfoReturnable<Boolean> cir) {
		if (CombatControls.onAttack((MinecraftClient) (Object) this)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "doItemUse", at = @At("HEAD"), cancellable = true)
	private void pixyhandcombat$grab(CallbackInfo ci) {
		if (CombatControls.onUse((MinecraftClient) (Object) this)) {
			ci.cancel();
		}
	}

	@Inject(method = "handleInputEvents", at = @At("HEAD"))
	private void pixyhandcombat$resolveKeyConflicts(CallbackInfo ci) {
		CombatControls.suppressConflicts((MinecraftClient) (Object) this);
	}
}
