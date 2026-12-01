package com.pixygaming.handcombat.networking;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

/** Declares every packet type. Receivers are registered by the server engine and by the client. */
public final class ModNetworking {
	private ModNetworking() {
	}

	public static void registerPayloads() {
		PayloadTypeRegistry.playC2S().register(ActionPayload.ID, ActionPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(AnimationPayload.ID, AnimationPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(EffectPayload.ID, EffectPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(MotionPayload.ID, MotionPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(FighterStatePayload.ID, FighterStatePayload.CODEC);
		PayloadTypeRegistry.playS2C().register(HudPayload.ID, HudPayload.CODEC);
	}
}
