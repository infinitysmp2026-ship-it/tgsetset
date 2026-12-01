package com.pixygaming.handcombat.client.mixin;

import com.pixygaming.handcombat.client.effects.CameraShake;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Optional camera shake. Only the rendered view moves; aim is unaffected. */
@Mixin(Camera.class)
public abstract class CameraMixin {
	@Shadow
	protected abstract void setRotation(float yaw, float pitch);

	@Shadow
	public abstract float getYaw();

	@Shadow
	public abstract float getPitch();

	@Inject(method = "update", at = @At("TAIL"))
	private void pixyhandcombat$shake(World area, Entity focusedEntity, boolean thirdPerson, boolean inverseView,
			float tickProgress, CallbackInfo ci) {
		if (CameraShake.active()) {
			setRotation(getYaw() + CameraShake.yaw(tickProgress), getPitch() + CameraShake.pitch(tickProgress));
		}
	}
}
