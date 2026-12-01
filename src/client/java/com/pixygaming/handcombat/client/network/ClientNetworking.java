package com.pixygaming.handcombat.client.network;

import com.pixygaming.handcombat.client.animation.ClientAnimations;
import com.pixygaming.handcombat.client.effects.ClientEffects;
import com.pixygaming.handcombat.client.movement.ClientMotionController;
import com.pixygaming.handcombat.client.state.ClientCombatState;
import com.pixygaming.handcombat.networking.AnimationPayload;
import com.pixygaming.handcombat.networking.EffectPayload;
import com.pixygaming.handcombat.networking.FighterStatePayload;
import com.pixygaming.handcombat.networking.HudPayload;
import com.pixygaming.handcombat.networking.MotionPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Receives server packets. Handlers run on the client thread. */
public final class ClientNetworking {
	private ClientNetworking() {
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(AnimationPayload.ID,
				(payload, context) -> ClientAnimations.apply(context.client(), payload));
		ClientPlayNetworking.registerGlobalReceiver(EffectPayload.ID,
				(payload, context) -> ClientEffects.apply(context.client(), payload));
		ClientPlayNetworking.registerGlobalReceiver(MotionPayload.ID,
				(payload, context) -> ClientMotionController.apply(context.client(), payload));
		ClientPlayNetworking.registerGlobalReceiver(FighterStatePayload.ID,
				(payload, context) -> ClientCombatState.apply(payload));
		ClientPlayNetworking.registerGlobalReceiver(HudPayload.ID,
				(payload, context) -> ClientCombatState.apply(payload));
	}
}
